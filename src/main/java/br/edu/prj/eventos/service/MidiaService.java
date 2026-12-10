package br.edu.prj.eventos.service;

import br.edu.prj.eventos.domain.ArquivoMidia;
import br.edu.prj.eventos.domain.Evento;
import br.edu.prj.eventos.domain.Midia;
import br.edu.prj.eventos.repository.MidiaRepository;
import br.edu.prj.eventos.service.exception.NaoEncontradoException;
import br.edu.prj.eventos.service.exception.ValidacaoException;
import br.edu.prj.eventos.service.midia.FormatoMidia;
import br.edu.prj.eventos.service.midia.MidiaProcessada;
import br.edu.prj.eventos.service.midia.ProcessadorMidia;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Inclusão, consulta e remoção de imagens e vídeos. O conteúdo é gravado como BLOB no SQLite;
 * assim as mídias continuam acessíveis mesmo que o arquivo original seja movido ou apagado.
 * Toda leitura passa por {@link ControleAcesso#exigirLeitura(long)}.
 */
public final class MidiaService {

    private static final Logger LOG = LoggerFactory.getLogger(MidiaService.class);

    private final MidiaRepository midias;
    private final ControleAcesso acesso;
    private final ProcessadorMidia processador;
    private final Path diretorioTemporario;

    public MidiaService(MidiaRepository midias, ControleAcesso acesso, ProcessadorMidia processador,
                        Path diretorioTemporario) {
        this.midias = midias;
        this.acesso = acesso;
        this.processador = processador;
        this.diretorioTemporario = diretorioTemporario;
    }

    public List<Midia> listar(long eventoId) {
        acesso.exigirLeitura(eventoId);
        return midias.listarPorEvento(eventoId);
    }

    /** Lê o arquivo do computador e o associa ao evento (somente o autor). */
    public Midia adicionar(long eventoId, Path arquivo) {
        acesso.exigirAutoria(eventoId);
        if (arquivo == null || !Files.isRegularFile(arquivo) || !Files.isReadable(arquivo)) {
            throw new ValidacaoException("Arquivo inexistente ou sem permissão de leitura.");
        }
        try {
            long tamanho = Files.size(arquivo);
            long limite = FormatoMidia.LIMITE_VIDEO_BYTES;
            if (tamanho > limite) {
                throw new ValidacaoException("O arquivo excede o tamanho máximo permitido ("
                        + limite / (1024 * 1024) + " MB).");
            }
            Path nome = arquivo.getFileName();
            if (nome == null) {
                throw new ValidacaoException("Selecione um arquivo válido.");
            }
            return adicionar(eventoId, new ArquivoMidia(nome.toString(), Files.readAllBytes(arquivo)));
        } catch (IOException e) {
            throw new ValidacaoException("Não foi possível ler o arquivo selecionado.", e);
        }
    }

    public Midia adicionar(long eventoId, ArquivoMidia arquivo) {
        Evento evento = acesso.exigirAutoria(eventoId);
        MidiaProcessada p = processador.processar(arquivo);
        Midia midia = new Midia(null, evento.id(), p.formato().tipo(), p.nomeArquivo(),
                p.formato().mimeType(), p.conteudo().length, null);
        Midia salva = midias.inserir(midia, p.conteudo(), p.miniatura());
        LOG.info("Mídia {} ({}) adicionada ao evento {}", salva.id(), salva.tipo(), eventoId);
        return salva;
    }

    public byte[] obterConteudo(long midiaId) {
        Midia m = obterAutorizada(midiaId);
        return midias.buscarConteudo(m.id()).orElseThrow(() -> new NaoEncontradoException("Mídia não encontrada."));
    }

    public Optional<byte[]> obterMiniatura(long midiaId) {
        Midia m = obterAutorizada(midiaId);
        return midias.buscarMiniatura(m.id());
    }

    /**
     * Grava o conteúdo em arquivo temporário dentro do diretório administrado pela aplicação,
     * para reprodução pelo player do sistema operacional. O nome do arquivo é gerado pela aplicação
     * (não usa o nome original), evitando travessia de diretórios.
     */
    public Path prepararArquivoTemporario(long midiaId) {
        Midia m = obterAutorizada(midiaId);
        byte[] conteudo = midias.buscarConteudo(m.id())
                .orElseThrow(() -> new NaoEncontradoException("Mídia não encontrada."));
        String ext = FormatoMidia.porMimeType(m.mimeType()).map(FormatoMidia::extensaoPadrao).orElse("bin");
        try {
            Files.createDirectories(diretorioTemporario);
            Path temp = Files.createTempFile(diretorioTemporario, "midia-" + m.id() + "-", "." + ext);
            Files.write(temp, conteudo);
            temp.toFile().deleteOnExit();
            return temp;
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível preparar a mídia para reprodução.", e);
        }
    }

    public void remover(long midiaId) {
        Midia m = midias.buscarPorId(midiaId).orElseThrow(() -> new NaoEncontradoException("Mídia não encontrada."));
        acesso.exigirAutoria(m.eventoId());
        midias.excluir(midiaId);
        LOG.info("Mídia {} removida do evento {}", midiaId, m.eventoId());
    }

    /** Remove arquivos temporários de execuções anteriores. */
    public void limparTemporarios() {
        if (!Files.isDirectory(diretorioTemporario)) {
            return;
        }
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(diretorioTemporario, "midia-*")) {
            for (Path p : ds) {
                Files.deleteIfExists(p);
            }
        } catch (IOException e) {
            LOG.warn("Falha ao limpar temporários: {}", e.getMessage());
        }
    }

    private Midia obterAutorizada(long midiaId) {
        Midia m = midias.buscarPorId(midiaId).orElseThrow(() -> new NaoEncontradoException("Mídia não encontrada."));
        acesso.exigirLeitura(m.eventoId());
        return m;
    }
}
