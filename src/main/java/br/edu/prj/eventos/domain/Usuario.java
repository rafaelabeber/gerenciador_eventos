package br.edu.prj.eventos.domain;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Usuário do sistema. Imutável: alterações geram novas instâncias via métodos {@code com...}.
 * O hash da senha nunca aparece em {@link #toString()} para não vazar em logs.
 */
public record Usuario(
        Long id,
        String nome,
        String login,
        String senhaHash,
        Perfil perfil,
        boolean ativo,
        LocalDateTime criadoEm) {

    public Usuario {
        Objects.requireNonNull(nome, "nome");
        Objects.requireNonNull(login, "login");
        Objects.requireNonNull(senhaHash, "senhaHash");
        Objects.requireNonNull(perfil, "perfil");
    }

    public static Usuario novo(String nome, String login, String senhaHash, Perfil perfil) {
        return new Usuario(null, nome, login, senhaHash, perfil, true, null);
    }

    public Usuario comId(Long novoId) {
        return new Usuario(novoId, nome, login, senhaHash, perfil, ativo, criadoEm);
    }

    public Usuario comDados(String novoNome, String novoLogin, Perfil novoPerfil) {
        return new Usuario(id, novoNome, novoLogin, senhaHash, novoPerfil, ativo, criadoEm);
    }

    public Usuario comSenhaHash(String novoHash) {
        return new Usuario(id, nome, login, novoHash, perfil, ativo, criadoEm);
    }

    public Usuario comAtivo(boolean novoAtivo) {
        return new Usuario(id, nome, login, senhaHash, perfil, novoAtivo, criadoEm);
    }

    public boolean temPerfil(Perfil esperado) {
        return perfil == esperado;
    }

    @Override
    public String toString() {
        return "Usuario[id=" + id + ", login=" + login + ", perfil=" + perfil + ", ativo=" + ativo + "]";
    }
}
