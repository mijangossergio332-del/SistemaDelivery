package seguridad;

import modelo.Usuario;

import com.google.gson.Gson;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public class AutenticacionFilter implements Filter {

    private static final Logger LOGGER =
            Logger.getLogger(
                    AutenticacionFilter.class.getName());

    public static final String USUARIO_AUTENTICADO =
            "usuarioAutenticado";

    public static final String SESION_VALIDADA =
            "sesionValidada";

    private final Gson gson =
            new Gson();

    @Override
    public void init(FilterConfig filterConfig)
            throws ServletException {

        LOGGER.info(
                "Filtro de autenticación de Dulce Placer iniciado.");
    }

    @Override
    public void doFilter(
            ServletRequest servletRequest,
            ServletResponse servletResponse,
            FilterChain chain)
            throws IOException, ServletException {

        if (!(servletRequest instanceof HttpServletRequest request) ||
                !(servletResponse instanceof HttpServletResponse response)) {

            chain.doFilter(
                    servletRequest,
                    servletResponse);

            return;
        }

        request.setCharacterEncoding("UTF-8");

        response.setCharacterEncoding("UTF-8");

        String ruta =
                PermisoUtil.obtenerRuta(request);

        if (esRecursoEstatico(request, ruta)) {

            chain.doFilter(
                    request,
                    response);

            return;
        }

        configurarRespuesta(response);

        if (PermisoUtil.esRutaPublica(request)) {

            chain.doFilter(
                    request,
                    response);

            return;
        }

        HttpSession sesion =
                request.getSession(false);

        if (sesion == null) {

            responderNoAutenticado(
                    request,
                    response,
                    "Debes iniciar sesión para continuar.");

            return;
        }

        if (!SesionUtil.estaAutenticado(request)) {

            SesionUtil.cerrarSesion(request);

            responderNoAutenticado(
                    request,
                    response,
                    "Tu sesión no es válida. Inicia sesión nuevamente.");

            return;
        }

        Usuario usuario;

        try {

            usuario =
                    SesionUtil.validarSesion(request);

        } catch (SQLException e) {

            LOGGER.log(
                    Level.SEVERE,
                    "Error al verificar la sesión en MySQL",
                    e);

            responderServicioNoDisponible(
                    request,
                    response);

            return;
        }

        if (usuario == null) {

            responderNoAutenticado(
                    request,
                    response,
                    "Tu sesión ha expirado o tu cuenta ya no está autorizada.");

            return;
        }

        request.setAttribute(
                USUARIO_AUTENTICADO,
                usuario);

        request.setAttribute(
                SESION_VALIDADA,
                Boolean.TRUE);

        request.setAttribute(
                "idUsuarioAutenticado",
                usuario.getIdUsuario());

        request.setAttribute(
                "nombreUsuarioAutenticado",
                usuario.getNombre());

        request.setAttribute(
                "rolUsuarioAutenticado",
                SesionUtil.obtenerRol(request));

        chain.doFilter(
                request,
                response);
    }

    private boolean esRecursoEstatico(
            HttpServletRequest request,
            String ruta) {

        String metodo =
                request.getMethod();

        if (!"GET".equals(metodo) &&
                !"HEAD".equals(metodo)) {

            return false;
        }

        return "/estilos.css".equals(ruta) ||
                "/menu.js".equals(ruta) ||
                "/favicon.ico".equals(ruta) ||
                PermisoUtil.esRecursoPublico(ruta);
    }

    private void configurarRespuesta(
            HttpServletResponse response) {

        response.setHeader(
                "Cache-Control",
                "no-store, no-cache, must-revalidate, max-age=0");

        response.setHeader(
                "Pragma",
                "no-cache");

        response.setDateHeader(
                "Expires",
                0);

        response.setHeader(
                "X-Content-Type-Options",
                "nosniff");
    }

    private void responderNoAutenticado(
            HttpServletRequest request,
            HttpServletResponse response,
            String mensaje)
            throws IOException {

        if (response.isCommitted()) {

            return;
        }

        if (requiereRespuestaJson(request)) {

            escribirJson(
                    response,
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "SESION_REQUERIDA",
                    mensaje,
                    request.getContextPath() + "/login");

            return;
        }

        String metodo =
                request.getMethod();

        if ("GET".equals(metodo) ||
                "HEAD".equals(metodo)) {

            response.sendRedirect(
                    request.getContextPath() +
                    "/login?sesionRequerida=1");

            return;
        }

        response.sendError(
                HttpServletResponse.SC_UNAUTHORIZED,
                mensaje);
    }

    private void responderServicioNoDisponible(
            HttpServletRequest request,
            HttpServletResponse response)
            throws IOException {

        String mensaje =
                "No fue posible verificar tu sesión. Intenta nuevamente.";

        if (requiereRespuestaJson(request)) {

            escribirJson(
                    response,
                    HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "SERVICIO_NO_DISPONIBLE",
                    mensaje,
                    null);

            return;
        }

        response.sendError(
                HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                mensaje);
    }

    private boolean requiereRespuestaJson(
            HttpServletRequest request) {

        String accept =
                request.getHeader("Accept");

        String contentType =
                request.getContentType();

        String solicitadoCon =
                request.getHeader("X-Requested-With");

        String formato =
                request.getParameter("formato");

        String accion =
                PermisoUtil.obtenerAccion(request);

        String ruta =
                PermisoUtil.obtenerRuta(request);

        if (accept != null &&
                accept.toLowerCase(Locale.ROOT)
                        .contains("application/json")) {

            return true;
        }

        if (contentType != null &&
                contentType.toLowerCase(Locale.ROOT)
                        .contains("application/json")) {

            return true;
        }

        if ("XMLHttpRequest".equalsIgnoreCase(
                solicitadoCon)) {

            return true;
        }

        if ("json".equalsIgnoreCase(formato)) {

            return true;
        }

        if ("POST".equals(request.getMethod()) &&
                !"/cerrar-sesion".equals(ruta)) {

            return true;
        }

        if (ruta.endsWith(".jsp") ||
                ruta.endsWith(".html")) {

            return false;
        }

        if ("GET".equals(request.getMethod()) &&
                !accion.isBlank()) {

            return switch (accion) {

                case "administrar",
                     "nuevo",
                     "editar",
                     "exportarPDF",
                     "exportarExcel" -> false;

                default -> true;
            };
        }

        return false;
    }

    private void escribirJson(
            HttpServletResponse response,
            int estado,
            String codigo,
            String mensaje,
            String redireccion)
            throws IOException {

        if (response.isCommitted()) {

            return;
        }

        response.resetBuffer();

        response.setStatus(estado);

        response.setContentType(
                "application/json;charset=UTF-8");

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put(
                "exito",
                false);

        resultado.put(
                "codigo",
                codigo);

        resultado.put(
                "mensaje",
                mensaje);

        if (redireccion != null) {

            resultado.put(
                    "redireccion",
                    redireccion);
        }

        response.getWriter()
                .write(
                        gson.toJson(resultado));
    }

    @Override
    public void destroy() {

        LOGGER.info(
                "Filtro de autenticación de Dulce Placer finalizado.");
    }
}