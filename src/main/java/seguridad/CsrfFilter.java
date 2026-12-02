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
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public class CsrfFilter implements Filter {

    private static final Logger LOGGER =
            Logger.getLogger(CsrfFilter.class.getName());

    public static final String TOKEN_SESION =
            SesionUtil.TOKEN_CSRF;

    public static final String TOKEN_PARAMETRO =
            "_csrf";

    public static final String TOKEN_ENCABEZADO =
            "X-CSRF-Token";

    public static final String TOKEN_SOLICITUD =
            "tokenCsrf";

    private static final int LONGITUD_TOKEN = 32;

    private static final SecureRandom RANDOM =
            new SecureRandom();

    private final Gson gson = new Gson();

    @Override
    public void init(FilterConfig filterConfig)
            throws ServletException {

        LOGGER.info(
                "Filtro CSRF de Dulce Placer iniciado.");
    }

    @Override
    public void doFilter(
            ServletRequest servletRequest,
            ServletResponse servletResponse,
            FilterChain chain)
            throws IOException, ServletException {

        if (!(servletRequest instanceof HttpServletRequest request)
                || !(servletResponse instanceof HttpServletResponse response)) {

            chain.doFilter(
                    servletRequest,
                    servletResponse);

            return;
        }

        request.setCharacterEncoding("UTF-8");

        response.setCharacterEncoding("UTF-8");

        String ruta =
                PermisoUtil.obtenerRuta(request);

        String metodo =
                request.getMethod();

        if (esRecursoEstatico(request, ruta)) {

            chain.doFilter(request, response);

            return;
        }

        if (esMetodoSeguro(metodo)) {

            if (debeGenerarToken(request, ruta)) {

                String token =
                        obtenerOCrearToken(request);

                publicarToken(
                        request,
                        response,
                        token);
            }

            chain.doFilter(request, response);

            return;
        }

        if (!esMetodoProtegido(metodo)) {

            response.setHeader(
                    "Allow",
                    "GET, HEAD, POST");

            response.sendError(
                    HttpServletResponse.SC_METHOD_NOT_ALLOWED,
                    "Método HTTP no permitido.");

            return;
        }

        HttpSession sesion =
                request.getSession(false);

        if (sesion == null) {

            registrarSolicitudRechazada(
                    request,
                    "Sesión inexistente");

            responderAccesoDenegado(
                    request,
                    response);

            return;
        }

        String tokenSesion =
                obtenerTokenSesion(sesion);

        String tokenRecibido =
                obtenerTokenSolicitud(request);

        if (!validarToken(
                tokenSesion,
                tokenRecibido)) {

            registrarSolicitudRechazada(
                    request,
                    "Token CSRF inválido o inexistente");

            responderAccesoDenegado(
                    request,
                    response);

            return;
        }

        publicarToken(
                request,
                response,
                tokenSesion);

        chain.doFilter(
                request,
                response);
    }

    public static String generarToken() {

        byte[] bytes =
                new byte[LONGITUD_TOKEN];

        RANDOM.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    public static String obtenerOCrearToken(
            HttpServletRequest request) {

        HttpSession sesion =
                request.getSession(true);

        synchronized (sesion) {

            String token =
                    obtenerTokenSesion(sesion);

            if (!esFormatoValido(token)) {

                token = generarToken();

                sesion.setAttribute(
                        TOKEN_SESION,
                        token);
            }

            return token;
        }
    }

    public static String obtenerToken(
            HttpServletRequest request) {

        HttpSession sesion =
                request.getSession(false);

        if (sesion == null) {

            return null;
        }

        return obtenerTokenSesion(sesion);
    }

    private static String obtenerTokenSesion(
            HttpSession sesion) {

        if (sesion == null) {

            return null;
        }

        Object atributo =
                sesion.getAttribute(TOKEN_SESION);

        if (atributo instanceof String token) {

            return token;
        }

        return null;
    }

    public static String renovarToken(
            HttpServletRequest request) {

        HttpSession sesion =
                request.getSession(true);

        synchronized (sesion) {

            String token =
                    generarToken();

            sesion.setAttribute(
                    TOKEN_SESION,
                    token);

            request.setAttribute(
                    TOKEN_SOLICITUD,
                    token);

            return token;
        }
    }

    public static void eliminarToken(
            HttpServletRequest request) {

        HttpSession sesion =
                request.getSession(false);

        if (sesion != null) {

            sesion.removeAttribute(
                    TOKEN_SESION);
        }

        request.removeAttribute(
                TOKEN_SOLICITUD);
    }

    public static boolean validarToken(
            String tokenEsperado,
            String tokenRecibido) {

        if (!esFormatoValido(tokenEsperado)
                || !esFormatoValido(tokenRecibido)) {

            return false;
        }

        byte[] esperado =
                tokenEsperado.getBytes(
                        StandardCharsets.UTF_8);

        byte[] recibido =
                tokenRecibido.getBytes(
                        StandardCharsets.UTF_8);

        return MessageDigest.isEqual(
                esperado,
                recibido);
    }

    public static boolean validarSolicitud(
            HttpServletRequest request) {

        String tokenEsperado =
                obtenerToken(request);

        String tokenRecibido =
                obtenerTokenSolicitud(request);

        return validarToken(
                tokenEsperado,
                tokenRecibido);
    }

    private static boolean esFormatoValido(
            String token) {

        return token != null
                && token.length() == 43
                && token.matches("[A-Za-z0-9_-]{43}");
    }

    public static String obtenerTokenSolicitud(
            HttpServletRequest request) {

        if (contieneTokenEnUrl(request)) {

            return null;
        }

        String encabezado =
                request.getHeader(
                        TOKEN_ENCABEZADO);

        if (encabezado != null) {

            return encabezado;
        }

        String contentType =
                request.getContentType();

        if (contentType == null) {

            return null;
        }

        String tipo =
                contentType.toLowerCase(
                        Locale.ROOT);

        if (tipo.startsWith(
                "application/x-www-form-urlencoded")
                || tipo.startsWith(
                        "multipart/form-data")) {

            String[] valores =
                    request.getParameterValues(
                            TOKEN_PARAMETRO);

            String[] valoresAnteriores =
                    request.getParameterValues(
                            "tokenCsrf");

            if (valores != null
                    && valoresAnteriores != null) {

                return null;
            }

            if (valores != null
                    && valores.length == 1) {

                return valores[0];
            }

            if (valores == null
                    && valoresAnteriores != null
                    && valoresAnteriores.length == 1) {

                return valoresAnteriores[0];
            }
        }

        return null;
    }

    private static boolean contieneTokenEnUrl(
            HttpServletRequest request) {

        String consulta =
                request.getQueryString();

        if (consulta == null
                || consulta.isBlank()) {

            return false;
        }

        for (String parametro : consulta.split("&")) {

            String nombre =
                    parametro.split("=", 2)[0];

            try {

                nombre =
                        URLDecoder.decode(
                                nombre,
                                StandardCharsets.UTF_8);

            } catch (IllegalArgumentException e) {

                return true;
            }

            if (TOKEN_PARAMETRO.equals(nombre)
                    || "tokenCsrf".equals(nombre)) {

                return true;
            }
        }

        return false;
    }

    private boolean esMetodoSeguro(
            String metodo) {

        return "GET".equals(metodo)
                || "HEAD".equals(metodo);
    }

    private boolean esMetodoProtegido(
            String metodo) {

        return "POST".equals(metodo);
    }

    private boolean debeGenerarToken(
            HttpServletRequest request,
            String ruta) {

        if (SesionUtil.estaAutenticado(request)) {

            return true;
        }

        return "/login".equals(ruta)
                || "/login.jsp".equals(ruta)
                || "/registro".equals(ruta)
                || "/registro.jsp".equals(ruta);
    }

    private boolean esRecursoEstatico(
            HttpServletRequest request,
            String ruta) {

        if (!esMetodoSeguro(
                request.getMethod())) {

            return false;
        }

        return "/estilos.css".equals(ruta)
                || "/menu.js".equals(ruta)
                || "/favicon.ico".equals(ruta)
                || PermisoUtil.esRecursoPublico(ruta);
    }

    private void publicarToken(
            HttpServletRequest request,
            HttpServletResponse response,
            String token) {

        request.setAttribute(
                TOKEN_SOLICITUD,
                token);

        response.setHeader(
                TOKEN_ENCABEZADO,
                token);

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

    private void responderAccesoDenegado(
            HttpServletRequest request,
            HttpServletResponse response)
            throws IOException {

        if (response.isCommitted()) {

            return;
        }

        response.resetBuffer();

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

        String mensaje =
                "No fue posible validar la seguridad de la solicitud. "
                + "Actualiza la página e inténtalo nuevamente.";

        if (requiereRespuestaJson(request)) {

            response.setStatus(
                    HttpServletResponse.SC_FORBIDDEN);

            response.setContentType(
                    "application/json;charset=UTF-8");

            Map<String, Object> resultado =
                    new LinkedHashMap<>();

            resultado.put(
                    "exito",
                    false);

            resultado.put(
                    "codigo",
                    "TOKEN_CSRF_INVALIDO");

            resultado.put(
                    "mensaje",
                    mensaje);

            resultado.put(
                    "actualizarPagina",
                    true);

            response.getWriter()
                    .write(
                            gson.toJson(resultado));

            return;
        }

        response.sendError(
                HttpServletResponse.SC_FORBIDDEN,
                mensaje);
    }

    private boolean requiereRespuestaJson(
            HttpServletRequest request) {

        String accept =
                request.getHeader("Accept");

        String contentType =
                request.getContentType();

        String solicitadoCon =
                request.getHeader(
                        "X-Requested-With");

        String formato =
                request.getParameter("formato");

        if (accept != null
                && accept.toLowerCase(Locale.ROOT)
                        .contains("application/json")) {

            return true;
        }

        if (contentType != null
                && contentType.toLowerCase(Locale.ROOT)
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

        String ruta =
                PermisoUtil.obtenerRuta(request);

        return "POST".equals(request.getMethod())
                && !"/login".equals(ruta)
                && !"/registro".equals(ruta)
                && !"/cerrar-sesion".equals(ruta);
    }

    private void registrarSolicitudRechazada(
            HttpServletRequest request,
            String motivo) {

        LOGGER.log(
                Level.WARNING,
                "Solicitud CSRF rechazada. Usuario: {0}, Método: {1}, Ruta: {2}, Motivo: {3}",
                new Object[]{
                    SesionUtil.obtenerIdUsuario(request),
                    limpiarRegistro(request.getMethod()),
                    limpiarRegistro(
                            PermisoUtil.obtenerRuta(request)),
                    limpiarRegistro(motivo)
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
                "Filtro CSRF de Dulce Placer finalizado.");
    }
}