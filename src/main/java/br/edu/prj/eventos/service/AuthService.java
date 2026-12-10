package br.edu.prj.eventos.service;

import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.repository.UsuarioRepository;
import br.edu.prj.eventos.service.exception.AutenticacaoException;
import br.edu.prj.eventos.service.security.LimitadorTentativasLogin;
import br.edu.prj.eventos.service.security.PasswordHasher;
import br.edu.prj.eventos.service.security.Sessao;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Autenticação por login e senha. */
public final class AuthService {

    private static final Logger LOG = LoggerFactory.getLogger(AuthService.class);
    static final String MSG_CREDENCIAIS = "Login ou senha inválidos.";

    private final UsuarioRepository usuarios;
    private final PasswordHasher hasher;
    private final Sessao sessao;
    private final LimitadorTentativasLogin limitador;
    /** Hash usado quando o login não existe, para manter tempo de resposta semelhante (evita enumeração). */
    private final String hashFicticio;

    public AuthService(UsuarioRepository usuarios, PasswordHasher hasher, Sessao sessao,
                       LimitadorTentativasLogin limitador) {
        this.usuarios = usuarios;
        this.hasher = hasher;
        this.sessao = sessao;
        this.limitador = limitador;
        this.hashFicticio = hasher.gerarHash(java.util.UUID.randomUUID().toString().toCharArray());
    }

    /**
     * Autentica e inicia a sessão. A mensagem de erro é genérica para não revelar se o login existe;
     * contas desativadas só são informadas quando a senha está correta.
     */
    public Usuario autenticar(String login, char[] senha) {
        if (login == null || login.isBlank() || senha == null || senha.length == 0) {
            throw new AutenticacaoException("Informe login e senha.");
        }
        long bloqueio = limitador.segundosBloqueado(login);
        if (bloqueio > 0) {
            throw new AutenticacaoException(
                    "Muitas tentativas inválidas. Tente novamente em " + bloqueio + " segundos.");
        }
        Optional<Usuario> encontrado = usuarios.buscarPorLogin(login);
        boolean senhaOk = hasher.verificar(senha, encontrado.map(Usuario::senhaHash).orElse(hashFicticio));
        if (encontrado.isEmpty() || !senhaOk) {
            limitador.registrarFalha(login);
            LOG.warn("Tentativa de login inválida para '{}'", login.replaceAll("[\\r\\n]", "_"));
            throw new AutenticacaoException(MSG_CREDENCIAIS);
        }
        Usuario usuario = encontrado.get();
        if (!usuario.ativo()) {
            throw new AutenticacaoException("Conta desativada. Procure o administrador.");
        }
        limitador.registrarSucesso(login);
        sessao.iniciar(usuario);
        LOG.info("Login realizado: {}", usuario);
        return usuario;
    }

    public void sair() {
        sessao.usuarioAtual().ifPresent(u -> LOG.info("Logout: {}", u));
        sessao.encerrar();
    }
}
