package br.edu.prj.eventos.controller;

import br.edu.prj.eventos.domain.Compartilhamento;
import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.service.CompartilhamentoService;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Ações da tela "Compartilhamento". */
public final class CompartilhamentoController {

    private final CompartilhamentoService service;

    public CompartilhamentoController(CompartilhamentoService service) {
        this.service = service;
    }

    public Resultado<List<Compartilhamento>> autorizados(long eventoId) {
        return Acao.executar(() -> service.listarAutorizados(eventoId));
    }

    /** Visualizadores ativos que ainda não têm acesso ao evento. */
    public Resultado<List<Usuario>> disponiveis(long eventoId) {
        return Acao.executar(() -> {
            Set<Long> jaAutorizados = service.listarAutorizados(eventoId).stream()
                    .map(Compartilhamento::visualizadorId).collect(Collectors.toSet());
            return service.listarVisualizadoresDisponiveis().stream()
                    .filter(u -> !jaAutorizados.contains(u.id())).toList();
        });
    }

    public Resultado<Compartilhamento> compartilhar(long eventoId, long visualizadorId) {
        return Acao.executar(() -> service.compartilhar(eventoId, visualizadorId), "Acesso concedido.");
    }

    public Resultado<Void> revogar(long eventoId, long visualizadorId) {
        return Acao.executar(() -> service.revogar(eventoId, visualizadorId), "Acesso revogado.");
    }
}
