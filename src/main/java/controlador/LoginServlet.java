package controlador;

import dao.UsuarioDAO;
import modelo.Usuario;

import seguridad.SesionUtil;
import seguridad.PermisoUtil;
import seguridad.ContrasenaUtil;
import seguridad.ControlIntentos;
import seguridad.CsrfFilter;
import seguridad.SeguridadFilter;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

@WebServlet(name = "LoginServlet", urlPatterns = {"/login"})
public class LoginServlet extends HttpServlet {

    private static final Logger LOGGER =
            Logger.getLogger(LoginServlet.class.getName());

    private static final String VISTA_LOGIN =
            "/login.jsp";

    private static final Pattern PATRON_CORREO =
            Pattern.compile(
                    "^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$");

    private final UsuarioDAO usuarioDAO =
            new UsuarioDAO();

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        prepararRespuesta(request, response);

        if (SesionUtil.estaAutenticado(request)) {

            try {

                Usuario usuario =
                        SesionUtil.validarSesion(request);

                if (usuario != null) {

                    response.sendRedirect(
                            SesionUtil.obtenerRutaInicio(request));

                    return;
                }

            } catch (SQLException e) {

                registrarError(request, e);

                mostrarError(
                        request,
                        response,
                        "El servicio no está disponible temporalmente.",
                        "",
                        HttpServletResponse.SC_SERVICE_UNAVAILABLE);

                return;
            }
        }

        if ("1".equals(
                request.getParameter("registro"))) {

            request.setAttribute(
                    "mensaje",
                    "Tu cuenta se ha registrado correctamente. Ya puedes iniciar sesión.");
        }

        if ("1".equals(
                request.getParameter("sesionCerrada"))) {

            request.setAttribute(
                    "mensaje",
                    "Has cerrado sesión correctamente.");
        }

        if ("1".equals(
                request.getParameter("sesionRequerida"))) {

            request.setAttribute(
                    "mensaje",
                    "Debes iniciar sesión para continuar.");
        }

        if ("1".equals(
                request.getParameter("sesionExpirada"))) {

            request.setAttribute(
                    "mensaje",
                    "Tu sesión ha expirado. Inicia sesión nuevamente.");
        }

        if ("1".equals(
                request.getParameter("contrasenaActualizada"))) {

            request.setAttribute(
                    "mensaje",
                    "Tu contraseña se ha actualizado. Inicia sesión nuevamente.");
        }

        mostrarLogin(request, response);
    }

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        prepararRespuesta(request, response);

        if (!CsrfFilter.validarSolicitud(request)) {

            mostrarError(
                    request,
                    response,
                    "No fue posible validar la solicitud. Actualiza la página e inténtalo nuevamente.",
                    "",
                    HttpServletResponse.SC_FORBIDDEN);

            return;
        }

        String correo =
                normalizarCorreo(
                        request.getParameter("correo"));

        String contrasena =
                request.getParameter("contrasena");

        if (!ControlIntentos.permitirIntento(
                request,
                correo)) {

            responderBloqueo(
                    request,
                    response,
                    correo);

            return;
        }

        if (!esCorreoValido(correo) ||
                !esContrasenaAdmisible(contrasena)) {

            responderCredencialesIncorrectas(
                    request,
                    response,
                    correo);

            return;
        }

        try {

            Usuario usuario =
                    usuarioDAO.iniciarSesion(
                            correo,
                            contrasena);

            if (!esUsuarioValido(usuario)) {

                responderCredencialesIncorrectas(
                        request,
                        response,
                        correo);

                return;
            }

            String versionCredenciales =
                    usuarioDAO.obtenerVersionCredenciales(
                            usuario.getIdUsuario());

            if (!SesionUtil.esVersionValida(
                    versionCredenciales)) {

                responderCredencialesIncorrectas(
                        request,
                        response,
                        correo);

                return;
            }

            Usuario usuarioVerificado =
                    usuarioDAO.iniciarSesion(
                            correo,
                            contrasena);

            if (!esUsuarioValido(usuarioVerificado) ||
                    usuarioVerificado.getIdUsuario() !=
                    usuario.getIdUsuario()) {

                responderCredencialesIncorrectas(
                        request,
                        response,
                        correo);

                return;
            }

            String versionActual =
                    usuarioDAO.obtenerVersionCredenciales(
                            usuarioVerificado.getIdUsuario());

            if (!SesionUtil.compararVersiones(
                    versionCredenciales,
                    versionActual)) {

                responderCredencialesIncorrectas(
                        request,
                        response,
                        correo);

                return;
            }

            iniciarSesion(
                    request,
                    usuarioVerificado,
                    versionCredenciales);

            ControlIntentos.registrarIntentoExitoso(
                    correo);

            response.sendRedirect(
                    SesionUtil.obtenerRutaInicio(request));

        } catch (SQLException e) {

            SesionUtil.cerrarSesion(request);

            registrarError(request, e);

            mostrarError(
                    request,
                    response,
                    "No fue posible iniciar sesión. Intenta nuevamente más tarde.",
                    correo,
                    HttpServletResponse.SC_SERVICE_UNAVAILABLE);

        } catch (IllegalStateException e) {

            SesionUtil.cerrarSesion(request);

            registrarError(request, e);

            mostrarError(
                    request,
                    response,
                    "No fue posible establecer una sesión válida. Intenta nuevamente.",
                    correo,
                    HttpServletResponse.SC_CONFLICT);

        } catch (RuntimeException e) {

            SesionUtil.cerrarSesion(request);

            registrarError(request, e);

            mostrarError(
                    request,
                    response,
                    "Ocurrió un error al iniciar sesión.",
                    correo,
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    private void iniciarSesion(
            HttpServletRequest request,
            Usuario usuario,
            String versionCredenciales)
            throws SQLException {

        usuario.setContrasenaHash(null);

        SesionUtil.iniciarSesion(
                request,
                usuario,
                versionCredenciales);

        CsrfFilter.renovarToken(request);

        LOGGER.log(
                Level.INFO,
                "Inicio de sesión exitoso. Usuario: {0}, Rol: {1}",
                new Object[]{
                    usuario.getIdUsuario(),
                    SesionUtil.obtenerRol(request)
                });
    }

    private boolean esUsuarioValido(
            Usuario usuario) {

        if (usuario == null ||
                !usuario.isActivo() ||
                usuario.getIdUsuario() <= 0 ||
                usuario.getRol() == null) {

            return false;
        }

        String rol =
                usuario.getRol().getNombre();

        if (rol == null) {

            return false;
        }

        return PermisoUtil.rolValido(
                rol.trim()
                        .toUpperCase(Locale.ROOT));
    }

    private boolean esCorreoValido(
            String correo) {

        return correo != null &&
                !correo.isBlank() &&
                correo.length() <= 150 &&
                PATRON_CORREO.matcher(correo)
                        .matches();
    }

    private boolean esContrasenaAdmisible(
            String contrasena) {

        if (contrasena == null ||
                contrasena.isEmpty()) {

            return false;
        }

        if (contrasena.indexOf('\0') >= 0) {

            return false;
        }

        return ContrasenaUtil.obtenerLongitudBytes(
                contrasena) <=
                ContrasenaUtil.LONGITUD_MAXIMA_BYTES;
    }

    private String normalizarCorreo(
            String correo) {

        if (correo == null) {

            return "";
        }

        return correo.trim()
                .toLowerCase(Locale.ROOT);
    }

    private void responderCredencialesIncorrectas(
            HttpServletRequest request,
            HttpServletResponse response,
            String correo)
            throws ServletException, IOException {

        if (ControlIntentos.estaBloqueado(
                request,
                correo)) {

            responderBloqueo(
                    request,
                    response,
                    correo);

            return;
        }

        int intentosRestantes =
                ControlIntentos.obtenerIntentosRestantes(
                        request,
                        correo);

        request.setAttribute(
                "intentosRestantes",
                intentosRestantes);

        LOGGER.log(
                Level.WARNING,
                "Intento de inicio de sesión rechazado. Solicitud: {0}",
                SeguridadFilter.obtenerIdSolicitud(request));

        mostrarError(
                request,
                response,
                "Correo electrónico o contraseña incorrectos.",
                correo,
                HttpServletResponse.SC_UNAUTHORIZED);
    }

    private void responderBloqueo(
            HttpServletRequest request,
            HttpServletResponse response,
            String correo)
            throws ServletException, IOException {

        long segundos =
                ControlIntentos.obtenerSegundosBloqueo(
                        request,
                        correo);

        long minutos =
                (segundos + 59) / 60;

        if (segundos > 0) {

            response.setHeader(
                    "Retry-After",
                    String.valueOf(segundos));
        }

        request.setAttribute(
                "cuentaBloqueada",
                true);

        request.setAttribute(
                "segundosBloqueo",
                segundos);

        request.setAttribute(
                "minutosBloqueo",
                minutos);

        request.setAttribute(
                "intentosRestantes",
                0);

        LOGGER.log(
                Level.WARNING,
                "Inicio de sesión limitado. Solicitud: {0}",
                SeguridadFilter.obtenerIdSolicitud(request));

        mostrarError(
                request,
                response,
                ControlIntentos.obtenerMensajeBloqueo(
                        request,
                        correo),
                correo,
                429);
    }

    private void mostrarError(
            HttpServletRequest request,
            HttpServletResponse response,
            String mensaje,
            String correo,
            int estado)
            throws ServletException, IOException {

        if (response.isCommitted()) {

            return;
        }

        response.setStatus(estado);

        request.setAttribute(
                "error",
                mensaje);

        request.setAttribute(
                "correo",
                correo != null &&
                correo.length() <= 150
                        ? correo
                        : "");

        mostrarLogin(
                request,
                response);
    }

    private void mostrarLogin(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        String token =
                CsrfFilter.obtenerOCrearToken(request);

        request.setAttribute(
                CsrfFilter.TOKEN_SOLICITUD,
                token);

        response.setHeader(
                CsrfFilter.TOKEN_ENCABEZADO,
                token);

        SeguridadFilter.deshabilitarCache(
                response);

        request.getRequestDispatcher(
                VISTA_LOGIN)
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
                "Error en el inicio de sesión. Solicitud: " +
                SeguridadFilter.obtenerIdSolicitud(request),
                e);
    }

    @Override
    public String getServletInfo() {

        return "Controlador de inicio de sesión de Dulce Placer";
    }
}