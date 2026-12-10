package br.edu.prj.eventos.service.midia;

import static org.assertj.core.api.Assertions.assertThat;

import br.edu.prj.eventos.domain.TipoMidia;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FormatoMidiaTest {

    @ParameterizedTest
    @CsvSource({"a.jpg,JPEG", "B.JPEG,JPEG", "c.gif,GIF", "d.bmp,BMP", "e.m4v,MP4", "f.mov,MOV",
        "g.webm,WEBM", "h.mkv,MKV", "i.avi,AVI", "j.png,PNG"})
    void reconheceExtensoes(String nome, FormatoMidia esperado) {
        assertThat(FormatoMidia.porExtensao(nome)).contains(esperado);
    }

    @Test
    void extensoesInvalidas() {
        assertThat(FormatoMidia.porExtensao(null)).isEmpty();
        assertThat(FormatoMidia.porExtensao("arquivo.")).isEmpty();
        assertThat(FormatoMidia.porExtensao("arquivo.txt")).isEmpty();
    }

    @Test
    void assinaturas() {
        assertThat(FormatoMidia.JPEG.assinaturaConfere(new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0})).isTrue();
        assertThat(FormatoMidia.GIF.assinaturaConfere("GIF89a".getBytes())).isTrue();
        assertThat(FormatoMidia.BMP.assinaturaConfere("BM....".getBytes())).isTrue();
        assertThat(FormatoMidia.WEBM.assinaturaConfere(new byte[] {0x1A, 0x45, (byte) 0xDF, (byte) 0xA3})).isTrue();
        assertThat(FormatoMidia.AVI.assinaturaConfere("RIFF\0\0\0\0AVI LIST".getBytes())).isTrue();
        assertThat(FormatoMidia.AVI.assinaturaConfere("RIFF\0\0\0\0WAVE".getBytes())).isFalse();
        assertThat(FormatoMidia.MOV.assinaturaConfere("\0\0\0\0moov".getBytes())).isTrue();
        assertThat(FormatoMidia.PNG.assinaturaConfere(null)).isFalse();
        assertThat(FormatoMidia.PNG.assinaturaConfere(new byte[2])).isFalse();
    }

    @Test
    void metadadosDosFormatos() {
        assertThat(FormatoMidia.JPEG.extensaoPadrao()).isEqualTo("jpeg");
        assertThat(FormatoMidia.porMimeType("VIDEO/MP4")).contains(FormatoMidia.MP4);
        assertThat(FormatoMidia.extensoesDe(TipoMidia.IMAGEM)).contains("png", "jpg").doesNotContain("mp4");
        assertThat(FormatoMidia.descricaoFormatosAceitos()).contains("10 MB").contains("50 MB");
        assertThat(FormatoMidia.MP4.limiteBytes()).isEqualTo(FormatoMidia.LIMITE_VIDEO_BYTES);
        assertThat(FormatoMidia.JPEG.toString()).contains("jpeg/jpg");
    }
}
