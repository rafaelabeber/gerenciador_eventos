package br.edu.prj.eventos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.edu.prj.eventos.service.exception.ValidacaoException;

import java.time.LocalDate;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

class ValidadorTest {

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void obrigatorioRejeitaVazio(String valor) {
        assertThatThrownBy(() -> Validador.obrigatorio(valor, "Nome", 10))
                .isInstanceOf(ValidacaoException.class).hasMessageContaining("Nome");
    }

    @Test
    void obrigatorioNormalizaELimita() {
        assertThat(Validador.obrigatorio("  Festa  ", "Nome", 10)).isEqualTo("Festa");
        assertThat(Validador.obrigatorio("a".repeat(10), "Nome", 10)).hasSize(10);
        assertThatThrownBy(() -> Validador.obrigatorio("a".repeat(11), "Nome", 10))
                .hasMessageContaining("no máximo 10");
        assertThatThrownBy(() -> Validador.obrigatorio("a\u0000b", "Nome", 10))
                .hasMessageContaining("caracteres inválidos");
    }

    @Test
    void opcionalRetornaNuloQuandoVazio() {
        assertThat(Validador.opcional(" ", "Descrição", 5)).isNull();
        assertThat(Validador.opcional(null, "Descrição", 5)).isNull();
        assertThat(Validador.opcional("linha1\nlinha2", "Descrição", 50)).contains("\n");
    }

    @ParameterizedTest
    @ValueSource(strings = {"ab", "com espaço", "acentuação", "a;drop", "xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx"})
    void loginInvalido(String login) {
        assertThatThrownBy(() -> Validador.login(login)).isInstanceOf(ValidacaoException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "joao.silva", "user_1", "a-b", "xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx"})
    void loginValido(String login) {
        assertThat(Validador.login(login)).isEqualTo(login);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc1234", "somenteletras", "12345678", "a1xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx"})
    void senhaInvalida(String senha) {
        assertThatThrownBy(() -> Validador.senha(senha.toCharArray())).isInstanceOf(ValidacaoException.class);
    }

    @Test
    void senhaValidaENula() {
        Validador.senha("abcd1234".toCharArray());
        assertThatThrownBy(() -> Validador.senha(null)).isInstanceOf(ValidacaoException.class);
    }

    @Test
    void dataLimites() {
        assertThat(Validador.data(LocalDate.of(1900, 1, 1))).isNotNull();
        assertThat(Validador.data(LocalDate.of(2199, 12, 31))).isNotNull();
        assertThatThrownBy(() -> Validador.data(LocalDate.of(1899, 12, 31))).isInstanceOf(ValidacaoException.class);
        assertThatThrownBy(() -> Validador.data(LocalDate.of(2200, 1, 1))).isInstanceOf(ValidacaoException.class);
        assertThatThrownBy(() -> Validador.data(null)).isInstanceOf(ValidacaoException.class);
    }
}
