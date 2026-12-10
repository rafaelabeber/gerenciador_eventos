package br.edu.prj.eventos.repository.jdbc;

import br.edu.prj.eventos.domain.Midia;
import br.edu.prj.eventos.domain.TipoMidia;
import br.edu.prj.eventos.repository.MidiaRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Implementação JDBC/SQLite de {@link MidiaRepository}. Conteúdo e miniatura ficam em colunas BLOB. */
public final class JdbcMidiaRepository implements MidiaRepository {

    private static final String COLUNAS =
            "id, evento_id, tipo, nome_arquivo, mime_type, tamanho_bytes, criado_em";

    private final Database db;

    public JdbcMidiaRepository(Database db) {
        this.db = db;
    }

    @Override
    public Midia inserir(Midia m, byte[] conteudo, byte[] miniatura) {
        String sql = "INSERT INTO midia (evento_id, tipo, nome_arquivo, mime_type, tamanho_bytes, conteudo, miniatura) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        long id = db.executar(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, m.eventoId());
                ps.setString(2, m.tipo().name());
                ps.setString(3, m.nomeArquivo());
                ps.setString(4, m.mimeType());
                ps.setLong(5, conteudo.length);
                ps.setBytes(6, conteudo);
                ps.setBytes(7, miniatura);
                ps.executeUpdate();
                return JdbcUtil.idGerado(ps);
            }
        });
        return buscarPorId(id).orElseThrow();
    }

    @Override
    public Optional<Midia> buscarPorId(long id) {
        List<Midia> r = listar("SELECT " + COLUNAS + " FROM midia WHERE id = ?", id);
        return r.isEmpty() ? Optional.empty() : Optional.of(r.get(0));
    }

    @Override
    public List<Midia> listarPorEvento(long eventoId) {
        return listar("SELECT " + COLUNAS + " FROM midia WHERE evento_id = ? ORDER BY tipo, id", eventoId);
    }

    @Override
    public Optional<byte[]> buscarConteudo(long id) {
        return buscarBlob("SELECT conteudo FROM midia WHERE id = ?", id);
    }

    @Override
    public Optional<byte[]> buscarMiniatura(long id) {
        return buscarBlob("SELECT miniatura FROM midia WHERE id = ?", id);
    }

    @Override
    public boolean excluir(long id) {
        return db.executar(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM midia WHERE id = ?")) {
                ps.setLong(1, id);
                return ps.executeUpdate() > 0;
            }
        });
    }

    private Optional<byte[]> buscarBlob(String sql, long id) {
        return db.executar(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.ofNullable(rs.getBytes(1)) : Optional.empty();
                }
            }
        });
    }

    private List<Midia> listar(String sql, long param) {
        return db.executar(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, param);
                try (ResultSet rs = ps.executeQuery()) {
                    List<Midia> lista = new ArrayList<>();
                    while (rs.next()) {
                        lista.add(mapear(rs));
                    }
                    return lista;
                }
            }
        });
    }

    private static Midia mapear(ResultSet rs) throws SQLException {
        return new Midia(
                rs.getLong("id"),
                rs.getLong("evento_id"),
                TipoMidia.valueOf(rs.getString("tipo")),
                rs.getString("nome_arquivo"),
                rs.getString("mime_type"),
                rs.getLong("tamanho_bytes"),
                JdbcUtil.dataHora(rs, "criado_em"));
    }
}
