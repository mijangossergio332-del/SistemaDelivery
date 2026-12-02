package seguridad;

import dao.UsuarioDAO;
import modelo.Usuario;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Locale;

public final class SesionUtil {

    public static final String USUARIO = "usuario";

    public static final String ID_USUARIO = "idUsuario";

    public static final String NOMBRE_USUARIO = "nombreUsuario";

    public static final String CORREO_USUARIO = "correoUsuario";

    public static final String ROL = "rol";

    public static final String FECHA_INICIO = "fechaInicioSesion";

    public static final String TOKEN_CSRF = "tokenCsrf";

    public static final String VERSION_CREDENCIALES =
            "versionCredenciales";

    public static final String ADMINISTRADOR = "ADMINISTRADOR";

    public static final String VENDEDOR = "VENDEDOR";

    public static final String CLIENTE = "CLIENTE";

    public static final int TIEMPO_INACTIVIDAD = 30 * 60;

    private static final UsuarioDAO USUARIO_DAO =
            new UsuarioDAO();

    private SesionUtil() {
    }

    public static void iniciarSesion(
            HttpServletRequest request,
            Usuario usuario) {

        if (!esUsuarioValido(usuario)) {

            throw new IllegalArgumentException(
                    "El usuario no puede iniciar sesión.");
        }

        try {

            String version =
                    USUARIO_DAO.obtenerVersionCredenciales(
                            usuario.getIdUsuario());

            iniciarSesion(request, usuario, version);

        } catch (SQLException e) {

            cerrarSesion(request);

            throw new IllegalStateException(
                    "No fue posible validar las credenciales.",
                    e);
        }
    }

    public static void iniciarSesion(
            HttpServletRequest request,
            Usuario usuario,
            String versionCredenciales)
            throws SQLException {

        if (!esUsuarioValido(usuario)) {

            throw new IllegalArgumentException(
                    "El usuario no puede iniciar sesión.");
        }

        if (!esVersionValida(versionCredenciales)) {

            throw new IllegalStateException(
                    "Las credenciales no están disponibles.");
        }

        Usuario usuarioActual =
                USUARIO_DAO.buscarPorId(
                        usuario.getIdUsuario());

        String versionActual =
                USUARIO_DAO.obtenerVersionCredenciales(
                        usuario.getIdUsuario());

        if (!esUsuarioValido(usuarioActual) ||
                !obtenerRolUsuario(usuario).equals(
                        obtenerRolUsuario(usuarioActual)) ||
                !compararVersiones(
                        versionCredenciales,
                        versionActual)) {

            cerrarSesion(request);

            throw new IllegalStateException(
                    "Las credenciales o permisos han cambiado.");
        }

        cerrarSesion(request);

        HttpSession sesion =
                request.getSession(true);

        sesion.setMaxInactiveInterval(
                TIEMPO_INACTIVIDAD);

        sesion.setAttribute(
                FECHA_INICIO,
                Instant.now());

        sesion.setAttribute(
                VERSION_CREDENCIALES,
                versionCredenciales);

        guardarUsuario(
                sesion,
                usuarioActual);
    }

    public static HttpSession obtenerSesion(
            HttpServletRequest request) {

        if (request == null) {

            return null;
        }

        return request.getSession(false);
    }

    public static Usuario obtenerUsuario(
            HttpServletRequest request) {

        HttpSession sesion =
                obtenerSesion(request);

        if (sesion == null) {

            return null;
        }

        try {

            Object atributo =
                    sesion.getAttribute(USUARIO);

            return atributo instanceof Usuario usuario
                    ? usuario
                    : null;

        } catch (IllegalStateException e) {

            return null;
        }
    }

    public static int obtenerIdUsuario(
            HttpServletRequest request) {

        Object valor =
                obtenerAtributo(
                        request,
                        ID_USUARIO);

        return valor instanceof Number numero
                ? numero.intValue()
                : 0;
    }

    public static String obtenerNombreUsuario(
            HttpServletRequest request) {

        return obtenerTexto(
                request,
                NOMBRE_USUARIO);
    }

    public static String obtenerCorreoUsuario(
            HttpServletRequest request) {

        return obtenerTexto(
                request,
                CORREO_USUARIO);
    }

    public static String obtenerRol(
            HttpServletRequest request) {

        return normalizarRol(
                obtenerTexto(request, ROL));
    }

    public static boolean estaAutenticado(
            HttpServletRequest request) {

        Usuario usuario =
                obtenerUsuario(request);

        if (!esUsuarioValido(usuario)) {

            return false;
        }

        if (obtenerIdUsuario(request) !=
                usuario.getIdUsuario()) {

            return false;
        }

        String rol =
                obtenerRol(request);

        if (!rolValido(rol) ||
                !rol.equals(
                        obtenerRolUsuario(usuario))) {

            return false;
        }

        return esVersionValida(
                obtenerVersionCredenciales(request));
    }

    public static Usuario validarSesion(
            HttpServletRequest request)
            throws SQLException {

        if (!estaAutenticado(request)) {

            cerrarSesion(request);

            return null;
        }

        int idUsuario =
                obtenerIdUsuario(request);

        String rolSesion =
                obtenerRol(request);

        String versionSesion =
                obtenerVersionCredenciales(request);

        Usuario usuarioActual =
                USUARIO_DAO.buscarPorId(idUsuario);

        if (!esUsuarioValido(usuarioActual)) {

            cerrarSesion(request);

            return null;
        }

        String rolActual =
                obtenerRolUsuario(usuarioActual);

        if (!rolSesion.equals(rolActual)) {

            cerrarSesion(request);

            return null;
        }

        String versionActual =
                USUARIO_DAO.obtenerVersionCredenciales(
                        idUsuario);

        if (!compararVersiones(
                versionSesion,
                versionActual)) {

            cerrarSesion(request);

            return null;
        }

        HttpSession sesion =
                obtenerSesion(request);

        if (sesion == null) {

            return null;
        }

        try {

            guardarUsuario(
                    sesion,
                    usuarioActual);

            return usuarioActual;

        } catch (IllegalStateException e) {

            return null;
        }
    }

    public static boolean actualizarSesion(
            HttpServletRequest request,
            Usuario usuario) {

        if (!estaAutenticado(request) ||
                !esUsuarioValido(usuario)) {

            return false;
        }

        if (usuario.getIdUsuario() !=
                obtenerIdUsuario(request)) {

            return false;
        }

        if (!obtenerRolUsuario(usuario).equals(
                obtenerRol(request))) {

            cerrarSesion(request);

            return false;
        }

        try {

            return validarSesion(request) != null;

        } catch (SQLException e) {

            cerrarSesion(request);

            return false;
        }
    }

    public static boolean tieneRol(
            HttpServletRequest request,
            String rol) {

        return estaAutenticado(request) &&
                obtenerRol(request).equals(
                        normalizarRol(rol));
    }

    public static boolean tieneAlgunRol(
            HttpServletRequest request,
            String... roles) {

        if (!estaAutenticado(request) ||
                roles == null) {

            return false;
        }

        String rolActual =
                obtenerRol(request);

        for (String rol : roles) {

            if (rolActual.equals(
                    normalizarRol(rol))) {

                return true;
            }
        }

        return false;
    }

    public static boolean esAdministrador(
            HttpServletRequest request) {

        return tieneRol(
                request,
                ADMINISTRADOR);
    }

    public static boolean esVendedor(
            HttpServletRequest request) {

        return tieneRol(
                request,
                VENDEDOR);
    }

    public static boolean esCliente(
            HttpServletRequest request) {

        return tieneRol(
                request,
                CLIENTE);
    }

    public static boolean esPersonal(
            HttpServletRequest request) {

        return tieneAlgunRol(
                request,
                ADMINISTRADOR,
                VENDEDOR);
    }

    public static boolean esUsuarioActual(
            HttpServletRequest request,
            int idUsuario) {

        return idUsuario > 0 &&
                estaAutenticado(request) &&
                obtenerIdUsuario(request) == idUsuario;
    }

    public static boolean puedeConsultarUsuario(
            HttpServletRequest request,
            int idUsuario) {

        return idUsuario > 0 &&
                (esAdministrador(request) ||
                esUsuarioActual(request, idUsuario));
    }

    public static Instant obtenerFechaInicio(
            HttpServletRequest request) {

        Object fecha =
                obtenerAtributo(
                        request,
                        FECHA_INICIO);

        if (fecha instanceof Instant instante) {

            return instante;
        }

        HttpSession sesion =
                obtenerSesion(request);

        if (sesion == null) {

            return null;
        }

        try {

            return Instant.ofEpochMilli(
                    sesion.getCreationTime());

        } catch (IllegalStateException e) {

            return null;
        }
    }

    public static long obtenerTiempoRestante(
            HttpServletRequest request) {

        HttpSession sesion =
                obtenerSesion(request);

        if (sesion == null) {

            return 0;
        }

        try {

            int tiempoMaximo =
                    sesion.getMaxInactiveInterval();

            if (tiempoMaximo <= 0) {

                return Long.MAX_VALUE;
            }

            long tiempoTranscurrido =
                    Math.max(
                            0,
                            System.currentTimeMillis() -
                            sesion.getLastAccessedTime())
                    / 1000;

            return Math.max(
                    0,
                    tiempoMaximo -
                    tiempoTranscurrido);

        } catch (IllegalStateException e) {

            return 0;
        }
    }

    public static String obtenerRutaInicio(
            HttpServletRequest request) {

        String contexto =
                request.getContextPath();

        if (!estaAutenticado(request)) {

            return contexto + "/login";
        }

        return switch (obtenerRol(request)) {

            case ADMINISTRADOR ->
                contexto + "/administrador.jsp";

            case VENDEDOR ->
                contexto + "/vendedor.jsp";

            case CLIENTE ->
                contexto + "/index.html";

            default ->
                contexto + "/login";
        };
    }

    public static void cerrarSesion(
            HttpServletRequest request) {

        HttpSession sesion =
                obtenerSesion(request);

        if (sesion != null) {

            try {

                sesion.invalidate();

            } catch (IllegalStateException e) {
            }
        }
    }

    public static String obtenerVersionCredenciales(
            HttpServletRequest request) {

        return obtenerTexto(
                request,
                VERSION_CREDENCIALES);
    }

    public static boolean compararVersiones(
            String primera,
            String segunda) {

        if (!esVersionValida(primera) ||
                !esVersionValida(segunda)) {

            return false;
        }

        return MessageDigest.isEqual(
                primera.getBytes(
                        StandardCharsets.UTF_8),
                segunda.getBytes(
                        StandardCharsets.UTF_8));
    }

    public static boolean esVersionValida(
            String version) {

        return version != null &&
                version.matches(
                        "[a-fA-F0-9]{64}");
    }

    private static void guardarUsuario(
            HttpSession sesion,
            Usuario usuario) {

        usuario.setContrasenaHash(null);

        sesion.setAttribute(
                ID_USUARIO,
                usuario.getIdUsuario());

        sesion.setAttribute(
                NOMBRE_USUARIO,
                usuario.getNombre());

        sesion.setAttribute(
                CORREO_USUARIO,
                usuario.getCorreo());

        sesion.setAttribute(
                ROL,
                obtenerRolUsuario(usuario));

        sesion.setAttribute(
                USUARIO,
                usuario);
    }

    private static boolean esUsuarioValido(
            Usuario usuario) {

        return usuario != null &&
                usuario.isActivo() &&
                usuario.getIdUsuario() > 0 &&
                usuario.getRol() != null &&
                rolValido(
                        obtenerRolUsuario(usuario));
    }

    private static String obtenerRolUsuario(
            Usuario usuario) {

        if (usuario == null ||
                usuario.getRol() == null) {

            return "";
        }

        return normalizarRol(
                usuario.getRol().getNombre());
    }

    private static boolean rolValido(
            String rol) {

        String valor =
                normalizarRol(rol);

        return ADMINISTRADOR.equals(valor) ||
                VENDEDOR.equals(valor) ||
                CLIENTE.equals(valor);
    }

    private static String normalizarRol(
            String rol) {

        return rol == null
                ? ""
                : rol.trim()
                        .toUpperCase(Locale.ROOT);
    }

    private static Object obtenerAtributo(
            HttpServletRequest request,
            String nombre) {

        HttpSession sesion =
                obtenerSesion(request);

        if (sesion == null) {

            return null;
        }

        try {

            return sesion.getAttribute(nombre);

        } catch (IllegalStateException e) {

            return null;
        }
    }

    private static String obtenerTexto(
            HttpServletRequest request,
            String nombre) {

        Object valor =
                obtenerAtributo(
                        request,
                        nombre);

        return valor instanceof String texto
                ? texto
                : "";
    }
}