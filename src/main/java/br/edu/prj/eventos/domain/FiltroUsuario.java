package br.edu.prj.eventos.domain;

/** Critérios opcionais de filtro da listagem de usuários (campos nulos/vazios são ignorados). */
public record FiltroUsuario(String nome, String login, Perfil perfil) {

    public static FiltroUsuario vazio() {
        return new FiltroUsuario(null, null, null);
    }
}
