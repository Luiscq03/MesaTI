package dao;

import conexion.ConexionBD;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import modelo.TecnicoModelo;

public class TecnicoDAO {

    private static final String COLUMNAS = "id, nombre, especialidad, activo";

    /** SELECT: todos los técnicos ordenados por nombre. */
    public List<TecnicoModelo> listar() throws SQLException {
        return consultar("SELECT " + COLUMNAS + " FROM tecnicos ORDER BY nombre");
    }

    /** SELECT: solo los técnicos activos (los que se pueden asignar). */
    public List<TecnicoModelo> listarActivos() throws SQLException {
        return consultar("SELECT " + COLUMNAS + " FROM tecnicos WHERE activo = 1 ORDER BY nombre");
    }

    /** INSERT: registra un técnico y deja el id generado en el objeto. */
    public boolean insertar(TecnicoModelo t) throws SQLException {
        String sql = "INSERT INTO tecnicos (nombre, especialidad, activo) VALUES (?, ?, ?)";

        Connection con = ConexionBD.getConnection();
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, t.getNombre());
            ps.setString(2, t.getEspecialidad());
            ps.setBoolean(3, t.isActivo());

            boolean ok = ps.executeUpdate() > 0;
            if (ok) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        t.setId(keys.getInt(1));
                    }
                }
            }
            return ok;
        }
    }

    /** UPDATE: modifica nombre, especialidad y estado activo. */
    public boolean actualizar(TecnicoModelo t) throws SQLException {
        String sql = "UPDATE tecnicos SET nombre = ?, especialidad = ?, activo = ? WHERE id = ?";

        Connection con = ConexionBD.getConnection();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, t.getNombre());
            ps.setString(2, t.getEspecialidad());
            ps.setBoolean(3, t.isActivo());
            ps.setInt(4, t.getId());
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * DELETE: elimina un técnico.
     * Lanza SQLIntegrityConstraintViolationException si tiene incidentes asignados.
     */
    public boolean eliminar(int id) throws SQLException {
        String sql = "DELETE FROM tecnicos WHERE id = ?";

        Connection con = ConexionBD.getConnection();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private List<TecnicoModelo> consultar(String sql) throws SQLException {
        List<TecnicoModelo> lista = new ArrayList<>();
        Connection con = ConexionBD.getConnection();
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new TecnicoModelo(
                        rs.getInt("id"),
                        rs.getString("nombre"),
                        rs.getString("especialidad"),
                        rs.getBoolean("activo")));
            }
        }
        return lista;
    }
}
