package br.edu.prj.eventos.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Evento cadastrado por um autor. Relacionamentos:
 * <ul>
 *   <li>N:1 com {@link Usuario} (autor) via {@code autorId};</li>
 *   <li>1:N com {@link Midia};</li>
 *   <li>N:M com {@link Usuario} visualizadores via {@link Compartilhamento}.</li>
 * </ul>
 * {@code autorNome} é preenchido nas consultas (join) apenas para exibição.
 */
public record Evento(
        Long id,
        String nome,
        LocalDate data,
        String local,
        String descricao,
        Long autorId,
        String autorNome,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm) {

    public Evento {
        Objects.requireNonNull(nome, "nome");
        Objects.requireNonNull(data, "data");
        Objects.requireNonNull(local, "local");
        Objects.requireNonNull(autorId, "autorId");
    }

    public static Evento novo(EventoDados dados, Long autorId) {
        return new Evento(null, dados.nome(), dados.data(), dados.local(), dados.descricao(),
                autorId, null, null, null);
    }

    public Evento comId(Long novoId) {
        return new Evento(novoId, nome, data, local, descricao, autorId, autorNome, criadoEm, atualizadoEm);
    }

    public Evento comDados(EventoDados dados) {
        return new Evento(id, dados.nome(), dados.data(), dados.local(), dados.descricao(),
                autorId, autorNome, criadoEm, atualizadoEm);
    }

    public boolean pertenceA(Long usuarioId) {
        return autorId.equals(usuarioId);
    }
}
