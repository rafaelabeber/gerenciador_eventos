package br.edu.prj.eventos.controller;

import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.service.ContaService;
import br.edu.prj.eventos.service.security.PasswordHasher;

/** Ações da tela "Minha conta". */
public final class ContaController {

    private final ContaService service;

    public ContaController(ContaService service) {
        this.service = service;
    }

    public Resultado<Usuario> atualizarNome(String nome) {
        return Acao.executar(() -> service.atualizarMeuNome(nome), "Dados atualizados.");
    }

    public Resultado<Void> alterarSenha(char[] atual, char[] nova, char[] confirmacao) {
        try {
            return Acao.executar(() -> service.alterarMinhaSenha(atual, nova, confirmacao), "Senha alterada com sucesso.");
        } finally {
            PasswordHasher.limpar(atual);
            PasswordHasher.limpar(nova);
            PasswordHasher.limpar(confirmacao);
        }
    }
}
