package dao;

import conexion.ConexionBD;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import modelo.UsuarioModelo;

public class UsuarioDAO {

    /**
     * Valida usuario y contraseña contra la tabla usuarios.
     * La contraseña se guarda como SHA-256, por eso se compara con SHA2(?, 256).
     *
     * @return el usuario si las credenciales son correctas, o null si no lo son.
     */
    public UsuarioModelo autenticar(String usuario, String contrasenia) throws SQLException {
        String sql = "SELECT id, usuario, nombre, rol FROM usuarios "
                   + "WHERE usuario = ? AND contrasenia = SHA2(?, 256) AND activo = 1";

        Connection con = ConexionBD.getConnection();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, usuario);
            ps.setString(2, contrasenia);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new UsuarioModelo(
                            rs.getInt("id"),
                            rs.getString("usuario"),
                            rs.getString("nombre"),
                            rs.getString("rol"));
                }
            }
        }
        return null;
    }

    /** SELECT: todos los usuarios (nunca devuelve la contraseña). */
    public List<UsuarioModelo> listar() throws SQLException {
        String sql = "SELECT id, usuario, nombre, rol, activo FROM usuarios ORDER BY usuario";

        List<UsuarioModelo> lista = new ArrayList<>();
        Connection con = ConexionBD.getConnection();
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new UsuarioModelo(
                        rs.getInt("id"),
                        rs.getString("usuario"),
                        rs.getString("nombre"),
                        rs.getString("rol"),
                        rs.getBoolean("activo")));
            }
        }
        return lista;
    }

    /**
     * INSERT: crea un usuario. La contraseña se guarda cifrada con SHA-256.
     * Lanza SQLIntegrityConstraintViolationException si el nombre de usuario ya existe.
     */
    public boolean insertar(UsuarioModelo u, String contrasenia) throws SQLException {
        String sql = "INSERT INTO usuarios (usuario, contrasenia, nombre, rol, activo) "
                   + "VALUES (?, SHA2(?, 256), ?, ?, ?)";

        Connection con = ConexionBD.getConnection();
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getUsuario());
            ps.setString(2, contrasenia);
            ps.setString(3, u.getNombre());
            ps.setString(4, u.getRol());
            ps.setBoolean(5, u.isActivo());

            boolean ok = ps.executeUpdate() > 0;
            if (ok) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        u.setId(keys.getInt(1));
                    }
                }
            }
            return ok;
        }
    }

    /**
     * UPDATE: modifica un usuario. Si nuevaContrasenia viene vacía o null,
     * la contraseña actual no se toca.
     */
    public boolean actualizar(UsuarioModelo u, String nuevaContrasenia) throws SQLException {
        boolean cambiaClave = nuevaContrasenia != null && !nuevaContrasenia.isEmpty();
        String sql = cambiaClave
                ? "UPDATE usuarios SET usuario = ?, nombre = ?, rol = ?, activo = ?, contrasenia = SHA2(?, 256) WHERE id = ?"
                : "UPDATE usuarios SET usuario = ?, nombre = ?, rol = ?, activo = ? WHERE id = ?";

        Connection con = ConexionBD.getConnection();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, u.getUsuario());
            ps.setString(2, u.getNombre());
            ps.setString(3, u.getRol());
            ps.setBoolean(4, u.isActivo());
            if (cambiaClave) {
                ps.setString(5, nuevaContrasenia);
                ps.setInt(6, u.getId());
            } else {
                ps.setInt(5, u.getId());
            }
            return ps.executeUpdate() > 0;
        }
    }

    /** DELETE: elimina un usuario. */
    public boolean eliminar(int id) throws SQLException {
        String sql = "DELETE FROM usuarios WHERE id = ?";

        Connection con = ConexionBD.getConnection();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Indica si este usuario es el único ADMIN activo. Sirve para no dejar el
     * sistema sin nadie que pueda entrar a administrarlo.
     */
    public boolean esUltimoAdminActivo(int id) throws SQLException {
        String sql = "SELECT "
                   + "(SELECT COUNT(*) FROM usuarios WHERE id = ? AND rol = 'ADMIN' AND activo = 1) AS es_admin, "
                   + "(SELECT COUNT(*) FROM usuarios WHERE id <> ? AND rol = 'ADMIN' AND activo = 1) AS otros";

        Connection con = ConexionBD.getConnection();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setInt(2, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt("es_admin") == 1 && rs.getInt("otros") == 0;
            }
        }
    }
}
