package br.edu.prj.eventos.domain;

/** Tipos de mídia suportados. */
public enum TipoMidia {
    IMAGEM("Imagem"),
    VIDEO("Vídeo");

    private final String descricao;

    TipoMidia(String descricao) {
        this.descricao = descricao;
    }

    @Override
    public String toString() {
        return descricao;
    }
}
