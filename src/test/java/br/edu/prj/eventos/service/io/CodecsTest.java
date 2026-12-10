package br.edu.prj.eventos.service.io;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.edu.prj.eventos.service.exception.ImportacaoException;
import br.edu.prj.eventos.service.io.PacoteExportacao.EventoExportado;
import br.edu.prj.eventos.service.io.PacoteExportacao.MidiaExportada;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class CodecsTest {

    static Stream<CodecExportacao> codecs() {
        return Stream.of(new CodecJson(), new CodecBinario());
    }

    private static PacoteExportacao exemplo() {
        MidiaExportada m = new MidiaExportada(3, "IMAGEM", "foto.png", "image/png", new byte[] {1, 2, 3, (byte) 0xFF});
        EventoExportado e1 = new EventoExportado(10, "Festa é \"boa\"", "2026-01-02", "Clube", null,
                List.of(m), List.of("carla", "diego"));
        EventoExportado e2 = new EventoExportado(11, "Reunião", "2026-03-04", "Sala", "linha1\nlinha2",
                List.of(), List.of());
        return new PacoteExportacao(1, "2026-12-01T10:00", "autor", List.of(e1, e2));
    }

    private static byte[] escrever(CodecExportacao c, PacoteExportacao p) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        c.escrever(p, out);
        return out.toByteArray();
    }

    @ParameterizedTest
    @MethodSource("codecs")
    void idaEVoltaPreservaTodosOsDados(CodecExportacao codec) throws IOException {
        PacoteExportacao original = exemplo();
        PacoteExportacao lido = codec.ler(new ByteArrayInputStream(escrever(codec, original)));
        assertThat(lido).isEqualTo(original);
        assertThat(lido.eventos().get(0).midias().get(0).conteudo()).containsExactly(1, 2, 3, (byte) 0xFF);
    }

    @ParameterizedTest
    @MethodSource("codecs")
    void arquivoTruncadoGeraErroCompreensivel(CodecExportacao codec) throws IOException {
        byte[] completo = escrever(codec, exemplo());
        byte[] truncado = Arrays.copyOf(completo, completo.length / 2);
        assertThatThrownBy(() -> codec.ler(new ByteArrayInputStream(truncado)))
                .isInstanceOf(ImportacaoException.class);
    }

    @Test
    void jsonComBase64InvalidoOuVazio() {
        CodecJson json = new CodecJson();
        String ruim = "{\"versao\":1,\"eventos\":[{\"nome\":\"x\",\"midias\":[{\"conteudo\":\"@@@\"}]}]}";
        assertThatThrownBy(() -> json.ler(new ByteArrayInputStream(ruim.getBytes(StandardCharsets.UTF_8))))
                .isInstanceOf(ImportacaoException.class);
        String tipoErrado = "{\"versao\":1,\"eventos\":[{\"midias\":[{\"conteudo\":5}]}]}";
        assertThatThrownBy(() -> json.ler(new ByteArrayInputStream(tipoErrado.getBytes(StandardCharsets.UTF_8))))
                .isInstanceOf(ImportacaoException.class);
        assertThatThrownBy(() -> json.ler(new ByteArrayInputStream(new byte[0])))
                .isInstanceOf(ImportacaoException.class).hasMessageContaining("vazio");
    }

    @Test
    void binarioComCabecalhoOuTamanhosInvalidos() throws IOException {
        CodecBinario bin = new CodecBinario();
        assertThatThrownBy(() -> bin.ler(new ByteArrayInputStream("XXXX0000".getBytes())))
                .hasMessageContaining("não é uma exportação");
        byte[] ok = escrever(bin, exemplo());
        byte[] versaoErrada = ok.clone();
        versaoErrada[7] = 9;
        assertThatThrownBy(() -> bin.ler(new ByteArrayInputStream(versaoErrada))).hasMessageContaining("Versão");
        byte[] extra = Arrays.copyOf(ok, ok.length + 1);
        assertThatThrownBy(() -> bin.ler(new ByteArrayInputStream(extra))).hasMessageContaining("dados extras");
        // quantidade de eventos absurda (bytes logo após os dois textos iniciais)
        byte[] cabecalho = {'G', 'E', 'V', 'T', 0, 0, 0, 1, (byte) 0xFF, (byte) 0xFF, (byte) 0xFF, (byte) 0xFF,
            (byte) 0xFF, (byte) 0xFF, (byte) 0xFF, (byte) 0xFF, 0x7F, 0, 0, 0};
        assertThatThrownBy(() -> bin.ler(new ByteArrayInputStream(cabecalho))).hasMessageContaining("Quantidade");
        byte[] textoGigante = {'G', 'E', 'V', 'T', 0, 0, 0, 1, 0x7F, 0, 0, 0};
        assertThatThrownBy(() -> bin.ler(new ByteArrayInputStream(textoGigante))).hasMessageContaining("texto");
    }

    @Test
    void pacoteNormalizaListasNulas() {
        PacoteExportacao p = new PacoteExportacao(1, null, null, null);
        assertThat(p.eventos()).isEmpty();
        EventoExportado e = new EventoExportado(1, "n", "2026-01-01", "l", null, null, null);
        assertThat(e.midias()).isEmpty();
        assertThat(e.compartilhadoCom()).isEmpty();
        MidiaExportada m = new MidiaExportada(1, "IMAGEM", "a.png", "image/png", new byte[] {1});
        assertThat(m.toString()).contains("1 bytes");
        assertThat(m).isEqualTo(new MidiaExportada(1, "IMAGEM", "a.png", "image/png", new byte[] {1}))
                .hasSameHashCodeAs(new MidiaExportada(1, "IMAGEM", "a.png", "image/png", new byte[] {1}));
    }
}
