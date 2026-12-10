package br.edu.prj.eventos.controller;

import br.edu.prj.eventos.service.exception.ValidacaoException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/** Conversão de datas digitadas na interface (dd/MM/aaaa), com validação estrita (ex.: 31/02 é inválido). */
public final class Datas {

    public static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    private Datas() {
    }

    public static LocalDate converter(String texto, String campo) {
        if (texto == null || texto.isBlank() || texto.replaceAll("[_/\\s]", "").isEmpty()) {
            throw new ValidacaoException("O campo \"" + campo + "\" é obrigatório (formato dd/mm/aaaa).");
        }
        try {
            return LocalDate.parse(texto.strip(), FORMATO);
        } catch (DateTimeParseException e) {
            throw new ValidacaoException("O campo \"" + campo + "\" deve conter uma data válida no formato dd/mm/aaaa.");
        }
    }

    /** Para filtros: texto vazio (ou máscara não preenchida) resulta em {@code null}. */
    public static LocalDate converterOpcional(String texto, String campo) {
        if (texto == null || texto.replaceAll("[_/\\s]", "").isEmpty()) {
            return null;
        }
        return converter(texto, campo);
    }

    public static String formatar(LocalDate data) {
        return data == null ? "" : FORMATO.format(data);
    }
}
