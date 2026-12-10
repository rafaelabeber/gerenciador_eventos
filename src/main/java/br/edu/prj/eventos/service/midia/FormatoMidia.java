package br.edu.prj.eventos.service.midia;

import br.edu.prj.eventos.domain.TipoMidia;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Formatos de mídia aceitos. Além da extensão, o conteúdo é conferido pela assinatura
 * (magic bytes), impedindo que arquivos arbitrários sejam aceitos apenas por renomeação.
 */
public enum FormatoMidia {
    PNG(TipoMidia.IMAGEM, "image/png", Set.of("png")),
    JPEG(TipoMidia.IMAGEM, "image/jpeg", Set.of("jpg", "jpeg")),
    GIF(TipoMidia.IMAGEM, "image/gif", Set.of("gif")),
    BMP(TipoMidia.IMAGEM, "image/bmp", Set.of("bmp")),
    MP4(TipoMidia.VIDEO, "video/mp4", Set.of("mp4", "m4v")),
    MOV(TipoMidia.VIDEO, "video/quicktime", Set.of("mov")),
    WEBM(TipoMidia.VIDEO, "video/webm", Set.of("webm")),
    MKV(TipoMidia.VIDEO, "video/x-matroska", Set.of("mkv")),
    AVI(TipoMidia.VIDEO, "video/x-msvideo", Set.of("avi"));

    /** Limite de tamanho por imagem. */
    public static final long LIMITE_IMAGEM_BYTES = 10L * 1024 * 1024;
    /** Limite de tamanho por vídeo. */
    public static final long LIMITE_VIDEO_BYTES = 50L * 1024 * 1024;

    private final TipoMidia tipo;
    private final String mimeType;
    private final Set<String> extensoes;

    FormatoMidia(TipoMidia tipo, String mimeType, Set<String> extensoes) {
        this.tipo = tipo;
        this.mimeType = mimeType;
        this.extensoes = extensoes;
    }

    public TipoMidia tipo() {
        return tipo;
    }

    public String mimeType() {
        return mimeType;
    }

    public long limiteBytes() {
        return tipo == TipoMidia.IMAGEM ? LIMITE_IMAGEM_BYTES : LIMITE_VIDEO_BYTES;
    }

    /** Extensão canônica (primeira em ordem alfabética), usada em arquivos temporários. */
    public String extensaoPadrao() {
        return extensoes.stream().sorted().findFirst().orElseThrow();
    }

    public static Optional<FormatoMidia> porExtensao(String nomeArquivo) {
        if (nomeArquivo == null) {
            return Optional.empty();
        }
        int ponto = nomeArquivo.lastIndexOf('.');
        if (ponto < 0 || ponto == nomeArquivo.length() - 1) {
            return Optional.empty();
        }
        String ext = nomeArquivo.substring(ponto + 1).toLowerCase(Locale.ROOT);
        return Arrays.stream(values()).filter(f -> f.extensoes.contains(ext)).findFirst();
    }

    public static Optional<FormatoMidia> porMimeType(String mime) {
        return Arrays.stream(values()).filter(f -> f.mimeType.equalsIgnoreCase(mime)).findFirst();
    }

    /** Lista de extensões aceitas para um tipo, para filtros do seletor de arquivos e mensagens. */
    public static String[] extensoesDe(TipoMidia tipo) {
        return Arrays.stream(values()).filter(f -> f.tipo == tipo)
                .flatMap(f -> f.extensoes.stream()).sorted().toArray(String[]::new);
    }

    public static String descricaoFormatosAceitos() {
        return "Imagens: " + String.join(", ", extensoesDe(TipoMidia.IMAGEM))
                + " (até " + LIMITE_IMAGEM_BYTES / (1024 * 1024) + " MB). Vídeos: "
                + String.join(", ", extensoesDe(TipoMidia.VIDEO))
                + " (até " + LIMITE_VIDEO_BYTES / (1024 * 1024) + " MB).";
    }

    /** Confere se o conteúdo possui a assinatura binária esperada para o formato. */
    public boolean assinaturaConfere(byte[] c) {
        return switch (this) {
            case PNG -> comecaCom(c, 0, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A);
            case JPEG -> comecaCom(c, 0, 0xFF, 0xD8, 0xFF);
            case GIF -> comecaCom(c, 0, 'G', 'I', 'F', '8');
            case BMP -> comecaCom(c, 0, 'B', 'M');
            case MP4, MOV -> comecaCom(c, 4, 'f', 't', 'y', 'p')
                    || comecaCom(c, 4, 'm', 'o', 'o', 'v') || comecaCom(c, 4, 'm', 'd', 'a', 't')
                    || comecaCom(c, 4, 'w', 'i', 'd', 'e') || comecaCom(c, 4, 'f', 'r', 'e', 'e');
            case WEBM, MKV -> comecaCom(c, 0, 0x1A, 0x45, 0xDF, 0xA3);
            case AVI -> comecaCom(c, 0, 'R', 'I', 'F', 'F') && comecaCom(c, 8, 'A', 'V', 'I', ' ');
        };
    }

    private static boolean comecaCom(byte[] c, int deslocamento, int... esperado) {
        if (c == null || c.length < deslocamento + esperado.length) {
            return false;
        }
        for (int i = 0; i < esperado.length; i++) {
            if ((c[deslocamento + i] & 0xFF) != esperado[i]) {
                return false;
            }
        }
        return true;
    }

    @Override
    public String toString() {
        return name() + " " + extensoes.stream().sorted().collect(Collectors.joining("/"));
    }
}
