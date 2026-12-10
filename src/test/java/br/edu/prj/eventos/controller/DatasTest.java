package br.edu.prj.eventos.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.edu.prj.eventos.service.exception.ValidacaoException;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DatasTest {

    @Test
    void converteDataValidaEFormata() {
        assertThat(Datas.converter("29/02/2024", "Data")).isEqualTo(LocalDate.of(2024, 2, 29));
        assertThat(Datas.formatar(LocalDate.of(2026, 1, 5))).isEqualTo("05/01/2026");
        assertThat(Datas.formatar(null)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"31/02/2026", "29/02/2025", "00/01/2026", "12/13/2026", "2026-01-01", "1/1/26", "aa/bb/cccc"})
    void rejeitaDatasInvalidas(String texto) {
        assertThatThrownBy(() -> Datas.converter(texto, "Data")).isInstanceOf(ValidacaoException.class)
                .hasMessageContaining("data válida");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "__/__/____"})
    void obrigatorioVazio(String texto) {
        assertThatThrownBy(() -> Datas.converter(texto, "Data")).hasMessageContaining("obrigatório");
        assertThat(Datas.converterOpcional(texto, "Data")).isNull();
    }

    @Test
    void opcionalNuloEValido() {
        assertThat(Datas.converterOpcional(null, "x")).isNull();
        assertThat(Datas.converterOpcional("01/01/2026", "x")).isEqualTo(LocalDate.of(2026, 1, 1));
    }
}
