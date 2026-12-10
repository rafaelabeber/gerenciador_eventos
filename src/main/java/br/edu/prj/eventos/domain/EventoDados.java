package br.edu.prj.eventos.domain;

import java.time.LocalDate;

/** Dados editáveis de um evento (entrada de criação/alteração). */
public record EventoDados(String nome, LocalDate data, String local, String descricao) {
}
