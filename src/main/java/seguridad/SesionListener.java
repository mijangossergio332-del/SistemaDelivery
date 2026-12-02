package seguridad;

import modelo.Usuario;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionListener;
import jakarta.servlet.http.HttpSessionAttributeListener;
import jakarta.servlet.http.HttpSessionBindingEvent;
import jakarta.servlet.http.HttpSessionIdListener;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.HashMap;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

public class SesionListener implements
        HttpSessionListener,
        HttpSessionAttributeListener,
        HttpSessionIdListener,
        ServletContextListener {

    private static final Logger LOGGER =
            Logger.getLogger(
                    SesionListener.class.getName());

    private static final Object CANDADO =
            new Object();

    private static final Map<String, RegistroSesion> SESIONES =
            new HashMap<>();

    private static long totalSesionesCreadas = 0;

    private static long totalSesionesDestruidas = 0;

    private static long totalAutenticaciones = 0;

    private static long maximoSesionesSimultaneas = 0;

    private static Instant inicioAplicacion =
            Instant.now();

    private static final class RegistroSesion {

        private final Instant fechaCreacion;

        private int idUsuario;

        private String rol;

        private boolean autenticada;

        private RegistroSesion() {

            this.fechaCreacion =
                    Instant.now();

            this.idUsuario = 0;

            this.rol = "";

            this.autenticada = false;
        }
    }

    @Override
    public void contextInitialized(
            ServletContextEvent evento) {

        synchronized (CANDADO) {

            SESIONES.clear();

            totalSesionesCreadas = 0;

            totalSesionesDestruidas = 0;

            totalAutenticaciones = 0;

            maximoSesionesSimultaneas = 0;

            inicioAplicacion =
                    Instant.now();
        }

        ControlIntentos.limpiarTodosLosRegistros();

        LOGGER.info(
                "Sistema de seguridad de Dulce Placer iniciado.");
    }

    @Override
    public void contextDestroyed(
            ServletContextEvent evento) {

        LOGGER.log(
                Level.INFO,
                "Dulce Placer finalizado. Sesiones creadas: {0}, Autenticaciones: {1}",
                new Object[]{
                    obtenerTotalSesionesCreadas(),
                    obtenerTotalAutenticaciones()
                });

        synchronized (CANDADO) {

            SESIONES.clear();
        }

        ControlIntentos.limpiarTodosLosRegistros();
    }

    @Override
    public void sessionCreated(
            HttpSessionEvent evento) {

        HttpSession sesion =
                evento.getSession();

        sesion.setMaxInactiveInterval(
                SesionUtil.TIEMPO_INACTIVIDAD);

        synchronized (CANDADO) {

            if (!SESIONES.containsKey(
                    sesion.getId())) {

                SESIONES.put(
                        sesion.getId(),
                        new RegistroSesion());

                totalSesionesCreadas++;

                maximoSesionesSimultaneas =
                        Math.max(
                                maximoSesionesSimultaneas,
                                SESIONES.size());
            }
        }

        LOGGER.log(
                Level.FINE,
                "Nueva sesión HTTP creada. Sesiones activas: {0}",
                obtenerSesionesActivas());
    }

    @Override
    public void sessionDestroyed(
            HttpSessionEvent evento) {

        String idSesion =
                evento.getSession().getId();

        RegistroSesion registro;

        synchronized (CANDADO) {

            registro =
                    SESIONES.remove(idSesion);

            if (registro != null) {

                totalSesionesDestruidas++;
            }
        }

        if (registro != null &&
                registro.autenticada) {

            LOGGER.log(
                    Level.INFO,
                    "Sesión finalizada. Usuario: {0}, Rol: {1}",
                    new Object[]{
                        registro.idUsuario,
                        registro.rol
                    });
        }

        LOGGER.log(
                Level.FINE,
                "Sesión HTTP destruida. Sesiones activas: {0}",
                obtenerSesionesActivas());
    }

    @Override
    public void attributeAdded(
            HttpSessionBindingEvent evento) {

        if (SesionUtil.USUARIO.equals(
                evento.getName())) {

            actualizarUsuarioSesion(
                    evento.getSession());
        }
    }

    @Override
    public void attributeRemoved(
            HttpSessionBindingEvent evento) {

        if (SesionUtil.USUARIO.equals(
                evento.getName())) {

            eliminarUsuarioSesion(
                    evento.getSession().getId());
        }
    }

    @Override
    public void attributeReplaced(
            HttpSessionBindingEvent evento) {

        if (SesionUtil.USUARIO.equals(
                evento.getName())) {

            actualizarUsuarioSesion(
                    evento.getSession());
        }
    }

    @Override
    public void sessionIdChanged(
            HttpSessionEvent evento,
            String idAnterior) {

        String idNuevo =
                evento.getSession().getId();

        synchronized (CANDADO) {

            RegistroSesion registro =
                    SESIONES.remove(idAnterior);

            if (registro != null) {

                SESIONES.put(
                        idNuevo,
                        registro);
            }
        }

        LOGGER.fine(
                "Identificador de sesión renovado.");
    }

    private void actualizarUsuarioSesion(
            HttpSession sesion) {

        Object atributo;

        try {

            atributo =
                    sesion.getAttribute(
                            SesionUtil.USUARIO);

        } catch (IllegalStateException e) {

            return;
        }

        if (!(atributo instanceof Usuario usuario) ||
                !usuario.isActivo() ||
                usuario.getIdUsuario() <= 0 ||
                usuario.getRol() == null) {

            eliminarUsuarioSesion(
                    sesion.getId());

            return;
        }

        String rol =
                normalizarRol(
                        usuario.getRol().getNombre());

        if (!PermisoUtil.rolValido(rol)) {

            eliminarUsuarioSesion(
                    sesion.getId());

            return;
        }

        boolean nuevaAutenticacion = false;

        synchronized (CANDADO) {

            RegistroSesion registro =
                    SESIONES.get(
                            sesion.getId());

            if (registro == null) {

                return;
            }

            if (!registro.autenticada ||
                    registro.idUsuario !=
                    usuario.getIdUsuario()) {

                totalAutenticaciones++;

                nuevaAutenticacion = true;
            }

            registro.idUsuario =
                    usuario.getIdUsuario();

            registro.rol =
                    rol;

            registro.autenticada =
                    true;
        }

        if (nuevaAutenticacion) {

            LOGGER.log(
                    Level.INFO,
                    "Usuario autenticado. ID: {0}, Rol: {1}",
                    new Object[]{
                        usuario.getIdUsuario(),
                        rol
                    });
        }
    }

    private void eliminarUsuarioSesion(
            String idSesion) {

        synchronized (CANDADO) {

            RegistroSesion registro =
                    SESIONES.get(idSesion);

            if (registro != null) {

                registro.idUsuario = 0;

                registro.rol = "";

                registro.autenticada = false;
            }
        }
    }

    public static int obtenerSesionesActivas() {

        synchronized (CANDADO) {

            return SESIONES.size();
        }
    }

    public static int obtenerSesionesAutenticadas() {

        synchronized (CANDADO) {

            int total = 0;

            for (RegistroSesion registro :
                    SESIONES.values()) {

                if (registro.autenticada) {

                    total++;
                }
            }

            return total;
        }
    }

    public static int obtenerSesionesAnonimas() {

        synchronized (CANDADO) {

            int total = 0;

            for (RegistroSesion registro :
                    SESIONES.values()) {

                if (!registro.autenticada) {

                    total++;
                }
            }

            return total;
        }
    }

    public static int obtenerSesionesPorRol(
            String rol) {

        String rolNormalizado =
                normalizarRol(rol);

        if (!PermisoUtil.rolValido(
                rolNormalizado)) {

            return 0;
        }

        synchronized (CANDADO) {

            int total = 0;

            for (RegistroSesion registro :
                    SESIONES.values()) {

                if (registro.autenticada &&
                        rolNormalizado.equals(
                                registro.rol)) {

                    total++;
                }
            }

            return total;
        }
    }

    public static int obtenerAdministradoresConectados() {

        return obtenerSesionesPorRol(
                SesionUtil.ADMINISTRADOR);
    }

    public static int obtenerVendedoresConectados() {

        return obtenerSesionesPorRol(
                SesionUtil.VENDEDOR);
    }

    public static int obtenerClientesConectados() {

        return obtenerSesionesPorRol(
                SesionUtil.CLIENTE);
    }

    public static int obtenerSesionesUsuario(
            int idUsuario) {

        if (idUsuario <= 0) {

            return 0;
        }

        synchronized (CANDADO) {

            int total = 0;

            for (RegistroSesion registro :
                    SESIONES.values()) {

                if (registro.autenticada &&
                        registro.idUsuario == idUsuario) {

                    total++;
                }
            }

            return total;
        }
    }

    public static boolean estaUsuarioConectado(
            int idUsuario) {

        return obtenerSesionesUsuario(
                idUsuario) > 0;
    }

    public static int obtenerUsuariosConectados() {

        synchronized (CANDADO) {

            return (int) SESIONES.values()
                    .stream()
                    .filter(
                            registro ->
                                    registro.autenticada)
                    .map(
                            registro ->
                                    registro.idUsuario)
                    .distinct()
                    .count();
        }
    }

    public static long obtenerTotalSesionesCreadas() {

        synchronized (CANDADO) {

            return totalSesionesCreadas;
        }
    }

    public static long obtenerTotalSesionesDestruidas() {

        synchronized (CANDADO) {

            return totalSesionesDestruidas;
        }
    }

    public static long obtenerTotalAutenticaciones() {

        synchronized (CANDADO) {

            return totalAutenticaciones;
        }
    }

    public static long obtenerMaximoSesionesSimultaneas() {

        synchronized (CANDADO) {

            return maximoSesionesSimultaneas;
        }
    }

    public static Instant obtenerInicioAplicacion() {

        synchronized (CANDADO) {

            return inicioAplicacion;
        }
    }

    public static long obtenerTiempoAplicacionSegundos() {

        synchronized (CANDADO) {

            return Math.max(
                    0,
                    Instant.now().getEpochSecond() -
                    inicioAplicacion.getEpochSecond());
        }
    }

    public static Map<String, Integer>
            obtenerSesionesPorRol() {

        synchronized (CANDADO) {

            Map<String, Integer> resultado =
                    new LinkedHashMap<>();

            resultado.put(
                    SesionUtil.ADMINISTRADOR,
                    obtenerAdministradoresConectados());

            resultado.put(
                    SesionUtil.VENDEDOR,
                    obtenerVendedoresConectados());

            resultado.put(
                    SesionUtil.CLIENTE,
                    obtenerClientesConectados());

            return resultado;
        }
    }

    public static Map<String, Object>
            obtenerEstadisticas() {

        synchronized (CANDADO) {

            Map<String, Object> resultado =
                    new LinkedHashMap<>();

            resultado.put(
                    "sesionesActivas",
                    obtenerSesionesActivas());

            resultado.put(
                    "sesionesAutenticadas",
                    obtenerSesionesAutenticadas());

            resultado.put(
                    "sesionesAnonimas",
                    obtenerSesionesAnonimas());

            resultado.put(
                    "usuariosConectados",
                    obtenerUsuariosConectados());

            resultado.put(
                    "administradoresConectados",
                    obtenerAdministradoresConectados());

            resultado.put(
                    "vendedoresConectados",
                    obtenerVendedoresConectados());

            resultado.put(
                    "clientesConectados",
                    obtenerClientesConectados());

            resultado.put(
                    "totalSesionesCreadas",
                    totalSesionesCreadas);

            resultado.put(
                    "totalSesionesDestruidas",
                    totalSesionesDestruidas);

            resultado.put(
                    "totalAutenticaciones",
                    totalAutenticaciones);

            resultado.put(
                    "maximoSesionesSimultaneas",
                    maximoSesionesSimultaneas);

            resultado.put(
                    "inicioAplicacion",
                    inicioAplicacion.toString());

            resultado.put(
                    "tiempoAplicacionSegundos",
                    obtenerTiempoAplicacionSegundos());

            resultado.put(
                    "sesionesPorRol",
                    obtenerSesionesPorRol());

            return resultado;
        }
    }

    private static String normalizarRol(
            String rol) {

        return rol == null
                ? ""
                : rol.trim()
                        .toUpperCase(Locale.ROOT);
    }
}