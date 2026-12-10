package br.edu.prj.eventos.service;

import br.edu.prj.eventos.domain.FiltroUsuario;
import br.edu.prj.eventos.domain.Perfil;
import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.repository.CompartilhamentoRepository;
import br.edu.prj.eventos.repository.EventoRepository;
import br.edu.prj.eventos.repository.TransactionManager;
import br.edu.prj.eventos.repository.UsuarioRepository;
import br.edu.prj.eventos.service.exception.ConflitoException;
import br.edu.prj.eventos.service.exception.NaoEncontradoException;
import br.edu.prj.eventos.service.exception.ValidacaoException;
import br.edu.prj.eventos.service.security.PasswordHasher;
import br.edu.prj.eventos.service.security.Sessao;

import java.util.List;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Gerenciamento de contas — exclusivo do perfil Administrador (verificado em todas as operações).
 * O administrador não obtém acesso ao conteúdo dos eventos por meio deste serviço.
 */
public final class UsuarioService {

    private static final Logger LOG = LoggerFactory.getLogger(UsuarioService.class);

    private final UsuarioRepository usuarios;
    private final EventoRepository eventos;
    private final CompartilhamentoRepository compartilhamentos;
    private final PasswordHasher hasher;
    private final Sessao sessao;
    private final TransactionManager tx;

    public UsuarioService(UsuarioRepository usuarios, EventoRepository eventos,
                          CompartilhamentoRepository compartilhamentos, PasswordHasher hasher,
                          Sessao sessao, TransactionManager tx) {
        this.usuarios = usuarios;
        this.eventos = eventos;
        this.compartilhamentos = compartilhamentos;
        this.hasher = hasher;
        this.sessao = sessao;
        this.tx = tx;
    }

    public List<Usuario> listar(FiltroUsuario filtro) {
        sessao.exigirPerfil(Perfil.ADMINISTRADOR);
        return usuarios.listar(filtro);
    }

    public Usuario buscar(long id) {
        sessao.exigirPerfil(Perfil.ADMINISTRADOR);
        return obter(id);
    }

    public Usuario criar(String nome, String login, char[] senha, Perfil perfil) {
        sessao.exigirPerfil(Perfil.ADMINISTRADOR);
        String n = Validador.obrigatorio(nome, "Nome", Validador.MAX_NOME);
        String l = Validador.login(login);
        exigirPerfilInformado(perfil);
        Validador.senha(senha);
        return tx.emTransacao(() -> {
            garantirLoginDisponivel(l, null);
            Usuario criado = usuarios.salvar(Usuario.novo(n, l, hasher.gerarHash(senha), perfil));
            LOG.info("Usuário criado: {}", criado);
            return criado;
        });
    }

    public Usuario atualizar(long id, String nome, String login, Perfil perfil) {
        Usuario admin = sessao.exigirPerfil(Perfil.ADMINISTRADOR);
        String n = Validador.obrigatorio(nome, "Nome", Validador.MAX_NOME);
        String l = Validador.login(login);
        exigirPerfilInformado(perfil);
        return tx.emTransacao(() -> {
            Usuario atual = obter(id);
            garantirLoginDisponivel(l, id);
            if (atual.perfil() != perfil) {
                validarTrocaDePerfil(admin, atual);
            }
            return usuarios.salvar(atual.comDados(n, l, perfil));
        });
    }

    public Usuario definirAtivo(long id, boolean ativo) {
        Usuario admin = sessao.exigirPerfil(Perfil.ADMINISTRADOR);
        return tx.emTransacao(() -> {
            Usuario atual = obter(id);
            if (!ativo) {
                if (Objects.equals(admin.id(), id)) {
                    throw new ValidacaoException("Você não pode desativar a própria conta.");
                }
                garantirOutroAdministrador(atual);
            }
            return usuarios.salvar(atual.comAtivo(ativo));
        });
    }

    public void redefinirSenha(long id, char[] novaSenha) {
        sessao.exigirPerfil(Perfil.ADMINISTRADOR);
        Validador.senha(novaSenha);
        Usuario atual = obter(id);
        usuarios.salvar(atual.comSenhaHash(hasher.gerarHash(novaSenha)));
        LOG.info("Senha redefinida pelo administrador para {}", atual);
    }

    /**
     * Exclui o usuário. Autores com eventos não podem ser excluídos (preserva a autoria única) —
     * nesses casos deve-se desativar a conta. Compartilhamentos de visualizadores são removidos em cascata.
     */
    public void excluir(long id) {
        Usuario admin = sessao.exigirPerfil(Perfil.ADMINISTRADOR);
        tx.emTransacao(() -> {
            Usuario alvo = obter(id);
            if (Objects.equals(admin.id(), id)) {
                throw new ValidacaoException("Você não pode excluir a própria conta.");
            }
            garantirOutroAdministrador(alvo);
            long qtdEventos = eventos.contarPorAutor(id);
            if (qtdEventos > 0) {
                throw new ConflitoException("O usuário é autor de " + qtdEventos
                        + " evento(s) e não pode ser excluído. Desative a conta em vez disso.");
            }
            usuarios.excluir(id);
            LOG.info("Usuário excluído: {}", alvo);
        });
    }

    private void validarTrocaDePerfil(Usuario admin, Usuario alvo) {
        if (Objects.equals(admin.id(), alvo.id())) {
            throw new ValidacaoException("Você não pode alterar o próprio perfil.");
        }
        garantirOutroAdministrador(alvo);
        if (alvo.perfil() == Perfil.AUTOR && eventos.contarPorAutor(alvo.id()) > 0) {
            throw new ConflitoException("O autor possui eventos cadastrados; o perfil não pode ser alterado.");
        }
        if (alvo.perfil() == Perfil.VISUALIZADOR && compartilhamentos.contarPorVisualizador(alvo.id()) > 0) {
            throw new ConflitoException(
                    "O visualizador possui eventos compartilhados; revogue-os antes de alterar o perfil.");
        }
    }

    private void garantirOutroAdministrador(Usuario alvo) {
        if (alvo.perfil() == Perfil.ADMINISTRADOR && alvo.ativo() && usuarios.contarAdministradoresAtivos() <= 1) {
            throw new ConflitoException("É necessário manter ao menos um administrador ativo.");
        }
    }

    private void garantirLoginDisponivel(String login, Long idIgnorado) {
        usuarios.buscarPorLogin(login)
                .filter(u -> !u.id().equals(idIgnorado))
                .ifPresent(u -> {
                    throw new ConflitoException("O login \"" + login + "\" já está em uso.");
                });
    }

    private static void exigirPerfilInformado(Perfil perfil) {
        if (perfil == null) {
            throw new ValidacaoException("O campo \"Perfil\" é obrigatório.");
        }
    }

    private Usuario obter(long id) {
        return usuarios.buscarPorId(id).orElseThrow(() -> new NaoEncontradoException("Usuário não encontrado."));
    }
}
