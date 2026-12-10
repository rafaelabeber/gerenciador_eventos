package br.edu.prj.eventos.domain;

/** Conteúdo bruto de uma mídia (nome original + bytes), usado em upload, leitura e importação. */
public record ArquivoMidia(String nomeArquivo, byte[] conteudo) {

    public ArquivoMidia {
        conteudo = conteudo == null ? new byte[0] : conteudo;
    }

    @Override
    public String toString() {
        return "ArquivoMidia[nomeArquivo=" + nomeArquivo + ", bytes=" + conteudo.length + "]";
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ArquivoMidia other
                && java.util.Objects.equals(nomeArquivo, other.nomeArquivo)
                && java.util.Arrays.equals(conteudo, other.conteudo);
    }

    @Override
    public int hashCode() {
        return 31 * java.util.Objects.hashCode(nomeArquivo) + java.util.Arrays.hashCode(conteudo);
    }
}
