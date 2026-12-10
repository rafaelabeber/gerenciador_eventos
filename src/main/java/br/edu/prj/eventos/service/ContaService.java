package br.edu.prj.eventos.service;

import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.repository.UsuarioRepository;
import br.edu.prj.eventos.service.exception.ValidacaoException;
import br.edu.prj.eventos.service.security.PasswordHasher;
import br.edu.prj.eventos.service.security.Sessao;

import java.util.Arrays;

/**
 * Operações do usuário sobre a própria conta ("Minha conta"). Qualquer perfil pode alterar
 * o próprio nome e senha, mas nunca o próprio perfil ou login.
 */
public final class ContaService {

    private final UsuarioRepository usuarios;
    private final PasswordHasher hasher;
    private final Sessao sessao;

    public ContaService(UsuarioRepository usuarios, PasswordHasher hasher, Sessao sessao) {
        this.usuarios = usuarios;
        this.hasher = hasher;
        this.sessao = sessao;
    }

    public Usuario atualizarMeuNome(String nome) {
        Usuario atual = recarregar();
        String novoNome = Validador.obrigatorio(nome, "Nome", Validador.MAX_NOME);
        Usuario salvo = usuarios.salvar(atual.comDados(novoNome, atual.login(), atual.perfil()));
        sessao.atualizar(salvo);
        return salvo;
    }

    public void alterarMinhaSenha(char[] senhaAtual, char[] novaSenha, char[] confirmacao) {
        Usuario atual = recarregar();
        if (!hasher.verificar(senhaAtual, atual.senhaHash())) {
            throw new ValidacaoException("A senha atual não confere.");
        }
        Validador.senha(novaSenha);
        if (!Arrays.equals(novaSenha, confirmacao)) {
            throw new ValidacaoException("A confirmação não corresponde à nova senha.");
        }
        if (hasher.verificar(novaSenha, atual.senhaHash())) {
            throw new ValidacaoException("A nova senha deve ser diferente da atual.");
        }
        Usuario salvo = usuarios.salvar(atual.comSenhaHash(hasher.gerarHash(novaSenha)));
        sessao.atualizar(salvo);
    }

    private Usuario recarregar() {
        Usuario logado = sessao.exigirUsuario();
        return usuarios.buscarPorId(logado.id())
                .orElseThrow(() -> new ValidacaoException("Usuário não encontrado."));
    }
}
