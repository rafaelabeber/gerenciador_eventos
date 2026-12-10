package br.edu.prj.eventos.controller;

import br.edu.prj.eventos.domain.FiltroUsuario;
import br.edu.prj.eventos.domain.Perfil;
import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.service.UsuarioService;
import br.edu.prj.eventos.service.exception.ValidacaoException;
import br.edu.prj.eventos.service.security.PasswordHasher;

import java.util.Arrays;
import java.util.List;

/** Ações da tela de usuários (administrador). */
public final class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    public Resultado<List<Usuario>> listar(String nome, String login, Perfil perfil) {
        return Acao.executar(() -> service.listar(new FiltroUsuario(nome, login, perfil)));
    }

    public Resultado<Usuario> buscar(long id) {
        return Acao.executar(() -> service.buscar(id));
    }

    /** Cria (id nulo, senha obrigatória) ou atualiza um usuário. */
    public Resultado<Usuario> salvar(Long id, String nome, String login, Perfil perfil,
                                     char[] senha, char[] confirmacao) {
        try {
            if (id == null) {
                return Acao.executar(() -> {
                    conferirConfirmacao(senha, confirmacao);
                    return service.criar(nome, login, senha, perfil);
                }, "Usuário cadastrado com sucesso.");
            }
            return Acao.executar(() -> service.atualizar(id, nome, login, perfil), "Usuário atualizado com sucesso.");
        } finally {
            PasswordHasher.limpar(senha);
            PasswordHasher.limpar(confirmacao);
        }
    }

    public Resultado<Usuario> definirAtivo(long id, boolean ativo) {
        return Acao.executar(() -> service.definirAtivo(id, ativo),
                ativo ? "Conta ativada." : "Conta desativada.");
    }

    public Resultado<Void> redefinirSenha(long id, char[] senha, char[] confirmacao) {
        try {
            return Acao.executar(() -> {
                conferirConfirmacao(senha, confirmacao);
                service.redefinirSenha(id, senha);
            }, "Senha redefinida com sucesso.");
        } finally {
            PasswordHasher.limpar(senha);
            PasswordHasher.limpar(confirmacao);
        }
    }

    public Resultado<Void> excluir(long id) {
        return Acao.executar(() -> service.excluir(id), "Usuário excluído.");
    }

    private static void conferirConfirmacao(char[] senha, char[] confirmacao) {
        if (!Arrays.equals(senha, confirmacao)) {
            throw new ValidacaoException("A confirmação não corresponde à senha.");
        }
    }
}
