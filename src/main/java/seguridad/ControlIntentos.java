package seguridad;

import jakarta.servlet.http.HttpServletRequest;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;

public final class ControlIntentos {

    public static final int MAX_INTENTOS = 5;

    public static final int MAX_INTENTOS_IP = 30;

    public static final int MINUTOS_BLOQUEO = 15;

    public static final int MINUTOS_VENTANA = 15;

    private static final int MAX_REGISTROS = 50000;

    private static final Duration DURACION_BLOQUEO =
            Duration.ofMinutes(MINUTOS_BLOQUEO);

    private static final Duration VENTANA_INTENTOS =
            Duration.ofMinutes(MINUTOS_VENTANA);

    private static final Map<String, RegistroIntentos> INTENTOS =
            new HashMap<>();

    private static final Object CANDADO =
            new Object();

    private static Instant ultimaLimpieza =
            Instant.EPOCH;

    private ControlIntentos() {
    }

    private static final class RegistroIntentos {

        private int intentos;

        private Instant primerIntento;

        private Instant ultimoIntento;

        private Instant bloqueadoHasta;

        private RegistroIntentos(Instant ahora) {

            this.intentos = 0;

            this.primerIntento = ahora;

            this.ultimoIntento = ahora;

            this.bloqueadoHasta = null;
        }
    }

    public static boolean permitirIntento(
            String correo,
            String direccionIp) {

        synchronized (CANDADO) {

            Instant ahora =
                    Instant.now();

            limpiarRegistrosSiNecesario(ahora);

            String claveCorreo =
                    generarClaveCorreo(correo);

            String claveIp =
                    generarClaveIp(direccionIp);

            if (estaBloqueadoInterno(
                    claveCorreo, ahora) ||
                    estaBloqueadoInterno(
                            claveIp, ahora)) {

                return false;
            }

            int nuevosRegistros = 0;

            if (!INTENTOS.containsKey(claveCorreo)) {

                nuevosRegistros++;
            }

            if (!INTENTOS.containsKey(claveIp)) {

                nuevosRegistros++;
            }

            if (INTENTOS.size() + nuevosRegistros >
                    MAX_REGISTROS) {

                return false;
            }

            registrarIntento(
                    claveCorreo,
                    MAX_INTENTOS,
                    ahora);

            registrarIntento(
                    claveIp,
                    MAX_INTENTOS_IP,
                    ahora);

            return true;
        }
    }

    private static void registrarIntento(
            String clave,
            int limite,
            Instant ahora) {

        RegistroIntentos registro =
                INTENTOS.computeIfAbsent(
                        clave,
                        k -> new RegistroIntentos(ahora));

        if (registro.bloqueadoHasta != null &&
                !ahora.isBefore(
                        registro.bloqueadoHasta)) {

            reiniciarRegistro(
                    registro,
                    ahora);
        }

        if (!ahora.isBefore(
                registro.primerIntento.plus(
                        VENTANA_INTENTOS))) {

            reiniciarRegistro(
                    registro,
                    ahora);
        }

        registro.intentos++;

        registro.ultimoIntento =
                ahora;

        if (registro.intentos >= limite) {

            registro.bloqueadoHasta =
                    ahora.plus(
                            DURACION_BLOQUEO);
        }
    }

    public static boolean permitirIntento(
            HttpServletRequest request,
            String correo) {

        return permitirIntento(
                correo,
                obtenerDireccionIp(request));
    }

    public static boolean estaBloqueado(
            String correo,
            String direccionIp) {

        synchronized (CANDADO) {

            Instant ahora =
                    Instant.now();

            return estaBloqueadoInterno(
                    generarClaveCorreo(correo),
                    ahora) ||
                    estaBloqueadoInterno(
                            generarClaveIp(direccionIp),
                            ahora);
        }
    }

    public static boolean estaBloqueado(
            HttpServletRequest request,
            String correo) {

        return estaBloqueado(
                correo,
                obtenerDireccionIp(request));
    }

    public static boolean estaCorreoBloqueado(
            String correo) {

        synchronized (CANDADO) {

            return estaBloqueadoInterno(
                    generarClaveCorreo(correo),
                    Instant.now());
        }
    }

    public static boolean estaIpBloqueada(
            String direccionIp) {

        synchronized (CANDADO) {

            return estaBloqueadoInterno(
                    generarClaveIp(direccionIp),
                    Instant.now());
        }
    }

    private static boolean estaBloqueadoInterno(
            String clave,
            Instant ahora) {

        RegistroIntentos registro =
                INTENTOS.get(clave);

        if (registro == null) {

            return false;
        }

        if (registro.bloqueadoHasta != null) {

            if (ahora.isBefore(
                    registro.bloqueadoHasta)) {

                return true;
            }

            INTENTOS.remove(clave);

            return false;
        }

        if (!ahora.isBefore(
                registro.primerIntento.plus(
                        VENTANA_INTENTOS))) {

            INTENTOS.remove(clave);
        }

        return false;
    }

    public static void registrarIntentoExitoso(
            String correo) {

        synchronized (CANDADO) {

            INTENTOS.remove(
                    generarClaveCorreo(correo));
        }
    }

    public static int obtenerIntentosCorreo(
            String correo) {

        synchronized (CANDADO) {

            return obtenerIntentos(
                    generarClaveCorreo(correo),
                    Instant.now());
        }
    }

    public static int obtenerIntentosIp(
            String direccionIp) {

        synchronized (CANDADO) {

            return obtenerIntentos(
                    generarClaveIp(direccionIp),
                    Instant.now());
        }
    }

    private static int obtenerIntentos(
            String clave,
            Instant ahora) {

        estaBloqueadoInterno(
                clave,
                ahora);

        RegistroIntentos registro =
                INTENTOS.get(clave);

        return registro == null
                ? 0
                : registro.intentos;
    }

    public static int obtenerIntentosRestantes(
            String correo,
            String direccionIp) {

        synchronized (CANDADO) {

            Instant ahora =
                    Instant.now();

            String claveCorreo =
                    generarClaveCorreo(correo);

            String claveIp =
                    generarClaveIp(direccionIp);

            if (estaBloqueadoInterno(
                    claveCorreo, ahora) ||
                    estaBloqueadoInterno(
                            claveIp, ahora)) {

                return 0;
            }

            int restantesCorreo =
                    MAX_INTENTOS -
                    obtenerIntentos(
                            claveCorreo,
                            ahora);

            int restantesIp =
                    MAX_INTENTOS_IP -
                    obtenerIntentos(
                            claveIp,
                            ahora);

            return Math.max(
                    0,
                    Math.min(
                            restantesCorreo,
                            restantesIp));
        }
    }

    public static int obtenerIntentosRestantes(
            HttpServletRequest request,
            String correo) {

        return obtenerIntentosRestantes(
                correo,
                obtenerDireccionIp(request));
    }

    public static long obtenerSegundosBloqueo(
            String correo,
            String direccionIp) {

        synchronized (CANDADO) {

            Instant ahora =
                    Instant.now();

            long bloqueoCorreo =
                    obtenerTiempoBloqueo(
                            generarClaveCorreo(correo),
                            ahora);

            long bloqueoIp =
                    obtenerTiempoBloqueo(
                            generarClaveIp(direccionIp),
                            ahora);

            return Math.max(
                    bloqueoCorreo,
                    bloqueoIp);
        }
    }

    public static long obtenerSegundosBloqueo(
            HttpServletRequest request,
            String correo) {

        return obtenerSegundosBloqueo(
                correo,
                obtenerDireccionIp(request));
    }

    private static long obtenerTiempoBloqueo(
            String clave,
            Instant ahora) {

        if (!estaBloqueadoInterno(
                clave,
                ahora)) {

            return 0;
        }

        RegistroIntentos registro =
                INTENTOS.get(clave);

        if (registro == null ||
                registro.bloqueadoHasta == null) {

            return 0;
        }

        Duration restante =
                Duration.between(
                        ahora,
                        registro.bloqueadoHasta);

        return Math.max(
                0,
                restante.getSeconds() +
                (restante.getNano() > 0 ? 1 : 0));
    }

    public static long obtenerMinutosBloqueo(
            String correo,
            String direccionIp) {

        long segundos =
                obtenerSegundosBloqueo(
                        correo,
                        direccionIp);

        return (segundos + 59) / 60;
    }

    public static String obtenerMensajeBloqueo(
            String correo,
            String direccionIp) {

        long minutos =
                obtenerMinutosBloqueo(
                        correo,
                        direccionIp);

        if (minutos <= 0) {

            return "Demasiados intentos de acceso. " +
                    "Intenta nuevamente más tarde.";
        }

        return "Demasiados intentos de acceso. " +
                "Intenta nuevamente en " +
                minutos +
                (minutos == 1
                        ? " minuto."
                        : " minutos.");
    }

    public static String obtenerMensajeBloqueo(
            HttpServletRequest request,
            String correo) {

        return obtenerMensajeBloqueo(
                correo,
                obtenerDireccionIp(request));
    }

    public static void desbloquearCorreo(
            String correo) {

        synchronized (CANDADO) {

            INTENTOS.remove(
                    generarClaveCorreo(correo));
        }
    }

    public static void desbloquearIp(
            String direccionIp) {

        synchronized (CANDADO) {

            INTENTOS.remove(
                    generarClaveIp(direccionIp));
        }
    }

    public static int contarRegistros() {

        synchronized (CANDADO) {

            limpiarRegistrosExpirados(
                    Instant.now());

            return INTENTOS.size();
        }
    }

    public static int contarBloqueosActivos() {

        synchronized (CANDADO) {

            Instant ahora =
                    Instant.now();

            limpiarRegistrosExpirados(ahora);

            int total = 0;

            for (RegistroIntentos registro :
                    INTENTOS.values()) {

                if (registro.bloqueadoHasta != null &&
                        ahora.isBefore(
                                registro.bloqueadoHasta)) {

                    total++;
                }
            }

            return total;
        }
    }

    public static void limpiarRegistrosExpirados() {

        synchronized (CANDADO) {

            limpiarRegistrosExpirados(
                    Instant.now());
        }
    }

    private static void limpiarRegistrosSiNecesario(
            Instant ahora) {

        if (INTENTOS.size() >= MAX_REGISTROS - 2 ||
                !ahora.isBefore(
                        ultimaLimpieza.plusSeconds(60))) {

            limpiarRegistrosExpirados(ahora);
        }
    }

    private static void limpiarRegistrosExpirados(
            Instant ahora) {

        Iterator<Map.Entry<String, RegistroIntentos>>
                iterador =
                INTENTOS.entrySet().iterator();

        while (iterador.hasNext()) {

            RegistroIntentos registro =
                    iterador.next().getValue();

            if (registro.bloqueadoHasta != null) {

                if (!ahora.isBefore(
                        registro.bloqueadoHasta)) {

                    iterador.remove();
                }

            } else if (!ahora.isBefore(
                    registro.primerIntento.plus(
                            VENTANA_INTENTOS))) {

                iterador.remove();
            }
        }

        ultimaLimpieza =
                ahora;
    }

    private static void reiniciarRegistro(
            RegistroIntentos registro,
            Instant ahora) {

        registro.intentos = 0;

        registro.primerIntento = ahora;

        registro.ultimoIntento = ahora;

        registro.bloqueadoHasta = null;
    }

    public static String obtenerDireccionIp(
            HttpServletRequest request) {

        if (request == null) {

            return "desconocida";
        }

        return normalizarIp(
                request.getRemoteAddr());
    }

    private static String generarClaveCorreo(
            String correo) {

        return "CORREO:" +
                normalizarCorreo(correo);
    }

    private static String generarClaveIp(
            String direccionIp) {

        return "IP:" +
                normalizarIp(direccionIp);
    }

    private static String normalizarCorreo(
            String correo) {

        if (correo == null ||
                correo.isBlank()) {

            return "desconocido";
        }

        String normalizado =
                correo.trim()
                        .toLowerCase(Locale.ROOT);

        if (normalizado.length() > 150) {

            return "correo-invalido";
        }

        return normalizado;
    }

    private static String normalizarIp(
            String direccionIp) {

        if (direccionIp == null ||
                direccionIp.isBlank()) {

            return "desconocida";
        }

        String normalizada =
                direccionIp.trim()
                        .toLowerCase(Locale.ROOT);

        if (normalizada.length() > 64) {

            return "direccion-invalida";
        }

        return normalizada;
    }

    public static void limpiarTodosLosRegistros() {

        synchronized (CANDADO) {

            INTENTOS.clear();

            ultimaLimpieza =
                    Instant.EPOCH;
        }
    }
}