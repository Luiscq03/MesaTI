package dao;

import conexion.ConexionBD;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import modelo.IncidenteModelo;

/** Consultas de solo lectura que usa la ventana de reportes. */
public class ReporteDAO {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    /** Cantidad de incidentes por categoría (incluye las categorías con 0). */
    public Map<String, Integer> contarPorCategoria() throws SQLException {
        Map<String, Integer> resultado = new LinkedHashMap<>();
        for (String c : IncidenteModelo.CATEGORIAS) {
            resultado.put(c, 0);
        }

        String sql = "SELECT categoria, COUNT(*) AS total FROM incidentes GROUP BY categoria";
        Connection con = ConexionBD.getConnection();
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                resultado.put(rs.getString("categoria"), rs.getInt("total"));
            }
        }
        return resultado;
    }

    /**
     * Filas para la tabla del reporte:
     * { id, título, categoría, estado, fecha (texto), técnico }.
     * Si estado o categoria es null, ese filtro no se aplica.
     */
    public List<Object[]> listar(String estado, String categoria) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT i.id, i.titulo, i.categoria, i.estado, i.fecha_registro, "
              + "COALESCE(t.nombre, '(sin asignar)') AS tecnico "
              + "FROM incidentes i LEFT JOIN tecnicos t ON t.id = i.id_tecnico WHERE 1 = 1");
        List<String> parametros = new ArrayList<>();

        if (estado != null) {
            sql.append(" AND i.estado = ?");
            parametros.add(estado);
        }
        if (categoria != null) {
            sql.append(" AND i.categoria = ?");
            parametros.add(categoria);
        }
        sql.append(" ORDER BY i.fecha_registro DESC, i.id DESC");

        List<Object[]> filas = new ArrayList<>();
        Connection con = ConexionBD.getConnection();
        try (PreparedStatement ps = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < parametros.size(); i++) {
                ps.setString(i + 1, parametros.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("fecha_registro");
                    filas.add(new Object[]{
                        rs.getInt("id"),
                        rs.getString("titulo"),
                        rs.getString("categoria"),
                        rs.getString("estado"),
                        ts == null ? "" : ts.toLocalDateTime().format(FORMATO_FECHA),
                        rs.getString("tecnico")
                    });
                }
            }
        }
        return filas;
    }
}
