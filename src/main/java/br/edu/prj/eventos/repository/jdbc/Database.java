package br.edu.prj.eventos.repository.jdbc;

import br.edu.prj.eventos.repository.DataAccessException;
import br.edu.prj.eventos.repository.TransactionManager;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Ponto único de acesso ao SQLite. Fornece conexões configuradas (chaves estrangeiras ativas)
 * e controle de transação por thread: dentro de {@link #emTransacao(Supplier)} todos os
 * repositórios compartilham a mesma conexão.
 */
public final class Database implements TransactionManager {

    private static final Logger LOG = LoggerFactory.getLogger(Database.class);

    private final String url;
    private final ThreadLocal<Connection> conexaoTransacao = new ThreadLocal<>();

    public Database(String url) {
        this.url = url;
    }

    /** Executa {@code schema.sql} (idempotente). */
    public void inicializarEsquema() {
        String script = lerRecurso("/db/schema.sql");
        executar(conn -> {
            try (Statement st = conn.createStatement()) {
                for (String comando : script.split(";")) {
                    String sql = removerComentarios(comando).trim();
                    if (!sql.isEmpty()) {
                        st.execute(sql);
                    }
                }
            }
            return null;
        });
        LOG.info("Esquema do banco verificado em {}", url);
    }

    /**
     * Executa um trabalho com uma conexão. Se houver transação ativa na thread, reutiliza
     * a conexão dela; caso contrário, abre e fecha uma conexão própria.
     */
    public <T> T executar(SqlFunction<Connection, T> trabalho) {
        Connection emTx = conexaoTransacao.get();
        try {
            if (emTx != null) {
                return trabalho.aplicar(emTx);
            }
            try (Connection conn = abrirConexao()) {
                return trabalho.aplicar(conn);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Erro de acesso ao banco de dados: " + e.getMessage(), e);
        }
    }

    @Override
    public <T> T emTransacao(Supplier<T> trabalho) {
        if (conexaoTransacao.get() != null) {
            return trabalho.get(); // transação aninhada: participa da externa
        }
        try (Connection conn = abrirConexao()) {
            conn.setAutoCommit(false);
            conexaoTransacao.set(conn);
            try {
                T resultado = trabalho.get();
                conn.commit();
                return resultado;
            } catch (RuntimeException | Error e) {
                conn.rollback();
                throw e;
            } finally {
                conexaoTransacao.remove();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Erro ao controlar transação: " + e.getMessage(), e);
        }
    }

    private Connection abrirConexao() throws SQLException {
        Connection conn = DriverManager.getConnection(url);
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
            st.execute("PRAGMA busy_timeout = 5000");
        }
        return conn;
    }

    private static String removerComentarios(String sql) {
        StringBuilder sb = new StringBuilder();
        for (String linha : sql.split("\\R")) {
            String l = linha.strip();
            if (!l.startsWith("--")) {
                sb.append(linha).append('\n');
            }
        }
        return sb.toString();
    }

    private static String lerRecurso(String caminho) {
        try (InputStream in = Database.class.getResourceAsStream(caminho)) {
            if (in == null) {
                throw new IllegalStateException("Recurso não encontrado: " + caminho);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao ler " + caminho, e);
        }
    }

    /** Função que pode lançar {@link SQLException}. */
    @FunctionalInterface
    public interface SqlFunction<A, R> {
        R aplicar(A arg) throws SQLException;
    }
}
