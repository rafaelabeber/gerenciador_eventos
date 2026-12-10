package br.edu.prj.eventos.repository.jdbc;

import br.edu.prj.eventos.domain.Evento;
import br.edu.prj.eventos.domain.FiltroEvento;
import br.edu.prj.eventos.repository.EventoRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Implementação JDBC/SQLite de {@link EventoRepository}. Datas são gravadas em ISO-8601 (yyyy-MM-dd). */
public final class JdbcEventoRepository implements EventoRepository {

    private static final String SELECT_BASE =
            "SELECT e.id, e.nome, e.data, e.local, e.descricao, e.autor_id, u.nome AS autor_nome, "
                    + "e.criado_em, e.atualizado_em FROM evento e JOIN usuario u ON u.id = e.autor_id";

    private final Database db;

    public JdbcEventoRepository(Database db) {
        this.db = db;
    }

    @Override
    public Evento salvar(Evento e) {
        long id = e.id() == null ? inserir(e) : atualizar(e);
        return buscarPorId(id).orElseThrow();
    }

    private long inserir(Evento e) {
        String sql = "INSERT INTO evento (nome, data, local, descricao, autor_id) VALUES (?, ?, ?, ?, ?)";
        return db.executar(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, e.nome());
                ps.setString(2, e.data().toString());
                ps.setString(3, e.local());
                ps.setString(4, e.descricao());
                ps.setLong(5, e.autorId());
                ps.executeUpdate();
                return JdbcUtil.idGerado(ps);
            }
        });
    }

    private long atualizar(Evento e) {
        String sql = "UPDATE evento SET nome = ?, data = ?, local = ?, descricao = ?, "
                + "atualizado_em = strftime('%Y-%m-%dT%H:%M:%S', 'now', 'localtime') WHERE id = ?";
        db.executar(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, e.nome());
                ps.setString(2, e.data().toString());
                ps.setString(3, e.local());
                ps.setString(4, e.descricao());
                ps.setLong(5, e.id());
                return ps.executeUpdate();
            }
        });
        return e.id();
    }

    @Override
    public Optional<Evento> buscarPorId(long id) {
        List<Evento> r = listar(SELECT_BASE + " WHERE e.id = ?", List.of(id));
        return r.isEmpty() ? Optional.empty() : Optional.of(r.get(0));
    }

    @Override
    public List<Evento> listarPorAutor(long autorId, FiltroEvento filtro) {
        StringBuilder sql = new StringBuilder(SELECT_BASE + " WHERE e.autor_id = ?");
        List<Object> params = new ArrayList<>(List.of(autorId));
        aplicarFiltro(sql, params, filtro);
        return listar(sql.toString(), params);
    }

    @Override
    public List<Evento> listarCompartilhadosCom(long visualizadorId, FiltroEvento filtro) {
        StringBuilder sql = new StringBuilder(SELECT_BASE
                + " JOIN compartilhamento c ON c.evento_id = e.id WHERE c.visualizador_id = ?");
        List<Object> params = new ArrayList<>(List.of(visualizadorId));
        aplicarFiltro(sql, params, filtro);
        return listar(sql.toString(), params);
    }

    private static void aplicarFiltro(StringBuilder sql, List<Object> params, FiltroEvento filtro) {
        FiltroEvento f = filtro == null ? FiltroEvento.vazio() : filtro;
        if (JdbcUtil.temTexto(f.nome())) {
            sql.append(" AND e.nome LIKE ? ESCAPE '\\'");
            params.add(JdbcUtil.padraoContem(f.nome()));
        }
        if (JdbcUtil.temTexto(f.local())) {
            sql.append(" AND e.local LIKE ? ESCAPE '\\'");
            params.add(JdbcUtil.padraoContem(f.local()));
        }
        if (JdbcUtil.temTexto(f.autor())) {
            sql.append(" AND (u.nome LIKE ? ESCAPE '\\' OR u.login LIKE ? ESCAPE '\\')");
            String padrao = JdbcUtil.padraoContem(f.autor());
            params.add(padrao);
            params.add(padrao);
        }
        if (f.dataInicio() != null) {
            sql.append(" AND e.data >= ?");
            params.add(f.dataInicio().toString());
        }
        if (f.dataFim() != null) {
            sql.append(" AND e.data <= ?");
            params.add(f.dataFim().toString());
        }
        sql.append(" ORDER BY e.data DESC, e.nome COLLATE NOCASE");
    }

    @Override
    public long contarPorAutor(long autorId) {
        return db.executar(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM evento WHERE autor_id = ?")) {
                ps.setLong(1, autorId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getLong(1) : 0L;
                }
            }
        });
    }

    @Override
    public boolean excluir(long id) {
        return db.executar(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM evento WHERE id = ?")) {
                ps.setLong(1, id);
                return ps.executeUpdate() > 0;
            }
        });
    }

    private List<Evento> listar(String sql, List<Object> params) {
        return db.executar(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                JdbcUtil.vincular(ps, params);
                try (ResultSet rs = ps.executeQuery()) {
                    List<Evento> lista = new ArrayList<>();
                    while (rs.next()) {
                        lista.add(mapear(rs));
                    }
                    return lista;
                }
            }
        });
    }

    private static Evento mapear(ResultSet rs) throws SQLException {
        return new Evento(
                rs.getLong("id"),
                rs.getString("nome"),
                LocalDate.parse(rs.getString("data")),
                rs.getString("local"),
                rs.getString("descricao"),
                rs.getLong("autor_id"),
                rs.getString("autor_nome"),
                JdbcUtil.dataHora(rs, "criado_em"),
                JdbcUtil.dataHora(rs, "atualizado_em"));
    }
}
