package br.edu.prj.eventos.repository.jdbc;

import br.edu.prj.eventos.domain.Compartilhamento;
import br.edu.prj.eventos.repository.CompartilhamentoRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Implementação JDBC/SQLite de {@link CompartilhamentoRepository}. */
public final class JdbcCompartilhamentoRepository implements CompartilhamentoRepository {

    private static final String SELECT_BASE =
            "SELECT c.id, c.evento_id, c.visualizador_id, u.nome, u.login, c.criado_em "
                    + "FROM compartilhamento c JOIN usuario u ON u.id = c.visualizador_id";

    private final Database db;

    public JdbcCompartilhamentoRepository(Database db) {
        this.db = db;
    }

    @Override
    public Compartilhamento inserir(long eventoId, long visualizadorId) {
        long id = db.executar(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO compartilhamento (evento_id, visualizador_id) VALUES (?, ?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, eventoId);
                ps.setLong(2, visualizadorId);
                ps.executeUpdate();
                return JdbcUtil.idGerado(ps);
            }
        });
        return listar(SELECT_BASE + " WHERE c.id = ?", id).get(0);
    }

    @Override
    public boolean existe(long eventoId, long visualizadorId) {
        return db.executar(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT 1 FROM compartilhamento WHERE evento_id = ? AND visualizador_id = ?")) {
                ps.setLong(1, eventoId);
                ps.setLong(2, visualizadorId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next();
                }
            }
        });
    }

    @Override
    public List<Compartilhamento> listarPorEvento(long eventoId) {
        return listar(SELECT_BASE + " WHERE c.evento_id = ? ORDER BY u.nome COLLATE NOCASE", eventoId);
    }

    @Override
    public boolean remover(long eventoId, long visualizadorId) {
        return db.executar(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM compartilhamento WHERE evento_id = ? AND visualizador_id = ?")) {
                ps.setLong(1, eventoId);
                ps.setLong(2, visualizadorId);
                return ps.executeUpdate() > 0;
            }
        });
    }

    @Override
    public long contarPorVisualizador(long visualizadorId) {
        return db.executar(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COUNT(*) FROM compartilhamento WHERE visualizador_id = ?")) {
                ps.setLong(1, visualizadorId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getLong(1) : 0L;
                }
            }
        });
    }

    private List<Compartilhamento> listar(String sql, long param) {
        return db.executar(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, param);
                try (ResultSet rs = ps.executeQuery()) {
                    List<Compartilhamento> lista = new ArrayList<>();
                    while (rs.next()) {
                        lista.add(mapear(rs));
                    }
                    return lista;
                }
            }
        });
    }

    private static Compartilhamento mapear(ResultSet rs) throws SQLException {
        return new Compartilhamento(
                rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getString(4), rs.getString(5),
                JdbcUtil.dataHora(rs, "criado_em"));
    }
}
