package br.edu.prj.eventos.repository.jdbc;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

/** Utilitários comuns aos repositórios JDBC. Todas as consultas usam parâmetros (sem concatenação de entrada). */
final class JdbcUtil {

    private JdbcUtil() {
    }

    static boolean temTexto(String s) {
        return s != null && !s.isBlank();
    }

    /** Monta o padrão para {@code LIKE ? ESCAPE '\'}, escapando curingas digitados pelo usuário. */
    static String padraoContem(String texto) {
        String escapado = texto.trim()
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escapado + "%";
    }

    static void vincular(PreparedStatement ps, List<Object> parametros) throws SQLException {
        for (int i = 0; i < parametros.size(); i++) {
            ps.setObject(i + 1, parametros.get(i));
        }
    }

    static LocalDateTime dataHora(ResultSet rs, String coluna) throws SQLException {
        String valor = rs.getString(coluna);
        return valor == null ? null : LocalDateTime.parse(valor.replace(' ', 'T'));
    }

    static long idGerado(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.getGeneratedKeys()) {
            if (!rs.next()) {
                throw new SQLException("Nenhum id gerado");
            }
            return rs.getLong(1);
        }
    }
}
