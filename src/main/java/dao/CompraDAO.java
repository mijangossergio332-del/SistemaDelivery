package dao;

import conexion.Conexion;
import modelo.Compra;
import modelo.DetalleCompra;
import modelo.Ingrediente;
import modelo.Proveedor;
import modelo.Usuario;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class CompraDAO {

    private static final String CONSULTA_BASE = """
        SELECT c.*,
               p.nombre AS nombre_proveedor,
               u.nombre AS nombre_usuario
        FROM compras c
        INNER JOIN proveedores p
            ON c.id_proveedor = p.id_proveedor
        INNER JOIN usuarios u
            ON c.id_usuario = u.id_usuario
        """;

    private String generarFolio() {

        return "C-" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 20)
                .toUpperCase();
    }

    private Compra mapearCompra(ResultSet rs)
            throws SQLException {

        Compra compra = new Compra();

        compra.setIdCompra(rs.getInt("id_compra"));
        compra.setFolio(rs.getString("folio"));
        compra.setIdProveedor(rs.getInt("id_proveedor"));
        compra.setIdUsuario(rs.getInt("id_usuario"));

        compra.setFechaCompra(
                rs.getObject(
                        "fecha_compra",
                        LocalDateTime.class));

        compra.setFechaRecepcion(
                rs.getObject(
                        "fecha_recepcion",
                        LocalDateTime.class));

        compra.setFechaVencimiento(
                rs.getObject(
                        "fecha_vencimiento",
                        LocalDate.class));

        compra.setFechaPago(
                rs.getObject(
                        "fecha_pago",
                        LocalDate.class));

        compra.setSubtotal(rs.getBigDecimal("subtotal"));
        compra.setDescuento(rs.getBigDecimal("descuento"));
        compra.setImpuestos(rs.getBigDecimal("impuestos"));
        compra.setTotal(rs.getBigDecimal("total"));
        compra.setMetodoPago(rs.getString("metodo_pago"));
        compra.setEstado(rs.getString("estado"));
        compra.setEstadoPago(rs.getString("estado_pago"));
        compra.setComprobante(rs.getString("comprobante"));
        compra.setObservaciones(rs.getString("observaciones"));

        Proveedor proveedor = new Proveedor();

        proveedor.setIdProveedor(
                compra.getIdProveedor());

        proveedor.setNombre(
                rs.getString("nombre_proveedor"));

        compra.setProveedor(proveedor);

        Usuario usuario = new Usuario();

        usuario.setIdUsuario(
                compra.getIdUsuario());

        usuario.setNombre(
                rs.getString("nombre_usuario"));

        compra.setUsuario(usuario);

        return compra;
    }

    private DetalleCompra mapearDetalle(ResultSet rs)
            throws SQLException {

        DetalleCompra detalle = new DetalleCompra();

        detalle.setIdDetalleCompra(
                rs.getInt("id_detalle_compra"));

        detalle.setIdCompra(
                rs.getInt("id_compra"));

        detalle.setIdIngrediente(
                rs.getInt("id_ingrediente"));

        detalle.setCantidad(
                rs.getBigDecimal("cantidad"));

        detalle.setCostoUnitario(
                rs.getBigDecimal("costo_unitario"));

        detalle.setImporte(
                rs.getBigDecimal("importe"));

        Ingrediente ingrediente = new Ingrediente();

        ingrediente.setIdIngrediente(
                detalle.getIdIngrediente());

        ingrediente.setCodigo(
                rs.getString("codigo_ingrediente"));

        ingrediente.setNombre(
                rs.getString("nombre_ingrediente"));

        ingrediente.setCategoria(
                rs.getString("categoria_ingrediente"));

        ingrediente.setUnidad(
                rs.getString("unidad"));

        ingrediente.setExistencia(
                rs.getBigDecimal("existencia"));

        ingrediente.setCostoUnitario(
                rs.getBigDecimal("costo_actual"));

        detalle.setIngrediente(ingrediente);

        return detalle;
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

    public boolean registrar(Compra compra)
            throws SQLException {

        if (compra == null ||
                !compra.isPendiente() ||
                !compra.tieneDetalles() ||
                compra.isReembolsado()) {

            throw new IllegalArgumentException(
                    "Compra no valida");
        }

        for (DetalleCompra detalle :
                compra.getDetalles()) {

            if (detalle == null) {

                throw new IllegalArgumentException(
                        "Detalle no valido");
            }

            detalle.calcularImporte();

            if (!detalle.esValido()) {

                throw new IllegalArgumentException(
                        "Detalle de compra no valido");
            }
        }

        if (compra.getFechaCompra() == null) {

            compra.setFechaCompra(
                    LocalDateTime.now());
        }

        compra.calcularImportes();

        if (!compra.esValido()) {

            throw new IllegalArgumentException(
                    "Datos de compra no validos");
        }

        String sql = """
            INSERT INTO compras (
                folio,
                id_proveedor,
                id_usuario,
                fecha_compra,
                fecha_vencimiento,
                fecha_pago,
                subtotal,
                descuento,
                impuestos,
                total,
                metodo_pago,
                estado,
                estado_pago,
                comprobante,
                observaciones
            ) VALUES (
                ?, ?, ?, ?, ?, ?, ?, ?,
                ?, ?, ?, ?, ?, ?, ?
            )
            """;

        try (Connection cn = Conexion.getConexion()) {

            cn.setAutoCommit(false);

            try {

                verificarPermiso(
                        cn, compra.getIdUsuario());

                verificarProveedor(
                        cn, compra.getIdProveedor());

                for (DetalleCompra detalle :
                        compra.getDetalles()) {

                    verificarIngrediente(
                            cn,
                            detalle.getIdIngrediente());
                }

                String folio = generarFolio();

                int idCompra;

                try (PreparedStatement ps =
                             cn.prepareStatement(
                                     sql,
                                     Statement.RETURN_GENERATED_KEYS)) {

                    ps.setString(1, folio);
                    ps.setInt(2, compra.getIdProveedor());
                    ps.setInt(3, compra.getIdUsuario());

                    ps.setObject(
                            4, compra.getFechaCompra());

                    ps.setObject(
                            5, compra.getFechaVencimiento());

                    ps.setObject(
                            6, compra.getFechaPago());

                    ps.setBigDecimal(
                            7, compra.getSubtotal());

                    ps.setBigDecimal(
                            8, compra.getDescuento());

                    ps.setBigDecimal(
                            9, compra.getImpuestos());

                    ps.setBigDecimal(
                            10, compra.getTotal());

                    ps.setString(
                            11, compra.getMetodoPago());

                    ps.setString(
                            12, compra.getEstado());

                    ps.setString(
                            13, compra.getEstadoPago());

                    ps.setString(
                            14, compra.getComprobante());

                    ps.setString(
                            15, compra.getObservaciones());

                    if (ps.executeUpdate() != 1) {

                        throw new SQLException(
                                "No se pudo registrar la compra");
                    }

                    try (ResultSet rs =
                                 ps.getGeneratedKeys()) {

                        if (!rs.next()) {

                            throw new SQLException(
                                    "No se obtuvo el ID de compra");
                        }

                        idCompra = rs.getInt(1);
                    }
                }

                for (DetalleCompra detalle :
                        compra.getDetalles()) {

                    registrarDetalle(
                            cn, idCompra, detalle);
                }

                cn.commit();

                compra.setIdCompra(idCompra);
                compra.setFolio(folio);

                for (DetalleCompra detalle :
                        compra.getDetalles()) {

                    detalle.setIdCompra(idCompra);
                }

                return true;

            } catch (SQLException | RuntimeException e) {

                cn.rollback();

                throw e;
            }
        }
    }

    private void registrarDetalle(
            Connection cn,
            int idCompra,
            DetalleCompra detalle)
            throws SQLException {

        String sql = """
            INSERT INTO detalle_compras (
                id_compra,
                id_ingrediente,
                cantidad,
                costo_unitario
            ) VALUES (?, ?, ?, ?)
            """;

        try (PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idCompra);

            ps.setInt(
                    2, detalle.getIdIngrediente());

            ps.setBigDecimal(
                    3, detalle.getCantidad());

            ps.setBigDecimal(
                    4, detalle.getCostoUnitario());

            if (ps.executeUpdate() != 1) {

                throw new SQLException(
                        "No se pudo registrar el detalle");
            }
        }
    }

    private List<DetalleCompra> obtenerDetalles(
            Connection cn,
            int idCompra)
            throws SQLException {

        List<DetalleCompra> detalles =
                new ArrayList<>();

        String sql = """
            SELECT dc.*,
                   i.codigo AS codigo_ingrediente,
                   i.nombre AS nombre_ingrediente,
                   i.categoria AS categoria_ingrediente,
                   i.unidad,
                   i.existencia,
                   i.costo_unitario AS costo_actual
            FROM detalle_compras dc
            INNER JOIN ingredientes i
                ON dc.id_ingrediente = i.id_ingrediente
            WHERE dc.id_compra = ?
            ORDER BY dc.id_ingrediente,
                     dc.id_detalle_compra
            """;

        try (PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idCompra);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    detalles.add(
                            mapearDetalle(rs));
                }
            }
        }

        return detalles;
    }

    public List<DetalleCompra> obtenerDetalles(
            int idCompra)
            throws SQLException {

        try (Connection cn = Conexion.getConexion()) {

            return obtenerDetalles(cn, idCompra);
        }
    }

    public boolean recibirCompra(
            int idCompra,
            int idUsuario)
            throws SQLException {

        if (idCompra <= 0) {

            throw new IllegalArgumentException(
                    "ID de compra no valido");
        }

        try (Connection cn = Conexion.getConexion()) {

            cn.setAutoCommit(false);

            try {

                verificarPermiso(cn, idUsuario);

                String folio;

                String sqlCompra = """
                    SELECT folio,
                           estado,
                           estado_pago
                    FROM compras
                    WHERE id_compra = ?
                    FOR UPDATE
                    """;

                try (PreparedStatement ps =
                             cn.prepareStatement(sqlCompra)) {

                    ps.setInt(1, idCompra);

                    try (ResultSet rs =
                                 ps.executeQuery()) {

                        if (!rs.next()) {

                            throw new SQLException(
                                    "Compra no encontrada");
                        }

                        if (!"Pendiente".equals(
                                rs.getString("estado"))) {

                            throw new SQLException(
                                    "La compra no esta pendiente");
                        }

                        if ("Reembolsado".equals(
                                rs.getString("estado_pago"))) {

                            throw new SQLException(
                                    "La compra fue reembolsada");
                        }

                        folio = rs.getString("folio");
                    }
                }

                List<DetalleCompra> detalles =
                        obtenerDetalles(cn, idCompra);

                if (detalles.isEmpty()) {

                    throw new SQLException(
                            "La compra no tiene detalles");
                }

                for (DetalleCompra detalle : detalles) {

                    actualizarInventario(
                            cn,
                            detalle,
                            idCompra,
                            idUsuario,
                            folio);
                }

                String sqlActualizar = """
                    UPDATE compras
                    SET estado = 'Recibida',
                        fecha_recepcion = CURRENT_TIMESTAMP
                    WHERE id_compra = ?
                    AND estado = 'Pendiente'
                    """;

                try (PreparedStatement ps =
                             cn.prepareStatement(
                                     sqlActualizar)) {

                    ps.setInt(1, idCompra);

                    if (ps.executeUpdate() != 1) {

                        throw new SQLException(
                                "No se pudo recibir la compra");
                    }
                }

                cn.commit();

                return true;

            } catch (SQLException | RuntimeException e) {

                cn.rollback();

                throw e;
            }
        }
    }

    private void actualizarInventario(
            Connection cn,
            DetalleCompra detalle,
            int idCompra,
            int idUsuario,
            String folio)
            throws SQLException {

        String sqlConsulta = """
            SELECT existencia,
                   costo_unitario,
                   activo
            FROM ingredientes
            WHERE id_ingrediente = ?
            FOR UPDATE
            """;

        BigDecimal existenciaAnterior;
        BigDecimal costoAnterior;

        try (PreparedStatement ps =
                     cn.prepareStatement(sqlConsulta)) {

            ps.setInt(
                    1, detalle.getIdIngrediente());

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {

                    throw new SQLException(
                            "Ingrediente no encontrado");
                }

                if (!rs.getBoolean("activo")) {

                    throw new SQLException(
                            "Ingrediente inactivo");
                }

                existenciaAnterior =
                        rs.getBigDecimal("existencia");

                costoAnterior =
                        rs.getBigDecimal("costo_unitario");
            }
        }

        BigDecimal existenciaNueva =
                existenciaAnterior
                        .add(detalle.getCantidad())
                        .setScale(
                                3,
                                RoundingMode.HALF_UP);

        if (existenciaNueva.compareTo(
                new BigDecimal(
                        "99999999999.999")) > 0) {

            throw new SQLException(
                    "Existencia superior al limite permitido");
        }

        BigDecimal costoPromedio =
                detalle.calcularCostoPromedio(
                        existenciaAnterior,
                        costoAnterior);

        String sqlActualizar = """
            UPDATE ingredientes
            SET existencia = ?,
                costo_unitario = ?
            WHERE id_ingrediente = ?
            """;

        try (PreparedStatement ps =
                     cn.prepareStatement(sqlActualizar)) {

            ps.setBigDecimal(
                    1, existenciaNueva);

            ps.setBigDecimal(
                    2, costoPromedio);

            ps.setInt(
                    3, detalle.getIdIngrediente());

            if (ps.executeUpdate() != 1) {

                throw new SQLException(
                        "No se pudo actualizar el inventario");
            }
        }

        registrarMovimiento(
                cn,
                detalle,
                idCompra,
                idUsuario,
                existenciaAnterior,
                existenciaNueva,
                folio);
    }

    private void registrarMovimiento(
            Connection cn,
            DetalleCompra detalle,
            int idCompra,
            int idUsuario,
            BigDecimal existenciaAnterior,
            BigDecimal existenciaNueva,
            String folio)
            throws SQLException {

        String sql = """
            INSERT INTO movimientos_inventario (
                id_ingrediente,
                id_usuario,
                id_compra,
                tipo,
                cantidad,
                existencia_anterior,
                existencia_nueva,
                costo_unitario,
                motivo
            ) VALUES (
                ?, ?, ?, 'Entrada', ?, ?, ?, ?, ?
            )
            """;

        try (PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(
                    1, detalle.getIdIngrediente());

            ps.setInt(2, idUsuario);
            ps.setInt(3, idCompra);

            ps.setBigDecimal(
                    4, detalle.getCantidad());

            ps.setBigDecimal(
                    5, existenciaAnterior);

            ps.setBigDecimal(
                    6, existenciaNueva);

            ps.setBigDecimal(
                    7, detalle.getCostoUnitario());

            ps.setString(
                    8, "Recepcion de compra " + folio);

            if (ps.executeUpdate() != 1) {

                throw new SQLException(
                        "No se pudo registrar el movimiento");
            }
        }
    }

    public boolean actualizar(
            Compra compra,
            int idUsuario)
            throws SQLException {

        if (compra == null ||
                compra.getIdCompra() <= 0 ||
                !compra.puedeEditar()) {

            throw new IllegalArgumentException(
                    "Compra no editable");
        }

        try (Connection cn = Conexion.getConexion()) {

            cn.setAutoCommit(false);

            try {

                verificarPermiso(cn, idUsuario);

                verificarProveedor(
                        cn, compra.getIdProveedor());

                String sqlConsulta = """
                    SELECT subtotal,
                           fecha_compra,
                           estado,
                           estado_pago
                    FROM compras
                    WHERE id_compra = ?
                    FOR UPDATE
                    """;

                try (PreparedStatement ps =
                             cn.prepareStatement(sqlConsulta)) {

                    ps.setInt(1, compra.getIdCompra());

                    try (ResultSet rs =
                                 ps.executeQuery()) {

                        if (!rs.next()) {

                            throw new SQLException(
                                    "Compra no encontrada");
                        }

                        if (!"Pendiente".equals(
                                rs.getString("estado")) ||
                                !"Pendiente".equals(
                                rs.getString("estado_pago"))) {

                            throw new SQLException(
                                    "La compra no puede editarse");
                        }

                        compra.setSubtotal(
                                rs.getBigDecimal("subtotal"));

                        compra.setFechaCompra(
                                rs.getObject(
                                        "fecha_compra",
                                        LocalDateTime.class));
                    }
                }

                compra.calcularTotal();

                if (!compra.esValido()) {

                    throw new IllegalArgumentException(
                            "Datos de compra no validos");
                }

                String sql = """
                    UPDATE compras
                    SET id_proveedor = ?,
                        fecha_vencimiento = ?,
                        descuento = ?,
                        impuestos = ?,
                        total = ?,
                        metodo_pago = ?,
                        comprobante = ?,
                        observaciones = ?
                    WHERE id_compra = ?
                    AND estado = 'Pendiente'
                    AND estado_pago = 'Pendiente'
                    """;

                try (PreparedStatement ps =
                             cn.prepareStatement(sql)) {

                    ps.setInt(
                            1, compra.getIdProveedor());

                    ps.setObject(
                            2, compra.getFechaVencimiento());

                    ps.setBigDecimal(
                            3, compra.getDescuento());

                    ps.setBigDecimal(
                            4, compra.getImpuestos());

                    ps.setBigDecimal(
                            5, compra.getTotal());

                    ps.setString(
                            6, compra.getMetodoPago());

                    ps.setString(
                            7, compra.getComprobante());

                    ps.setString(
                            8, compra.getObservaciones());

                    ps.setInt(
                            9, compra.getIdCompra());

                    boolean resultado =
                            ps.executeUpdate() == 1;

                    cn.commit();

                    return resultado;
                }

            } catch (SQLException | RuntimeException e) {

                cn.rollback();

                throw e;
            }
        }
    }

    public boolean registrarPago(
            int idCompra,
            int idUsuario,
            String metodoPago,
            LocalDate fechaPago)
            throws SQLException {

        if (idCompra <= 0 ||
                metodoPago == null ||
                !List.of(
                        "Efectivo",
                        "Transferencia",
                        "Tarjeta").contains(metodoPago) ||
                fechaPago == null ||
                fechaPago.isAfter(LocalDate.now())) {

            throw new IllegalArgumentException(
                    "Datos de pago no validos");
        }

        String sql = """
            UPDATE compras
            SET estado_pago = 'Pagado',
                metodo_pago = ?,
                fecha_pago = ?
            WHERE id_compra = ?
            AND estado <> 'Cancelada'
            AND estado_pago = 'Pendiente'
            AND DATE(fecha_compra) <= ?
            """;

        try (Connection cn = Conexion.getConexion()) {

            verificarPermiso(cn, idUsuario);

            try (PreparedStatement ps =
                         cn.prepareStatement(sql)) {

                ps.setString(1, metodoPago);
                ps.setObject(2, fechaPago);
                ps.setInt(3, idCompra);
                ps.setObject(4, fechaPago);

                return ps.executeUpdate() == 1;
            }
        }
    }

    public boolean registrarPago(
            int idCompra,
            int idUsuario,
            String metodoPago)
            throws SQLException {

        return registrarPago(
                idCompra,
                idUsuario,
                metodoPago,
                LocalDate.now());
    }

    public boolean registrarReembolso(
            int idCompra,
            int idUsuario,
            String motivo)
            throws SQLException {

        if (idCompra <= 0 ||
                motivo == null ||
                motivo.isBlank() ||
                motivo.length() > 300) {

            throw new IllegalArgumentException(
                    "Datos de reembolso no validos");
        }

        String sql = """
            UPDATE compras
            SET estado_pago = 'Reembolsado',
                estado = 'Cancelada',
                observaciones = CONCAT(
                    'Reembolso: ',
                    ?,
                    CASE
                        WHEN observaciones IS NULL
                             OR observaciones = ''
                        THEN ''
                        ELSE CONCAT(' | ', observaciones)
                    END
                )
            WHERE id_compra = ?
            AND estado = 'Pendiente'
            AND estado_pago = 'Pagado'
            AND CHAR_LENGTH(
                CONCAT(
                    'Reembolso: ',
                    ?,
                    CASE
                        WHEN observaciones IS NULL
                             OR observaciones = ''
                        THEN ''
                        ELSE CONCAT(' | ', observaciones)
                    END
                )
            ) <= 500
            """;

        try (Connection cn = Conexion.getConexion()) {

            verificarPermiso(cn, idUsuario);

            try (PreparedStatement ps =
                         cn.prepareStatement(sql)) {

                ps.setString(1, motivo);
                ps.setInt(2, idCompra);
                ps.setString(3, motivo);

                return ps.executeUpdate() == 1;
            }
        }
    }

    public boolean cancelar(
            int idCompra,
            int idUsuario,
            String motivo)
            throws SQLException {

        if (idCompra <= 0 ||
                motivo == null ||
                motivo.isBlank() ||
                motivo.length() > 300) {

            throw new IllegalArgumentException(
                    "Motivo de cancelacion no valido");
        }

        String sql = """
            UPDATE compras
            SET estado = 'Cancelada',
                observaciones = CONCAT(
                    'Cancelacion: ',
                    ?,
                    CASE
                        WHEN observaciones IS NULL
                             OR observaciones = ''
                        THEN ''
                        ELSE CONCAT(' | ', observaciones)
                    END
                )
            WHERE id_compra = ?
            AND estado = 'Pendiente'
            AND estado_pago = 'Pendiente'
            AND CHAR_LENGTH(
                CONCAT(
                    'Cancelacion: ',
                    ?,
                    CASE
                        WHEN observaciones IS NULL
                             OR observaciones = ''
                        THEN ''
                        ELSE CONCAT(' | ', observaciones)
                    END
                )
            ) <= 500
            """;

        try (Connection cn = Conexion.getConexion()) {

            verificarPermiso(cn, idUsuario);

            try (PreparedStatement ps =
                         cn.prepareStatement(sql)) {

                ps.setString(1, motivo);
                ps.setInt(2, idCompra);
                ps.setString(3, motivo);

                return ps.executeUpdate() == 1;
            }
        }
    }

    private List<Compra> consultarCompras(
            String sql,
            Object... parametros)
            throws SQLException {

        List<Compra> compras = new ArrayList<>();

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

                    compras.add(mapearCompra(rs));
                }
            }
        }

        return compras;
    }

    public List<Compra> listar()
            throws SQLException {

        return consultarCompras(
                CONSULTA_BASE + """
                ORDER BY c.fecha_compra DESC,
                         c.id_compra DESC
                """);
    }

    public Compra buscarPorId(int idCompra)
            throws SQLException {

        List<Compra> compras =
                consultarCompras(
                        CONSULTA_BASE +
                        " WHERE c.id_compra = ?",
                        idCompra);

        if (compras.isEmpty()) {

            return null;
        }

        Compra compra = compras.get(0);

        compra.setDetalles(
                obtenerDetalles(idCompra));

        return compra;
    }

    public Compra buscarPorFolio(String folio)
            throws SQLException {

        List<Compra> compras =
                consultarCompras(
                        CONSULTA_BASE +
                        " WHERE c.folio = ?",
                        folio);

        if (compras.isEmpty()) {

            return null;
        }

        Compra compra = compras.get(0);

        compra.setDetalles(
                obtenerDetalles(
                        compra.getIdCompra()));

        return compra;
    }

    public List<Compra> buscar(String texto)
            throws SQLException {

        String filtro = "%" +
                (texto == null
                        ? ""
                        : texto.trim()) + "%";

        return consultarCompras(
                CONSULTA_BASE + """
                WHERE c.folio LIKE ?
                   OR p.nombre LIKE ?
                   OR c.comprobante LIKE ?
                   OR c.observaciones LIKE ?
                ORDER BY c.fecha_compra DESC
                """,
                filtro,
                filtro,
                filtro,
                filtro);
    }

    public List<Compra> listarPorProveedor(
            int idProveedor)
            throws SQLException {

        return consultarCompras(
                CONSULTA_BASE + """
                WHERE c.id_proveedor = ?
                ORDER BY c.fecha_compra DESC
                """,
                idProveedor);
    }

    public List<Compra> listarPorUsuario(
            int idUsuario)
            throws SQLException {

        return consultarCompras(
                CONSULTA_BASE + """
                WHERE c.id_usuario = ?
                ORDER BY c.fecha_compra DESC
                """,
                idUsuario);
    }

    public List<Compra> listarPorEstado(
            String estado)
            throws SQLException {

        return consultarCompras(
                CONSULTA_BASE + """
                WHERE c.estado = ?
                ORDER BY c.fecha_compra DESC
                """,
                estado);
    }

    public List<Compra> listarPendientes()
            throws SQLException {

        return listarPorEstado("Pendiente");
    }

    public List<Compra> listarRecibidas()
            throws SQLException {

        return listarPorEstado("Recibida");
    }

    public List<Compra> listarCanceladas()
            throws SQLException {

        return listarPorEstado("Cancelada");
    }

    public List<Compra> listarPorEstadoPago(
            String estadoPago)
            throws SQLException {

        return consultarCompras(
                CONSULTA_BASE + """
                WHERE c.estado_pago = ?
                AND c.estado <> 'Cancelada'
                ORDER BY c.fecha_compra DESC
                """,
                estadoPago);
    }

    public List<Compra> listarPagadas()
            throws SQLException {

        return listarPorEstadoPago("Pagado");
    }

    public List<Compra> listarPagosPendientes()
            throws SQLException {

        return listarPorEstadoPago("Pendiente");
    }

    public List<Compra> listarReembolsadas()
            throws SQLException {

        return consultarCompras(
                CONSULTA_BASE + """
                WHERE c.estado_pago = 'Reembolsado'
                ORDER BY c.fecha_compra DESC
                """);
    }

    public List<Compra> listarVencidas()
            throws SQLException {

        return consultarCompras(
                CONSULTA_BASE + """
                WHERE c.estado <> 'Cancelada'
                AND c.estado_pago = 'Pendiente'
                AND c.fecha_vencimiento < CURRENT_DATE
                ORDER BY c.fecha_vencimiento ASC
                """);
    }

    public List<Compra> listarPorVencer(int dias)
            throws SQLException {

        if (dias < 0) {

            throw new IllegalArgumentException(
                    "Numero de dias no valido");
        }

        LocalDate hoy = LocalDate.now();

        return consultarCompras(
                CONSULTA_BASE + """
                WHERE c.estado <> 'Cancelada'
                AND c.estado_pago = 'Pendiente'
                AND c.fecha_vencimiento BETWEEN ? AND ?
                ORDER BY c.fecha_vencimiento ASC
                """,
                hoy,
                hoy.plusDays(dias));
    }

    private void validarPeriodo(
            LocalDate inicio,
            LocalDate fin) {

        if (inicio == null ||
                fin == null ||
                inicio.isAfter(fin)) {

            throw new IllegalArgumentException(
                    "Periodo no valido");
        }
    }

    public List<Compra> listarPorPeriodo(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        validarPeriodo(inicio, fin);

        return consultarCompras(
                CONSULTA_BASE + """
                WHERE c.fecha_compra >= ?
                AND c.fecha_compra < ?
                ORDER BY c.fecha_compra DESC
                """,
                inicio.atStartOfDay(),
                fin.plusDays(1).atStartOfDay());
    }

    public List<Compra> listarPagadasPorPeriodo(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        validarPeriodo(inicio, fin);

        return consultarCompras(
                CONSULTA_BASE + """
                WHERE c.estado_pago = 'Pagado'
                AND c.estado <> 'Cancelada'
                AND c.fecha_pago BETWEEN ? AND ?
                ORDER BY c.fecha_pago DESC
                """,
                inicio,
                fin);
    }

    public List<Compra> listarHoy()
            throws SQLException {

        LocalDate hoy = LocalDate.now();

        return listarPorPeriodo(hoy, hoy);
    }

    public List<Compra> listarMes()
            throws SQLException {

        LocalDate hoy = LocalDate.now();

        return listarPorPeriodo(
                hoy.withDayOfMonth(1),
                hoy.withDayOfMonth(
                        hoy.lengthOfMonth()));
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

    public BigDecimal obtenerTotalCompras()
            throws SQLException {

        return consultarImporte("""
            SELECT COALESCE(SUM(total), 0)
            FROM compras
            WHERE estado <> 'Cancelada'
            """);
    }

    public BigDecimal obtenerTotalRecibido()
            throws SQLException {

        return consultarImporte("""
            SELECT COALESCE(SUM(total), 0)
            FROM compras
            WHERE estado = 'Recibida'
            """);
    }

    public BigDecimal obtenerTotalPagado()
            throws SQLException {

        return consultarImporte("""
            SELECT COALESCE(SUM(total), 0)
            FROM compras
            WHERE estado_pago = 'Pagado'
            AND estado <> 'Cancelada'
            """);
    }

    public BigDecimal obtenerTotalPendiente()
            throws SQLException {

        return consultarImporte("""
            SELECT COALESCE(SUM(total), 0)
            FROM compras
            WHERE estado_pago = 'Pendiente'
            AND estado <> 'Cancelada'
            """);
    }

    public BigDecimal obtenerTotalVencido()
            throws SQLException {

        return consultarImporte("""
            SELECT COALESCE(SUM(total), 0)
            FROM compras
            WHERE estado_pago = 'Pendiente'
            AND estado <> 'Cancelada'
            AND fecha_vencimiento < CURRENT_DATE
            """);
    }

    public BigDecimal obtenerTotalReembolsado()
            throws SQLException {

        return consultarImporte("""
            SELECT COALESCE(SUM(total), 0)
            FROM compras
            WHERE estado_pago = 'Reembolsado'
            """);
    }

    public BigDecimal obtenerSaldoProveedor(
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

    public BigDecimal obtenerComprasProveedor(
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

    public BigDecimal obtenerComprasPeriodo(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        validarPeriodo(inicio, fin);

        return consultarImporte("""
            SELECT COALESCE(SUM(total), 0)
            FROM compras
            WHERE estado <> 'Cancelada'
            AND fecha_compra >= ?
            AND fecha_compra < ?
            """,
            inicio.atStartOfDay(),
            fin.plusDays(1).atStartOfDay());
    }

    public BigDecimal obtenerPagosPeriodo(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        validarPeriodo(inicio, fin);

        return consultarImporte("""
            SELECT COALESCE(SUM(total), 0)
            FROM compras
            WHERE estado_pago = 'Pagado'
            AND estado <> 'Cancelada'
            AND fecha_pago BETWEEN ? AND ?
            """,
            inicio,
            fin);
    }

    public BigDecimal obtenerComprasHoy()
            throws SQLException {

        LocalDate hoy = LocalDate.now();

        return obtenerComprasPeriodo(hoy, hoy);
    }

    public BigDecimal obtenerComprasMes()
            throws SQLException {

        LocalDate hoy = LocalDate.now();

        return obtenerComprasPeriodo(
                hoy.withDayOfMonth(1),
                hoy.withDayOfMonth(
                        hoy.lengthOfMonth()));
    }

    public BigDecimal obtenerComprasAnuales(
            int anio)
            throws SQLException {

        return obtenerComprasPeriodo(
                LocalDate.of(anio, 1, 1),
                LocalDate.of(anio, 12, 31));
    }

    public BigDecimal obtenerPagosHoy()
            throws SQLException {

        LocalDate hoy = LocalDate.now();

        return obtenerPagosPeriodo(hoy, hoy);
    }

    public BigDecimal obtenerPagosMes()
            throws SQLException {

        LocalDate hoy = LocalDate.now();

        return obtenerPagosPeriodo(
                hoy.withDayOfMonth(1),
                hoy.withDayOfMonth(
                        hoy.lengthOfMonth()));
    }

    public int contarCompras()
            throws SQLException {

        return consultarImporte("""
            SELECT COUNT(*)
            FROM compras
            """).intValueExact();
    }

    public int contarPendientes()
            throws SQLException {

        return consultarImporte("""
            SELECT COUNT(*)
            FROM compras
            WHERE estado = 'Pendiente'
            """).intValueExact();
    }

    public int contarRecibidas()
            throws SQLException {

        return consultarImporte("""
            SELECT COUNT(*)
            FROM compras
            WHERE estado = 'Recibida'
            """).intValueExact();
    }

    public int contarCanceladas()
            throws SQLException {

        return consultarImporte("""
            SELECT COUNT(*)
            FROM compras
            WHERE estado = 'Cancelada'
            """).intValueExact();
    }

    public int contarPagosPendientes()
            throws SQLException {

        return consultarImporte("""
            SELECT COUNT(*)
            FROM compras
            WHERE estado_pago = 'Pendiente'
            AND estado <> 'Cancelada'
            """).intValueExact();
    }

    public int contarVencidas()
            throws SQLException {

        return consultarImporte("""
            SELECT COUNT(*)
            FROM compras
            WHERE estado_pago = 'Pendiente'
            AND estado <> 'Cancelada'
            AND fecha_vencimiento < CURRENT_DATE
            """).intValueExact();
    }

    public List<Map<String, Object>>
            obtenerHistorialIngrediente(
                    int idIngrediente)
            throws SQLException {

        List<Map<String, Object>> historial =
                new ArrayList<>();

        String sql = """
            SELECT c.id_compra,
                   c.folio,
                   c.fecha_compra,
                   c.fecha_recepcion,
                   p.nombre AS proveedor,
                   dc.cantidad,
                   dc.costo_unitario,
                   dc.importe
            FROM detalle_compras dc
            INNER JOIN compras c
                ON dc.id_compra = c.id_compra
            INNER JOIN proveedores p
                ON c.id_proveedor = p.id_proveedor
            WHERE dc.id_ingrediente = ?
            AND c.estado = 'Recibida'
            ORDER BY c.fecha_recepcion DESC,
                     dc.id_detalle_compra DESC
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
                            "idCompra",
                            rs.getInt("id_compra"));

                    fila.put(
                            "folio",
                            rs.getString("folio"));

                    fila.put(
                            "fechaCompra",
                            rs.getObject(
                                    "fecha_compra",
                                    LocalDateTime.class));

                    fila.put(
                            "fechaRecepcion",
                            rs.getObject(
                                    "fecha_recepcion",
                                    LocalDateTime.class));

                    fila.put(
                            "proveedor",
                            rs.getString("proveedor"));

                    fila.put(
                            "cantidad",
                            rs.getBigDecimal("cantidad"));

                    fila.put(
                            "costoUnitario",
                            rs.getBigDecimal("costo_unitario"));

                    fila.put(
                            "importe",
                            rs.getBigDecimal("importe"));

                    historial.add(fila);
                }
            }
        }

        return historial;
    }

    public BigDecimal obtenerUltimoCosto(
            int idIngrediente)
            throws SQLException {

        String sql = """
            SELECT dc.costo_unitario
            FROM detalle_compras dc
            INNER JOIN compras c
                ON dc.id_compra = c.id_compra
            WHERE dc.id_ingrediente = ?
            AND c.estado = 'Recibida'
            ORDER BY c.fecha_recepcion DESC,
                     dc.id_detalle_compra DESC
            LIMIT 1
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

    public List<Map<String, Object>>
            obtenerComprasPorProveedor(
                    LocalDate inicio,
                    LocalDate fin)
            throws SQLException {

        validarPeriodo(inicio, fin);

        List<Map<String, Object>> resultado =
                new ArrayList<>();

        String sql = """
            SELECT p.id_proveedor,
                   p.nombre,
                   COUNT(c.id_compra) AS cantidad,
                   SUM(c.total) AS total
            FROM compras c
            INNER JOIN proveedores p
                ON c.id_proveedor = p.id_proveedor
            WHERE c.estado <> 'Cancelada'
            AND c.fecha_compra >= ?
            AND c.fecha_compra < ?
            GROUP BY p.id_proveedor, p.nombre
            ORDER BY total DESC
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setObject(
                    1, inicio.atStartOfDay());

            ps.setObject(
                    2, fin.plusDays(1).atStartOfDay());

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    Map<String, Object> fila =
                            new LinkedHashMap<>();

                    fila.put(
                            "idProveedor",
                            rs.getInt("id_proveedor"));

                    fila.put(
                            "proveedor",
                            rs.getString("nombre"));

                    fila.put(
                            "cantidad",
                            rs.getLong("cantidad"));

                    fila.put(
                            "total",
                            rs.getBigDecimal("total"));

                    resultado.add(fila);
                }
            }
        }

        return resultado;
    }

    public Map<String, BigDecimal>
            obtenerComprasMensuales(int anio)
            throws SQLException {

        Map<String, BigDecimal> resultado =
                new LinkedHashMap<>();

        String[] meses = {
            "Enero",
            "Febrero",
            "Marzo",
            "Abril",
            "Mayo",
            "Junio",
            "Julio",
            "Agosto",
            "Septiembre",
            "Octubre",
            "Noviembre",
            "Diciembre"
        };

        for (String mes : meses) {

            resultado.put(
                    mes, BigDecimal.ZERO);
        }

        String sql = """
            SELECT MONTH(fecha_compra) AS mes,
                   SUM(total) AS total
            FROM compras
            WHERE estado <> 'Cancelada'
            AND fecha_compra >= ?
            AND fecha_compra < ?
            GROUP BY MONTH(fecha_compra)
            ORDER BY mes
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setObject(
                    1,
                    LocalDate.of(anio, 1, 1)
                            .atStartOfDay());

            ps.setObject(
                    2,
                    LocalDate.of(anio + 1, 1, 1)
                            .atStartOfDay());

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    int mes = rs.getInt("mes");

                    resultado.put(
                            meses[mes - 1],
                            rs.getBigDecimal("total"));
                }
            }
        }

        return resultado;
    }

    public Map<String, Object> obtenerResumen()
            throws SQLException {

        Map<String, Object> resumen =
                new LinkedHashMap<>();

        resumen.put(
                "totalCompras",
                obtenerTotalCompras());

        resumen.put(
                "totalRecibido",
                obtenerTotalRecibido());

        resumen.put(
                "totalPagado",
                obtenerTotalPagado());

        resumen.put(
                "totalPendiente",
                obtenerTotalPendiente());

        resumen.put(
                "totalVencido",
                obtenerTotalVencido());

        resumen.put(
                "totalReembolsado",
                obtenerTotalReembolsado());

        resumen.put(
                "comprasHoy",
                obtenerComprasHoy());

        resumen.put(
                "comprasMes",
                obtenerComprasMes());

        resumen.put(
                "pagosHoy",
                obtenerPagosHoy());

        resumen.put(
                "pagosMes",
                obtenerPagosMes());

        resumen.put(
                "cantidadCompras",
                contarCompras());

        resumen.put(
                "cantidadPendientes",
                contarPendientes());

        resumen.put(
                "cantidadRecibidas",
                contarRecibidas());

        resumen.put(
                "cantidadCanceladas",
                contarCanceladas());

        resumen.put(
                "cantidadPagosPendientes",
                contarPagosPendientes());

        resumen.put(
                "cantidadVencidas",
                contarVencidas());

        return resumen;
    }
}