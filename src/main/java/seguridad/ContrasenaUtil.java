package seguridad;

import org.mindrot.jbcrypt.BCrypt;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public final class ContrasenaUtil {

    public static final int LONGITUD_MINIMA = 8;

    public static final int LONGITUD_RECOMENDADA = 12;

    public static final int LONGITUD_MAXIMA_BYTES = 72;

    public static final int FACTOR_COSTO = 12;

    private static final SecureRandom RANDOM =
            new SecureRandom();

    private static final String MAYUSCULAS =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private static final String MINUSCULAS =
            "abcdefghijklmnopqrstuvwxyz";

    private static final String NUMEROS =
            "0123456789";

    private static final String SIMBOLOS =
            "!@#$%&*+-_=?";

    private static final String CARACTERES =
            MAYUSCULAS +
            MINUSCULAS +
            NUMEROS +
            SIMBOLOS;

    private static final Pattern PATRON_HASH =
            Pattern.compile(
                    "^\\$2a\\$(0[4-9]|[12][0-9]|3[01])\\$[./A-Za-z0-9]{53}$");

    private static final Set<String> CONTRASENAS_COMUNES =
            Set.of(
                    "12345678",
                    "123456789",
                    "1234567890",
                    "password",
                    "password123",
                    "contrasena",
                    "contraseña",
                    "contrasena123",
                    "admin123",
                    "administrador",
                    "qwerty123",
                    "qwertyuiop",
                    "abcdef123",
                    "87654321",
                    "11111111",
                    "00000000",
                    "dulceplacer",
                    "dulceplacer123",
                    "delivery123",
                    "usuario123",
                    "mexico123",
                    "bienvenido123"
            );

    private ContrasenaUtil() {
    }

    public static String generarHash(
            String contrasena) {

        validarContrasena(contrasena);

        return BCrypt.hashpw(
                contrasena,
                BCrypt.gensalt(
                        FACTOR_COSTO,
                        RANDOM));
    }

    public static boolean verificarContrasena(
            String contrasena,
            String hash) {

        if (contrasena == null ||
                contrasena.isEmpty() ||
                hash == null ||
                !esHashValido(hash)) {

            return false;
        }

        if (obtenerLongitudBytes(contrasena) >
                LONGITUD_MAXIMA_BYTES ||
                contrasena.indexOf('\0') >= 0) {

            return false;
        }

        try {

            return BCrypt.checkpw(
                    contrasena,
                    hash);

        } catch (IllegalArgumentException e) {

            return false;
        }
    }

    public static boolean esHashValido(
            String hash) {

        if (hash == null ||
                !PATRON_HASH.matcher(hash).matches()) {

            return false;
        }

        int costo = obtenerFactorCosto(hash);

        return costo >= 4 && costo <= 16;
    }

    public static boolean necesitaActualizarHash(
            String hash) {

        if (!esHashValido(hash)) {

            return true;
        }

        return obtenerFactorCosto(hash) <
                FACTOR_COSTO;
    }

    public static int obtenerFactorCosto(
            String hash) {

        if (hash == null ||
                !PATRON_HASH.matcher(hash).matches()) {

            return -1;
        }

        try {

            return Integer.parseInt(
                    hash.substring(4, 6));

        } catch (NumberFormatException e) {

            return -1;
        }
    }

    public static String actualizarHashSiNecesario(
            String contrasena,
            String hashActual) {

        if (!verificarContrasena(
                contrasena,
                hashActual)) {

            throw new IllegalArgumentException(
                    "La contraseña actual no es correcta.");
        }

        if (necesitaActualizarHash(hashActual)) {

            return BCrypt.hashpw(
                    contrasena,
                    BCrypt.gensalt(
                            FACTOR_COSTO,
                            RANDOM));
        }

        return hashActual;
    }

    public static boolean esContrasenaValida(
            String contrasena) {

        return obtenerErroresValidacion(
                contrasena).isEmpty();
    }

    public static void validarContrasena(
            String contrasena) {

        List<String> errores =
                obtenerErroresValidacion(
                        contrasena);

        if (!errores.isEmpty()) {

            throw new IllegalArgumentException(
                    String.join(" ", errores));
        }
    }

    public static List<String> obtenerErroresValidacion(
            String contrasena) {

        List<String> errores =
                new ArrayList<>();

        if (contrasena == null ||
                contrasena.isBlank()) {

            errores.add(
                    "La contraseña es obligatoria.");

            return errores;
        }

        if (contrasena.codePointCount(
                0,
                contrasena.length()) <
                LONGITUD_MINIMA) {

            errores.add(
                    "La contraseña debe contener al menos " +
                    LONGITUD_MINIMA +
                    " caracteres.");
        }

        if (obtenerLongitudBytes(contrasena) >
                LONGITUD_MAXIMA_BYTES) {

            errores.add(
                    "La contraseña no puede superar los " +
                    LONGITUD_MAXIMA_BYTES +
                    " bytes en UTF-8.");
        }

        if (contrasena.codePoints()
                .anyMatch(Character::isISOControl)) {

            errores.add(
                    "La contraseña contiene caracteres de control no permitidos.");
        }

        if (esContrasenaComun(contrasena)) {

            errores.add(
                    "La contraseña es demasiado común.");
        }

        if (tieneCaracteresRepetidos(contrasena)) {

            errores.add(
                    "La contraseña no puede estar formada por un solo carácter repetido.");
        }

        return errores;
    }

    public static boolean coinciden(
            String contrasena,
            String confirmacion) {

        return contrasena != null &&
                confirmacion != null &&
                contrasena.equals(confirmacion);
    }

    public static void validarConfirmacion(
            String contrasena,
            String confirmacion) {

        validarContrasena(contrasena);

        if (!coinciden(
                contrasena,
                confirmacion)) {

            throw new IllegalArgumentException(
                    "Las contraseñas no coinciden.");
        }
    }

    public static void validarCambioContrasena(
            String contrasenaActual,
            String nuevaContrasena,
            String confirmacion,
            String hashActual) {

        if (!verificarContrasena(
                contrasenaActual,
                hashActual)) {

            throw new IllegalArgumentException(
                    "La contraseña actual es incorrecta.");
        }

        validarConfirmacion(
                nuevaContrasena,
                confirmacion);

        if (verificarContrasena(
                nuevaContrasena,
                hashActual)) {

            throw new IllegalArgumentException(
                    "La nueva contraseña debe ser diferente a la actual.");
        }
    }

    public static boolean esContrasenaComun(
            String contrasena) {

        if (contrasena == null) {

            return false;
        }

        String normalizada =
                contrasena.trim()
                        .toLowerCase(Locale.ROOT);

        return CONTRASENAS_COMUNES
                .contains(normalizada);
    }

    public static boolean tieneCaracteresRepetidos(
            String contrasena) {

        if (contrasena == null ||
                contrasena.isEmpty()) {

            return false;
        }

        return contrasena.codePoints()
                .distinct()
                .count() == 1;
    }

    public static boolean contieneMayusculas(
            String contrasena) {

        return contrasena != null &&
                contrasena.codePoints()
                        .anyMatch(
                                Character::isUpperCase);
    }

    public static boolean contieneMinusculas(
            String contrasena) {

        return contrasena != null &&
                contrasena.codePoints()
                        .anyMatch(
                                Character::isLowerCase);
    }

    public static boolean contieneNumeros(
            String contrasena) {

        return contrasena != null &&
                contrasena.codePoints()
                        .anyMatch(
                                Character::isDigit);
    }

    public static boolean contieneSimbolos(
            String contrasena) {

        return contrasena != null &&
                contrasena.codePoints()
                        .anyMatch(
                                caracter ->
                                        !Character.isLetterOrDigit(caracter) &&
                                        !Character.isWhitespace(caracter) &&
                                        !Character.isISOControl(caracter));
    }

    public static int obtenerLongitudBytes(
            String contrasena) {

        if (contrasena == null) {

            return 0;
        }

        return contrasena.getBytes(
                StandardCharsets.UTF_8).length;
    }

    public static int obtenerNivelSeguridad(
            String contrasena) {

        if (!esContrasenaValida(contrasena)) {

            return 0;
        }

        int puntuacion = 1;

        int longitud =
                contrasena.codePointCount(
                        0,
                        contrasena.length());

        if (longitud >= 12) {

            puntuacion++;
        }

        if (longitud >= 16) {

            puntuacion++;
        }

        if (contieneMayusculas(contrasena) &&
                contieneMinusculas(contrasena)) {

            puntuacion++;
        }

        if (contieneNumeros(contrasena)) {

            puntuacion++;
        }

        if (contieneSimbolos(contrasena)) {

            puntuacion++;
        }

        return Math.min(
                puntuacion,
                6);
    }

    public static String obtenerClasificacionSeguridad(
            String contrasena) {

        int nivel =
                obtenerNivelSeguridad(
                        contrasena);

        return switch (nivel) {

            case 0 -> "No válida";

            case 1, 2 -> "Baja";

            case 3, 4 -> "Media";

            case 5 -> "Alta";

            case 6 -> "Muy alta";

            default -> "No determinada";
        };
    }

    public static String generarContrasenaTemporal() {

        return generarContrasenaTemporal(16);
    }

    public static String generarContrasenaTemporal(
            int longitud) {

        if (longitud < 12 ||
                longitud > LONGITUD_MAXIMA_BYTES) {

            throw new IllegalArgumentException(
                    "La longitud debe estar entre 12 y 72 caracteres.");
        }

        List<Character> caracteres =
                new ArrayList<>();

        caracteres.add(
                obtenerCaracterAleatorio(
                        MAYUSCULAS));

        caracteres.add(
                obtenerCaracterAleatorio(
                        MINUSCULAS));

        caracteres.add(
                obtenerCaracterAleatorio(
                        NUMEROS));

        caracteres.add(
                obtenerCaracterAleatorio(
                        SIMBOLOS));

        while (caracteres.size() < longitud) {

            caracteres.add(
                    obtenerCaracterAleatorio(
                            CARACTERES));
        }

        Collections.shuffle(
                caracteres,
                RANDOM);

        StringBuilder contrasena =
                new StringBuilder();

        for (Character caracter : caracteres) {

            contrasena.append(caracter);
        }

        return contrasena.toString();
    }

    private static char obtenerCaracterAleatorio(
            String caracteres) {

        return caracteres.charAt(
                RANDOM.nextInt(
                        caracteres.length()));
    }
}