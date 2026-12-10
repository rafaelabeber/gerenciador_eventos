package br.edu.prj.eventos.domain;

/** Perfis de acesso previstos nos requisitos (seção 2). */
public enum Perfil {
    ADMINISTRADOR("Administrador"),
    AUTOR("Autor"),
    VISUALIZADOR("Visualizador");

    private final String descricao;

    Perfil(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }

    @Override
    public String toString() {
        return descricao;
    }
}
