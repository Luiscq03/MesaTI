package conexion;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Conexión única (Singleton) a la base de datos MesaTi.
 * Se movió al paquete "conexion" porque las clases que están en un paquete
 * con nombre (dao, Incidente, Ver_Inci...) no pueden importar clases del
 * paquete por defecto.
 */
public class ConexionBD {

    private static final String USERNAME = "root";
    private static final String PASSWORD = "root";
    private static final String CONN_STRING = "jdbc:mysql://localhost:3306/MesaTi";

    private static Connection conn = null;

    private ConexionBD() {
    }

    /**
     * Devuelve la conexión activa; si no existe o se cerró, crea una nueva.
     * @throws SQLException si no se puede conectar (MySQL apagado, credenciales
     *                      incorrectas o falta el driver en Libraries).
     */
    public static Connection getConnection() throws SQLException {
        try {
            if (conn == null || conn.isClosed() || !conn.isValid(2)) {
                Class.forName("com.mysql.cj.jdbc.Driver");
                conn = DriverManager.getConnection(CONN_STRING, USERNAME, PASSWORD);
            }
        } catch (ClassNotFoundException e) {
            throw new SQLException("No se encontró el driver de MySQL (mysql-connector-j). "
                    + "Agrégalo en Libraries del proyecto.", e);
        }
        return conn;
    }
}
