package controlador;

import conexion.Conexion;

import seguridad.ContrasenaUtil;
import seguridad.CsrfFilter;
import seguridad.SesionUtil;
import seguridad.SeguridadFilter;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

@WebServlet(name = "RegistroServlet", urlPatterns = {"/registro"})
public class RegistroServlet extends HttpServlet {

    private static final Logger LOGGER =
            Logger.getLogger(RegistroServlet.class.getName());

    private static final String VISTA_REGISTRO =
            "/registro.jsp";

    private static final Pattern PATRON_CORREO =
            Pattern.compile(
                    "^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$");

    private static final Pattern PATRON_TELEFONO =
            Pattern.compile("^[0-9]{10}$");

    private static final Pattern PATRON_CODIGO_POSTAL =
            Pattern.compile("^[0-9]{5}$");

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        prepararRespuesta(request, response);

        if (SesionUtil.estaAutenticado(request)) {

            response.sendRedirect(
                    SesionUtil.obtenerRutaInicio(request));

            return;
        }

        mostrarRegistro(request, response);
    }

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        prepararRespuesta(request, response);

        if (SesionUtil.estaAutenticado(request)) {

            response.sendRedirect(
                    SesionUtil.obtenerRutaInicio(request));

            return;
        }

        if (!CsrfFilter.validarSolicitud(request)) {

            mostrarError(
                    request,
                    response,
                    "No fue posible validar la seguridad de la solicitud. Actualiza la página.",
                    HttpServletResponse.SC_FORBIDDEN);

            return;
        }

        String nombre =
                obtenerParametro(request, "nombre");

        String correo =
                obtenerParametro(request, "correo")
                        .toLowerCase(Locale.ROOT);

        String telefono =
                obtenerParametro(request, "telefono");

        String direccion =
                obtenerParametro(request, "direccion");

        String colonia =
                obtenerParametro(request, "colonia");

        String codigoPostal =
                obtenerParametro(request, "codigoPostal");

        String ciudad =
                obtenerParametro(request, "ciudad");

        String referencias =
                obtenerParametro(request, "referencias");

        String contrasena =
                request.getParameter("contrasena");

        String confirmarContrasena =
                request.getParameter("confirmarContrasena");

        conservarDatos(
                request,
                nombre,
                correo,
                telefono,
                direccion,
                colonia,
                codigoPostal,
                ciudad,
                referencias);

        List<String> errores =
                validarDatos(
                        nombre,
                        correo,
                        telefono,
                        direccion,
                        colonia,
                        codigoPostal,
                        ciudad,
                        referencias,
                        contrasena,
                        confirmarContrasena);

        if (!errores.isEmpty()) {

            request.setAttribute(
                    "errores",
                    errores);

            mostrarError(
                    request,
                    response,
                    String.join(" ", errores),
                    HttpServletResponse.SC_BAD_REQUEST);

            return;
        }

        try {

            if (existeCorreo(correo)) {

                mostrarError(
                        request,
                        response,
                        "No fue posible registrar la cuenta con el correo proporcionado.",
                        HttpServletResponse.SC_CONFLICT);

                return;
            }

            String contrasenaHash =
                    ContrasenaUtil.generarHash(
                            contrasena);

            int idUsuario =
                    registrarCliente(
                            nombre,
                            correo,
                            telefono,
                            direccion,
                            colonia,
                            codigoPostal,
                            ciudad,
                            referencias,
                            contrasenaHash);

            if (idUsuario <= 0) {

                mostrarError(
                        request,
                        response,
                        "No fue posible completar el registro.",
                        HttpServletResponse.SC_INTERNAL_SERVER_ERROR);

                return;
            }

            LOGGER.log(
                    Level.INFO,
                    "Nuevo cliente registrado. ID: {0}",
                    idUsuario);

            SesionUtil.cerrarSesion(request);

            response.sendRedirect(
                    request.getContextPath() +
                    "/login?registro=1");

        } catch (SQLException e) {

            if (esCorreoDuplicado(e)) {

                mostrarError(
                        request,
                        response,
                        "No fue posible registrar la cuenta con el correo proporcionado.",
                        HttpServletResponse.SC_CONFLICT);

                return;
            }

            registrarError(request, e);

            mostrarError(
                    request,
                    response,
                    "El servicio de registro no está disponible temporalmente.",
                    HttpServletResponse.SC_SERVICE_UNAVAILABLE);

        } catch (IllegalArgumentException e) {

            mostrarError(
                    request,
                    response,
                    "La contraseña o los datos proporcionados no cumplen los requisitos.",
                    HttpServletResponse.SC_BAD_REQUEST);

        } catch (RuntimeException e) {

            registrarError(request, e);

            mostrarError(
                    request,
                    response,
                    "Ocurrió un error al registrar la cuenta.",
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    private List<String> validarDatos(
            String nombre,
            String correo,
            String telefono,
            String direccion,
            String colonia,
            String codigoPostal,
            String ciudad,
            String referencias,
            String contrasena,
            String confirmarContrasena) {

        List<String> errores =
                new ArrayList<>();

        if (nombre.length() < 3 ||
                nombre.length() > 120 ||
                contieneCaracteresControl(nombre)) {

            errores.add(
                    "El nombre debe contener entre 3 y 120 caracteres.");
        }

        if (correo.isBlank() ||
                correo.length() > 150 ||
                !PATRON_CORREO.matcher(correo).matches()) {

            errores.add(
                    "Introduce un correo electrónico válido.");
        }

        if (!PATRON_TELEFONO.matcher(telefono).matches()) {

            errores.add(
                    "El teléfono debe contener exactamente 10 dígitos.");
        }

        if (direccion.isBlank() ||
                direccion.length() > 200 ||
                contieneCaracteresControl(direccion)) {

            errores.add(
                    "La dirección es obligatoria y debe contener un máximo de 200 caracteres.");
        }

        if (colonia.isBlank() ||
                colonia.length() > 100 ||
                contieneCaracteresControl(colonia)) {

            errores.add(
                    "Introduce una colonia válida.");
        }

        if (!PATRON_CODIGO_POSTAL.matcher(
                codigoPostal).matches()) {

            errores.add(
                    "El código postal debe contener exactamente 5 dígitos.");
        }

        if (ciudad.isBlank() ||
                ciudad.length() > 100 ||
                contieneCaracteresControl(ciudad)) {

            errores.add(
                    "Introduce una ciudad válida.");
        }

        if (referencias.length() > 300 ||
                contieneCaracteresControl(referencias)) {

            errores.add(
                    "Las referencias deben contener un máximo de 300 caracteres válidos.");
        }

        errores.addAll(
                ContrasenaUtil.obtenerErroresValidacion(
                        contrasena));

        if (confirmarContrasena == null ||
                confirmarContrasena.isEmpty()) {

            errores.add(
                    "Debes confirmar tu contraseña.");

        } else if (!ContrasenaUtil.coinciden(
                contrasena,
                confirmarContrasena)) {

            errores.add(
                    "Las contraseñas no coinciden.");
        }

        return errores;
    }

    private boolean existeCorreo(
            String correo)
            throws SQLException {

        String sql =
                "SELECT 1 FROM usuarios " +
                "WHERE correo = ? LIMIT 1";

        try (Connection conexion =
                     Conexion.getConexion();

             PreparedStatement ps =
                     conexion.prepareStatement(sql)) {

            ps.setString(
                    1,
                    correo);

            try (ResultSet rs =
                         ps.executeQuery()) {

                return rs.next();
            }
        }
    }

    private int obtenerIdRolCliente(
            Connection conexion)
            throws SQLException {

        String sql =
                "SELECT id_rol FROM roles " +
                "WHERE UPPER(nombre) = ? LIMIT 1";

        try (PreparedStatement ps =
                     conexion.prepareStatement(sql)) {

            ps.setString(
                    1,
                    SesionUtil.CLIENTE);

            try (ResultSet rs =
                         ps.executeQuery()) {

                if (rs.next()) {

                    return rs.getInt(
                            "id_rol");
                }
            }
        }

        throw new SQLException(
                "No se encontró el rol CLIENTE.");
    }

    private int registrarCliente(
            String nombre,
            String correo,
            String telefono,
            String direccion,
            String colonia,
            String codigoPostal,
            String ciudad,
            String referencias,
            String contrasenaHash)
            throws SQLException {

        String sql =
                "INSERT INTO usuarios (" +
                "id_rol, " +
                "nombre, " +
                "correo, " +
                "contrasena_hash, " +
                "telefono, " +
                "direccion, " +
                "colonia, " +
                "codigo_postal, " +
                "ciudad, " +
                "referencias, " +
                "activo" +
                ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1)";

        try (Connection conexion =
                     Conexion.getConexion()) {

            int idRol =
                    obtenerIdRolCliente(
                            conexion);

            try (PreparedStatement ps =
                         conexion.prepareStatement(
                                 sql,
                                 java.sql.Statement.RETURN_GENERATED_KEYS)) {

                ps.setInt(
                        1,
                        idRol);

                ps.setString(
                        2,
                        nombre);

                ps.setString(
                        3,
                        correo);

                ps.setString(
                        4,
                        contrasenaHash);

                ps.setString(
                        5,
                        telefono);

                ps.setString(
                        6,
                        direccion);

                ps.setString(
                        7,
                        colonia);

                ps.setString(
                        8,
                        codigoPostal);

                ps.setString(
                        9,
                        ciudad);

                if (referencias.isBlank()) {

                    ps.setNull(
                            10,
                            java.sql.Types.VARCHAR);

                } else {

                    ps.setString(
                            10,
                            referencias);
                }

                int filas =
                        ps.executeUpdate();

                if (filas != 1) {

                    return 0;
                }

                try (ResultSet claves =
                             ps.getGeneratedKeys()) {

                    if (claves.next()) {

                        return claves.getInt(1);
                    }
                }
            }
        }

        return 0;
    }

    private boolean esCorreoDuplicado(
            SQLException e) {

        SQLException actual = e;

        while (actual != null) {

            if (actual.getErrorCode() == 1062) {

                return true;
            }

            actual =
                    actual.getNextException();
        }

        return false;
    }

    private boolean contieneCaracteresControl(
            String valor) {

        return valor != null &&
                valor.codePoints()
                        .anyMatch(
                                Character::isISOControl);
    }

    private String obtenerParametro(
            HttpServletRequest request,
            String nombre) {

        String valor =
                request.getParameter(nombre);

        return valor == null
                ? ""
                : valor.trim();
    }

    private void conservarDatos(
            HttpServletRequest request,
            String nombre,
            String correo,
            String telefono,
            String direccion,
            String colonia,
            String codigoPostal,
            String ciudad,
            String referencias) {

        request.setAttribute(
                "nombre",
                limitarTexto(nombre, 120));

        request.setAttribute(
                "correo",
                limitarTexto(correo, 150));

        request.setAttribute(
                "telefono",
                limitarTexto(telefono, 10));

        request.setAttribute(
                "direccion",
                limitarTexto(direccion, 200));

        request.setAttribute(
                "colonia",
                limitarTexto(colonia, 100));

        request.setAttribute(
                "codigoPostal",
                limitarTexto(codigoPostal, 5));

        request.setAttribute(
                "ciudad",
                limitarTexto(ciudad, 100));

        request.setAttribute(
                "referencias",
                limitarTexto(referencias, 300));
    }

    private String limitarTexto(
            String valor,
            int longitudMaxima) {

        if (valor == null) {

            return "";
        }

        return valor.length() <= longitudMaxima
                ? valor
                : valor.substring(
                        0,
                        longitudMaxima);
    }

    private void mostrarError(
            HttpServletRequest request,
            HttpServletResponse response,
            String mensaje,
            int estado)
            throws ServletException, IOException {

        if (response.isCommitted()) {

            return;
        }

        response.setStatus(estado);

        request.setAttribute(
                "error",
                mensaje);

        mostrarRegistro(
                request,
                response);
    }

    private void mostrarRegistro(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        String token =
                CsrfFilter.obtenerOCrearToken(
                        request);

        request.setAttribute(
                CsrfFilter.TOKEN_SOLICITUD,
                token);

        response.setHeader(
                CsrfFilter.TOKEN_ENCABEZADO,
                token);

        SeguridadFilter.deshabilitarCache(
                response);

        request.getRequestDispatcher(
                VISTA_REGISTRO)
                .forward(
                        request,
                        response);
    }

    private void prepararRespuesta(
            HttpServletRequest request,
            HttpServletResponse response)
            throws IOException {

        request.setCharacterEncoding(
                "UTF-8");

        response.setCharacterEncoding(
                "UTF-8");

        SeguridadFilter.deshabilitarCache(
                response);
    }

    private void registrarError(
            HttpServletRequest request,
            Exception e) {

        LOGGER.log(
                Level.SEVERE,
                "Error durante el registro de cliente. Solicitud: " +
                SeguridadFilter.obtenerIdSolicitud(request),
                e);
    }

    @Override
    public String getServletInfo() {

        return "Controlador de registro de clientes de Dulce Placer";
    }
}