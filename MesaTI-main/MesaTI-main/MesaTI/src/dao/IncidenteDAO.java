package dao;

import conexion.ConexionBD;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import modelo.IncidenteModelo;

public class IncidenteDAO {

    private static final String COLUMNAS =
            "id, titulo, categoria, descripcion, estado, fecha_registro, id_usuario, id_tecnico";

    /** INSERT: guarda un incidente nuevo y deja el id generado en el objeto. */
    public boolean insertar(IncidenteModelo inc) throws SQLException {
        String sql = "INSERT INTO incidentes (titulo, categoria, descripcion, estado, id_usuario, id_tecnico) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";

        Connection con = ConexionBD.getConnection();
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, inc.getTitulo());
            ps.setString(2, inc.getCategoria());
            ps.setString(3, inc.getDescripcion());
            ps.setString(4, inc.getEstado());
            setIntOrNull(ps, 5, inc.getIdUsuario());
            setIntOrNull(ps, 6, inc.getIdTecnico());

            boolean ok = ps.executeUpdate() > 0;
            if (ok) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        inc.setId(keys.getInt(1));
                    }
                }
            }
            return ok;
        }
    }

    /** SELECT: todos los incidentes, del más reciente al más antiguo. */
    public List<IncidenteModelo> listar() throws SQLException {
        String sql = "SELECT " + COLUMNAS + " FROM incidentes ORDER BY fecha_registro DESC, id DESC";

        List<IncidenteModelo> lista = new ArrayList<>();
        Connection con = ConexionBD.getConnection();
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
        }
        return lista;
    }

    /** SELECT filtrado por estado (Abierto, En proceso, Cerrado). */
    public List<IncidenteModelo> listarPorEstado(String estado) throws SQLException {
        String sql = "SELECT " + COLUMNAS + " FROM incidentes WHERE estado = ? "
                   + "ORDER BY fecha_registro DESC, id DESC";

        List<IncidenteModelo> lista = new ArrayList<>();
        Connection con = ConexionBD.getConnection();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, estado);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        }
        return lista;
    }

    /** SELECT por id. Devuelve null si no existe. */
    public IncidenteModelo buscarPorId(int id) throws SQLException {
        String sql = "SELECT " + COLUMNAS + " FROM incidentes WHERE id = ?";

        Connection con = ConexionBD.getConnection();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        }
    }

    /** UPDATE: cambia el estado de un incidente. */
    public boolean actualizarEstado(int id, String nuevoEstado) throws SQLException {
        String sql = "UPDATE incidentes SET estado = ? WHERE id = ?";

        Connection con = ConexionBD.getConnection();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, nuevoEstado);
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        }
    }

    /** UPDATE: asigna un técnico a un incidente (idTecnico = null lo deja sin asignar). */
    public boolean asignarTecnico(int idIncidente, Integer idTecnico) throws SQLException {
        String sql = "UPDATE incidentes SET id_tecnico = ? WHERE id = ?";

        Connection con = ConexionBD.getConnection();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            setIntOrNull(ps, 1, idTecnico);
            ps.setInt(2, idIncidente);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Cantidad de incidentes por estado (incluye los estados con 0).
     * Es lo que muestran los contadores del Menú.
     */
    public Map<String, Integer> contarPorEstado() throws SQLException {
        Map<String, Integer> resultado = new LinkedHashMap<>();
        for (String e : IncidenteModelo.ESTADOS) {
            resultado.put(e, 0);
        }

        String sql = "SELECT estado, COUNT(*) AS total FROM incidentes GROUP BY estado";
        Connection con = ConexionBD.getConnection();
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                resultado.put(rs.getString("estado"), rs.getInt("total"));
            }
        }
        return resultado;
    }

    /** Cuenta los incidentes en estado "Abierto" (para el letrero del Menú). */
    public int contarAbiertos() throws SQLException {
        String sql = "SELECT COUNT(*) FROM incidentes WHERE estado = 'Abierto'";

        Connection con = ConexionBD.getConnection();
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    // ---------- utilidades privadas ----------

    private IncidenteModelo mapear(ResultSet rs) throws SQLException {
        IncidenteModelo inc = new IncidenteModelo();
        inc.setId(rs.getInt("id"));
        inc.setTitulo(rs.getString("titulo"));
        inc.setCategoria(rs.getString("categoria"));
        inc.setDescripcion(rs.getString("descripcion"));
        inc.setEstado(rs.getString("estado"));
        inc.setFechaRegistro(rs.getTimestamp("fecha_registro"));

        int idUsuario = rs.getInt("id_usuario");
        inc.setIdUsuario(rs.wasNull() ? null : idUsuario);
        int idTecnico = rs.getInt("id_tecnico");
        inc.setIdTecnico(rs.wasNull() ? null : idTecnico);
        return inc;
    }

    private void setIntOrNull(PreparedStatement ps, int index, Integer valor) throws SQLException {
        if (valor == null) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setInt(index, valor);
        }
    }
}
