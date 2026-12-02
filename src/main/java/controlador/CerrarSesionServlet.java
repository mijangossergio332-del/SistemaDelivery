package controlador;

import seguridad.SesionUtil;
import seguridad.CsrfFilter;
import seguridad.SeguridadFilter;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet(
        name = "CerrarSesionServlet",
        urlPatterns = {"/cerrar-sesion"}
)
public class CerrarSesionServlet extends HttpServlet {

    private static final Logger LOGGER =
            Logger.getLogger(
                    CerrarSesionServlet.class.getName());

    private static final String COOKIE_SESION =
            "JSESSIONID";

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        prepararRespuesta(
                request,
                response);

        response.setHeader(
                "Allow",
                "POST");

        response.sendError(
                HttpServletResponse.SC_METHOD_NOT_ALLOWED,
                "El cierre de sesión debe realizarse mediante POST.");
    }

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        prepararRespuesta(
                request,
                response);

        if (!SesionUtil.estaAutenticado(request)) {

            response.sendRedirect(
                    request.getContextPath() +
                    "/login?sesionRequerida=1");

            return;
        }

        if (!CsrfFilter.validarSolicitud(request)) {

            LOGGER.log(
                    Level.WARNING,
                    "Solicitud de cierre de sesión rechazada. Solicitud: {0}",
                    SeguridadFilter.obtenerIdSolicitud(request));

            response.sendError(
                    HttpServletResponse.SC_FORBIDDEN,
                    "No fue posible validar la seguridad de la solicitud.");

            return;
        }

        int idUsuario =
                SesionUtil.obtenerIdUsuario(
                        request);

        String rol =
                SesionUtil.obtenerRol(
                        request);

        try {

            SesionUtil.cerrarSesion(
                    request);

            eliminarCookieSesion(
                    request,
                    response);

            SeguridadFilter.deshabilitarCache(
                    response);

            LOGGER.log(
                    Level.INFO,
                    "Cierre de sesión exitoso. Usuario: {0}, Rol: {1}",
                    new Object[]{
                        idUsuario,
                        rol
                    });

            response.sendRedirect(
                    request.getContextPath() +
                    "/login?sesionCerrada=1");

        } catch (RuntimeException e) {

            LOGGER.log(
                    Level.SEVERE,
                    "Error durante el cierre de sesión. Solicitud: " +
                    SeguridadFilter.obtenerIdSolicitud(request),
                    e);

            if (!response.isCommitted()) {

                response.sendError(
                        HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                        "No fue posible completar el cierre de sesión.");
            }
        }
    }

    private void eliminarCookieSesion(
            HttpServletRequest request,
            HttpServletResponse response) {

        String ruta =
                request.getContextPath();

        if (ruta == null ||
                ruta.isBlank()) {

            ruta = "/";
        }

        Cookie cookie =
                new Cookie(
                        COOKIE_SESION,
                        "");

        cookie.setPath(
                ruta);

        cookie.setMaxAge(
                0);

        cookie.setHttpOnly(
                true);

        cookie.setSecure(
                request.isSecure());

        cookie.setAttribute(
                "SameSite",
                "Lax");

        response.addCookie(
                cookie);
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

    @Override
    public String getServletInfo() {

        return "Controlador de cierre seguro de sesión de Dulce Placer";
    }
}