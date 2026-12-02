package controlador;

import dao.UsuarioDAO;
import modelo.Usuario;
import modelo.Rol;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/usuarios")
public class UsuarioServlet extends HttpServlet {

    private static final Logger LOGGER =
            Logger.getLogger(UsuarioServlet.class.getName());

    private static final Set<String> ROLES =
            Set.of(
                    "ADMINISTRADOR",
                    "VENDEDOR",
                    "CLIENTE"
            );

    private final UsuarioDAO usuarioDAO =
            new UsuarioDAO();

    private final Gson gson = new GsonBuilder()
            .serializeNulls()
            .registerTypeAdapter(
                    LocalDateTime.class,
                    (JsonSerializer<LocalDateTime>)
                            (fecha, tipo, contexto) ->
                                    new JsonPrimitive(fecha.toString()))
            .create();

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        configurarRespuesta(request, response);

        try {

            Usuario actual =
                    obtenerUsuarioSesion(request, response);

            if (actual == null) {
                return;
            }

            String accion =
                    obtenerParametro(request, "accion");

            if ("perfil".equals(accion)) {

                escribirJson(
                        response,
                        convertirUsuario(actual));

                return;
            }

            if (!verificarAdministrador(actual, response)) {
                return;
            }

            switch (accion) {

                case "listar":
                case "buscar":
                case "rol":
                case "estado":

                    escribirJson(
                            response,
                            convertirUsuarios(
                                    obtenerUsuarios(request)));

                    break;

                case "detalle":

                    mostrarDetalle(request, response);

                    break;

                case "activos":

                    escribirJson(
                            response,
                            convertirUsuarios(
                                    usuarioDAO.listarActivos()));

                    break;

                case "inactivos":

                    escribirJson(
                            response,
                            convertirUsuarios(
                                    usuarioDAO.listar()
                                            .stream()
                                            .filter(u -> !u.isActivo())
                                            .toList()));

                    break;

                case "administradores":

                    escribirJson(
                            response,
                            convertirUsuarios(
                                    usuarioDAO.listarPorRol(
                                            "ADMINISTRADOR")));

                    break;

                case "vendedores":

                    escribirJson(
                            response,
                            convertirUsuarios(
                                    usuarioDAO.listarPorRol(
                                            "VENDEDOR")));

                    break;

                case "clientes":

                    escribirJson(
                            response,
                            convertirUsuarios(
                                    usuarioDAO.listarPorRol(
                                            "CLIENTE")));

                    break;

                case "vendedoresActivos":

                    escribirJson(
                            response,
                            convertirUsuarios(
                                    usuarioDAO.listarPorRol(
                                            "VENDEDOR")
                                            .stream()
                                            .filter(Usuario::isActivo)
                                            .toList()));

                    break;

                case "clientesActivos":

                    escribirJson(
                            response,
                            convertirUsuarios(
                                    usuarioDAO.listarPorRol(
                                            "CLIENTE")
                                            .stream()
                                            .filter(Usuario::isActivo)
                                            .toList()));

                    break;

                case "roles":

                    escribirJson(
                            response,
                            usuarioDAO.listarRoles());

                    break;

                case "resumen":

                    escribirJson(
                            response,
                            obtenerResumen());

                    break;

                case "nuevo":

                    request.setAttribute(
                            "usuarioEditar",
                            new Usuario());

                    request.setAttribute(
                            "modo",
                            "registrar");

                    administrar(request, response);

                    break;

                case "editar":

                    mostrarEdicion(request, response);

                    break;

                case "administrar":
                case "":

                    administrar(request, response);

                    break;

                default:

                    escribirError(
                            response,
                            HttpServletResponse.SC_BAD_REQUEST,
                            "Acción no válida.");

                    break;
            }

        } catch (IllegalArgumentException e) {

            escribirError(
                    response,
                    HttpServletResponse.SC_BAD_REQUEST,
                    e.getMessage());

        } catch (IllegalStateException e) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    e.getMessage());

        } catch (SQLException e) {

            gestionarErrorSQL(response, e);
        }
    }

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        configurarRespuesta(request, response);

        try {

            Usuario actual =
                    obtenerUsuarioSesion(request, response);

            if (actual == null) {
                return;
            }

            String accion =
                    obtenerParametro(request, "accion");

            switch (accion) {

                case "actualizarPerfil":

                    actualizarPerfil(
                            request,
                            response,
                            actual);

                    return;

                case "cambiarContrasena":

                    cambiarContrasena(
                            request,
                            response,
                            actual);

                    return;

                default:

                    break;
            }

            if (!verificarAdministrador(actual, response)) {
                return;
            }

            switch (accion) {

                case "registrar":

                    registrarUsuario(
                            request,
                            response,
                            actual);

                    break;

                case "actualizar":

                    actualizarUsuario(
                            request,
                            response,
                            actual);

                    break;

                case "cambiarRol":

                    cambiarRol(
                            request,
                            response,
                            actual);

                    break;

                case "activar":

                    cambiarEstado(
                            request,
                            response,
                            actual,
                            true);

                    break;

                case "desactivar":

                    cambiarEstado(
                            request,
                            response,
                            actual,
                            false);

                    break;

                case "cambiarEstado":

                    cambiarEstado(
                            request,
                            response,
                            actual,
                            obtenerEstadoActivo(request));

                    break;

                case "restablecerContrasena":

                    restablecerContrasena(
                            request,
                            response,
                            actual);

                    break;

                default:

                    escribirError(
                            response,
                            HttpServletResponse.SC_BAD_REQUEST,
                            "Acción no válida.");

                    break;
            }

        } catch (IllegalArgumentException e) {

            escribirError(
                    response,
                    HttpServletResponse.SC_BAD_REQUEST,
                    e.getMessage());

        } catch (IllegalStateException e) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    e.getMessage());

        } catch (SQLException e) {

            gestionarErrorSQL(response, e);
        }
    }

    private void registrarUsuario(
            HttpServletRequest request,
            HttpServletResponse response,
            Usuario administrador)
            throws SQLException, IOException {

        Usuario usuario = new Usuario();

        asignarDatosUsuario(request, usuario);

        Rol rol = obtenerRol(request);

        usuario.setIdRol(rol.getIdRol());

        usuario.setRol(rol);

        usuario.setActivo(true);

        String contrasena =
                request.getParameter("contrasena");

        String confirmar =
                request.getParameter("confirmarContrasena");

        validarContrasena(contrasena, confirmar);

        if (usuarioDAO.existeCorreo(usuario.getCorreo())) {

            throw new IllegalStateException(
                    "El correo electrónico ya está registrado.");
        }

        if ("ADMINISTRADOR".equals(obtenerNombreRol(usuario))) {

            if (!verificarContrasenaAdministrador(
                    request,
                    response,
                    administrador)) {

                return;
            }
        }

        boolean registrado =
                usuarioDAO.registrar(
                        usuario,
                        contrasena);

        if (!registrado) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    "No fue posible registrar el usuario.");

            return;
        }

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put("exito", true);

        resultado.put(
                "mensaje",
                "Usuario registrado correctamente.");

        resultado.put(
                "usuario",
                convertirUsuario(usuario));

        response.setStatus(
                HttpServletResponse.SC_CREATED);

        escribirJson(response, resultado);
    }

    private void actualizarUsuario(
            HttpServletRequest request,
            HttpServletResponse response,
            Usuario administrador)
            throws SQLException, IOException {

        int idUsuario =
                obtenerId(request, "idUsuario");

        Usuario usuario =
                usuarioDAO.buscarPorId(idUsuario);

        if (usuario == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Usuario no encontrado.");

            return;
        }

        if (idUsuario != administrador.getIdUsuario()) {

            if (!verificarContrasenaAdministrador(
                    request,
                    response,
                    administrador)) {

                return;
            }
        }

        asignarDatosUsuario(request, usuario);

        if (usuarioDAO.existeCorreo(
                usuario.getCorreo(),
                idUsuario)) {

            throw new IllegalStateException(
                    "El correo electrónico pertenece a otro usuario.");
        }

        boolean actualizado =
                usuarioDAO.actualizar(usuario);

        if (!actualizado) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    "No fue posible actualizar el usuario.");

            return;
        }

        if (idUsuario == administrador.getIdUsuario()) {

            actualizarDatosSesion(
                    request.getSession(false),
                    usuario);
        }

        responderOperacion(
                response,
                true,
                "Usuario actualizado correctamente.",
                "");
    }

    private void actualizarPerfil(
            HttpServletRequest request,
            HttpServletResponse response,
            Usuario usuario)
            throws SQLException, IOException {

        String contrasenaActual =
                request.getParameter("contrasenaActual");

        if (!contrasenaAdmisible(contrasenaActual) ||
                usuarioDAO.iniciarSesion(
                        usuario.getCorreo(),
                        contrasenaActual) == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_FORBIDDEN,
                    "La contraseña actual no es correcta.");

            return;
        }

        asignarDatosUsuario(request, usuario);

        if (usuarioDAO.existeCorreo(
                usuario.getCorreo(),
                usuario.getIdUsuario())) {

            throw new IllegalStateException(
                    "El correo electrónico ya está registrado.");
        }

        boolean actualizado =
                usuarioDAO.actualizar(usuario);

        if (!actualizado) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    "No fue posible actualizar el perfil.");

            return;
        }

        actualizarDatosSesion(
                request.getSession(false),
                usuario);

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put("exito", true);

        resultado.put(
                "mensaje",
                "Perfil actualizado correctamente.");

        resultado.put(
                "usuario",
                convertirUsuario(usuario));

        escribirJson(response, resultado);
    }

    private void asignarDatosUsuario(
            HttpServletRequest request,
            Usuario usuario) {

        String nombre =
                validarTexto(
                        obtenerParametro(request, "nombre"),
                        120,
                        true);

        if (nombre.length() < 3) {

            throw new IllegalArgumentException(
                    "El nombre debe tener al menos tres caracteres.");
        }

        usuario.setNombre(nombre);

        String correo =
                validarTexto(
                        obtenerParametro(request, "correo"),
                        150,
                        true)
                        .toLowerCase(Locale.ROOT);

        if (!correo.matches(
                "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

            throw new IllegalArgumentException(
                    "Correo electrónico no válido.");
        }

        usuario.setCorreo(correo);

        String telefono =
                obtenerParametro(request, "telefono");

        if (!telefono.matches("[0-9]{10}")) {

            throw new IllegalArgumentException(
                    "El teléfono debe contener diez dígitos.");
        }

        usuario.setTelefono(telefono);

        usuario.setDireccion(
                validarTexto(
                        obtenerParametro(request, "direccion"),
                        200,
                        false));

        usuario.setColonia(
                validarTexto(
                        obtenerParametro(request, "colonia"),
                        100,
                        false));

        String codigoPostal =
                validarTexto(
                        obtenerParametro(request, "codigoPostal"),
                        5,
                        false);

        if (codigoPostal != null &&
                !codigoPostal.matches("[0-9]{5}")) {

            throw new IllegalArgumentException(
                    "El código postal debe contener cinco dígitos.");
        }

        usuario.setCodigoPostal(codigoPostal);

        usuario.setCiudad(
                validarTexto(
                        obtenerParametro(request, "ciudad"),
                        100,
                        false));

        usuario.setReferencias(
                validarTexto(
                        obtenerParametro(request, "referencias"),
                        300,
                        false));
    }

    private void cambiarRol(
            HttpServletRequest request,
            HttpServletResponse response,
            Usuario administrador)
            throws SQLException, IOException {

        int idUsuario =
                obtenerId(request, "idUsuario");

        if (idUsuario == administrador.getIdUsuario()) {

            throw new IllegalStateException(
                    "No puedes modificar tu propio rol.");
        }

        Usuario usuario =
                usuarioDAO.buscarPorId(idUsuario);

        if (usuario == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Usuario no encontrado.");

            return;
        }

        Rol nuevoRol =
                obtenerRol(request);

        if (usuario.getIdRol() == nuevoRol.getIdRol()) {

            responderOperacion(
                    response,
                    true,
                    "El usuario ya tiene el rol seleccionado.",
                    "");

            return;
        }

        if (!verificarContrasenaAdministrador(
                request,
                response,
                administrador)) {

            return;
        }

        if (usuario.isActivo() &&
                "ADMINISTRADOR".equals(obtenerNombreRol(usuario)) &&
                contarAdministradoresActivos() <= 1) {

            throw new IllegalStateException(
                    "Debe existir al menos un administrador activo.");
        }

        boolean actualizado =
                usuarioDAO.cambiarRol(
                        idUsuario,
                        nuevoRol.getIdRol());

        responderOperacion(
                response,
                actualizado,
                "Rol actualizado correctamente.",
                "No fue posible actualizar el rol.");
    }

    private void cambiarEstado(
            HttpServletRequest request,
            HttpServletResponse response,
            Usuario administrador,
            boolean activo)
            throws SQLException, IOException {

        int idUsuario =
                obtenerId(request, "idUsuario");

        if (!activo &&
                idUsuario == administrador.getIdUsuario()) {

            throw new IllegalStateException(
                    "No puedes desactivar tu propia cuenta.");
        }

        Usuario usuario =
                usuarioDAO.buscarPorId(idUsuario);

        if (usuario == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Usuario no encontrado.");

            return;
        }

        if (usuario.isActivo() == activo) {

            responderOperacion(
                    response,
                    true,
                    activo
                            ? "El usuario ya está activo."
                            : "El usuario ya está inactivo.",
                    "");

            return;
        }

        if (!verificarContrasenaAdministrador(
                request,
                response,
                administrador)) {

            return;
        }

        if (!activo &&
                "ADMINISTRADOR".equals(obtenerNombreRol(usuario)) &&
                contarAdministradoresActivos() <= 1) {

            throw new IllegalStateException(
                    "No puedes desactivar al último administrador activo.");
        }

        boolean actualizado =
                usuarioDAO.cambiarEstado(
                        idUsuario,
                        activo);

        responderOperacion(
                response,
                actualizado,
                activo
                        ? "Usuario activado correctamente."
                        : "Usuario desactivado correctamente.",
                "No fue posible cambiar el estado del usuario.");
    }

    private void cambiarContrasena(
            HttpServletRequest request,
            HttpServletResponse response,
            Usuario usuario)
            throws SQLException, IOException {

        String actual =
                request.getParameter("contrasenaActual");

        String nueva =
                request.getParameter("nuevaContrasena");

        String confirmar =
                request.getParameter("confirmarContrasena");

        if (!contrasenaAdmisible(actual)) {

            throw new IllegalArgumentException(
                    "Debes proporcionar una contraseña actual válida.");
        }

        validarContrasena(nueva, confirmar);

        if (actual.equals(nueva)) {

            throw new IllegalArgumentException(
                    "La nueva contraseña debe ser diferente a la actual.");
        }

        boolean actualizada =
                usuarioDAO.cambiarContrasena(
                        usuario.getIdUsuario(),
                        actual,
                        nueva);

        if (!actualizada) {

            escribirError(
                    response,
                    HttpServletResponse.SC_FORBIDDEN,
                    "La contraseña actual es incorrecta o la cuenta fue modificada.");

            return;
        }

        HttpSession sesion =
                request.getSession(false);

        if (sesion != null) {

            sesion.invalidate();
        }

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put("exito", true);

        resultado.put(
                "mensaje",
                "Contraseña actualizada. Inicia sesión nuevamente.");

        resultado.put(
                "redireccion",
                request.getContextPath() + "/login");

        escribirJson(response, resultado);
    }

    private void restablecerContrasena(
            HttpServletRequest request,
            HttpServletResponse response,
            Usuario administrador)
            throws SQLException, IOException {

        int idUsuario =
                obtenerId(request, "idUsuario");

        if (idUsuario == administrador.getIdUsuario()) {

            throw new IllegalArgumentException(
                    "Utiliza la opción de cambiar tu propia contraseña.");
        }

        Usuario usuario =
                usuarioDAO.buscarPorId(idUsuario);

        if (usuario == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Usuario no encontrado.");

            return;
        }

        String nueva =
                request.getParameter("nuevaContrasena");

        String confirmar =
                request.getParameter("confirmarContrasena");

        validarContrasena(nueva, confirmar);

        if (!verificarContrasenaAdministrador(
                request,
                response,
                administrador)) {

            return;
        }

        boolean restablecida =
                usuarioDAO.restablecerContrasena(
                        idUsuario,
                        nueva);

        responderOperacion(
                response,
                restablecida,
                "Contraseña restablecida correctamente.",
                "No fue posible restablecer la contraseña.");
    }

    private boolean verificarContrasenaAdministrador(
            HttpServletRequest request,
            HttpServletResponse response,
            Usuario administrador)
            throws SQLException, IOException {

        String contrasena =
                request.getParameter(
                        "contrasenaAdministrador");

        if (!contrasenaAdmisible(contrasena)) {

            escribirError(
                    response,
                    HttpServletResponse.SC_FORBIDDEN,
                    "Debes confirmar tu contraseña de administrador.");

            return false;
        }

        Usuario verificado =
                usuarioDAO.iniciarSesion(
                        administrador.getCorreo(),
                        contrasena);

        if (verificado == null ||
                verificado.getIdUsuario() != administrador.getIdUsuario() ||
                !"ADMINISTRADOR".equals(obtenerNombreRol(verificado))) {

            escribirError(
                    response,
                    HttpServletResponse.SC_FORBIDDEN,
                    "No fue posible verificar tus credenciales.");

            return false;
        }

        return true;
    }

    private boolean contrasenaAdmisible(
            String contrasena) {

        return contrasena != null &&
                !contrasena.isBlank() &&
                contrasena.getBytes(
                        StandardCharsets.UTF_8).length <= 72;
    }

    private void validarContrasena(
            String contrasena,
            String confirmar) {

        if (!contrasenaAdmisible(contrasena) ||
                contrasena.length() < 8) {

            throw new IllegalArgumentException(
                    "La contraseña debe tener al menos ocho caracteres y no superar 72 bytes.");
        }

        if (!contrasena.equals(confirmar)) {

            throw new IllegalArgumentException(
                    "Las contraseñas no coinciden.");
        }
    }

    private Rol obtenerRol(
            HttpServletRequest request)
            throws SQLException {

        String idRol =
                obtenerParametro(request, "idRol");

        String nombreRol =
                obtenerParametro(request, "rol")
                        .toUpperCase(Locale.ROOT);

        List<Rol> roles =
                usuarioDAO.listarRoles();

        if (!idRol.isBlank()) {

            int id = convertirId(idRol);

            for (Rol rol : roles) {

                String nombre =
                        rol.getNombre()
                                .toUpperCase(Locale.ROOT);

                if (rol.getIdRol() == id &&
                        ROLES.contains(nombre)) {

                    if (!nombreRol.isBlank() &&
                            !nombre.equals(nombreRol)) {

                        throw new IllegalArgumentException(
                                "Los datos del rol no coinciden.");
                    }

                    return rol;
                }
            }

        } else if (ROLES.contains(nombreRol)) {

            for (Rol rol : roles) {

                if (nombreRol.equalsIgnoreCase(
                        rol.getNombre())) {

                    return rol;
                }
            }
        }

        throw new IllegalArgumentException(
                "El rol seleccionado no es válido.");
    }

    private long contarAdministradoresActivos()
            throws SQLException {

        return usuarioDAO.listarPorRol("ADMINISTRADOR")
                .stream()
                .filter(Usuario::isActivo)
                .count();
    }

    private List<Usuario> obtenerUsuarios(
            HttpServletRequest request)
            throws SQLException {

        String buscar =
                obtenerParametro(request, "buscar");

        String rol =
                obtenerFiltro(request, "rol")
                        .toUpperCase(Locale.ROOT);

        String estado =
                obtenerFiltro(request, "estado");

        if (buscar.length() > 150) {

            throw new IllegalArgumentException(
                    "El texto de búsqueda es demasiado largo.");
        }

        if (!rol.isBlank() &&
                !ROLES.contains(rol)) {

            throw new IllegalArgumentException(
                    "Rol no válido.");
        }

        if (!estado.isBlank() &&
                !Set.of(
                        "Activo",
                        "Inactivo").contains(estado)) {

            throw new IllegalArgumentException(
                    "Estado no válido.");
        }

        List<Usuario> usuarios;

        if (!buscar.isBlank()) {

            usuarios =
                    usuarioDAO.buscar(buscar);

        } else if (!rol.isBlank()) {

            usuarios =
                    usuarioDAO.listarPorRol(rol);

        } else if ("Activo".equals(estado)) {

            usuarios =
                    usuarioDAO.listarActivos();

        } else {

            usuarios =
                    usuarioDAO.listar();
        }

        if (!rol.isBlank()) {

            usuarios =
                    usuarios.stream()
                            .filter(usuario ->
                                    rol.equals(
                                            obtenerNombreRol(usuario)))
                            .toList();
        }

        if (!estado.isBlank()) {

            usuarios =
                    usuarios.stream()
                            .filter(usuario ->
                                    "Activo".equals(estado)
                                            == usuario.isActivo())
                            .toList();
        }

        return usuarios;
    }

    private Map<String, Object> obtenerResumen()
            throws SQLException {

        List<Usuario> usuarios =
                usuarioDAO.listar();

        long activos =
                usuarios.stream()
                        .filter(Usuario::isActivo)
                        .count();

        long administradores =
                usuarios.stream()
                        .filter(u ->
                                "ADMINISTRADOR".equals(
                                        obtenerNombreRol(u)))
                        .count();

        long vendedores =
                usuarios.stream()
                        .filter(u ->
                                "VENDEDOR".equals(
                                        obtenerNombreRol(u)))
                        .count();

        long clientes =
                usuarios.stream()
                        .filter(u ->
                                "CLIENTE".equals(
                                        obtenerNombreRol(u)))
                        .count();

        long administradoresActivos =
                usuarios.stream()
                        .filter(Usuario::isActivo)
                        .filter(u ->
                                "ADMINISTRADOR".equals(
                                        obtenerNombreRol(u)))
                        .count();

        long vendedoresActivos =
                usuarios.stream()
                        .filter(Usuario::isActivo)
                        .filter(u ->
                                "VENDEDOR".equals(
                                        obtenerNombreRol(u)))
                        .count();

        long clientesActivos =
                usuarios.stream()
                        .filter(Usuario::isActivo)
                        .filter(u ->
                                "CLIENTE".equals(
                                        obtenerNombreRol(u)))
                        .count();

        LocalDateTime inicioMes =
                LocalDateTime.now()
                        .withDayOfMonth(1)
                        .toLocalDate()
                        .atStartOfDay();

        LocalDateTime inicioMesSiguiente =
                inicioMes.plusMonths(1);

        long registradosMes =
                usuarios.stream()
                        .filter(u ->
                                u.getFechaRegistro() != null &&
                                !u.getFechaRegistro()
                                        .isBefore(inicioMes) &&
                                u.getFechaRegistro()
                                        .isBefore(inicioMesSiguiente))
                        .count();

        Map<String, Object> resumen =
                new LinkedHashMap<>();

        resumen.put(
                "totalUsuarios",
                usuarios.size());

        resumen.put(
                "usuariosActivos",
                activos);

        resumen.put(
                "usuariosInactivos",
                usuarios.size() - activos);

        resumen.put(
                "totalAdministradores",
                administradores);

        resumen.put(
                "totalVendedores",
                vendedores);

        resumen.put(
                "totalClientes",
                clientes);

        resumen.put(
                "administradoresActivos",
                administradoresActivos);

        resumen.put(
                "vendedoresActivos",
                vendedoresActivos);

        resumen.put(
                "clientesActivos",
                clientesActivos);

        resumen.put(
                "usuariosRegistradosMes",
                registradosMes);

        return resumen;
    }

    private void administrar(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, ServletException, IOException {

        request.setAttribute(
                "usuarios",
                obtenerUsuarios(request));

        request.setAttribute(
                "roles",
                usuarioDAO.listarRoles());

        Map<String, Object> resumen =
                obtenerResumen();

        request.setAttribute(
                "resumen",
                resumen);

        for (Map.Entry<String, Object> entrada :
                resumen.entrySet()) {

            request.setAttribute(
                    entrada.getKey(),
                    entrada.getValue());
        }

        request.setAttribute(
                "buscar",
                obtenerParametro(request, "buscar"));

        request.setAttribute(
                "rolSeleccionado",
                obtenerParametro(request, "rol"));

        request.setAttribute(
                "estadoSeleccionado",
                obtenerParametro(request, "estado"));

        request.setAttribute(
                "idUsuarioActual",
                request.getSession(false)
                        .getAttribute("idUsuario"));

        request.getRequestDispatcher("/usuarios.jsp")
                .forward(request, response);
    }

    private void mostrarDetalle(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        int idUsuario =
                obtenerId(request, "idUsuario");

        Usuario usuario =
                usuarioDAO.buscarPorId(idUsuario);

        if (usuario == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Usuario no encontrado.");

            return;
        }

        escribirJson(
                response,
                convertirUsuario(usuario));
    }

    private void mostrarEdicion(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, ServletException, IOException {

        int idUsuario =
                obtenerId(request, "idUsuario");

        Usuario usuario =
                usuarioDAO.buscarPorId(idUsuario);

        if (usuario == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Usuario no encontrado.");

            return;
        }

        request.setAttribute(
                "usuarioEditar",
                usuario);

        request.setAttribute(
                "modo",
                "actualizar");

        administrar(request, response);
    }

    private List<Map<String, Object>> convertirUsuarios(
            List<Usuario> usuarios) {

        List<Map<String, Object>> resultado =
                new ArrayList<>();

        for (Usuario usuario : usuarios) {

            resultado.add(
                    convertirUsuario(usuario));
        }

        return resultado;
    }

    private Map<String, Object> convertirUsuario(
            Usuario usuario) {

        Map<String, Object> datos =
                new LinkedHashMap<>();

        datos.put(
                "idUsuario",
                usuario.getIdUsuario());

        datos.put(
                "idRol",
                usuario.getIdRol());

        datos.put(
                "nombre",
                usuario.getNombre());

        datos.put(
                "correo",
                usuario.getCorreo());

        datos.put(
                "telefono",
                usuario.getTelefono());

        datos.put(
                "direccion",
                usuario.getDireccion());

        datos.put(
                "colonia",
                usuario.getColonia());

        datos.put(
                "codigoPostal",
                usuario.getCodigoPostal());

        datos.put(
                "ciudad",
                usuario.getCiudad());

        datos.put(
                "referencias",
                usuario.getReferencias());

        datos.put(
                "rol",
                obtenerNombreRol(usuario));

        datos.put(
                "activo",
                usuario.isActivo());

        datos.put(
                "estado",
                usuario.isActivo()
                        ? "Activo"
                        : "Inactivo");

        datos.put(
                "fechaRegistro",
                usuario.getFechaRegistro());

        return datos;
    }

    private Usuario obtenerUsuarioSesion(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        HttpSession sesion =
                request.getSession(false);

        if (sesion == null ||
                sesion.getAttribute("usuario") == null ||
                !(sesion.getAttribute("idUsuario")
                        instanceof Number)) {

            responderSinSesion(
                    request,
                    response);

            return null;
        }

        int idUsuario =
                ((Number) sesion.getAttribute(
                        "idUsuario")).intValue();

        Usuario usuario =
                usuarioDAO.buscarPorId(idUsuario);

        if (usuario == null ||
                !usuario.isActivo()) {

            sesion.invalidate();

            responderSinSesion(
                    request,
                    response);

            return null;
        }

        String rolActual =
                obtenerNombreRol(usuario);

        String rolSesion =
                String.valueOf(
                        sesion.getAttribute("rol"));

        if (!ROLES.contains(rolActual) ||
                !rolActual.equals(rolSesion)) {

            sesion.invalidate();

            responderSinSesion(
                    request,
                    response);

            return null;
        }

        actualizarDatosSesion(
                sesion,
                usuario);

        return usuario;
    }

    private void responderSinSesion(
            HttpServletRequest request,
            HttpServletResponse response)
            throws IOException {

        if ("POST".equals(request.getMethod())) {

            escribirError(
                    response,
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Debes iniciar sesión nuevamente.");

        } else {

            response.sendRedirect(
                    request.getContextPath() + "/login");
        }
    }

    private boolean verificarAdministrador(
            Usuario usuario,
            HttpServletResponse response)
            throws IOException {

        if (!"ADMINISTRADOR".equals(
                obtenerNombreRol(usuario))) {

            escribirError(
                    response,
                    HttpServletResponse.SC_FORBIDDEN,
                    "No tienes permisos para administrar usuarios.");

            return false;
        }

        return true;
    }

    private void actualizarDatosSesion(
            HttpSession sesion,
            Usuario usuario) {

        if (sesion == null) {
            return;
        }

        usuario.setContrasenaHash(null);

        sesion.setAttribute(
                "usuario",
                usuario);

        sesion.setAttribute(
                "idUsuario",
                usuario.getIdUsuario());

        sesion.setAttribute(
                "nombreUsuario",
                usuario.getNombre());

        sesion.setAttribute(
                "correoUsuario",
                usuario.getCorreo());

        sesion.setAttribute(
                "rol",
                obtenerNombreRol(usuario));
    }

    private String obtenerNombreRol(
            Usuario usuario) {

        if (usuario.getRol() == null ||
                usuario.getRol().getNombre() == null) {

            return "";
        }

        return usuario.getRol()
                .getNombre()
                .trim()
                .toUpperCase(Locale.ROOT);
    }

    private boolean obtenerEstadoActivo(
            HttpServletRequest request) {

        String valor =
                obtenerParametro(request, "activo")
                        .toLowerCase(Locale.ROOT);

        return switch (valor) {

            case "true", "1", "activo" -> true;

            case "false", "0", "inactivo" -> false;

            default -> throw new IllegalArgumentException(
                    "Estado del usuario no válido.");
        };
    }

    private int obtenerId(
            HttpServletRequest request,
            String nombre) {

        return convertirId(
                obtenerParametro(request, nombre));
    }

    private int convertirId(
            String valor) {

        try {

            int id =
                    Integer.parseInt(valor);

            if (id <= 0) {

                throw new NumberFormatException();
            }

            return id;

        } catch (NumberFormatException e) {

            throw new IllegalArgumentException(
                    "Identificador no válido.");
        }
    }

    private String obtenerParametro(
            HttpServletRequest request,
            String nombre) {

        String valor =
                request.getParameter(nombre);

        return valor == null
                ? ""
                : valor.trim();
    }

    private String obtenerFiltro(
            HttpServletRequest request,
            String nombre) {

        String valor =
                obtenerParametro(request, nombre);

        return "Todos".equalsIgnoreCase(valor) ||
                "Todas".equalsIgnoreCase(valor)
                ? ""
                : valor;
    }

    private String validarTexto(
            String valor,
            int maximo,
            boolean obligatorio) {

        valor =
                valor == null
                        ? ""
                        : valor.trim();

        if (valor.isBlank()) {

            if (obligatorio) {

                throw new IllegalArgumentException(
                        "Falta un campo obligatorio.");
            }

            return null;
        }

        if (valor.length() > maximo) {

            throw new IllegalArgumentException(
                    "El texto supera el límite de " +
                    maximo +
                    " caracteres.");
        }

        return valor;
    }

    private void configurarRespuesta(
            HttpServletRequest request,
            HttpServletResponse response)
            throws java.io.UnsupportedEncodingException {

        request.setCharacterEncoding("UTF-8");

        response.setCharacterEncoding("UTF-8");

        response.setHeader(
                "Cache-Control",
                "no-store");

        response.setHeader(
                "X-Content-Type-Options",
                "nosniff");
    }

    private void gestionarErrorSQL(
            HttpServletResponse response,
            SQLException e)
            throws IOException {

        LOGGER.log(
                Level.SEVERE,
                "Error al gestionar usuarios. Código SQL: " +
                e.getErrorCode() +
                ", estado SQL: " +
                e.getSQLState());

        if (e.getErrorCode() == 1062) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    "El correo electrónico ya está registrado.");

            return;
        }

        if (e.getErrorCode() == 1452) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    "El rol seleccionado no existe.");

            return;
        }

        if (e.getErrorCode() == 1205 ||
                e.getErrorCode() == 1213) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    "La operación entró en conflicto con otra transacción.");

            return;
        }

        escribirError(
                response,
                HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                "No fue posible completar la operación de usuarios.");
    }

    private void responderOperacion(
            HttpServletResponse response,
            boolean exito,
            String mensajeExito,
            String mensajeError)
            throws IOException {

        if (!exito) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    mensajeError);

            return;
        }

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put("exito", true);

        resultado.put(
                "mensaje",
                mensajeExito);

        escribirJson(response, resultado);
    }

    private void escribirError(
            HttpServletResponse response,
            int estado,
            String mensaje)
            throws IOException {

        response.setStatus(estado);

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put("exito", false);

        resultado.put("mensaje", mensaje);

        escribirJson(response, resultado);
    }

    private void escribirJson(
            HttpServletResponse response,
            Object datos)
            throws IOException {

        response.setContentType(
                "application/json;charset=UTF-8");

        response.getWriter()
                .write(gson.toJson(datos));
    }

    @Override
    public String getServletInfo() {

        return "Controlador de usuarios de Dulce Placer";
    }
}