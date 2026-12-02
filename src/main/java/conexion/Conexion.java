package conexion;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Conexion {

    // DATOS DE CONEXION

    private static final String URL =
            "jdbc:mysql://localhost:3306/dulce_placer"
            + "?serverTimezone=America/Mexico_City"
            + "&characterEncoding=UTF-8";

    private static final String USUARIO = "dulce_app";

    // METODO PARA CONECTAR CON MYSQL

    public static Connection getConexion() throws SQLException {

        String contrasena = System.getenv("DULCE_DB_PASSWORD");

        if (contrasena == null || contrasena.isBlank()) {
            throw new SQLException(
                    "No se ha configurado DULCE_DB_PASSWORD"
            );
        }

        try {

            Class.forName("com.mysql.cj.jdbc.Driver");

            return DriverManager.getConnection(
                    URL,
                    USUARIO,
                    contrasena
            );

        } catch (ClassNotFoundException e) {

            throw new SQLException(
                    "No se encontro el controlador de MySQL", e
            );
        }
    }

    // METODO PARA PROBAR LA CONEXION

    public static void main(String[] args) {

        try (Connection conexion = getConexion()) {

            System.out.println("==============================");
            System.out.println("CONEXION EXITOSA");
            System.out.println("Sistema: Dulce Placer");
            System.out.println("Base de datos: dulce_placer");
            System.out.println("MySQL conectado correctamente");
            System.out.println("==============================");

        } catch (SQLException e) {

            System.err.println("==============================");
            System.err.println("ERROR DE CONEXION");
            System.err.println(e.getMessage());
            System.err.println("==============================");

            System.exit(1);
        }
    }
}
