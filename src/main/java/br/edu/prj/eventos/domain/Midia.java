package br.edu.prj.eventos.domain;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Metadados de uma mídia associada a um evento. O conteúdo binário e a miniatura são
 * armazenados como BLOB no SQLite e carregados sob demanda pelo repositório,
 * para não trafegar bytes desnecessários nas listagens.
 */
public record Midia(
        Long id,
        Long eventoId,
        TipoMidia tipo,
        String nomeArquivo,
        String mimeType,
        long tamanhoBytes,
        LocalDateTime criadoEm) {

    public Midia {
        Objects.requireNonNull(eventoId, "eventoId");
        Objects.requireNonNull(tipo, "tipo");
        Objects.requireNonNull(nomeArquivo, "nomeArquivo");
        Objects.requireNonNull(mimeType, "mimeType");
    }

    public Midia comId(Long novoId) {
        return new Midia(novoId, eventoId, tipo, nomeArquivo, mimeType, tamanhoBytes, criadoEm);
    }

    public String extensao() {
        int ponto = nomeArquivo.lastIndexOf('.');
        return ponto < 0 ? "" : nomeArquivo.substring(ponto + 1).toLowerCase(java.util.Locale.ROOT);
    }
}
