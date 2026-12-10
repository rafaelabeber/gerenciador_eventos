package br.edu.prj.eventos.service.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class LimitadorTentativasLoginTest {

    private static final class RelogioAjustavel extends Clock {
        private Instant agora = Instant.parse("2026-12-01T10:00:00Z");

        @Override
        public java.time.ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return agora;
        }

        void avancar(Duration d) {
            agora = agora.plus(d);
        }
    }

    private final RelogioAjustavel relogio = new RelogioAjustavel();
    private final LimitadorTentativasLogin limitador = new LimitadorTentativasLogin(3, Duration.ofSeconds(30), relogio);

    @Test
    void bloqueiaAposMaximoDeFalhasEDesbloqueiaAposTempo() {
        limitador.registrarFalha("Ana");
        limitador.registrarFalha("ana");
        assertThat(limitador.segundosBloqueado("ana")).isZero();
        limitador.registrarFalha(" ANA ");
        assertThat(limitador.segundosBloqueado("ana")).isBetween(30L, 31L);
        relogio.avancar(Duration.ofSeconds(31));
        assertThat(limitador.segundosBloqueado("ana")).isZero();
    }

    @Test
    void sucessoZeraContagem() {
        limitador.registrarFalha("bob");
        limitador.registrarFalha("bob");
        limitador.registrarSucesso("bob");
        limitador.registrarFalha("bob");
        assertThat(limitador.segundosBloqueado("bob")).isZero();
        assertThat(limitador.segundosBloqueado(null)).isZero();
    }
}
