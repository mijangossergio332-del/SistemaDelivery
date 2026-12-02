package seguridad;

import com.google.gson.Gson;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public class AutorizacionFilter implements Filter {

    private static final Logger LOGGER =
            Logger.getLogger(
                    AutorizacionFilter.class.getName());

    public static final String ACCESO_AUTORIZADO =
            "accesoAutorizado";

    public static final String PERMISOS_USUARIO =
            "permisosUsuario";

    private final Gson gson =
            new Gson();

    @Override
    public void init(FilterConfig filterConfig)
            throws ServletException {

        LOGGER.info(
                "Filtro de autorización de Dulce Placer iniciado.");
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

        if (PermisoUtil.esRutaPublica(request)) {

            chain.doFilter(
                    request,
                    response);

            return;
        }

        String ruta =
                PermisoUtil.obtenerRuta(request);

        String accion =
                PermisoUtil.obtenerAccion(request);

        String metodo =
                request.getMethod();

        if (!SesionUtil.estaAutenticado(request)) {

            responderNoAutenticado(
                    request,
                    response);

            return;
        }

        if (!Boolean.TRUE.equals(
                request.getAttribute(
                        AutenticacionFilter.SESION_VALIDADA))) {

            LOGGER.warning(
                    "Solicitud protegida sin validación previa de sesión.");

            responderServicioNoDisponible(
                    request,
                    response);

            return;
        }

        if (!esMetodoPermitido(metodo)) {

            response.setHeader(
                    "Allow",
                    "GET, HEAD, POST");

            responderError(
                    request,
                    response,
                    HttpServletResponse.SC_METHOD_NOT_ALLOWED,
                    "METODO_NO_PERMITIDO",
                    "El método HTTP utilizado no está permitido.");

            return;
        }

        String rol =
                SesionUtil.obtenerRol(request);

        if (!PermisoUtil.rolValido(rol)) {

            SesionUtil.cerrarSesion(request);

            responderNoAutenticado(
                    request,
                    response);

            return;
        }

        if (!PermisoUtil.puedeAccederRuta(request)) {

            registrarAccesoDenegado(
                    request,
                    ruta,
                    accion);

            responderAccesoDenegado(
                    request,
                    response);

            return;
        }

        request.setAttribute(
                ACCESO_AUTORIZADO,
                Boolean.TRUE);

        request.setAttribute(
                PERMISOS_USUARIO,
                PermisoUtil.obtenerPermisos(request));

        request.setAttribute(
                "esAdministrador",
                SesionUtil.esAdministrador(request));

        request.setAttribute(
                "esVendedor",
                SesionUtil.esVendedor(request));

        request.setAttribute(
                "esCliente",
                SesionUtil.esCliente(request));

        request.setAttribute(
                "esPersonal",
                SesionUtil.esPersonal(request));

        chain.doFilter(
                request,
                response);
    }

    private boolean esMetodoPermitido(
            String metodo) {

        return "GET".equals(metodo) ||
                "HEAD".equals(metodo) ||
                "POST".equals(metodo);
    }

    private void responderNoAutenticado(
            HttpServletRequest request,
            HttpServletResponse response)
            throws IOException {

        if (response.isCommitted()) {

            return;
        }

        if (requiereRespuestaJson(request)) {

            Map<String, Object> resultado =
                    crearRespuestaError(
                            "SESION_REQUERIDA",
                            "Debes iniciar sesión para continuar.");

            resultado.put(
                    "redireccion",
                    request.getContextPath() +
                    "/login");

            escribirJson(
                    response,
                    HttpServletResponse.SC_UNAUTHORIZED,
                    resultado);

            return;
        }

        if ("GET".equals(request.getMethod()) ||
                "HEAD".equals(request.getMethod())) {

            response.sendRedirect(
                    request.getContextPath() +
                    "/login?sesionRequerida=1");

            return;
        }

        response.sendError(
                HttpServletResponse.SC_UNAUTHORIZED,
                "Debes iniciar sesión para continuar.");
    }

    private void responderAccesoDenegado(
            HttpServletRequest request,
            HttpServletResponse response)
            throws IOException {

        responderError(
                request,
                response,
                HttpServletResponse.SC_FORBIDDEN,
                "ACCESO_DENEGADO",
                "No tienes permisos para realizar esta operación.");
    }

    private void responderServicioNoDisponible(
            HttpServletRequest request,
            HttpServletResponse response)
            throws IOException {

        responderError(
                request,
                response,
                HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                "VALIDACION_NO_DISPONIBLE",
                "No fue posible validar los permisos de acceso.");
    }

    private void responderError(
            HttpServletRequest request,
            HttpServletResponse response,
            int estado,
            String codigo,
            String mensaje)
            throws IOException {

        if (response.isCommitted()) {

            return;
        }

        configurarRespuestaSegura(response);

        if (requiereRespuestaJson(request)) {

            Map<String, Object> resultado =
                    crearRespuestaError(
                            codigo,
                            mensaje);

            escribirJson(
                    response,
                    estado,
                    resultado);

            return;
        }

        response.sendError(
                estado,
                mensaje);
    }

    private Map<String, Object> crearRespuestaError(
            String codigo,
            String mensaje) {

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

        return resultado;
    }

    private void escribirJson(
            HttpServletResponse response,
            int estado,
            Map<String, Object> resultado)
            throws IOException {

        if (response.isCommitted()) {

            return;
        }

        response.resetBuffer();

        configurarRespuestaSegura(response);

        response.setStatus(estado);

        response.setContentType(
                "application/json;charset=UTF-8");

        response.getWriter()
                .write(
                        gson.toJson(resultado));
    }

    private void configurarRespuestaSegura(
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

        String ruta =
                PermisoUtil.obtenerRuta(request);

        String accion =
                PermisoUtil.obtenerAccion(request);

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

        if (ruta.endsWith(".jsp") ||
                ruta.endsWith(".html")) {

            return false;
        }

        if ("POST".equals(request.getMethod()) &&
                !"/cerrar-sesion".equals(ruta)) {

            return true;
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

    private void registrarAccesoDenegado(
            HttpServletRequest request,
            String ruta,
            String accion) {

        int idUsuario =
                SesionUtil.obtenerIdUsuario(request);

        String rol =
                SesionUtil.obtenerRol(request);

        String metodo =
                request.getMethod();

        LOGGER.log(
                Level.WARNING,
                "Acceso denegado. Usuario: {0}, Rol: {1}, Método: {2}, Ruta: {3}, Acción: {4}",
                new Object[]{
                    idUsuario,
                    limpiarRegistro(rol),
                    limpiarRegistro(metodo),
                    limpiarRegistro(ruta),
                    limpiarRegistro(accion)
                });
    }

    private String limpiarRegistro(
            String valor) {

        if (valor == null) {

            return "";
        }

        String limpio =
                valor.replaceAll(
                        "\\p{Cntrl}",
                        "_");

        if (limpio.length() > 200) {

            return limpio.substring(
                    0,
                    200);
        }

        return limpio;
    }

    @Override
    public void destroy() {

        LOGGER.info(
                "Filtro de autorización de Dulce Placer finalizado.");
    }
}