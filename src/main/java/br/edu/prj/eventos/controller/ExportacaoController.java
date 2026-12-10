package br.edu.prj.eventos.controller;

import br.edu.prj.eventos.service.ExportacaoService;
import br.edu.prj.eventos.service.exception.ValidacaoException;
import br.edu.prj.eventos.domain.FormatoExportacao;
import br.edu.prj.eventos.domain.RelatorioImportacao;

import java.nio.file.Path;

/** Ações de exportação/importação dos eventos do autor. */
public final class ExportacaoController {

    private final ExportacaoService service;

    public ExportacaoController(ExportacaoService service) {
        this.service = service;
    }

    public Resultado<Integer> exportar(Path destino, FormatoExportacao formato) {
        if (destino == null || destino.getFileName() == null) {
            return Acao.executar(() -> {
                throw new ValidacaoException("Informe o nome do arquivo de destino.");
            });
        }
        Path ajustado = garantirExtensao(destino, formato);
        return Acao.executar(() -> service.exportar(ajustado, formato),
                "Exportação concluída: " + ajustado.getFileName());
    }

    public Resultado<RelatorioImportacao> importar(Path origem) {
        return Acao.executar(() -> service.importar(origem));
    }

    static Path garantirExtensao(Path destino, FormatoExportacao formato) {
        Path arquivo = destino.getFileName();
        if (arquivo == null) {
            throw new ValidacaoException("Informe o nome do arquivo de destino.");
        }
        String nome = arquivo.toString();
        return nome.toLowerCase(java.util.Locale.ROOT).endsWith("." + formato.extensao())
                ? destino
                : destino.resolveSibling(nome + "." + formato.extensao());
    }
}
