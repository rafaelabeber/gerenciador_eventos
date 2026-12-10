package br.edu.prj.eventos.repository;

import br.edu.prj.eventos.domain.Compartilhamento;

import java.util.List;

/** Persistência dos compartilhamentos evento ↔ visualizador. */
public interface CompartilhamentoRepository {

    Compartilhamento inserir(long eventoId, long visualizadorId);

    boolean existe(long eventoId, long visualizadorId);

    List<Compartilhamento> listarPorEvento(long eventoId);

    boolean remover(long eventoId, long visualizadorId);

    long contarPorVisualizador(long visualizadorId);
}
