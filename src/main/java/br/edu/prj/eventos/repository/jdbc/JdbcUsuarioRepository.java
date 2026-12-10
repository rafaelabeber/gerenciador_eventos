package br.edu.prj.eventos.repository.jdbc;

import br.edu.prj.eventos.domain.FiltroUsuario;
import br.edu.prj.eventos.domain.Perfil;
import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.repository.UsuarioRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Implementação JDBC/SQLite de {@link UsuarioRepository}. */
public final class JdbcUsuarioRepository implements UsuarioRepository {

    private static final String COLUNAS = "id, nome, login, senha_hash, perfil, ativo, criado_em";

    private final Database db;

    public JdbcUsuarioRepository(Database db) {
        this.db = db;
    }

    @Override
    public Usuario salvar(Usuario u) {
        return u.id() == null ? inserir(u) : atualizar(u);
    }

    private Usuario inserir(Usuario u) {
        String sql = "INSERT INTO usuario (nome, login, senha_hash, perfil, ativo) VALUES (?, ?, ?, ?, ?)";
        long id = db.executar(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, u.nome());
                ps.setString(2, u.login());
                ps.setString(3, u.senhaHash());
                ps.setString(4, u.perfil().name());
                ps.setInt(5, u.ativo() ? 1 : 0);
                ps.executeUpdate();
                return JdbcUtil.idGerado(ps);
            }
        });
        return buscarPorId(id).orElseThrow();
    }

    private Usuario atualizar(Usuario u) {
        String sql = "UPDATE usuario SET nome = ?, login = ?, senha_hash = ?, perfil = ?, ativo = ? WHERE id = ?";
        db.executar(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, u.nome());
                ps.setString(2, u.login());
                ps.setString(3, u.senhaHash());
                ps.setString(4, u.perfil().name());
                ps.setInt(5, u.ativo() ? 1 : 0);
                ps.setLong(6, u.id());
                return ps.executeUpdate();
            }
        });
        return buscarPorId(u.id()).orElseThrow();
    }

    @Override
    public Optional<Usuario> buscarPorId(long id) {
        return buscarUm("SELECT " + COLUNAS + " FROM usuario WHERE id = ?", id);
    }

    @Override
    public Optional<Usuario> buscarPorLogin(String login) {
        return buscarUm("SELECT " + COLUNAS + " FROM usuario WHERE login = ? COLLATE NOCASE", login.trim());
    }

    @Override
    public List<Usuario> listar(FiltroUsuario filtro) {
        FiltroUsuario f = filtro == null ? FiltroUsuario.vazio() : filtro;
        StringBuilder sql = new StringBuilder("SELECT " + COLUNAS + " FROM usuario WHERE 1 = 1");
        List<Object> params = new ArrayList<>();
        if (JdbcUtil.temTexto(f.nome())) {
            sql.append(" AND nome LIKE ? ESCAPE '\\'");
            params.add(JdbcUtil.padraoContem(f.nome()));
        }
        if (JdbcUtil.temTexto(f.login())) {
            sql.append(" AND login LIKE ? ESCAPE '\\'");
            params.add(JdbcUtil.padraoContem(f.login()));
        }
        if (f.perfil() != null) {
            sql.append(" AND perfil = ?");
            params.add(f.perfil().name());
        }
        sql.append(" ORDER BY nome COLLATE NOCASE");
        return listar(sql.toString(), params);
    }

    @Override
    public List<Usuario> listarAtivosPorPerfil(Perfil perfil) {
        return listar("SELECT " + COLUNAS + " FROM usuario WHERE perfil = ? AND ativo = 1 ORDER BY nome COLLATE NOCASE",
                List.of(perfil.name()));
    }

    @Override
    public long contar() {
        return contar("SELECT COUNT(*) FROM usuario", List.of());
    }

    @Override
    public long contarAdministradoresAtivos() {
        return contar("SELECT COUNT(*) FROM usuario WHERE perfil = ? AND ativo = 1",
                List.of(Perfil.ADMINISTRADOR.name()));
    }

    @Override
    public boolean excluir(long id) {
        return db.executar(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM usuario WHERE id = ?")) {
                ps.setLong(1, id);
                return ps.executeUpdate() > 0;
            }
        });
    }

    private Optional<Usuario> buscarUm(String sql, Object parametro) {
        List<Usuario> r = listar(sql, List.of(parametro));
        return r.isEmpty() ? Optional.empty() : Optional.of(r.get(0));
    }

    private List<Usuario> listar(String sql, List<Object> params) {
        return db.executar(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                JdbcUtil.vincular(ps, params);
                try (ResultSet rs = ps.executeQuery()) {
                    List<Usuario> lista = new ArrayList<>();
                    while (rs.next()) {
                        lista.add(mapear(rs));
                    }
                    return lista;
                }
            }
        });
    }

    private long contar(String sql, List<Object> params) {
        return db.executar(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                JdbcUtil.vincular(ps, params);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getLong(1) : 0L;
                }
            }
        });
    }

    private static Usuario mapear(ResultSet rs) throws SQLException {
        return new Usuario(
                rs.getLong("id"),
                rs.getString("nome"),
                rs.getString("login"),
                rs.getString("senha_hash"),
                Perfil.valueOf(rs.getString("perfil")),
                rs.getInt("ativo") == 1,
                JdbcUtil.dataHora(rs, "criado_em"));
    }
}
