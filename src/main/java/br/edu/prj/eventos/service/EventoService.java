package br.edu.prj.eventos.service;

import br.edu.prj.eventos.domain.Evento;
import br.edu.prj.eventos.domain.EventoDados;
import br.edu.prj.eventos.domain.FiltroEvento;
import br.edu.prj.eventos.domain.Perfil;
import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.repository.EventoRepository;
import br.edu.prj.eventos.service.exception.ValidacaoException;
import br.edu.prj.eventos.service.security.Sessao;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** CRUD de eventos com regras de autoria e consulta de eventos compartilhados. */
public final class EventoService {

    private static final Logger LOG = LoggerFactory.getLogger(EventoService.class);

    private final EventoRepository eventos;
    private final ControleAcesso acesso;
    private final Sessao sessao;

    public EventoService(EventoRepository eventos, ControleAcesso acesso, Sessao sessao) {
        this.eventos = eventos;
        this.acesso = acesso;
        this.sessao = sessao;
    }

    /** Eventos do autor autenticado. */
    public List<Evento> listarMeusEventos(FiltroEvento filtro) {
        Usuario autor = sessao.exigirPerfil(Perfil.AUTOR);
        validarIntervalo(filtro);
        return eventos.listarPorAutor(autor.id(), filtro);
    }

    /** Eventos compartilhados com o visualizador autenticado (exclusivamente). */
    public List<Evento> listarCompartilhadosComigo(FiltroEvento filtro) {
        Usuario visualizador = sessao.exigirPerfil(Perfil.VISUALIZADOR);
        validarIntervalo(filtro);
        return eventos.listarCompartilhadosCom(visualizador.id(), filtro);
    }

    /** Detalhes de um evento, para o autor ou para visualizador autorizado. */
    public Evento detalhar(long eventoId) {
        return acesso.exigirLeitura(eventoId);
    }

    public Evento criar(EventoDados dados) {
        Usuario autor = sessao.exigirPerfil(Perfil.AUTOR);
        Evento criado = eventos.salvar(Evento.novo(validar(dados), autor.id()));
        LOG.info("Evento {} criado por {}", criado.id(), autor.login());
        return criado;
    }

    public Evento atualizar(long eventoId, EventoDados dados) {
        Evento atual = acesso.exigirAutoria(eventoId);
        return eventos.salvar(atual.comDados(validar(dados)));
    }

    /** Exclui o evento; mídias e compartilhamentos são removidos em cascata pelo banco. */
    public void excluir(long eventoId) {
        acesso.exigirAutoria(eventoId);
        eventos.excluir(eventoId);
        LOG.info("Evento {} excluído", eventoId);
    }

    static EventoDados validar(EventoDados dados) {
        if (dados == null) {
            throw new ValidacaoException("Dados do evento não informados.");
        }
        return new EventoDados(
                Validador.obrigatorio(dados.nome(), "Nome", Validador.MAX_NOME),
                Validador.data(dados.data()),
                Validador.obrigatorio(dados.local(), "Local", Validador.MAX_LOCAL),
                Validador.opcional(dados.descricao(), "Descrição", Validador.MAX_DESCRICAO));
    }

    private static void validarIntervalo(FiltroEvento f) {
        if (f != null && f.dataInicio() != null && f.dataFim() != null && f.dataInicio().isAfter(f.dataFim())) {
            throw new ValidacaoException("A data inicial do filtro não pode ser posterior à data final.");
        }
    }
}
