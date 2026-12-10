package br.edu.prj.eventos.controller;

import br.edu.prj.eventos.domain.Evento;
import br.edu.prj.eventos.domain.EventoDados;
import br.edu.prj.eventos.domain.FiltroEvento;
import br.edu.prj.eventos.service.EventoService;

import java.util.List;

/** Ações das telas "Meus eventos", "Cadastro de evento", "Eventos compartilhados" e "Detalhes". */
public final class EventoController {

    private final EventoService service;

    public EventoController(EventoService service) {
        this.service = service;
    }

    public Resultado<List<Evento>> listarMeus(String nome, String dataDe, String dataAte, String local) {
        return Acao.executar(() -> service.listarMeusEventos(filtro(nome, dataDe, dataAte, local, null)));
    }

    public Resultado<List<Evento>> listarCompartilhados(String nome, String dataDe, String dataAte,
                                                        String local, String autor) {
        return Acao.executar(() -> service.listarCompartilhadosComigo(filtro(nome, dataDe, dataAte, local, autor)));
    }

    public Resultado<Evento> detalhar(long id) {
        return Acao.executar(() -> service.detalhar(id));
    }

    /** Cria (id nulo) ou altera um evento a partir dos campos da tela. */
    public Resultado<Evento> salvar(Long id, String nome, String dataTexto, String local, String descricao) {
        return Acao.executar(() -> {
            EventoDados dados = new EventoDados(nome, Datas.converter(dataTexto, "Data"), local, descricao);
            return id == null ? service.criar(dados) : service.atualizar(id, dados);
        }, id == null ? "Evento cadastrado com sucesso." : "Evento atualizado com sucesso.");
    }

    public Resultado<Void> excluir(long id) {
        return Acao.executar(() -> service.excluir(id), "Evento excluído.");
    }

    private static FiltroEvento filtro(String nome, String de, String ate, String local, String autor) {
        return new FiltroEvento(nome, Datas.converterOpcional(de, "Data inicial"),
                Datas.converterOpcional(ate, "Data final"), local, autor);
    }
}
