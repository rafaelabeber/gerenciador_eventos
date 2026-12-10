package br.edu.prj.eventos.service.security;

import br.edu.prj.eventos.domain.Perfil;
import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.service.exception.AcessoNegadoException;
import br.edu.prj.eventos.service.exception.AutenticacaoException;

import java.util.Arrays;
import java.util.Optional;

/**
 * Sessão do usuário autenticado na instalação local. Os services consultam a sessão para
 * aplicar as regras de autorização — a interface gráfica apenas esconde opções.
 */
public final class Sessao {

    private volatile Usuario usuario;

    public void iniciar(Usuario autenticado) {
        this.usuario = autenticado;
    }

    public void encerrar() {
        this.usuario = null;
    }

    public Optional<Usuario> usuarioAtual() {
        return Optional.ofNullable(usuario);
    }

    public boolean autenticado() {
        return usuario != null;
    }

    /** Retorna o usuário autenticado ou lança {@link AutenticacaoException}. */
    public Usuario exigirUsuario() {
        Usuario u = usuario;
        if (u == null) {
            throw new AutenticacaoException("Sessão expirada ou inexistente. Faça login novamente.");
        }
        return u;
    }

    /** Exige que o usuário autenticado possua um dos perfis informados. */
    public Usuario exigirPerfil(Perfil... permitidos) {
        Usuario u = exigirUsuario();
        if (Arrays.stream(permitidos).noneMatch(u::temPerfil)) {
            throw new AcessoNegadoException("Operação não permitida para o perfil " + u.perfil().getDescricao() + ".");
        }
        return u;
    }

    /** Atualiza os dados em memória após o próprio usuário alterar sua conta. */
    public void atualizar(Usuario atualizado) {
        Usuario u = usuario;
        if (u != null && u.id().equals(atualizado.id())) {
            this.usuario = atualizado;
        }
    }
}
