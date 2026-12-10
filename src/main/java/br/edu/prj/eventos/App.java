package br.edu.prj.eventos;

import br.edu.prj.eventos.config.AppConfig;
import br.edu.prj.eventos.config.AppContext;
import br.edu.prj.eventos.view.Navegador;
import br.edu.prj.eventos.view.SplashScreen;
import br.edu.prj.eventos.view.Tema;

import java.util.concurrent.ExecutionException;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Ponto de entrada. Opções (propriedades de sistema):
 * <ul>
 *   <li>{@code -Deventos.dataDir=/caminho} — diretório do banco e logs (padrão {@code ~/.gerenciador-eventos});</li>
 *   <li>{@code -Deventos.demo=false} — não carrega dados de demonstração em um banco novo.</li>
 * </ul>
 */
public final class App {

    private App() {
    }

    public static void main(String[] args) {
        AppConfig config = AppConfig.doAmbiente();
        // Deve ser definido antes do primeiro uso do SLF4J para o logback gravar no diretório de dados.
        System.setProperty("EVENTOS_LOG_DIR", config.diretorioLogs().toString());
        Logger log = LoggerFactory.getLogger(App.class);
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> log.error("Erro não tratado em {}", t.getName(), e));
        log.info("Iniciando {} {} (dados em {})", config.nomeAplicacao(), config.versao(), config.diretorioDados());

        SwingUtilities.invokeLater(() -> {
            Tema.aplicar();
            SplashScreen splash = new SplashScreen(config.nomeAplicacao(), config.versao());
            splash.setVisible(true);
            AppContext ctx = new AppContext(config);
            new SwingWorker<Void, String>() {
                private final long inicio = System.currentTimeMillis();

                @Override
                protected Void doInBackground() throws InterruptedException {
                    publish("Preparando banco de dados...");
                    ctx.inicializar();
                    publish("Carregando interface...");
                    long restante = 1500 - (System.currentTimeMillis() - inicio);
                    if (restante > 0) {
                        Thread.sleep(restante); // garante que a splash seja visível
                    }
                    return null;
                }

                @Override
                protected void process(java.util.List<String> etapas) {
                    splash.setStatus(etapas.get(etapas.size() - 1));
                }

                @Override
                protected void done() {
                    splash.dispose();
                    try {
                        get();
                        new Navegador(ctx).mostrarLogin();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    } catch (ExecutionException e) {
                        log.error("Falha na inicialização", e.getCause());
                        JOptionPane.showMessageDialog(null,
                                "Não foi possível iniciar a aplicação:\n" + e.getCause().getMessage(),
                                "Erro", JOptionPane.ERROR_MESSAGE);
                        System.exit(1);
                    }
                }
            }.execute();
        });
    }
}
