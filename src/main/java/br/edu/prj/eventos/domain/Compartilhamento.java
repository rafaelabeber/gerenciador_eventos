package br.edu.prj.eventos.domain;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Associação N:M entre evento e usuário visualizador. Um par (evento, visualizador) é único.
 * Nome e login do visualizador são preenchidos nas consultas apenas para exibição.
 */
public record Compartilhamento(
        Long id,
        Long eventoId,
        Long visualizadorId,
        String visualizadorNome,
        String visualizadorLogin,
        LocalDateTime criadoEm) {

    public Compartilhamento {
        Objects.requireNonNull(eventoId, "eventoId");
        Objects.requireNonNull(visualizadorId, "visualizadorId");
    }
}
