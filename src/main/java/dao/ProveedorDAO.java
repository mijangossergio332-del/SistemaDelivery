package dao;

import conexion.Conexion;
import modelo.Proveedor;
import modelo.Ingrediente;
import modelo.Compra;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ProveedorDAO {

    private static final String CONSULTA_BASE = """
        SELECT p.*,
               COALESCE(c.total_compras, 0) AS total_compras,
               COALESCE(c.saldo_pendiente, 0) AS saldo_pendiente,
               COALESCE(c.saldo_vencido, 0) AS saldo_vencido
        FROM proveedores p
        LEFT JOIN (
            SELECT id_proveedor,
                   SUM(CASE
                       WHEN estado <> 'Cancelada'
                       THEN total ELSE 0
                   END) AS total_compras,
                   SUM(CASE
                       WHEN estado <> 'Cancelada'
                       AND estado_pago = 'Pendiente'
                       THEN total ELSE 0
                   END) AS saldo_pendiente,
                   SUM(CASE
                       WHEN estado <> 'Cancelada'
                       AND estado_pago = 'Pendiente'
                       AND fecha_vencimiento < CURRENT_DATE
                       THEN total ELSE 0
                   END) AS saldo_vencido
            FROM compras
            GROUP BY id_proveedor
        ) c ON p.id_proveedor = c.id_proveedor
        """;

    private String generarCodigo() {

        return "PR-" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 16)
                .toUpperCase(java.util.Locale.ROOT);
    }

    private Proveedor mapearProveedor(ResultSet rs)
            throws SQLException {

        Proveedor proveedor = new Proveedor();

        proveedor.setIdProveedor(
                rs.getInt("id_proveedor"));

        proveedor.setCodigo(
                rs.getString("codigo"));

        proveedor.setNombre(
                rs.getString("nombre"));

        proveedor.setRazonSocial(
                rs.getString("razon_social"));

        proveedor.setRfc(
                rs.getString("rfc"));

        proveedor.setContacto(
                rs.getString("contacto"));

        proveedor.setTelefono(
                rs.getString("telefono"));

        proveedor.setCorreo(
                rs.getString("correo"));

        proveedor.setDireccion(
                rs.getString("direccion"));

        proveedor.setCiudad(
                rs.getString("ciudad"));

        proveedor.setCondicionesPago(
                rs.getString("condiciones_pago"));

        proveedor.setDiasCredito(
                rs.getInt("dias_credito"));

        proveedor.setTiempoEntrega(
                rs.getString("tiempo_entrega"));

        proveedor.setObservaciones(
                rs.getString("observaciones"));

        proveedor.setActivo(
                rs.getBoolean("activo"));

        proveedor.setFechaRegistro(
                rs.getObject(
                        "fecha_registro",
                        LocalDateTime.class));

        proveedor.setTotalCompras(
                rs.getBigDecimal("total_compras"));

        proveedor.setSaldoPendiente(
                rs.getBigDecimal("saldo_pendiente"));

        proveedor.setSaldoVencido(
                rs.getBigDecimal("saldo_vencido"));

        return proveedor;
    }

    private Ingrediente mapearIngrediente(ResultSet rs)
            throws SQLException {

        Ingrediente ingrediente = new Ingrediente();

        ingrediente.setIdIngrediente(
                rs.getInt("id_ingrediente"));

        ingrediente.setCodigo(
                rs.getString("codigo"));

        ingrediente.setNombre(
                rs.getString("nombre"));

        ingrediente.setCategoria(
                rs.getString("categoria"));

        ingrediente.setUnidad(
                rs.getString("unidad"));

        ingrediente.setExistencia(
                rs.getBigDecimal("existencia"));

        ingrediente.setStockMinimo(
                rs.getBigDecimal("stock_minimo"));

        ingrediente.setCostoUnitario(
                rs.getBigDecimal("costo_unitario"));

        ingrediente.setUbicacion(
                rs.getString("ubicacion"));

        ingrediente.setObservaciones(
                rs.getString("observaciones"));

        ingrediente.setActivo(
                rs.getBoolean("activo"));

        ingrediente.setFechaRegistro(
                rs.getObject(
                        "fecha_registro",
                        LocalDateTime.class));

        return ingrediente;
    }

    private void verificarPermiso(
            Connection cn,
            int idUsuario)
            throws SQLException {

        String sql = """
            SELECT u.id_usuario
            FROM usuarios u
            INNER JOIN roles r
                ON u.id_rol = r.id_rol
            WHERE u.id_usuario = ?
            AND u.activo = 1
            AND UPPER(r.nombre) = 'ADMINISTRADOR'
            """;

        try (PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idUsuario);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {

                    throw new SQLException(
                            "Usuario no autorizado");
                }
            }
        }
    }

    private void verificarProveedor(
            Connection cn,
            int idProveedor)
            throws SQLException {

        String sql = """
            SELECT id_proveedor
            FROM proveedores
            WHERE id_proveedor = ?
            AND activo = 1
            FOR UPDATE
            """;

        try (PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idProveedor);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {

                    throw new SQLException(
                            "Proveedor inexistente o inactivo");
                }
            }
        }
    }

    private void verificarIngrediente(
            Connection cn,
            int idIngrediente)
            throws SQLException {

        String sql = """
            SELECT id_ingrediente
            FROM ingredientes
            WHERE id_ingrediente = ?
            AND activo = 1
            FOR UPDATE
            """;

        try (PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idIngrediente);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {

                    throw new SQLException(
                            "Ingrediente inexistente o inactivo");
                }
            }
        }
    }

    private void validarPrecio(BigDecimal precio) {

        if (precio != null &&
                (precio.signum() < 0 ||
                precio.stripTrailingZeros().scale() > 4 ||
                precio.compareTo(
                    new BigDecimal("9999999999.9999")) > 0)) {

            throw new IllegalArgumentException(
                    "Precio no valido");
        }
    }

    public boolean registrar(
            Proveedor proveedor,
            int idUsuario)
            throws SQLException {

        if (proveedor == null) {

            throw new IllegalArgumentException(
                    "Proveedor no valido");
        }

        proveedor.normalizarDatos();

        if (proveedor.getCodigo() == null) {

            proveedor.setCodigo(generarCodigo());
        }

        if (!proveedor.esValido()) {

            throw new IllegalArgumentException(
                    String.join(
                        ", ",
                        proveedor.obtenerErroresValidacion()));
        }

        String sql = """
            INSERT INTO proveedores (
                codigo,
                nombre,
                razon_social,
                rfc,
                contacto,
                telefono,
                correo,
                direccion,
                ciudad,
                condiciones_pago,
                dias_credito,
                tiempo_entrega,
                observaciones,
                activo
            ) VALUES (
                ?, ?, ?, ?, ?, ?, ?,
                ?, ?, ?, ?, ?, ?, 1
            )
            """;

        try (Connection cn = Conexion.getConexion()) {

            verificarPermiso(cn, idUsuario);

            try (PreparedStatement ps =
                         cn.prepareStatement(
                                 sql,
                                 Statement.RETURN_GENERATED_KEYS)) {

                asignarDatosProveedor(ps, proveedor);

                if (ps.executeUpdate() != 1) {

                    return false;
                }

                try (ResultSet rs =
                             ps.getGeneratedKeys()) {

                    if (rs.next()) {

                        proveedor.setIdProveedor(
                                rs.getInt(1));
                    }
                }

                proveedor.setActivo(true);

                return true;
            }
        }
    }

    private void asignarDatosProveedor(
            PreparedStatement ps,
            Proveedor proveedor)
            throws SQLException {

        ps.setString(
                1, proveedor.getCodigo());

        ps.setString(
                2, proveedor.getNombre());

        ps.setString(
                3, proveedor.getRazonSocial());

        ps.setString(
                4, proveedor.getRfc());

        ps.setString(
                5, proveedor.getContacto());

        ps.setString(
                6, proveedor.getTelefono());

        ps.setString(
                7, proveedor.getCorreo());

        ps.setString(
                8, proveedor.getDireccion());

        ps.setString(
                9, proveedor.getCiudad());

        ps.setString(
                10, proveedor.getCondicionesPago());

        ps.setInt(
                11, proveedor.getDiasCredito());

        ps.setString(
                12, proveedor.getTiempoEntrega());

        ps.setString(
                13, proveedor.getObservaciones());
    }

    public boolean actualizar(
            Proveedor proveedor,
            int idUsuario)
            throws SQLException {

        if (proveedor == null ||
                proveedor.getIdProveedor() <= 0) {

            throw new IllegalArgumentException(
                    "Proveedor no valido");
        }

        proveedor.normalizarDatos();

        if (!proveedor.esValido()) {

            throw new IllegalArgumentException(
                    String.join(
                        ", ",
                        proveedor.obtenerErroresValidacion()));
        }

        String sql = """
            UPDATE proveedores
            SET codigo = ?,
                nombre = ?,
                razon_social = ?,
                rfc = ?,
                contacto = ?,
                telefono = ?,
                correo = ?,
                direccion = ?,
                ciudad = ?,
                condiciones_pago = ?,
                dias_credito = ?,
                tiempo_entrega = ?,
                observaciones = ?
            WHERE id_proveedor = ?
            """;

        try (Connection cn = Conexion.getConexion()) {

            verificarPermiso(cn, idUsuario);

            try (PreparedStatement ps =
                         cn.prepareStatement(sql)) {

                asignarDatosProveedor(ps, proveedor);

                ps.setInt(
                        14,
                        proveedor.getIdProveedor());

                return ps.executeUpdate() == 1;
            }
        }
    }

    public boolean cambiarEstado(
            int idProveedor,
            boolean activo,
            int idUsuario)
            throws SQLException {

        if (idProveedor <= 0) {

            throw new IllegalArgumentException(
                    "ID de proveedor no valido");
        }

        String sql = """
            UPDATE proveedores
            SET activo = ?
            WHERE id_proveedor = ?
            """;

        try (Connection cn = Conexion.getConexion()) {

            verificarPermiso(cn, idUsuario);

            try (PreparedStatement ps =
                         cn.prepareStatement(sql)) {

                ps.setBoolean(1, activo);
                ps.setInt(2, idProveedor);

                return ps.executeUpdate() == 1;
            }
        }
    }

    public boolean activar(
            int idProveedor,
            int idUsuario)
            throws SQLException {

        return cambiarEstado(
                idProveedor,
                true,
                idUsuario);
    }

    public boolean desactivar(
            int idProveedor,
            int idUsuario)
            throws SQLException {

        return cambiarEstado(
                idProveedor,
                false,
                idUsuario);
    }

    private List<Proveedor> consultarProveedores(
            String sql,
            Object... parametros)
            throws SQLException {

        List<Proveedor> proveedores =
                new ArrayList<>();

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            for (int i = 0;
                    i < parametros.length; i++) {

                ps.setObject(
                        i + 1, parametros[i]);
            }

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    proveedores.add(
                            mapearProveedor(rs));
                }
            }
        }

        return proveedores;
    }

    public List<Proveedor> listar()
            throws SQLException {

        return consultarProveedores(
                CONSULTA_BASE +
                " ORDER BY p.nombre ASC");
    }

    public List<Proveedor> listarActivos()
            throws SQLException {

        return consultarProveedores(
                CONSULTA_BASE + """
                WHERE p.activo = 1
                ORDER BY p.nombre ASC
                """);
    }

    public List<Proveedor> listarInactivos()
            throws SQLException {

        return consultarProveedores(
                CONSULTA_BASE + """
                WHERE p.activo = 0
                ORDER BY p.nombre ASC
                """);
    }

    public Proveedor buscarPorId(
            int idProveedor)
            throws SQLException {

        List<Proveedor> proveedores =
                consultarProveedores(
                        CONSULTA_BASE +
                        " WHERE p.id_proveedor = ?",
                        idProveedor);

        if (proveedores.isEmpty()) {

            return null;
        }

        Proveedor proveedor =
                proveedores.get(0);

        proveedor.setIngredientes(
                obtenerIngredientes(idProveedor));

        return proveedor;
    }

    public Proveedor buscarPorCodigo(
            String codigo)
            throws SQLException {

        List<Proveedor> proveedores =
                consultarProveedores(
                        CONSULTA_BASE +
                        " WHERE p.codigo = ?",
                        codigo);

        if (proveedores.isEmpty()) {

            return null;
        }

        Proveedor proveedor =
                proveedores.get(0);

        proveedor.setIngredientes(
                obtenerIngredientes(
                        proveedor.getIdProveedor()));

        return proveedor;
    }

    public List<Proveedor> buscarPorRfc(
            String rfc)
            throws SQLException {

        return consultarProveedores(
                CONSULTA_BASE + """
                WHERE p.rfc = ?
                ORDER BY p.nombre
                """,
                rfc);
    }

    public List<Proveedor> buscar(
            String texto)
            throws SQLException {

        String filtro = "%" +
                (texto == null
                        ? ""
                        : texto.trim()) + "%";

        return consultarProveedores(
                CONSULTA_BASE + """
                WHERE p.codigo LIKE ?
                   OR p.nombre LIKE ?
                   OR p.razon_social LIKE ?
                   OR p.rfc LIKE ?
                   OR p.contacto LIKE ?
                   OR p.telefono LIKE ?
                   OR p.correo LIKE ?
                   OR p.ciudad LIKE ?
                ORDER BY p.nombre ASC
                """,
                filtro,
                filtro,
                filtro,
                filtro,
                filtro,
                filtro,
                filtro,
                filtro);
    }

    public List<Proveedor> listarPorCiudad(
            String ciudad)
            throws SQLException {

        return consultarProveedores(
                CONSULTA_BASE + """
                WHERE p.ciudad = ?
                ORDER BY p.nombre
                """,
                ciudad);
    }

    public List<Proveedor> listarConCredito()
            throws SQLException {

        return consultarProveedores(
                CONSULTA_BASE + """
                WHERE p.activo = 1
                AND p.dias_credito > 0
                ORDER BY p.nombre
                """);
    }

    public List<Proveedor> listarDeContado()
            throws SQLException {

        return consultarProveedores(
                CONSULTA_BASE + """
                WHERE p.activo = 1
                AND p.dias_credito = 0
                ORDER BY p.nombre
                """);
    }

    public List<Proveedor> listarConAdeudos()
            throws SQLException {

        return consultarProveedores(
                CONSULTA_BASE + """
                WHERE COALESCE(c.saldo_pendiente, 0) > 0
                ORDER BY c.saldo_pendiente DESC
                """);
    }

    public List<Proveedor> listarConAdeudosVencidos()
            throws SQLException {

        return consultarProveedores(
                CONSULTA_BASE + """
                WHERE COALESCE(c.saldo_vencido, 0) > 0
                ORDER BY c.saldo_vencido DESC
                """);
    }

    public boolean existeCodigo(
            String codigo)
            throws SQLException {

        return existeCodigo(codigo, 0);
    }

    public boolean existeCodigo(
            String codigo,
            int idProveedorExcluir)
            throws SQLException {

        String sql = """
            SELECT 1
            FROM proveedores
            WHERE codigo = ?
            AND id_proveedor <> ?
            LIMIT 1
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setString(1, codigo);
            ps.setInt(2, idProveedorExcluir);

            try (ResultSet rs = ps.executeQuery()) {

                return rs.next();
            }
        }
    }

    public boolean asociarIngrediente(
            int idProveedor,
            int idIngrediente,
            BigDecimal ultimoPrecio,
            int idUsuario)
            throws SQLException {

        if (idProveedor <= 0 ||
                idIngrediente <= 0) {

            throw new IllegalArgumentException(
                    "Datos de asociacion no validos");
        }

        validarPrecio(ultimoPrecio);

        String sql = """
            INSERT INTO proveedor_ingredientes (
                id_proveedor,
                id_ingrediente,
                ultimo_precio
            ) VALUES (?, ?, ?)
            ON DUPLICATE KEY UPDATE
                ultimo_precio = ?
            """;

        try (Connection cn = Conexion.getConexion()) {

            cn.setAutoCommit(false);

            try {

                verificarPermiso(cn, idUsuario);

                verificarProveedor(
                        cn, idProveedor);

                verificarIngrediente(
                        cn, idIngrediente);

                try (PreparedStatement ps =
                             cn.prepareStatement(sql)) {

                    ps.setInt(1, idProveedor);
                    ps.setInt(2, idIngrediente);

                    ps.setBigDecimal(
                            3, ultimoPrecio);

                    ps.setBigDecimal(
                            4, ultimoPrecio);

                    ps.executeUpdate();
                }

                cn.commit();

                return true;

            } catch (SQLException | RuntimeException e) {

                cn.rollback();

                throw e;
            }
        }
    }

    public boolean asociarIngrediente(
            int idProveedor,
            int idIngrediente,
            int idUsuario)
            throws SQLException {

        return asociarIngrediente(
                idProveedor,
                idIngrediente,
                null,
                idUsuario);
    }

    public boolean actualizarPrecioIngrediente(
            int idProveedor,
            int idIngrediente,
            BigDecimal ultimoPrecio,
            int idUsuario)
            throws SQLException {

        validarPrecio(ultimoPrecio);

        String sql = """
            UPDATE proveedor_ingredientes
            SET ultimo_precio = ?
            WHERE id_proveedor = ?
            AND id_ingrediente = ?
            """;

        try (Connection cn = Conexion.getConexion()) {

            verificarPermiso(cn, idUsuario);

            try (PreparedStatement ps =
                         cn.prepareStatement(sql)) {

                ps.setBigDecimal(
                        1, ultimoPrecio);

                ps.setInt(
                        2, idProveedor);

                ps.setInt(
                        3, idIngrediente);

                return ps.executeUpdate() == 1;
            }
        }
    }

    public boolean suministraIngrediente(
            int idProveedor,
            int idIngrediente)
            throws SQLException {

        String sql = """
            SELECT 1
            FROM proveedor_ingredientes
            WHERE id_proveedor = ?
            AND id_ingrediente = ?
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idProveedor);
            ps.setInt(2, idIngrediente);

            try (ResultSet rs = ps.executeQuery()) {

                return rs.next();
            }
        }
    }

    public List<Ingrediente> obtenerIngredientes(
            int idProveedor)
            throws SQLException {

        List<Ingrediente> ingredientes =
                new ArrayList<>();

        String sql = """
            SELECT i.*
            FROM ingredientes i
            INNER JOIN proveedor_ingredientes pi
                ON i.id_ingrediente = pi.id_ingrediente
            WHERE pi.id_proveedor = ?
            ORDER BY i.nombre ASC
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idProveedor);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    ingredientes.add(
                            mapearIngrediente(rs));
                }
            }
        }

        return ingredientes;
    }

    public List<Ingrediente> obtenerIngredientesActivos(
            int idProveedor)
            throws SQLException {

        List<Ingrediente> ingredientes =
                new ArrayList<>();

        String sql = """
            SELECT i.*
            FROM ingredientes i
            INNER JOIN proveedor_ingredientes pi
                ON i.id_ingrediente = pi.id_ingrediente
            INNER JOIN proveedores p
                ON pi.id_proveedor = p.id_proveedor
            WHERE pi.id_proveedor = ?
            AND i.activo = 1
            AND p.activo = 1
            ORDER BY i.nombre ASC
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idProveedor);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    ingredientes.add(
                            mapearIngrediente(rs));
                }
            }
        }

        return ingredientes;
    }

    public List<Proveedor> listarPorIngrediente(
            int idIngrediente)
            throws SQLException {

        return consultarProveedores(
                CONSULTA_BASE + """
                INNER JOIN proveedor_ingredientes pi
                    ON p.id_proveedor = pi.id_proveedor
                WHERE pi.id_ingrediente = ?
                AND p.activo = 1
                ORDER BY p.nombre ASC
                """,
                idIngrediente);
    }

    public BigDecimal obtenerUltimoPrecio(
            int idProveedor,
            int idIngrediente)
            throws SQLException {

        String sql = """
            SELECT ultimo_precio
            FROM proveedor_ingredientes
            WHERE id_proveedor = ?
            AND id_ingrediente = ?
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idProveedor);
            ps.setInt(2, idIngrediente);

            try (ResultSet rs = ps.executeQuery()) {

                return rs.next()
                        ? rs.getBigDecimal("ultimo_precio")
                        : null;
            }
        }
    }

    public Map<Integer, BigDecimal>
            obtenerPreciosProveedor(
                    int idProveedor)
            throws SQLException {

        Map<Integer, BigDecimal> precios =
                new LinkedHashMap<>();

        String sql = """
            SELECT id_ingrediente,
                   ultimo_precio
            FROM proveedor_ingredientes
            WHERE id_proveedor = ?
            ORDER BY id_ingrediente
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idProveedor);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    precios.put(
                            rs.getInt("id_ingrediente"),
                            rs.getBigDecimal("ultimo_precio"));
                }
            }
        }

        return precios;
    }

    public List<Map<String, Object>>
            obtenerCatalogoProveedor(
                    int idProveedor)
            throws SQLException {

        List<Map<String, Object>> catalogo =
                new ArrayList<>();

        String sql = """
            SELECT i.id_ingrediente,
                   i.codigo,
                   i.nombre,
                   i.categoria,
                   i.unidad,
                   i.existencia,
                   i.costo_unitario,
                   i.activo,
                   pi.ultimo_precio
            FROM proveedor_ingredientes pi
            INNER JOIN ingredientes i
                ON pi.id_ingrediente = i.id_ingrediente
            WHERE pi.id_proveedor = ?
            ORDER BY i.nombre ASC
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idProveedor);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    Map<String, Object> fila =
                            new LinkedHashMap<>();

                    fila.put(
                            "idIngrediente",
                            rs.getInt("id_ingrediente"));

                    fila.put(
                            "codigo",
                            rs.getString("codigo"));

                    fila.put(
                            "nombre",
                            rs.getString("nombre"));

                    fila.put(
                            "categoria",
                            rs.getString("categoria"));

                    fila.put(
                            "unidad",
                            rs.getString("unidad"));

                    fila.put(
                            "existencia",
                            rs.getBigDecimal("existencia"));

                    fila.put(
                            "costoInventario",
                            rs.getBigDecimal("costo_unitario"));

                    fila.put(
                            "ultimoPrecio",
                            rs.getBigDecimal("ultimo_precio"));

                    fila.put(
                            "activo",
                            rs.getBoolean("activo"));

                    catalogo.add(fila);
                }
            }
        }

        return catalogo;
    }

    public List<Map<String, Object>>
            compararPreciosIngrediente(
                    int idIngrediente)
            throws SQLException {

        List<Map<String, Object>> precios =
                new ArrayList<>();

        String sql = """
            SELECT p.id_proveedor,
                   p.codigo,
                   p.nombre,
                   p.telefono,
                   p.dias_credito,
                   p.tiempo_entrega,
                   pi.ultimo_precio
            FROM proveedor_ingredientes pi
            INNER JOIN proveedores p
                ON pi.id_proveedor = p.id_proveedor
            INNER JOIN ingredientes i
                ON pi.id_ingrediente = i.id_ingrediente
            WHERE pi.id_ingrediente = ?
            AND p.activo = 1
            AND i.activo = 1
            ORDER BY pi.ultimo_precio IS NULL,
                     pi.ultimo_precio ASC,
                     p.nombre ASC
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idIngrediente);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    Map<String, Object> fila =
                            new LinkedHashMap<>();

                    fila.put(
                            "idProveedor",
                            rs.getInt("id_proveedor"));

                    fila.put(
                            "codigo",
                            rs.getString("codigo"));

                    fila.put(
                            "proveedor",
                            rs.getString("nombre"));

                    fila.put(
                            "telefono",
                            rs.getString("telefono"));

                    fila.put(
                            "diasCredito",
                            rs.getInt("dias_credito"));

                    fila.put(
                            "tiempoEntrega",
                            rs.getString("tiempo_entrega"));

                    fila.put(
                            "ultimoPrecio",
                            rs.getBigDecimal("ultimo_precio"));

                    precios.add(fila);
                }
            }
        }

        return precios;
    }

    public Map<String, Object> obtenerProveedorMasEconomico(
            int idIngrediente)
            throws SQLException {

        List<Map<String, Object>> proveedores =
                compararPreciosIngrediente(idIngrediente);

        for (Map<String, Object> proveedor : proveedores) {

            if (proveedor.get("ultimoPrecio") != null) {

                return proveedor;
            }
        }

        return null;
    }

    public BigDecimal obtenerPrecioMinimo(
            int idIngrediente)
            throws SQLException {

        String sql = """
            SELECT MIN(pi.ultimo_precio)
            FROM proveedor_ingredientes pi
            INNER JOIN proveedores p
                ON pi.id_proveedor = p.id_proveedor
            INNER JOIN ingredientes i
                ON pi.id_ingrediente = i.id_ingrediente
            WHERE pi.id_ingrediente = ?
            AND p.activo = 1
            AND i.activo = 1
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idIngrediente);

            try (ResultSet rs = ps.executeQuery()) {

                return rs.next()
                        ? rs.getBigDecimal(1)
                        : null;
            }
        }
    }

    public List<Compra> obtenerHistorialCompras(
            int idProveedor)
            throws SQLException {

        CompraDAO compraDAO = new CompraDAO();

        return compraDAO.listarPorProveedor(
                idProveedor);
    }

    private BigDecimal consultarImporte(
            String sql,
            Object... parametros)
            throws SQLException {

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            for (int i = 0;
                    i < parametros.length; i++) {

                ps.setObject(
                        i + 1, parametros[i]);
            }

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    BigDecimal importe =
                            rs.getBigDecimal(1);

                    return importe == null
                            ? BigDecimal.ZERO
                            : importe;
                }
            }
        }

        return BigDecimal.ZERO;
    }

    public BigDecimal obtenerTotalCompras(
            int idProveedor)
            throws SQLException {

        return consultarImporte("""
            SELECT COALESCE(SUM(total), 0)
            FROM compras
            WHERE id_proveedor = ?
            AND estado <> 'Cancelada'
            """,
            idProveedor);
    }

    public BigDecimal obtenerTotalPagado(
            int idProveedor)
            throws SQLException {

        return consultarImporte("""
            SELECT COALESCE(SUM(total), 0)
            FROM compras
            WHERE id_proveedor = ?
            AND estado_pago = 'Pagado'
            AND estado <> 'Cancelada'
            """,
            idProveedor);
    }

    public BigDecimal obtenerSaldoPendiente(
            int idProveedor)
            throws SQLException {

        return consultarImporte("""
            SELECT COALESCE(SUM(total), 0)
            FROM compras
            WHERE id_proveedor = ?
            AND estado_pago = 'Pendiente'
            AND estado <> 'Cancelada'
            """,
            idProveedor);
    }

    public BigDecimal obtenerSaldoVencido(
            int idProveedor)
            throws SQLException {

        return consultarImporte("""
            SELECT COALESCE(SUM(total), 0)
            FROM compras
            WHERE id_proveedor = ?
            AND estado_pago = 'Pendiente'
            AND estado <> 'Cancelada'
            AND fecha_vencimiento < CURRENT_DATE
            """,
            idProveedor);
    }

    public BigDecimal obtenerSaldoTotalPendiente()
            throws SQLException {

        return consultarImporte("""
            SELECT COALESCE(SUM(total), 0)
            FROM compras
            WHERE estado_pago = 'Pendiente'
            AND estado <> 'Cancelada'
            """);
    }

    public BigDecimal obtenerSaldoTotalVencido()
            throws SQLException {

        return consultarImporte("""
            SELECT COALESCE(SUM(total), 0)
            FROM compras
            WHERE estado_pago = 'Pendiente'
            AND estado <> 'Cancelada'
            AND fecha_vencimiento < CURRENT_DATE
            """);
    }

    public BigDecimal obtenerTotalPagadoProveedores()
            throws SQLException {

        return consultarImporte("""
            SELECT COALESCE(SUM(total), 0)
            FROM compras
            WHERE estado_pago = 'Pagado'
            AND estado <> 'Cancelada'
            """);
    }

    public int contarProveedores()
            throws SQLException {

        return consultarImporte("""
            SELECT COUNT(*)
            FROM proveedores
            """).intValueExact();
    }

    public int contarActivos()
            throws SQLException {

        return consultarImporte("""
            SELECT COUNT(*)
            FROM proveedores
            WHERE activo = 1
            """).intValueExact();
    }

    public int contarInactivos()
            throws SQLException {

        return consultarImporte("""
            SELECT COUNT(*)
            FROM proveedores
            WHERE activo = 0
            """).intValueExact();
    }

    public int contarConCredito()
            throws SQLException {

        return consultarImporte("""
            SELECT COUNT(*)
            FROM proveedores
            WHERE activo = 1
            AND dias_credito > 0
            """).intValueExact();
    }

    public int contarDeContado()
            throws SQLException {

        return consultarImporte("""
            SELECT COUNT(*)
            FROM proveedores
            WHERE activo = 1
            AND dias_credito = 0
            """).intValueExact();
    }

    public int contarConAdeudos()
            throws SQLException {

        return consultarImporte("""
            SELECT COUNT(DISTINCT id_proveedor)
            FROM compras
            WHERE estado_pago = 'Pendiente'
            AND estado <> 'Cancelada'
            AND total > 0
            """).intValueExact();
    }

    public int contarConAdeudosVencidos()
            throws SQLException {

        return consultarImporte("""
            SELECT COUNT(DISTINCT id_proveedor)
            FROM compras
            WHERE estado_pago = 'Pendiente'
            AND estado <> 'Cancelada'
            AND fecha_vencimiento < CURRENT_DATE
            AND total > 0
            """).intValueExact();
    }

    public int contarIngredientes(
            int idProveedor)
            throws SQLException {

        return consultarImporte("""
            SELECT COUNT(*)
            FROM proveedor_ingredientes
            WHERE id_proveedor = ?
            """,
            idProveedor).intValueExact();
    }

    public int contarCompras(
            int idProveedor)
            throws SQLException {

        return consultarImporte("""
            SELECT COUNT(*)
            FROM compras
            WHERE id_proveedor = ?
            AND estado <> 'Cancelada'
            """,
            idProveedor).intValueExact();
    }

    public List<Map<String, Object>>
            obtenerRankingProveedores()
            throws SQLException {

        List<Map<String, Object>> ranking =
                new ArrayList<>();

        String sql = """
            SELECT p.id_proveedor,
                   p.codigo,
                   p.nombre,
                   COUNT(c.id_compra) AS cantidad_compras,
                   COALESCE(SUM(c.total), 0) AS total_compras
            FROM proveedores p
            LEFT JOIN compras c
                ON p.id_proveedor = c.id_proveedor
                AND c.estado <> 'Cancelada'
            GROUP BY p.id_proveedor,
                     p.codigo,
                     p.nombre
            ORDER BY total_compras DESC,
                     p.nombre ASC
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                Map<String, Object> fila =
                        new LinkedHashMap<>();

                fila.put(
                        "idProveedor",
                        rs.getInt("id_proveedor"));

                fila.put(
                        "codigo",
                        rs.getString("codigo"));

                fila.put(
                        "proveedor",
                        rs.getString("nombre"));

                fila.put(
                        "cantidadCompras",
                        rs.getLong("cantidad_compras"));

                fila.put(
                        "totalCompras",
                        rs.getBigDecimal("total_compras"));

                ranking.add(fila);
            }
        }

        return ranking;
    }

    public List<Map<String, Object>>
            obtenerCuentasPorPagar()
            throws SQLException {

        List<Map<String, Object>> cuentas =
                new ArrayList<>();

        String sql = """
            SELECT c.id_compra,
                   c.folio,
                   p.id_proveedor,
                   p.nombre AS proveedor,
                   c.fecha_compra,
                   c.fecha_vencimiento,
                   c.total,
                   CASE
                       WHEN c.fecha_vencimiento < CURRENT_DATE
                       THEN 'Vencido'
                       ELSE 'Pendiente'
                   END AS estado_actual,
                   CASE
                       WHEN c.fecha_vencimiento < CURRENT_DATE
                       THEN DATEDIFF(
                           CURRENT_DATE,
                           c.fecha_vencimiento)
                       ELSE 0
                   END AS dias_vencidos
            FROM compras c
            INNER JOIN proveedores p
                ON c.id_proveedor = p.id_proveedor
            WHERE c.estado_pago = 'Pendiente'
            AND c.estado <> 'Cancelada'
            AND c.total > 0
            ORDER BY c.fecha_vencimiento IS NULL,
                     c.fecha_vencimiento ASC
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                Map<String, Object> fila =
                        new LinkedHashMap<>();

                fila.put(
                        "idCompra",
                        rs.getInt("id_compra"));

                fila.put(
                        "folio",
                        rs.getString("folio"));

                fila.put(
                        "idProveedor",
                        rs.getInt("id_proveedor"));

                fila.put(
                        "proveedor",
                        rs.getString("proveedor"));

                fila.put(
                        "fechaCompra",
                        rs.getObject(
                                "fecha_compra",
                                LocalDateTime.class));

                fila.put(
                        "fechaVencimiento",
                        rs.getObject(
                                "fecha_vencimiento",
                                java.time.LocalDate.class));

                fila.put(
                        "total",
                        rs.getBigDecimal("total"));

                fila.put(
                        "estado",
                        rs.getString("estado_actual"));

                fila.put(
                        "diasVencidos",
                        rs.getInt("dias_vencidos"));

                cuentas.add(fila);
            }
        }

        return cuentas;
    }

    public Map<String, Object> obtenerResumen()
            throws SQLException {

        Map<String, Object> resumen =
                new LinkedHashMap<>();

        resumen.put(
                "totalProveedores",
                contarProveedores());

        resumen.put(
                "proveedoresActivos",
                contarActivos());

        resumen.put(
                "proveedoresInactivos",
                contarInactivos());

        resumen.put(
                "proveedoresConCredito",
                contarConCredito());

        resumen.put(
                "proveedoresDeContado",
                contarDeContado());

        resumen.put(
                "proveedoresConAdeudos",
                contarConAdeudos());

        resumen.put(
                "proveedoresConAdeudosVencidos",
                contarConAdeudosVencidos());

        resumen.put(
                "saldoPendiente",
                obtenerSaldoTotalPendiente());

        resumen.put(
                "saldoVencido",
                obtenerSaldoTotalVencido());

        resumen.put(
                "totalPagado",
                obtenerTotalPagadoProveedores());

        return resumen;
    }
}