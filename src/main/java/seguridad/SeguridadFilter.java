package seguridad;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Locale;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

public class SeguridadFilter implements Filter {

    private static final Logger LOGGER =
            Logger.getLogger(
                    SeguridadFilter.class.getName());

    public static final String ID_SOLICITUD =
            "idSolicitud";

    private static final String CODIFICACION =
            "UTF-8";

    private static final String POLITICA_CSP =
            "default-src 'self'; " +
            "script-src 'self' 'unsafe-inline'; " +
            "style-src 'self' 'unsafe-inline'; " +
            "img-src 'self' data: blob:; " +
            "font-src 'self' data:; " +
            "connect-src 'self'; " +
            "object-src 'none'; " +
            "frame-src 'none'; " +
            "frame-ancestors 'none'; " +
            "base-uri 'self'; " +
            "form-action 'self'; " +
            "media-src 'self'; " +
            "worker-src 'self' blob:; " +
            "manifest-src 'self';";

    private static final String POLITICA_PERMISOS =
            "camera=(), " +
            "microphone=(), " +
            "geolocation=(), " +
            "payment=(), " +
            "usb=(), " +
            "accelerometer=(), " +
            "gyroscope=(), " +
            "magnetometer=()";

    private boolean habilitarHsts;

    private boolean cspSoloReporte;

    @Override
    public void init(FilterConfig filterConfig)
            throws ServletException {

        habilitarHsts =
                obtenerConfiguracionBooleana(
                        filterConfig,
                        "habilitarHsts",
                        true);

        cspSoloReporte =
                obtenerConfiguracionBooleana(
                        filterConfig,
                        "cspSoloReporte",
                        false);

        LOGGER.info(
                "Filtro de seguridad de Dulce Placer iniciado.");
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

        long tiempoInicio =
                System.nanoTime();

        String idSolicitud =
                UUID.randomUUID().toString();

        request.setCharacterEncoding(
                CODIFICACION);

        response.setCharacterEncoding(
                CODIFICACION);

        request.setAttribute(
                ID_SOLICITUD,
                idSolicitud);

        response.setHeader(
                "X-Request-ID",
                idSolicitud);

        configurarEncabezados(
                request,
                response);

        configurarCache(
                request,
                response);

        if (!esMetodoPermitido(
                request.getMethod())) {

            response.setHeader(
                    "Allow",
                    "GET, HEAD, POST");

            response.sendError(
                    HttpServletResponse.SC_METHOD_NOT_ALLOWED,
                    "Método HTTP no permitido.");

            registrarSolicitud(
                    request,
                    response,
                    idSolicitud,
                    tiempoInicio);

            return;
        }

        try {

            chain.doFilter(
                    request,
                    response);

        } catch (IOException |
                 ServletException |
                 RuntimeException e) {

            LOGGER.log(
                    Level.SEVERE,
                    "Error durante el procesamiento de la solicitud " +
                    idSolicitud,
                    e);

            throw e;

        } finally {

            registrarSolicitud(
                    request,
                    response,
                    idSolicitud,
                    tiempoInicio);
        }
    }

    private void configurarEncabezados(
            HttpServletRequest request,
            HttpServletResponse response) {

        response.setHeader(
                "X-Content-Type-Options",
                "nosniff");

        response.setHeader(
                "X-Frame-Options",
                "DENY");

        response.setHeader(
                "X-XSS-Protection",
                "0");

        response.setHeader(
                "Referrer-Policy",
                "strict-origin-when-cross-origin");

        response.setHeader(
                "Permissions-Policy",
                POLITICA_PERMISOS);

        response.setHeader(
                "Cross-Origin-Opener-Policy",
                "same-origin");

        response.setHeader(
                "Cross-Origin-Resource-Policy",
                "same-origin");

        response.setHeader(
                "X-Permitted-Cross-Domain-Policies",
                "none");

        configurarCsp(response);

        configurarHsts(
                request,
                response);
    }

    private void configurarCsp(
            HttpServletResponse response) {

        if (cspSoloReporte) {

            response.setHeader(
                    "Content-Security-Policy-Report-Only",
                    POLITICA_CSP);

        } else {

            response.setHeader(
                    "Content-Security-Policy",
                    POLITICA_CSP);
        }
    }

    private void configurarHsts(
            HttpServletRequest request,
            HttpServletResponse response) {

        if (habilitarHsts &&
                request.isSecure()) {

            response.setHeader(
                    "Strict-Transport-Security",
                    "max-age=31536000");
        }
    }

    private void configurarCache(
            HttpServletRequest request,
            HttpServletResponse response) {

        String ruta =
                PermisoUtil.obtenerRuta(request);

        if (esRecursoEstatico(
                request,
                ruta)) {

            response.setHeader(
                    "Cache-Control",
                    "public, max-age=3600");

            return;
        }

        deshabilitarCache(response);
    }

    public static void deshabilitarCache(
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

    private boolean esMetodoPermitido(
            String metodo) {

        return "GET".equals(metodo) ||
                "HEAD".equals(metodo) ||
                "POST".equals(metodo);
    }

    private boolean obtenerConfiguracionBooleana(
            FilterConfig filterConfig,
            String nombre,
            boolean valorPredeterminado) {

        String valor =
                filterConfig.getInitParameter(
                        nombre);

        if (valor == null ||
                valor.isBlank()) {

            return valorPredeterminado;
        }

        return switch (
                valor.trim()
                        .toLowerCase(Locale.ROOT)) {

            case "true", "1", "si", "sí" ->
                    true;

            case "false", "0", "no" ->
                    false;

            default ->
                    valorPredeterminado;
        };
    }

    public static String obtenerIdSolicitud(
            HttpServletRequest request) {

        Object atributo =
                request.getAttribute(
                        ID_SOLICITUD);

        if (atributo instanceof String id) {

            return id;
        }

        return "";
    }

    private void registrarSolicitud(
            HttpServletRequest request,
            HttpServletResponse response,
            String idSolicitud,
            long tiempoInicio) {

        long duracion =
                (System.nanoTime() -
                tiempoInicio) / 1_000_000;

        int estado =
                response.getStatus();

        String ruta =
                limpiarRegistro(
                        PermisoUtil.obtenerRuta(request));

        String metodo =
                limpiarRegistro(
                        request.getMethod());

        Level nivel;

        if (estado >= 500) {

            nivel = Level.SEVERE;

        } else if (estado >= 400) {

            nivel = Level.WARNING;

        } else {

            nivel = Level.FINE;
        }

        LOGGER.log(
                nivel,
                "Solicitud: {0}, Método: {1}, Ruta: {2}, Estado: {3}, Duración: {4} ms",
                new Object[]{
                    idSolicitud,
                    metodo,
                    ruta,
                    estado,
                    duracion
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

        if (limpio.length() > 250) {

            return limpio.substring(
                    0,
                    250);
        }

        return limpio;
    }

    @Override
    public void destroy() {

        LOGGER.info(
                "Filtro de seguridad de Dulce Placer finalizado.");
    }
}