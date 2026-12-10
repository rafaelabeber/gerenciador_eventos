package br.edu.prj.eventos.controller;

import br.edu.prj.eventos.domain.Midia;
import br.edu.prj.eventos.service.MidiaService;
import br.edu.prj.eventos.service.midia.FormatoMidia;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Ações da tela "Mídias do evento" e da visualização/reprodução. */
public final class MidiaController {

    private final MidiaService service;

    public MidiaController(MidiaService service) {
        this.service = service;
    }

    public Resultado<List<Midia>> listar(long eventoId) {
        return Acao.executar(() -> service.listar(eventoId));
    }

    /**
     * Adiciona vários arquivos; os válidos são gravados e os inválidos são relatados na mensagem.
     * Retorna falha apenas se nenhum arquivo pôde ser adicionado.
     */
    public Resultado<List<Midia>> adicionar(long eventoId, List<Path> arquivos) {
        List<Midia> adicionadas = new ArrayList<>();
        List<String> erros = new ArrayList<>();
        for (Path arquivo : arquivos) {
            Resultado<Midia> r = Acao.executar(() -> service.adicionar(eventoId, arquivo));
            if (r.sucesso()) {
                adicionadas.add(r.valor());
            } else {
                erros.add(arquivo.getFileName() + ": " + r.mensagem().orElse("erro"));
            }
        }
        if (adicionadas.isEmpty() && !erros.isEmpty()) {
            return Resultado.falha(String.join("\n", erros));
        }
        String msg = adicionadas.size() + " mídia(s) adicionada(s).";
        if (!erros.isEmpty()) {
            msg += "\n\nNão adicionadas:\n" + String.join("\n", erros);
        }
        return Resultado.ok(adicionadas, msg);
    }

    public Resultado<byte[]> conteudo(long midiaId) {
        return Acao.executar(() -> service.obterConteudo(midiaId));
    }

    public Resultado<Optional<byte[]>> miniatura(long midiaId) {
        return Acao.executar(() -> service.obterMiniatura(midiaId));
    }

    public Resultado<Path> prepararReproducao(long midiaId) {
        return Acao.executar(() -> service.prepararArquivoTemporario(midiaId));
    }

    public Resultado<Void> remover(long midiaId) {
        return Acao.executar(() -> service.remover(midiaId), "Mídia removida.");
    }

    /** Extensões aceitas para o tipo informado (para o seletor de arquivos). */
    public String[] extensoesAceitas(br.edu.prj.eventos.domain.TipoMidia tipo) {
        return FormatoMidia.extensoesDe(tipo);
    }

    public String formatosAceitos() {
        return FormatoMidia.descricaoFormatosAceitos();
    }
}
