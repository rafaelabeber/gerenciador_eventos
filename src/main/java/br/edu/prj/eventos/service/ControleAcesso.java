package br.edu.prj.eventos.service;

import br.edu.prj.eventos.domain.Evento;
import br.edu.prj.eventos.domain.Perfil;
import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.repository.CompartilhamentoRepository;
import br.edu.prj.eventos.repository.EventoRepository;
import br.edu.prj.eventos.service.exception.AcessoNegadoException;
import br.edu.prj.eventos.service.exception.NaoEncontradoException;
import br.edu.prj.eventos.service.security.Sessao;

/**
 * Regras centrais de autorização sobre eventos (matriz da seção 2.4):
 * <ul>
 *   <li>Escrita (alterar, excluir, mídias, compartilhar): somente o autor do evento.</li>
 *   <li>Leitura: o autor ou um visualizador com compartilhamento vigente.</li>
 *   <li>Administrador não tem acesso automático ao conteúdo dos eventos.</li>
 * </ul>
 * Para não revelar a existência de eventos privados, a falta de acesso de leitura é informada
 * como "não encontrado".
 */
public final class ControleAcesso {

    static final String MSG_EVENTO_NAO_ENCONTRADO = "Evento não encontrado ou sem permissão de acesso.";

    private final EventoRepository eventos;
    private final CompartilhamentoRepository compartilhamentos;
    private final Sessao sessao;

    public ControleAcesso(EventoRepository eventos, CompartilhamentoRepository compartilhamentos, Sessao sessao) {
        this.eventos = eventos;
        this.compartilhamentos = compartilhamentos;
        this.sessao = sessao;
    }

    /** Garante que o usuário autenticado é Autor e dono do evento. */
    public Evento exigirAutoria(long eventoId) {
        Usuario autor = sessao.exigirPerfil(Perfil.AUTOR);
        Evento evento = eventos.buscarPorId(eventoId)
                .orElseThrow(() -> new NaoEncontradoException(MSG_EVENTO_NAO_ENCONTRADO));
        if (!evento.pertenceA(autor.id())) {
            throw new AcessoNegadoException("Apenas o autor do evento pode realizar esta operação.");
        }
        return evento;
    }

    /** Garante que o usuário autenticado pode ler o evento (autor dono ou visualizador autorizado). */
    public Evento exigirLeitura(long eventoId) {
        Usuario u = sessao.exigirPerfil(Perfil.AUTOR, Perfil.VISUALIZADOR);
        Evento evento = eventos.buscarPorId(eventoId)
                .orElseThrow(() -> new NaoEncontradoException(MSG_EVENTO_NAO_ENCONTRADO));
        boolean permitido = u.temPerfil(Perfil.AUTOR)
                ? evento.pertenceA(u.id())
                : compartilhamentos.existe(eventoId, u.id());
        if (!permitido) {
            throw new NaoEncontradoException(MSG_EVENTO_NAO_ENCONTRADO);
        }
        return evento;
    }
}
