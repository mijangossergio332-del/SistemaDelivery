package conexion;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Conexion {

    private static final String URL =
            "jdbc:mysql://gateway01.us-east-1.prod.aws.tidbcloud.com:4000/dulce_placer"
            + "?sslMode=VERIFY_IDENTITY"
            + "&serverTimezone=America/Mexico_City"
            + "&characterEncoding=UTF-8"
            + "&connectTimeout=10000"
            + "&socketTimeout=30000";

    private static final String USUARIO =
            "3bTFjMyjaJBTU6T.root";

    public static Connection getConexion() throws SQLException {

        String contrasena = System.getenv("DULCE_CLOUD_PASSWORD");

        if (contrasena == null || contrasena.isBlank()) {
            throw new SQLException(
                    "No se ha configurado DULCE_CLOUD_PASSWORD"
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

    public static void main(String[] args) {

        try (Connection conexion = getConexion()) {

            System.out.println("==============================");
            System.out.println("CONEXION EXITOSA");
            System.out.println("Sistema: Dulce Placer");
            System.out.println("Base de datos: dulce_placer");
            System.out.println("Servidor: TiDB Cloud");
            System.out.println("Conexion segura mediante TLS");
            System.out.println("Base de datos en la nube conectada");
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
