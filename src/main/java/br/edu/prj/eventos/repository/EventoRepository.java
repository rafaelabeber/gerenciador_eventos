package br.edu.prj.eventos.repository;

import br.edu.prj.eventos.domain.Evento;
import br.edu.prj.eventos.domain.FiltroEvento;

import java.util.List;
import java.util.Optional;

/** Persistência de eventos. */
public interface EventoRepository {

    Evento salvar(Evento evento);

    Optional<Evento> buscarPorId(long id);

    List<Evento> listarPorAutor(long autorId, FiltroEvento filtro);

    /** Eventos compartilhados com o visualizador informado (somente compartilhamentos vigentes). */
    List<Evento> listarCompartilhadosCom(long visualizadorId, FiltroEvento filtro);

    long contarPorAutor(long autorId);

    boolean excluir(long id);
}
