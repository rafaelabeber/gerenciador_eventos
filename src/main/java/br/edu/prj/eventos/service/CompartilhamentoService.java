package br.edu.prj.eventos.service;

import br.edu.prj.eventos.domain.Compartilhamento;
import br.edu.prj.eventos.domain.Perfil;
import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.repository.CompartilhamentoRepository;
import br.edu.prj.eventos.repository.TransactionManager;
import br.edu.prj.eventos.repository.UsuarioRepository;
import br.edu.prj.eventos.service.exception.ConflitoException;
import br.edu.prj.eventos.service.exception.NaoEncontradoException;
import br.edu.prj.eventos.service.exception.ValidacaoException;
import br.edu.prj.eventos.service.security.Sessao;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Concessão e revogação de acesso de visualizadores aos eventos do autor. */
public final class CompartilhamentoService {

    private static final Logger LOG = LoggerFactory.getLogger(CompartilhamentoService.class);

    private final CompartilhamentoRepository compartilhamentos;
    private final UsuarioRepository usuarios;
    private final ControleAcesso acesso;
    private final Sessao sessao;
    private final TransactionManager tx;

    public CompartilhamentoService(CompartilhamentoRepository compartilhamentos, UsuarioRepository usuarios,
                                   ControleAcesso acesso, Sessao sessao, TransactionManager tx) {
        this.compartilhamentos = compartilhamentos;
        this.usuarios = usuarios;
        this.acesso = acesso;
        this.sessao = sessao;
        this.tx = tx;
    }

    /** Visualizadores ativos que podem receber compartilhamentos (somente para autores). */
    public List<Usuario> listarVisualizadoresDisponiveis() {
        sessao.exigirPerfil(Perfil.AUTOR);
        return usuarios.listarAtivosPorPerfil(Perfil.VISUALIZADOR);
    }

    /** Pessoas autorizadas a consultar o evento. */
    public List<Compartilhamento> listarAutorizados(long eventoId) {
        acesso.exigirAutoria(eventoId);
        return compartilhamentos.listarPorEvento(eventoId);
    }

    public Compartilhamento compartilhar(long eventoId, long visualizadorId) {
        return tx.emTransacao(() -> {
            acesso.exigirAutoria(eventoId);
            Usuario destino = usuarios.buscarPorId(visualizadorId)
                    .orElseThrow(() -> new NaoEncontradoException("Visualizador não encontrado."));
            if (!destino.temPerfil(Perfil.VISUALIZADOR)) {
                throw new ValidacaoException("Eventos só podem ser compartilhados com usuários do perfil Visualizador.");
            }
            if (!destino.ativo()) {
                throw new ValidacaoException("O visualizador está com a conta desativada.");
            }
            if (compartilhamentos.existe(eventoId, visualizadorId)) {
                throw new ConflitoException("O evento já está compartilhado com " + destino.nome() + ".");
            }
            Compartilhamento c = compartilhamentos.inserir(eventoId, visualizadorId);
            LOG.info("Evento {} compartilhado com {}", eventoId, destino.login());
            return c;
        });
    }

    public void revogar(long eventoId, long visualizadorId) {
        acesso.exigirAutoria(eventoId);
        if (!compartilhamentos.remover(eventoId, visualizadorId)) {
            throw new NaoEncontradoException("Compartilhamento não encontrado.");
        }
        LOG.info("Compartilhamento do evento {} revogado para usuário {}", eventoId, visualizadorId);
    }
}
