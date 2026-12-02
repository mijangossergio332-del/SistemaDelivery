package dao;

import conexion.Conexion;
import modelo.Usuario;
import modelo.Rol;
import seguridad.ContrasenaUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.mindrot.jbcrypt.BCrypt;

public class UsuarioDAO {

    private static final String HASH_SIMULADO = BCrypt.hashpw(
            java.util.UUID.randomUUID().toString(), BCrypt.gensalt(12));

    private static final String CONSULTA_BASE = """
        SELECT u.*, r.nombre AS nombre_rol,
               r.descripcion AS descripcion_rol
        FROM usuarios u
        INNER JOIN roles r ON u.id_rol = r.id_rol
        """;

    private Usuario mapearUsuario(ResultSet rs)
            throws SQLException {

        Usuario usuario = new Usuario();

        usuario.setIdUsuario(rs.getInt("id_usuario"));
        usuario.setIdRol(rs.getInt("id_rol"));
        usuario.setNombre(rs.getString("nombre"));
        usuario.setCorreo(rs.getString("correo"));
        usuario.setContrasenaHash(
                rs.getString("contrasena_hash"));
        usuario.setTelefono(rs.getString("telefono"));
        usuario.setDireccion(rs.getString("direccion"));
        usuario.setColonia(rs.getString("colonia"));
        usuario.setCodigoPostal(rs.getString("codigo_postal"));
        usuario.setCiudad(rs.getString("ciudad"));
        usuario.setReferencias(rs.getString("referencias"));
        usuario.setActivo(rs.getBoolean("activo"));

        Timestamp fecha = rs.getTimestamp("fecha_registro");

        if (fecha != null) {
            usuario.setFechaRegistro(fecha.toLocalDateTime());
        }

        Rol rol = new Rol();

        rol.setIdRol(rs.getInt("id_rol"));
        rol.setNombre(rs.getString("nombre_rol"));
        rol.setDescripcion(rs.getString("descripcion_rol"));

        usuario.setRol(rol);

        return usuario;
    }

    private String normalizarCorreo(String correo) {

        return correo == null
                ? null
                : correo.trim().toLowerCase(Locale.ROOT);
    }

    private Usuario ocultarContrasena(Usuario usuario) {

        if (usuario != null) {
            usuario.setContrasenaHash(null);
        }

        return usuario;
    }

    private boolean contrasenaValida(String contrasena) {
        return ContrasenaUtil.esContrasenaValida(contrasena);
    }

    public Usuario iniciarSesion(String correo, String contrasena)
            throws SQLException {
        if (correo == null || correo.isBlank() || correo.length() > 150 ||
                contrasena == null || contrasena.isEmpty() ||
                contrasena.indexOf('\0') >= 0 ||
                contrasena.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            return null;
        }
        String sql = CONSULTA_BASE + " WHERE u.correo = ? AND u.activo = 1";
        Usuario usuario = null;
        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, normalizarCorreo(correo));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    usuario = mapearUsuario(rs);
                }
            }
        }
        String hash = usuario == null ? null : usuario.getContrasenaHash();
        boolean hashValido = hash != null && hash.matches("\\$2a\\$(0[4-9]|1[0-6])\\$[./A-Za-z0-9]{53}");
        boolean coincide = ContrasenaUtil.verificarContrasena(
                contrasena, hashValido ? hash : HASH_SIMULADO);
        return usuario != null && hashValido && coincide && usuario.isActivo()
                ? ocultarContrasena(usuario) : null;
    }

    public boolean registrarCliente(Usuario usuario,
                                    String contrasena)
            throws SQLException {

        int idRol = obtenerIdRol("CLIENTE");

        if (idRol <= 0) {
            throw new SQLException(
                    "No se encontro el rol CLIENTE");
        }

        usuario.setIdRol(idRol);
        usuario.setActivo(true);

        return registrar(usuario, contrasena);
    }

    public boolean registrar(Usuario usuario,
                             String contrasena)
            throws SQLException {

        if (usuario == null ||
                !contrasenaValida(contrasena)) {

            throw new IllegalArgumentException(
                    "Usuario o contrasena no validos");
        }

        String sql = """
            INSERT INTO usuarios (
                id_rol,
                nombre,
                correo,
                contrasena_hash,
                telefono,
                direccion,
                colonia,
                codigo_postal,
                ciudad,
                referencias,
                activo
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        String hash = ContrasenaUtil.generarHash(contrasena);

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, usuario.getIdRol());
            ps.setString(2, usuario.getNombre());
            ps.setString(3,
                    normalizarCorreo(usuario.getCorreo()));
            ps.setString(4, hash);
            ps.setString(5, usuario.getTelefono());
            ps.setString(6, usuario.getDireccion());
            ps.setString(7, usuario.getColonia());
            ps.setString(8, usuario.getCodigoPostal());
            ps.setString(9, usuario.getCiudad());
            ps.setString(10, usuario.getReferencias());
            ps.setBoolean(11, usuario.isActivo());

            int filas = ps.executeUpdate();

            if (filas > 0) {

                try (ResultSet rs = ps.getGeneratedKeys()) {

                    if (rs.next()) {
                        usuario.setIdUsuario(rs.getInt(1));
                    }
                }

                usuario.setContrasenaHash(null);

                return true;
            }
        }

        return false;
    }

    public Usuario buscarPorId(int idUsuario)
            throws SQLException {

        String sql = CONSULTA_BASE +
                " WHERE u.id_usuario = ?";

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, idUsuario);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return ocultarContrasena(
                            mapearUsuario(rs));
                }
            }
        }

        return null;
    }

    public Usuario buscarPorCorreo(String correo)
            throws SQLException {

        String sql = CONSULTA_BASE +
                " WHERE u.correo = ?";

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setString(1, normalizarCorreo(correo));

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return ocultarContrasena(
                            mapearUsuario(rs));
                }
            }
        }

        return null;
    }

    public boolean existeCorreo(String correo)
            throws SQLException {

        String sql = """
            SELECT 1
            FROM usuarios
            WHERE correo = ?
            LIMIT 1
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setString(1, normalizarCorreo(correo));

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean existeCorreo(String correo,
                                int idUsuario)
            throws SQLException {

        String sql = """
            SELECT 1
            FROM usuarios
            WHERE correo = ?
            AND id_usuario <> ?
            LIMIT 1
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setString(1, normalizarCorreo(correo));
            ps.setInt(2, idUsuario);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public List<Usuario> listar()
            throws SQLException {

        List<Usuario> usuarios = new ArrayList<>();

        String sql = CONSULTA_BASE +
                " ORDER BY u.nombre ASC";

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                usuarios.add(
                        ocultarContrasena(mapearUsuario(rs)));
            }
        }

        return usuarios;
    }

    public List<Usuario> listarActivos()
            throws SQLException {

        List<Usuario> usuarios = new ArrayList<>();

        String sql = CONSULTA_BASE + """
            WHERE u.activo = 1
            ORDER BY u.nombre ASC
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                usuarios.add(
                        ocultarContrasena(mapearUsuario(rs)));
            }
        }

        return usuarios;
    }

    public List<Usuario> listarPorRol(String nombreRol)
            throws SQLException {

        List<Usuario> usuarios = new ArrayList<>();

        String sql = CONSULTA_BASE + """
            WHERE UPPER(r.nombre) = UPPER(?)
            ORDER BY u.nombre ASC
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setString(1, nombreRol);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    usuarios.add(
                            ocultarContrasena(mapearUsuario(rs)));
                }
            }
        }

        return usuarios;
    }

    public List<Usuario> buscar(String texto)
            throws SQLException {

        List<Usuario> usuarios = new ArrayList<>();

        String sql = CONSULTA_BASE + """
            WHERE u.nombre LIKE ?
               OR u.correo LIKE ?
               OR u.telefono LIKE ?
            ORDER BY u.nombre ASC
            """;

        String filtro = "%" +
                (texto == null ? "" : texto.trim()) + "%";

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setString(1, filtro);
            ps.setString(2, filtro);
            ps.setString(3, filtro);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    usuarios.add(
                            ocultarContrasena(mapearUsuario(rs)));
                }
            }
        }

        return usuarios;
    }

    public boolean actualizar(Usuario usuario)
            throws SQLException {

        String sql = """
            UPDATE usuarios SET
                nombre = ?,
                correo = ?,
                telefono = ?,
                direccion = ?,
                colonia = ?,
                codigo_postal = ?,
                ciudad = ?,
                referencias = ?
            WHERE id_usuario = ?
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setString(1, usuario.getNombre());
            ps.setString(2,
                    normalizarCorreo(usuario.getCorreo()));
            ps.setString(3, usuario.getTelefono());
            ps.setString(4, usuario.getDireccion());
            ps.setString(5, usuario.getColonia());
            ps.setString(6, usuario.getCodigoPostal());
            ps.setString(7, usuario.getCiudad());
            ps.setString(8, usuario.getReferencias());
            ps.setInt(9, usuario.getIdUsuario());

            return ps.executeUpdate() > 0;
        }
    }

    public boolean cambiarRol(int idUsuario, int idRol)
            throws SQLException {

        String sql = """
            UPDATE usuarios
            SET id_rol = ?
            WHERE id_usuario = ?
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, idRol);
            ps.setInt(2, idUsuario);

            return ps.executeUpdate() > 0;
        }
    }

    public boolean cambiarEstado(int idUsuario,
                                 boolean activo)
            throws SQLException {

        String sql = """
            UPDATE usuarios
            SET activo = ?
            WHERE id_usuario = ?
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setBoolean(1, activo);
            ps.setInt(2, idUsuario);

            return ps.executeUpdate() > 0;
        }
    }

    public boolean activar(int idUsuario)
            throws SQLException {

        return cambiarEstado(idUsuario, true);
    }

    public boolean desactivar(int idUsuario)
            throws SQLException {

        return cambiarEstado(idUsuario, false);
    }

    public boolean cambiarContrasena(
            int idUsuario,
            String contrasenaActual,
            String nuevaContrasena)
            throws SQLException {

        if (idUsuario <= 0 || contrasenaActual == null ||
                !contrasenaValida(nuevaContrasena)) {
            return false;
        }

        String consulta = """
            SELECT contrasena_hash
            FROM usuarios
            WHERE id_usuario = ?
            AND activo = 1
            """;

        String actualizacion = """
            UPDATE usuarios
            SET contrasena_hash = ?
            WHERE id_usuario = ?
            AND BINARY contrasena_hash = BINARY ?
            AND activo = 1
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(consulta)) {

            ps.setInt(1, idUsuario);

            String hashActual;

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    return false;
                }

                hashActual =
                        rs.getString("contrasena_hash");
            }

            try {

                if (!ContrasenaUtil.verificarContrasena(
                        contrasenaActual, hashActual) ||
                        ContrasenaUtil.coinciden(contrasenaActual, nuevaContrasena)) {
                    return false;
                }

            } catch (IllegalArgumentException e) {
                return false;
            }

            String nuevoHash = ContrasenaUtil.generarHash(nuevaContrasena);

            try (PreparedStatement actualizar =
                         cn.prepareStatement(actualizacion)) {

                actualizar.setString(1, nuevoHash);
                actualizar.setInt(2, idUsuario);
                actualizar.setString(3, hashActual);

                return actualizar.executeUpdate() > 0;
            }
        }
    }

    public boolean restablecerContrasena(
            int idUsuario,
            String nuevaContrasena)
            throws SQLException {

        if (idUsuario <= 0 || !contrasenaValida(nuevaContrasena)) {
            return false;
        }

        String sql = """
            UPDATE usuarios
            SET contrasena_hash = ?
            WHERE id_usuario = ?
            """;

        String hash = ContrasenaUtil.generarHash(nuevaContrasena);

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setString(1, hash);
            ps.setInt(2, idUsuario);

            return ps.executeUpdate() > 0;
        }
    }

    public int obtenerIdRol(String nombreRol)
            throws SQLException {

        String sql = """
            SELECT id_rol
            FROM roles
            WHERE UPPER(nombre) = UPPER(?)
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setString(1, nombreRol);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return rs.getInt("id_rol");
                }
            }
        }

        return -1;
    }

    public List<Rol> listarRoles()
            throws SQLException {

        List<Rol> roles = new ArrayList<>();

        String sql = """
            SELECT id_rol, nombre, descripcion
            FROM roles
            ORDER BY id_rol ASC
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                Rol rol = new Rol();

                rol.setIdRol(rs.getInt("id_rol"));
                rol.setNombre(rs.getString("nombre"));
                rol.setDescripcion(
                        rs.getString("descripcion"));

                roles.add(rol);
            }
        }

        return roles;
    }

    public int contarUsuarios()
            throws SQLException {

        String sql = """
            SELECT COUNT(*) AS total
            FROM usuarios
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return rs.getInt("total");
            }
        }

        return 0;
    }

    public int contarUsuariosActivos()
            throws SQLException {

        String sql = """
            SELECT COUNT(*) AS total
            FROM usuarios
            WHERE activo = 1
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return rs.getInt("total");
            }
        }

        return 0;
    }

    public int contarPorRol(String nombreRol)
            throws SQLException {

        String sql = """
            SELECT COUNT(*) AS total
            FROM usuarios u
            INNER JOIN roles r
                ON u.id_rol = r.id_rol
            WHERE UPPER(r.nombre) = UPPER(?)
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setString(1, nombreRol);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return rs.getInt("total");
                }
            }
        }

        return 0;
    }
    public String obtenerVersionCredenciales(int idUsuario)
            throws SQLException {
        if (idUsuario <= 0) {
            return null;
        }
        String sql = """
            SELECT SHA2(contrasena_hash, 256) AS version_credenciales
            FROM usuarios
            WHERE id_usuario = ? AND activo = 1
            """;
        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("version_credenciales") : null;
            }
        }
    }
}