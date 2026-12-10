package br.edu.prj.eventos.controller;

import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.service.AuthService;
import br.edu.prj.eventos.service.security.PasswordHasher;
import br.edu.prj.eventos.service.security.Sessao;

import java.util.Optional;

/** Tela de login e encerramento de sessão. */
public final class AutenticacaoController {

    private final AuthService auth;
    private final Sessao sessao;

    public AutenticacaoController(AuthService auth, Sessao sessao) {
        this.auth = auth;
        this.sessao = sessao;
    }

    public Resultado<Usuario> entrar(String login, char[] senha) {
        try {
            return Acao.executar(() -> auth.autenticar(login, senha));
        } finally {
            PasswordHasher.limpar(senha);
        }
    }

    public void sair() {
        auth.sair();
    }

    public Optional<Usuario> usuarioLogado() {
        return sessao.usuarioAtual();
    }
}
