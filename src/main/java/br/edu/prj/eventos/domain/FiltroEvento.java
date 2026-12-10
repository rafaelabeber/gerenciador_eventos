package br.edu.prj.eventos.domain;

import java.time.LocalDate;

/**
 * Critérios opcionais de filtro de eventos: nome, intervalo de datas, local e autor
 * (este último só faz sentido para o visualizador). Campos nulos/vazios são ignorados.
 */
public record FiltroEvento(String nome, LocalDate dataInicio, LocalDate dataFim, String local, String autor) {

    public static FiltroEvento vazio() {
        return new FiltroEvento(null, null, null, null, null);
    }
}
