package br.edu.prj.eventos.service;

import br.edu.prj.eventos.domain.ArquivoMidia;
import br.edu.prj.eventos.domain.Compartilhamento;
import br.edu.prj.eventos.domain.Evento;
import br.edu.prj.eventos.domain.EventoDados;
import br.edu.prj.eventos.domain.FiltroEvento;
import br.edu.prj.eventos.domain.Midia;
import br.edu.prj.eventos.domain.Perfil;
import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.repository.CompartilhamentoRepository;
import br.edu.prj.eventos.repository.EventoRepository;
import br.edu.prj.eventos.repository.MidiaRepository;
import br.edu.prj.eventos.repository.TransactionManager;
import br.edu.prj.eventos.repository.UsuarioRepository;
import br.edu.prj.eventos.service.exception.ImportacaoException;
import br.edu.prj.eventos.service.exception.NegocioException;
import br.edu.prj.eventos.service.exception.ValidacaoException;
import br.edu.prj.eventos.service.io.CodecBinario;
import br.edu.prj.eventos.service.io.CodecExportacao;
import br.edu.prj.eventos.service.io.CodecJson;
import br.edu.prj.eventos.domain.FormatoExportacao;
import br.edu.prj.eventos.service.io.PacoteExportacao;
import br.edu.prj.eventos.service.io.PacoteExportacao.EventoExportado;
import br.edu.prj.eventos.service.io.PacoteExportacao.MidiaExportada;
import br.edu.prj.eventos.domain.RelatorioImportacao;
import br.edu.prj.eventos.service.midia.MidiaProcessada;
import br.edu.prj.eventos.service.midia.ProcessadorMidia;
import br.edu.prj.eventos.service.security.Sessao;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Exportação e importação dos eventos do autor autenticado (dados, mídias e compartilhamentos)
 * em JSON (texto) ou binário (.gevt). A importação é atômica: qualquer erro desfaz tudo.
 */
public final class ExportacaoService {

    private static final Logger LOG = LoggerFactory.getLogger(ExportacaoService.class);

    private final EventoRepository eventos;
    private final MidiaRepository midias;
    private final CompartilhamentoRepository compartilhamentos;
    private final UsuarioRepository usuarios;
    private final ProcessadorMidia processador;
    private final Sessao sessao;
    private final TransactionManager tx;
    private final Map<FormatoExportacao, CodecExportacao> codecs = new EnumMap<>(FormatoExportacao.class);

    public ExportacaoService(EventoRepository eventos, MidiaRepository midias,
                             CompartilhamentoRepository compartilhamentos, UsuarioRepository usuarios,
                             ProcessadorMidia processador, Sessao sessao,
                             TransactionManager tx) {
        this.eventos = eventos;
        this.midias = midias;
        this.compartilhamentos = compartilhamentos;
        this.usuarios = usuarios;
        this.processador = processador;
        this.sessao = sessao;
        this.tx = tx;
        registrar(new CodecJson());
        registrar(new CodecBinario());
    }

    private void registrar(CodecExportacao codec) {
        codecs.put(codec.formato(), codec);
    }

    /** Exporta todos os eventos do autor autenticado. Retorna a quantidade exportada. */
    public int exportar(Path destino, FormatoExportacao formato) {
        Usuario autor = sessao.exigirPerfil(Perfil.AUTOR);
        PacoteExportacao pacote = montarPacote(autor);
        Path temp = null;
        try {
            Path pasta = destino.toAbsolutePath().getParent();
            if (pasta == null) {
                throw new ValidacaoException("Destino de exportação inválido.");
            }
            temp = Files.createTempFile(pasta, ".exportacao-", ".tmp");
            try (OutputStream out = Files.newOutputStream(temp)) {
                codecs.get(formato).escrever(pacote, out);
            }
            Files.move(temp, destino, StandardCopyOption.REPLACE_EXISTING);
            LOG.info("{} evento(s) exportados para {}", pacote.eventos().size(), destino);
            return pacote.eventos().size();
        } catch (IOException e) {
            throw new NegocioException("Não foi possível gravar o arquivo de exportação: " + e.getMessage(), e);
        } finally {
            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException ignorada) {
                    LOG.debug("Temporário não removido: {}", temp);
                }
            }
        }
    }

    PacoteExportacao montarPacote(Usuario autor) {
        List<EventoExportado> lista = new ArrayList<>();
        for (Evento e : eventos.listarPorAutor(autor.id(), FiltroEvento.vazio())) {
            List<MidiaExportada> ms = new ArrayList<>();
            for (Midia m : midias.listarPorEvento(e.id())) {
                byte[] conteudo = midias.buscarConteudo(m.id()).orElse(new byte[0]);
                ms.add(new MidiaExportada(m.id(), m.tipo().name(), m.nomeArquivo(), m.mimeType(), conteudo));
            }
            List<String> logins = compartilhamentos.listarPorEvento(e.id()).stream()
                    .map(Compartilhamento::visualizadorLogin).toList();
            lista.add(new EventoExportado(e.id(), e.nome(), e.data().toString(), e.local(), e.descricao(), ms, logins));
        }
        return new PacoteExportacao(PacoteExportacao.VERSAO_ATUAL, LocalDateTime.now().withNano(0).toString(),
                autor.login(), lista);
    }

    /** Importa um arquivo exportado anteriormente, criando os eventos para o autor autenticado. */
    public RelatorioImportacao importar(Path origem) {
        sessao.exigirPerfil(Perfil.AUTOR);
        if (origem == null || !Files.isRegularFile(origem)) {
            throw new ImportacaoException("Arquivo de importação não encontrado.");
        }
        FormatoExportacao formato = FormatoExportacao.porArquivo(origem).orElseThrow(() ->
                new ImportacaoException("Extensão não reconhecida. Use arquivos .json ou .gevt."));
        PacoteExportacao pacote;
        try (InputStream in = Files.newInputStream(origem)) {
            pacote = codecs.get(formato).ler(in);
        } catch (IOException e) {
            throw new ImportacaoException("Falha ao ler o arquivo: " + e.getMessage(), e);
        }
        return importar(pacote);
    }

    RelatorioImportacao importar(PacoteExportacao pacote) {
        Usuario autor = sessao.exigirPerfil(Perfil.AUTOR);
        if (pacote.versao() != PacoteExportacao.VERSAO_ATUAL) {
            throw new ImportacaoException("Versão de arquivo não suportada: " + pacote.versao() + ".");
        }
        RelatorioImportacao r = tx.emTransacao(() -> {
            int importados = 0;
            int ignorados = 0;
            int qtdMidias = 0;
            int qtdComp = 0;
            List<String> avisos = new ArrayList<>();
            List<Evento> existentes = eventos.listarPorAutor(autor.id(), FiltroEvento.vazio());
            int posicao = 0;
            for (EventoExportado ex : pacote.eventos()) {
                posicao++;
                EventoDados dados = converter(ex, posicao);
                if (jaExiste(existentes, dados)) {
                    ignorados++;
                    avisos.add("Evento \"" + dados.nome() + "\" (" + dados.data() + ") já existia e foi ignorado.");
                    continue;
                }
                Evento novo = eventos.salvar(Evento.novo(dados, autor.id()));
                importados++;
                for (MidiaExportada m : ex.midias()) {
                    qtdMidias += importarMidia(novo, m, posicao);
                }
                for (String login : ex.compartilhadoCom()) {
                    Optional<String> aviso = restaurarCompartilhamento(novo, login);
                    if (aviso.isPresent()) {
                        avisos.add(aviso.get());
                    } else {
                        qtdComp++;
                    }
                }
            }
            return new RelatorioImportacao(importados, ignorados, qtdMidias, qtdComp, avisos);
        });
        LOG.info("Importação concluída: {} evento(s), {} mídia(s)", r.eventosImportados(), r.midiasImportadas());
        return r;
    }

    private int importarMidia(Evento evento, MidiaExportada m, int posicao) {
        try {
            MidiaProcessada p = processador.processar(new ArquivoMidia(m.nomeArquivo(), m.conteudo()));
            midias.inserir(new Midia(null, evento.id(), p.formato().tipo(), p.nomeArquivo(),
                    p.formato().mimeType(), p.conteudo().length, null), p.conteudo(), p.miniatura());
            return 1;
        } catch (ValidacaoException e) {
            throw new ImportacaoException("Mídia inválida no evento #" + posicao + ": " + e.getMessage(), e);
        }
    }

    private Optional<String> restaurarCompartilhamento(Evento evento, String login) {
        if (login == null || login.isBlank()) {
            return Optional.of("Compartilhamento sem login ignorado no evento \"" + evento.nome() + "\".");
        }
        Optional<Usuario> u = usuarios.buscarPorLogin(login);
        if (u.isEmpty() || !u.get().temPerfil(Perfil.VISUALIZADOR) || !u.get().ativo()) {
            return Optional.of("Visualizador \"" + login + "\" não existe ou não está ativo; compartilhamento do evento \""
                    + evento.nome() + "\" não restaurado.");
        }
        if (!compartilhamentos.existe(evento.id(), u.get().id())) {
            compartilhamentos.inserir(evento.id(), u.get().id());
        }
        return Optional.empty();
    }

    private static EventoDados converter(EventoExportado ex, int posicao) {
        try {
            LocalDate data = ex.data() == null ? null : LocalDate.parse(ex.data());
            return EventoService.validar(new EventoDados(ex.nome(), data, ex.local(), ex.descricao()));
        } catch (DateTimeParseException e) {
            throw new ImportacaoException("Data inválida no evento #" + posicao + ": \"" + ex.data() + "\".", e);
        } catch (ValidacaoException e) {
            throw new ImportacaoException("Evento #" + posicao + " inválido: " + e.getMessage(), e);
        }
    }

    private static boolean jaExiste(List<Evento> existentes, EventoDados d) {
        return existentes.stream().anyMatch(e -> e.nome().equalsIgnoreCase(d.nome())
                && e.data().equals(d.data()) && e.local().equalsIgnoreCase(d.local()));
    }
}
