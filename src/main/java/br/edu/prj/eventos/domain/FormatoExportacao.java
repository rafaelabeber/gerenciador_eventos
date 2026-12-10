package br.edu.prj.eventos.domain;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;

/** Formatos de arquivo de exportação/importação. */
public enum FormatoExportacao {
    JSON("json", "Arquivo texto JSON (*.json)"),
    BINARIO("gevt", "Arquivo binário do Gerenciador de Eventos (*.gevt)");

    private final String extensao;
    private final String descricao;

    FormatoExportacao(String extensao, String descricao) {
        this.extensao = extensao;
        this.descricao = descricao;
    }

    public String extensao() {
        return extensao;
    }

    public String descricao() {
        return descricao;
    }

    public static Optional<FormatoExportacao> porArquivo(Path arquivo) {
        Path nomeArquivo = arquivo == null ? null : arquivo.getFileName();
        if (nomeArquivo == null) {
            return Optional.empty();
        }
        String nome = nomeArquivo.toString().toLowerCase(Locale.ROOT);
        for (FormatoExportacao f : values()) {
            if (nome.endsWith("." + f.extensao)) {
                return Optional.of(f);
            }
        }
        return Optional.empty();
    }
}
