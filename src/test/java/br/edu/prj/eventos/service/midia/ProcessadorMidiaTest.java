package br.edu.prj.eventos.service.midia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.edu.prj.eventos.domain.ArquivoMidia;
import br.edu.prj.eventos.domain.TipoMidia;
import br.edu.prj.eventos.service.exception.ValidacaoException;
import br.edu.prj.eventos.support.Fixtures;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ProcessadorMidiaTest {

    private final ProcessadorMidia processador = new ProcessadorMidia();

    @Test
    void imagemValidaGeraMiniaturaDentroDoLimite() throws IOException {
        MidiaProcessada p = processador.processar(new ArquivoMidia("foto.PNG", Fixtures.png(800, 400)));
        assertThat(p.formato()).isEqualTo(FormatoMidia.PNG);
        assertThat(p.formato().tipo()).isEqualTo(TipoMidia.IMAGEM);
        BufferedImage mini = ImageIO.read(new ByteArrayInputStream(p.miniatura()));
        assertThat(mini.getWidth()).isLessThanOrEqualTo(ProcessadorMidia.LARGURA_MINIATURA);
        assertThat(mini.getHeight()).isLessThanOrEqualTo(ProcessadorMidia.ALTURA_MINIATURA);
    }

    @Test
    void videoValidoNaoTemMiniatura() {
        MidiaProcessada p = processador.processar(new ArquivoMidia("clip.mp4", Fixtures.mp4()));
        assertThat(p.formato().tipo()).isEqualTo(TipoMidia.VIDEO);
        assertThat(p.miniatura()).isNull();
    }

    @Test
    void rejeitaExtensaoNaoSuportada() {
        assertThatThrownBy(() -> processador.processar(new ArquivoMidia("virus.exe", new byte[] {1})))
                .isInstanceOf(ValidacaoException.class).hasMessageContaining("não suportado");
        assertThatThrownBy(() -> processador.processar(new ArquivoMidia("semextensao", new byte[] {1})))
                .isInstanceOf(ValidacaoException.class);
    }

    @Test
    void rejeitaConteudoQueNaoCorrespondeAExtensao() {
        assertThatThrownBy(() -> processador.processar(new ArquivoMidia("falsa.png", "texto".getBytes())))
                .hasMessageContaining("não corresponde");
        assertThatThrownBy(() -> processador.processar(new ArquivoMidia("falso.mp4", Fixtures.png(2, 2))))
                .hasMessageContaining("não corresponde");
    }

    @Test
    void rejeitaVazioNuloEImagemCorrompida() {
        assertThatThrownBy(() -> processador.processar(new ArquivoMidia("a.png", new byte[0])))
                .hasMessageContaining("vazio");
        assertThatThrownBy(() -> processador.processar(null)).isInstanceOf(ValidacaoException.class);
        byte[] corrompida = Fixtures.png(10, 10);
        byte[] truncada = java.util.Arrays.copyOf(corrompida, 30);
        assertThatThrownBy(() -> processador.processar(new ArquivoMidia("c.png", truncada)))
                .isInstanceOf(ValidacaoException.class);
    }

    @Test
    void rejeitaArquivoAcimaDoLimite() {
        byte[] grande = new byte[(int) FormatoMidia.LIMITE_IMAGEM_BYTES + 1];
        System.arraycopy(Fixtures.png(1, 1), 0, grande, 0, 8);
        assertThatThrownBy(() -> processador.processar(new ArquivoMidia("g.png", grande)))
                .hasMessageContaining("excede");
    }

    @ParameterizedTest
    @CsvSource({
        "../../etc/passwd.png, passwd.png",
        "C:\\\\Windows\\\\foto.jpg, foto.jpg",
        "/tmp/../x/.oculto.png, oculto.png",
        "nome<>|?.png, nome____.png"
    })
    void sanitizaNomesComCaminhos(String original, String esperado) {
        assertThat(ProcessadorMidia.sanitizarNome(original)).isEqualTo(esperado);
    }

    @Test
    void sanitizaNomeLongoPreservandoExtensao() {
        String nome = ProcessadorMidia.sanitizarNome("a".repeat(300) + ".jpeg");
        assertThat(nome).hasSize(150).endsWith(".jpeg");
        assertThatThrownBy(() -> ProcessadorMidia.sanitizarNome("../")).isInstanceOf(ValidacaoException.class);
        assertThatThrownBy(() -> ProcessadorMidia.sanitizarNome(" ")).isInstanceOf(ValidacaoException.class);
    }
}
