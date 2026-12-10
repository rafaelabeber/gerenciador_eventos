package br.edu.prj.eventos.e2e;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.swing.finder.WindowFinder.findDialog;
import static org.assertj.swing.finder.WindowFinder.findFrame;

import br.edu.prj.eventos.support.AmbienteTeste;
import br.edu.prj.eventos.view.Navegador;
import br.edu.prj.eventos.view.Tema;

import java.awt.GraphicsEnvironment;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.regex.Pattern;
import javax.swing.JTable;

import org.assertj.swing.core.BasicRobot;
import org.assertj.swing.core.Robot;
import org.assertj.swing.edt.GuiActionRunner;
import org.assertj.swing.finder.JOptionPaneFinder;
import org.assertj.swing.fixture.DialogFixture;
import org.assertj.swing.fixture.FrameFixture;
import org.assertj.swing.fixture.JTableFixture;
import org.assertj.swing.image.ScreenshotTaker;
import org.assertj.swing.timing.Condition;
import org.assertj.swing.timing.Pause;
import org.assertj.swing.timing.Timeout;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Testes ponta a ponta pela interface gráfica real (Swing), com AssertJ Swing.
 * Requerem um display: em servidores/CI execute com {@code xvfb-run -a mvn verify}.
 * Sem display, são ignorados (assumption) e o motivo aparece no relatório.
 */
@DisplayName("E2E: fluxo completo pela interface gráfica")
class FluxoCompartilhamentoE2E {

    private static final Path SCREENSHOTS = Path.of("target", "e2e-screenshots");

    @TempDir
    Path dir;
    private Robot robot;
    private AmbienteTeste amb;
    private final ScreenshotTaker screenshots = new ScreenshotTaker();

    @BeforeEach
    void abrirAplicacao() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(),
                "Sem display gráfico: execute com xvfb-run -a mvn verify");
        Files.createDirectories(SCREENSHOTS);
        amb = AmbienteTeste.comDemo(dir);
        robot = BasicRobot.robotWithNewAwtHierarchy();
        GuiActionRunner.execute(() -> {
            Tema.aplicar();
            new Navegador(amb.ctx()).mostrarLogin();
        });
    }

    @AfterEach
    void fechar() {
        if (robot != null) {
            robot.cleanUp();
        }
    }

    /** Aguarda uma condição avaliada na EDT (evita checagens antes de a interface reagir). */
    private static void esperar(String descricao, java.util.function.BooleanSupplier condicao) {
        Pause.pause(new Condition(descricao) {
            @Override
            public boolean test() {
                return GuiActionRunner.execute(condicao::getAsBoolean);
            }
        }, Timeout.timeout(10_000));
    }

    /**
     * Clica em um botão de forma confiável em servidores X sem gerenciador de janelas (Xvfb): lá o Java
     * pode não receber a posição real de uma janela recém-aberta, e o robô clicaria fora do botão.
     * Reaplicar a posição força o servidor X a colocar a janela onde o Java acredita que ela está.
     */
    private void clicar(org.assertj.swing.fixture.JButtonFixture botao) {
        java.awt.Window janela = javax.swing.SwingUtilities.getWindowAncestor(botao.target());
        GuiActionRunner.execute(() -> {
            java.awt.Point p = janela.getLocation();
            janela.setLocation(p.x + 1, p.y);
            janela.setLocation(p);
        });
        robot.waitForIdle();
        botao.click();
    }

    private FrameFixture login(String usuario, String senha) {
        FrameFixture tela = findFrame("login.janela").withTimeout(10_000).using(robot);
        tela.textBox("login.usuario").setText(usuario);
        tela.textBox("login.senha").setText(senha);
        clicar(tela.button("login.entrar"));
        return findFrame("main.janela").withTimeout(10_000).using(robot);
    }

    private FrameFixture loginDemo(String usuario) {
        return login(usuario, AmbienteTeste.senhaDemo(usuario));
    }

    private void sair(FrameFixture principal) {
        clicar(principal.button("main.sair"));
        JOptionPaneFinder.findOptionPane().withTimeout(10_000).using(robot).yesButton().click();
        esperar("janela principal fechada", () -> !principal.target().isDisplayable());
    }

    private static String[] colunaNomes(JTableFixture tabela) {
        String[][] c = tabela.contents();
        return Arrays.stream(c).map(l -> l[0]).toArray(String[]::new);
    }

    private void foto(String nome) {
        robot.waitForIdle();
        screenshots.saveDesktopAsPng(SCREENSHOTS.resolve(nome + ".png").toString());
    }

    private void fotoSeNaoExiste(String nome) throws Exception {
        Files.deleteIfExists(SCREENSHOTS.resolve(nome + ".png"));
        foto(nome);
    }

    @Test
    @DisplayName("login inválido, criação de evento, concessão, consulta como visualizador e revogação")
    void fluxoCompleto() throws Exception {
        // 1. login inválido mostra mensagem e permanece na tela de login
        FrameFixture telaLogin = findFrame("login.janela").using(robot);
        telaLogin.textBox("login.usuario").setText("autor");
        telaLogin.textBox("login.senha").setText("senha-errada");
        clicar(telaLogin.button("login.entrar"));
        esperar("mensagem de erro de login",
                () -> "Login ou senha inválidos.".equals(telaLogin.label("login.mensagem").target().getText()));
        fotoSeNaoExiste("01-login-invalido");

        // 2. autor cria evento
        FrameFixture principal = loginDemo("autor");
        clicar(principal.button("eventos.novo"));
        DialogFixture form = findDialog("eventoForm").withTimeout(10_000).using(robot);
        form.textBox("eventoForm.nome").setText("Show de formatura E2E");
        form.textBox("eventoForm.data").setText("20/12/2026");
        form.textBox("eventoForm.local").setText("Teatro Municipal");
        form.textBox("eventoForm.descricao").setText("Criado pelo teste ponta a ponta.");
        fotoSeNaoExiste("02-cadastro-evento");
        clicar(form.button("eventoForm.salvar"));
        JOptionPaneFinder.findOptionPane().withTimeout(10_000).using(robot).noButton().click(); // sem mídias agora
        JTableFixture tabela = principal.table("eventos.tabela");
        esperar("evento na tabela", () -> Arrays.asList(colunaNomes(tabela)).contains("Show de formatura E2E"));
        fotoSeNaoExiste("03-meus-eventos");

        // 3. compartilha com "visualizador" (Carla)
        tabela.cell("Show de formatura E2E").click();
        clicar(principal.button("eventos.compartilhar"));
        DialogFixture comp = findDialog("compartilhamento").withTimeout(10_000).using(robot);
        comp.list("compartilhamento.disponiveis").selectItem(Pattern.compile("Carla.*"));
        clicar(comp.button("compartilhamento.conceder"));
        DialogFixture compF = comp;
        esperar("Carla autorizada", () -> Arrays.stream(compF.list("compartilhamento.autorizados").contents())
                .anyMatch(x -> x.startsWith("Carla")));
        fotoSeNaoExiste("04-compartilhamento");
        comp.close();
        sair(principal);

        // 4. visualizador autorizado vê e abre os detalhes
        principal = loginDemo("visualizador");
        JTableFixture recebidos = principal.table("compartilhados.tabela");
        assertThat(colunaNomes(recebidos)).contains("Show de formatura E2E", "Viagem à praia");
        fotoSeNaoExiste("05-eventos-compartilhados");
        recebidos.cell("Show de formatura E2E").click();
        clicar(principal.button("compartilhados.detalhes"));
        DialogFixture detalhes = findDialog("detalhes").withTimeout(10_000).using(robot);
        detalhes.label("detalhes.nome").requireText("Show de formatura E2E");
        detalhes.close();
        sair(principal);

        // 5. outro visualizador não vê
        principal = loginDemo("visualizador2");
        assertThat(colunaNomes(principal.table("compartilhados.tabela"))).doesNotContain("Show de formatura E2E");
        sair(principal);

        // 6. autor revoga
        principal = loginDemo("autor");
        principal.table("eventos.tabela").cell("Show de formatura E2E").click();
        clicar(principal.button("eventos.compartilhar"));
        comp = findDialog("compartilhamento").withTimeout(10_000).using(robot);
        comp.list("compartilhamento.autorizados").selectItem(Pattern.compile("Carla.*"));
        clicar(comp.button("compartilhamento.revogar"));
        JOptionPaneFinder.findOptionPane().withTimeout(10_000).using(robot).yesButton().click();
        DialogFixture compR = comp;
        esperar("Carla revogada", () -> Arrays.stream(compR.list("compartilhamento.autorizados").contents())
                .noneMatch(x -> x.startsWith("Carla")));
        comp.close();
        sair(principal);

        // 7. visualizador perde o acesso
        principal = loginDemo("visualizador");
        assertThat(colunaNomes(principal.table("compartilhados.tabela"))).doesNotContain("Show de formatura E2E");
        sair(principal);
    }

    @Test
    @DisplayName("administrador consulta usuários; autor abre galeria de mídias; tela Sobre")
    void telasAdministrativasEGaleria() throws Exception {
        FrameFixture principal = loginDemo("admin");
        JTableFixture usuarios = principal.table("usuarios.tabela");
        assertThat(usuarios.rowCount()).isGreaterThanOrEqualTo(6);
        principal.textBox("usuarios.filtroLogin").setText("visual");
        clicar(principal.button("usuarios.buscar"));
        esperar("filtro aplicado", () -> Arrays.stream(colunaNomes(usuarios)).allMatch(n -> n.contains("Visualiza")));
        clicar(principal.button("usuarios.limpar"));
        fotoSeNaoExiste("06-usuarios-admin");
        clicar(principal.button("usuarios.novo"));
        DialogFixture novo = findDialog("usuarioForm").using(robot);
        fotoSeNaoExiste("07-cadastro-usuario");
        novo.close();
        principal.menuItemWithPath("Ajuda", "Sobre").click();
        DialogFixture sobre = findDialog("sobre").using(robot);
        fotoSeNaoExiste("08-sobre");
        sobre.close();
        sair(principal);

        principal = loginDemo("autor");
        principal.table("eventos.tabela").cell("Viagem à praia").click();
        clicar(principal.button("eventos.midias"));
        DialogFixture midias = findDialog("midias").using(robot);
        assertThat(midias.list("galeria.imagens").contents()).hasSize(2);
        assertThat(midias.list("galeria.videos").contents()).hasSize(1);
        midias.list("galeria.imagens").selectItem(0);
        fotoSeNaoExiste("09-midias-evento");
        clicar(midias.button("galeria.ampliar"));
        DialogFixture ampliada = findDialog("imagemAmpliada").using(robot);
        fotoSeNaoExiste("10-imagem-ampliada");
        ampliada.close();
        midias.close();
        clicar(principal.button("eventos.detalhes"));
        DialogFixture det = findDialog("detalhes").withTimeout(10_000).using(robot);
        fotoSeNaoExiste("11-detalhes-evento");
        det.close();
        clicar(principal.button("main.conta"));
        DialogFixture conta = findDialog("minhaConta").using(robot);
        fotoSeNaoExiste("12-minha-conta");
        conta.close();
        assertThat(principal.table("eventos.tabela").target()).isInstanceOf(JTable.class);
    }
}
