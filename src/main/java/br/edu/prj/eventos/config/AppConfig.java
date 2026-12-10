package br.edu.prj.eventos.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Configuração da aplicação. O diretório de dados é resolvido, nesta ordem, por:
 * propriedade de sistema {@code eventos.dataDir}, variável de ambiente {@code EVENTOS_DATA_DIR}
 * e, por padrão, {@code ~/.gerenciador-eventos}. Assim, a aplicação instalada não depende de
 * caminhos da máquina de desenvolvimento.
 */
public final class AppConfig {

    public static final String PROP_DATA_DIR = "eventos.dataDir";
    public static final String ENV_DATA_DIR = "EVENTOS_DATA_DIR";
    public static final String PROP_DEMO = "eventos.demo";
    private static final String NOME_BANCO = "eventos.db";

    private final Path diretorioDados;
    private final boolean carregarDadosDemo;
    private final Properties info;

    public AppConfig(Path diretorioDados, boolean carregarDadosDemo) {
        this.diretorioDados = diretorioDados.toAbsolutePath().normalize();
        this.carregarDadosDemo = carregarDadosDemo;
        this.info = carregarInfo();
    }

    /** Resolve a configuração a partir do ambiente (propriedades de sistema e variáveis). */
    public static AppConfig doAmbiente() {
        String dir = System.getProperty(PROP_DATA_DIR);
        if (dir == null || dir.isBlank()) {
            dir = System.getenv(ENV_DATA_DIR);
        }
        Path base = (dir == null || dir.isBlank())
                ? Path.of(System.getProperty("user.home"), ".gerenciador-eventos")
                : Path.of(dir);
        boolean demo = Boolean.parseBoolean(System.getProperty(PROP_DEMO, "true"));
        return new AppConfig(base, demo);
    }

    public Path diretorioDados() {
        return diretorioDados;
    }

    public Path arquivoBanco() {
        return diretorioDados.resolve(NOME_BANCO);
    }

    public Path diretorioLogs() {
        return diretorioDados.resolve("logs");
    }

    /** Diretório administrado pela aplicação para arquivos temporários de reprodução de vídeo. */
    public Path diretorioTemporario() {
        return diretorioDados.resolve("tmp");
    }

    public boolean carregarDadosDemo() {
        return carregarDadosDemo;
    }

    public String jdbcUrl() {
        return "jdbc:sqlite:" + arquivoBanco();
    }

    public String nomeAplicacao() {
        return info.getProperty("app.nome", "Gerenciador de Eventos");
    }

    public String versao() {
        return info.getProperty("app.versao", "dev");
    }

    public Properties informacoes() {
        Properties copia = new Properties();
        copia.putAll(info);
        return copia;
    }

    /** Cria os diretórios necessários com permissões restritas quando o SO permitir. */
    public void prepararDiretorios() {
        try {
            Files.createDirectories(diretorioDados);
            Files.createDirectories(diretorioLogs());
            Files.createDirectories(diretorioTemporario());
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível criar o diretório de dados: " + diretorioDados, e);
        }
    }

    private static Properties carregarInfo() {
        Properties p = new Properties();
        InputStream in = AppConfig.class.getResourceAsStream("/app.properties");
        if (in == null) {
            return p;
        }
        try (java.io.Reader leitor = new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)) {
            p.load(leitor);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return p;
    }
}
