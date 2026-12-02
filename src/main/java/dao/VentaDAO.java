package dao;

import conexion.Conexion;
import modelo.Venta;
import modelo.DetalleVenta;
import modelo.Producto;
import modelo.Usuario;
import modelo.Pedido;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.Map;
import java.util.LinkedHashMap;

public class VentaDAO {

    private static final String CONSULTA_BASE = """
        SELECT v.*,
               c.nombre AS nombre_cliente,
               u.nombre AS nombre_usuario,
               p.folio AS folio_pedido
        FROM ventas v
        LEFT JOIN usuarios c
            ON v.id_cliente = c.id_usuario
        INNER JOIN usuarios u
            ON v.id_usuario = u.id_usuario
        LEFT JOIN pedidos p
            ON v.id_pedido = p.id_pedido
        """;

    private Venta mapearVenta(ResultSet rs)
            throws SQLException {

        Venta venta = new Venta();

        venta.setIdVenta(rs.getInt("id_venta"));
        venta.setFolio(rs.getString("folio"));

        venta.setIdPedido(
                rs.getObject("id_pedido", Integer.class));

        venta.setIdCliente(
                rs.getObject("id_cliente", Integer.class));

        venta.setIdUsuario(rs.getInt("id_usuario"));
        venta.setCanal(rs.getString("canal"));
        venta.setMetodoPago(rs.getString("metodo_pago"));
        venta.setEstado(rs.getString("estado"));
        venta.setSubtotal(rs.getBigDecimal("subtotal"));
        venta.setDescuento(rs.getBigDecimal("descuento"));
        venta.setCostoEnvio(rs.getBigDecimal("costo_envio"));
        venta.setImpuestos(rs.getBigDecimal("impuestos"));
        venta.setTotal(rs.getBigDecimal("total"));
        venta.setCostoVenta(rs.getBigDecimal("costo_venta"));

        venta.setUtilidadBruta(
                rs.getBigDecimal("utilidad_bruta"));

        venta.setObservaciones(
                rs.getString("observaciones"));

        Timestamp fechaVenta =
                rs.getTimestamp("fecha_venta");

        Timestamp fechaPago =
                rs.getTimestamp("fecha_pago");

        if (fechaVenta != null) {

            venta.setFechaVenta(
                    fechaVenta.toLocalDateTime());
        }

        if (fechaPago != null) {

            venta.setFechaPago(
                    fechaPago.toLocalDateTime());
        }

        if (venta.getIdCliente() != null) {

            Usuario cliente = new Usuario();

            cliente.setIdUsuario(
                    venta.getIdCliente());

            cliente.setNombre(
                    rs.getString("nombre_cliente"));

            venta.setCliente(cliente);
        }

        Usuario usuario = new Usuario();

        usuario.setIdUsuario(venta.getIdUsuario());

        usuario.setNombre(
                rs.getString("nombre_usuario"));

        venta.setUsuario(usuario);

        if (venta.getIdPedido() != null) {

            Pedido pedido = new Pedido();

            pedido.setIdPedido(
                    venta.getIdPedido());

            pedido.setFolio(
                    rs.getString("folio_pedido"));

            venta.setPedido(pedido);
        }

        return venta;
    }

    private DetalleVenta mapearDetalle(ResultSet rs)
            throws SQLException {

        DetalleVenta detalle = new DetalleVenta();

        detalle.setIdDetalleVenta(
                rs.getInt("id_detalle_venta"));

        detalle.setIdVenta(rs.getInt("id_venta"));
        detalle.setIdProducto(rs.getInt("id_producto"));
        detalle.setCantidad(rs.getInt("cantidad"));

        detalle.setPrecioUnitario(
                rs.getBigDecimal("precio_unitario"));

        detalle.setCostoUnitario(
                rs.getBigDecimal("costo_unitario"));

        detalle.setImporte(
                rs.getBigDecimal("importe"));

        detalle.setCostoTotal(
                rs.getBigDecimal("costo_total"));

        Producto producto = new Producto();

        producto.setIdProducto(
                detalle.getIdProducto());

        producto.setNombre(
                rs.getString("nombre_producto"));

        producto.setCodigo(
                rs.getString("codigo_producto"));

        detalle.setProducto(producto);

        return detalle;
    }

    private String generarFolio() {

        return "V-" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 20)
                .toUpperCase();
    }

    private boolean validarUsuario(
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
            AND UPPER(r.nombre) IN (
                'ADMINISTRADOR',
                'VENDEDOR'
            )
            """;

        try (PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idUsuario);

            try (ResultSet rs = ps.executeQuery()) {

                return rs.next();
            }
        }
    }

    private boolean validarCliente(
            Connection cn,
            Integer idCliente)
            throws SQLException {

        if (idCliente == null) {
            return true;
        }

        String sql = """
            SELECT u.id_usuario
            FROM usuarios u
            INNER JOIN roles r
                ON u.id_rol = r.id_rol
            WHERE u.id_usuario = ?
            AND u.activo = 1
            AND UPPER(r.nombre) = 'CLIENTE'
            """;

        try (PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idCliente);

            try (ResultSet rs = ps.executeQuery()) {

                return rs.next();
            }
        }
    }

    private void validarImporte(
            BigDecimal importe,
            String nombre,
            boolean permiteNulo) {

        if (importe == null && permiteNulo) {
            return;
        }

        if (importe == null ||
                importe.signum() < 0 ||
                importe.stripTrailingZeros().scale() > 2 ||
                importe.compareTo(
                    new BigDecimal("999999999999.99")) > 0) {

            throw new IllegalArgumentException(
                    nombre + " no valido");
        }
    }

    private int insertarVenta(
            Connection cn,
            Venta venta)
            throws SQLException {

        String sql = """
            INSERT INTO ventas (
                folio,
                id_pedido,
                id_cliente,
                id_usuario,
                fecha_pago,
                canal,
                metodo_pago,
                estado,
                subtotal,
                descuento,
                costo_envio,
                impuestos,
                total,
                costo_venta,
                observaciones
            ) VALUES (
                ?, ?, ?, ?, ?, ?, ?, ?,
                ?, ?, ?, ?, ?, ?, ?
            )
            """;

        try (PreparedStatement ps =
                     cn.prepareStatement(
                             sql,
                             Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, venta.getFolio());

            if (venta.getIdPedido() == null) {

                ps.setNull(2, Types.INTEGER);

            } else {

                ps.setInt(2, venta.getIdPedido());
            }

            if (venta.getIdCliente() == null) {

                ps.setNull(3, Types.INTEGER);

            } else {

                ps.setInt(3, venta.getIdCliente());
            }

            ps.setInt(4, venta.getIdUsuario());

            if (venta.getFechaPago() == null) {

                ps.setNull(5, Types.TIMESTAMP);

            } else {

                ps.setTimestamp(
                        5,
                        Timestamp.valueOf(
                                venta.getFechaPago()));
            }

            ps.setString(6, venta.getCanal());
            ps.setString(7, venta.getMetodoPago());
            ps.setString(8, venta.getEstado());
            ps.setBigDecimal(9, venta.getSubtotal());
            ps.setBigDecimal(10, venta.getDescuento());
            ps.setBigDecimal(11, venta.getCostoEnvio());
            ps.setBigDecimal(12, venta.getImpuestos());
            ps.setBigDecimal(13, venta.getTotal());
            ps.setBigDecimal(14, venta.getCostoVenta());
            ps.setString(15, venta.getObservaciones());

            if (ps.executeUpdate() != 1) {

                throw new SQLException(
                        "No se pudo registrar la venta");
            }

            try (ResultSet rs = ps.getGeneratedKeys()) {

                if (rs.next()) {

                    return rs.getInt(1);
                }
            }
        }

        throw new SQLException(
                "No se genero el identificador de la venta");
    }

    private void insertarDetalles(
            Connection cn,
            int idVenta,
            List<DetalleVenta> detalles)
            throws SQLException {

        String sql = """
            INSERT INTO detalle_ventas (
                id_venta,
                id_producto,
                cantidad,
                precio_unitario,
                costo_unitario
            ) VALUES (?, ?, ?, ?, ?)
            """;

        try (PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            for (DetalleVenta detalle : detalles) {

                if (detalle == null ||
                        !detalle.esValido()) {

                    throw new IllegalArgumentException(
                            "Detalle de venta no valido");
                }

                ps.setInt(1, idVenta);

                ps.setInt(2,
                        detalle.getIdProducto());

                ps.setInt(3,
                        detalle.getCantidad());

                ps.setBigDecimal(4,
                        detalle.getPrecioUnitario());

                ps.setBigDecimal(5,
                        detalle.getCostoUnitario());

                ps.addBatch();
            }

            ps.executeBatch();
        }
    }

    private void cargarDatosProducto(
            Connection cn,
            DetalleVenta detalle)
            throws SQLException {

        String sql = """
            SELECT id_producto,
                   codigo,
                   nombre,
                   precio,
                   costo,
                   estado
            FROM productos
            WHERE id_producto = ?
            FOR UPDATE
            """;

        try (PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, detalle.getIdProducto());

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {

                    throw new SQLException(
                            "Producto no encontrado");
                }

                if (!"Disponible".equalsIgnoreCase(
                        rs.getString("estado"))) {

                    throw new SQLException(
                            "Producto no disponible: " +
                            rs.getString("nombre"));
                }

                Producto producto = new Producto();

                producto.setIdProducto(
                        rs.getInt("id_producto"));

                producto.setCodigo(
                        rs.getString("codigo"));

                producto.setNombre(
                        rs.getString("nombre"));

                detalle.setProducto(producto);

                detalle.setPrecioUnitario(
                        rs.getBigDecimal("precio"));

                detalle.setCostoUnitario(
                        rs.getBigDecimal("costo"));

                detalle.calcularImportes();
            }
        }
    }

    private void validarVenta(Venta venta) {

        if (venta == null ||
                !venta.esValido() ||
                !venta.tieneDetalles()) {

            throw new IllegalArgumentException(
                    "Datos de venta no validos");
        }

        validarImporte(
                venta.getSubtotal(),
                "Subtotal", false);

        validarImporte(
                venta.getDescuento(),
                "Descuento", false);

        validarImporte(
                venta.getCostoEnvio(),
                "Costo de envio", false);

        validarImporte(
                venta.getImpuestos(),
                "Impuestos", false);

        validarImporte(
                venta.getTotal(),
                "Total", false);

        validarImporte(
                venta.getCostoVenta(),
                "Costo de venta", true);
    }

    public boolean registrar(Venta venta)
            throws SQLException {

        if (venta == null ||
                venta.tienePedidoAsociado() ||
                !venta.tieneDetalles()) {

            throw new IllegalArgumentException(
                    "Venta de establecimiento no valida");
        }

        try (Connection cn = Conexion.getConexion()) {

            cn.setAutoCommit(false);

            try {

                if (!validarUsuario(
                        cn, venta.getIdUsuario())) {

                    throw new SQLException(
                            "Usuario no autorizado");
                }

                if (!validarCliente(
                        cn, venta.getIdCliente())) {

                    throw new SQLException(
                            "Cliente no valido");
                }

                venta.setCanal("Establecimiento");
                venta.setFolio(generarFolio());
                venta.setCostoEnvio(BigDecimal.ZERO);

                for (DetalleVenta detalle :
                        venta.getDetalles()) {

                    if (detalle == null ||
                            detalle.getIdProducto() <= 0 ||
                            detalle.getCantidad() <= 0) {

                        throw new IllegalArgumentException(
                                "Producto o cantidad no valida");
                    }

                    cargarDatosProducto(cn, detalle);
                }

                if (venta.isPagado()) {

                    venta.setFechaPago(
                            LocalDateTime.now());

                } else {

                    venta.setFechaPago(null);
                }

                venta.calcularImportes();

                validarVenta(venta);

                int idVenta =
                        insertarVenta(cn, venta);

                insertarDetalles(
                        cn,
                        idVenta,
                        venta.getDetalles());

                cn.commit();

                venta.setIdVenta(idVenta);

                for (DetalleVenta detalle :
                        venta.getDetalles()) {

                    detalle.setIdVenta(idVenta);
                }

                return true;

            } catch (SQLException | RuntimeException e) {

                cn.rollback();

                throw e;
            }
        }
    }

    private boolean existeVentaPedido(
            Connection cn,
            int idPedido)
            throws SQLException {

        String sql = """
            SELECT id_venta
            FROM ventas
            WHERE id_pedido = ?
            LIMIT 1
            """;

        try (PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idPedido);

            try (ResultSet rs = ps.executeQuery()) {

                return rs.next();
            }
        }
    }

    public boolean existeVentaPedido(int idPedido)
            throws SQLException {

        try (Connection cn = Conexion.getConexion()) {

            return existeVentaPedido(cn, idPedido);
        }
    }

    private List<DetalleVenta> obtenerDetallesPedido(
            Connection cn,
            int idPedido)
            throws SQLException {

        List<DetalleVenta> detalles =
                new ArrayList<>();

        String sql = """
            SELECT dp.id_producto,
                   dp.cantidad,
                   dp.precio_unitario,
                   dp.costo_unitario,
                   COALESCE((
                       SELECT SUM(
                           dpo.cantidad *
                           dpo.precio_extra
                       )
                       FROM detalle_pedido_opciones dpo
                       WHERE dpo.id_detalle_pedido =
                             dp.id_detalle_pedido
                   ), 0) AS precio_extras,
                   p.nombre,
                   p.codigo
            FROM detalle_pedidos dp
            INNER JOIN productos p
                ON dp.id_producto = p.id_producto
            WHERE dp.id_pedido = ?
            ORDER BY dp.id_detalle_pedido
            """;

        try (PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idPedido);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    DetalleVenta detalle =
                            new DetalleVenta();

                    detalle.setIdProducto(
                            rs.getInt("id_producto"));

                    detalle.setCantidad(
                            rs.getInt("cantidad"));

                    BigDecimal precioBase =
                            rs.getBigDecimal(
                                    "precio_unitario");

                    BigDecimal precioExtras =
                            rs.getBigDecimal(
                                    "precio_extras");

                    detalle.setPrecioUnitario(
                            precioBase.add(precioExtras)
                                    .setScale(
                                        2,
                                        RoundingMode.HALF_UP));

                    detalle.setCostoUnitario(
                            rs.getBigDecimal(
                                    "costo_unitario"));

                    Producto producto = new Producto();

                    producto.setIdProducto(
                            detalle.getIdProducto());

                    producto.setNombre(
                            rs.getString("nombre"));

                    producto.setCodigo(
                            rs.getString("codigo"));

                    detalle.setProducto(producto);

                    detalle.calcularImportes();

                    detalles.add(detalle);
                }
            }
        }

        return detalles;
    }

    public int registrarDesdePedido(
            int idPedido,
            int idUsuario)
            throws SQLException {

        String sql = """
            SELECT *
            FROM pedidos
            WHERE id_pedido = ?
            FOR UPDATE
            """;

        try (Connection cn = Conexion.getConexion()) {

            cn.setAutoCommit(false);

            try {

                if (!validarUsuario(cn, idUsuario)) {

                    throw new SQLException(
                            "Usuario no autorizado");
                }

                Venta venta = new Venta();

                try (PreparedStatement ps =
                             cn.prepareStatement(sql)) {

                    ps.setInt(1, idPedido);

                    try (ResultSet rs =
                                 ps.executeQuery()) {

                        if (!rs.next()) {

                            throw new SQLException(
                                    "Pedido no encontrado");
                        }

                        String estado =
                                rs.getString("estado");

                        if (!"Entregado".equals(estado)) {

                            throw new SQLException(
                                    "El pedido debe estar entregado");
                        }

                        if (!"Pagado".equals(
                                rs.getString("estado_pago"))) {

                            throw new SQLException(
                                    "El pedido debe estar pagado");
                        }

                        venta.setIdPedido(idPedido);

                        venta.setIdCliente(
                                rs.getInt("id_cliente"));

                        venta.setIdUsuario(idUsuario);

                        venta.setFolio(generarFolio());

                        venta.setCanal("En línea");

                        venta.setMetodoPago(
                                rs.getString("metodo_pago"));

                        venta.setEstado("Pagado");

                        venta.setFechaPago(
                                LocalDateTime.now());

                        venta.setCostoEnvio(
                                rs.getBigDecimal("costo_envio"));

                        venta.setDescuento(BigDecimal.ZERO);

                        venta.setImpuestos(BigDecimal.ZERO);

                        venta.setSubtotal(
                                rs.getBigDecimal("subtotal"));

                        venta.setTotal(
                                rs.getBigDecimal("total"));

                        venta.setObservaciones(
                                "Venta generada desde pedido " +
                                rs.getString("folio"));
                    }
                }

                if (existeVentaPedido(cn, idPedido)) {

                    throw new SQLException(
                            "El pedido ya tiene una venta registrada");
                }

                List<DetalleVenta> detalles =
                        obtenerDetallesPedido(
                                cn, idPedido);

                if (detalles.isEmpty()) {

                    throw new SQLException(
                            "El pedido no contiene productos");
                }

                for (DetalleVenta detalle : detalles) {

                    if (detalle.getCostoUnitario() == null) {

                        throw new SQLException(
                                "Producto sin costo registrado: " +
                                detalle.getNombreProducto());
                    }
                }

                venta.setDetalles(detalles);

                BigDecimal subtotalPedido =
                        venta.getSubtotal();

                BigDecimal totalPedido =
                        venta.getTotal();

                venta.calcularImportes();

                if (venta.getSubtotal()
                        .compareTo(subtotalPedido) != 0 ||
                        venta.getTotal()
                        .compareTo(totalPedido) != 0) {

                    throw new SQLException(
                            "Los importes no coinciden con el pedido");
                }

                validarVenta(venta);

                int idVenta =
                        insertarVenta(cn, venta);

                insertarDetalles(
                        cn,
                        idVenta,
                        detalles);

                cn.commit();

                return idVenta;

            } catch (SQLException | RuntimeException e) {

                cn.rollback();

                throw e;
            }
        }
    }

    private List<DetalleVenta> listarDetalles(
            Connection cn,
            int idVenta)
            throws SQLException {

        List<DetalleVenta> detalles =
                new ArrayList<>();

        String sql = """
            SELECT dv.*,
                   p.nombre AS nombre_producto,
                   p.codigo AS codigo_producto
            FROM detalle_ventas dv
            INNER JOIN productos p
                ON dv.id_producto = p.id_producto
            WHERE dv.id_venta = ?
            ORDER BY dv.id_detalle_venta
            """;

        try (PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idVenta);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    detalles.add(
                            mapearDetalle(rs));
                }
            }
        }

        return detalles;
    }

    public List<DetalleVenta> listarDetalles(
            int idVenta)
            throws SQLException {

        try (Connection cn = Conexion.getConexion()) {

            return listarDetalles(cn, idVenta);
        }
    }

    private List<Venta> consultarVentas(
            String sql,
            Object... parametros)
            throws SQLException {

        List<Venta> ventas = new ArrayList<>();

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

                    ventas.add(mapearVenta(rs));
                }
            }
        }

        return ventas;
    }

    public List<Venta> listar()
            throws SQLException {

        return consultarVentas(
                CONSULTA_BASE +
                " ORDER BY v.fecha_venta DESC, " +
                "v.id_venta DESC");
    }

    public Venta buscarPorId(int idVenta)
            throws SQLException {

        List<Venta> ventas =
                consultarVentas(
                        CONSULTA_BASE +
                        " WHERE v.id_venta = ?",
                        idVenta);

        if (ventas.isEmpty()) {
            return null;
        }

        Venta venta = ventas.get(0);

        venta.setDetalles(
                listarDetalles(idVenta));

        return venta;
    }

    public Venta buscarPorFolio(String folio)
            throws SQLException {

        List<Venta> ventas =
                consultarVentas(
                        CONSULTA_BASE +
                        " WHERE v.folio = ?",
                        folio);

        if (ventas.isEmpty()) {
            return null;
        }

        Venta venta = ventas.get(0);

        venta.setDetalles(
                listarDetalles(
                        venta.getIdVenta()));

        return venta;
    }

    public Venta buscarPorPedido(int idPedido)
            throws SQLException {

        List<Venta> ventas =
                consultarVentas(
                        CONSULTA_BASE +
                        " WHERE v.id_pedido = ?",
                        idPedido);

        if (ventas.isEmpty()) {
            return null;
        }

        Venta venta = ventas.get(0);

        venta.setDetalles(
                listarDetalles(
                        venta.getIdVenta()));

        return venta;
    }

    public List<Venta> listarPorCliente(
            int idCliente)
            throws SQLException {

        return consultarVentas(
                CONSULTA_BASE + """
                WHERE v.id_cliente = ?
                ORDER BY v.fecha_venta DESC
                """, idCliente);
    }

    public List<Venta> listarPorUsuario(
            int idUsuario)
            throws SQLException {

        return consultarVentas(
                CONSULTA_BASE + """
                WHERE v.id_usuario = ?
                ORDER BY v.fecha_venta DESC
                """, idUsuario);
    }

    public List<Venta> listarPorEstado(
            String estado)
            throws SQLException {

        return consultarVentas(
                CONSULTA_BASE + """
                WHERE v.estado = ?
                ORDER BY v.fecha_venta DESC
                """, estado);
    }

    public List<Venta> listarPorCanal(
            String canal)
            throws SQLException {

        return consultarVentas(
                CONSULTA_BASE + """
                WHERE v.canal = ?
                ORDER BY v.fecha_venta DESC
                """, canal);
    }

    public List<Venta> listarPorMetodoPago(
            String metodoPago)
            throws SQLException {

        return consultarVentas(
                CONSULTA_BASE + """
                WHERE v.metodo_pago = ?
                ORDER BY v.fecha_venta DESC
                """, metodoPago);
    }

    public List<Venta> listarPendientes()
            throws SQLException {

        return listarPorEstado("Pendiente");
    }

    public List<Venta> listarPagadas()
            throws SQLException {

        return listarPorEstado("Pagado");
    }

    public List<Venta> listarCanceladas()
            throws SQLException {

        return listarPorEstado("Cancelado");
    }

    public List<Venta> listarHoy()
            throws SQLException {

        return consultarVentas(
                CONSULTA_BASE + """
                WHERE v.fecha_venta >= CURRENT_DATE
                AND v.fecha_venta <
                    CURRENT_DATE + INTERVAL 1 DAY
                ORDER BY v.fecha_venta DESC
                """);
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

    public List<Venta> listarPorPeriodo(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        validarPeriodo(inicio, fin);

        return consultarVentas(
                CONSULTA_BASE + """
                WHERE v.fecha_venta >= ?
                AND v.fecha_venta < ?
                ORDER BY v.fecha_venta DESC
                """,
                Timestamp.valueOf(
                        inicio.atStartOfDay()),
                Timestamp.valueOf(
                        fin.plusDays(1).atStartOfDay()));
    }

    public List<Venta> buscar(String texto)
            throws SQLException {

        String filtro = "%" +
                (texto == null ? "" : texto.trim()) +
                "%";

        return consultarVentas(
                CONSULTA_BASE + """
                WHERE v.folio LIKE ?
                   OR c.nombre LIKE ?
                   OR u.nombre LIKE ?
                   OR p.folio LIKE ?
                ORDER BY v.fecha_venta DESC
                """,
                filtro,
                filtro,
                filtro,
                filtro);
    }

    public boolean registrarPago(
            int idVenta,
            int idUsuario,
            String metodoPago)
            throws SQLException {

        if (!List.of(
                "Efectivo",
                "Transferencia",
                "Tarjeta").contains(metodoPago)) {

            throw new IllegalArgumentException(
                    "Metodo de pago no valido");
        }

        String sql = """
            UPDATE ventas
            SET estado = 'Pagado',
                metodo_pago = ?,
                fecha_pago = CURRENT_TIMESTAMP
            WHERE id_venta = ?
            AND estado = 'Pendiente'
            AND id_pedido IS NULL
            """;

        try (Connection cn = Conexion.getConexion()) {

            if (!validarUsuario(cn, idUsuario)) {

                throw new SQLException(
                        "Usuario no autorizado");
            }

            try (PreparedStatement ps =
                         cn.prepareStatement(sql)) {

                ps.setString(1, metodoPago);
                ps.setInt(2, idVenta);

                return ps.executeUpdate() == 1;
            }
        }
    }

    public boolean cancelar(
            int idVenta,
            int idUsuario,
            String motivo)
            throws SQLException {

        if (motivo == null ||
                motivo.isBlank() ||
                motivo.length() > 300) {

            throw new IllegalArgumentException(
                    "Motivo de cancelacion no valido");
        }

        String sql = """
            UPDATE ventas
            SET estado = 'Cancelado',
                observaciones = LEFT(
                    CONCAT(
                        'Cancelacion: ',
                        ?,
                        ' | ',
                        COALESCE(observaciones, '')
                    ), 500
                )
            WHERE id_venta = ?
            AND estado = 'Pendiente'
            AND id_pedido IS NULL
            """;

        try (Connection cn = Conexion.getConexion()) {

            if (!validarUsuario(cn, idUsuario)) {

                throw new SQLException(
                        "Usuario no autorizado");
            }

            try (PreparedStatement ps =
                         cn.prepareStatement(sql)) {

                ps.setString(1, motivo);
                ps.setInt(2, idVenta);

                return ps.executeUpdate() == 1;
            }
        }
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

                    return rs.getBigDecimal(1);
                }
            }
        }

        return BigDecimal.ZERO;
    }

    public BigDecimal obtenerVentasHoy()
            throws SQLException {

        return consultarImporte("""
            SELECT COALESCE(SUM(total), 0)
            FROM ventas
            WHERE estado = 'Pagado'
            AND fecha_venta >= CURRENT_DATE
            AND fecha_venta <
                CURRENT_DATE + INTERVAL 1 DAY
            """);
    }

    public BigDecimal obtenerCobrosHoy()
            throws SQLException {

        return consultarImporte("""
            SELECT COALESCE(SUM(total), 0)
            FROM ventas
            WHERE estado = 'Pagado'
            AND fecha_pago >= CURRENT_DATE
            AND fecha_pago <
                CURRENT_DATE + INTERVAL 1 DAY
            """);
    }

    public BigDecimal obtenerVentasMes()
            throws SQLException {

        return consultarImporte("""
            SELECT COALESCE(SUM(total), 0)
            FROM ventas
            WHERE estado = 'Pagado'
            AND fecha_venta >=
                DATE_FORMAT(CURRENT_DATE, '%Y-%m-01')
            AND fecha_venta <
                LAST_DAY(CURRENT_DATE) + INTERVAL 1 DAY
            """);
    }

    public BigDecimal obtenerVentasPeriodo(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        validarPeriodo(inicio, fin);

        return consultarImporte("""
            SELECT COALESCE(SUM(total), 0)
            FROM ventas
            WHERE estado = 'Pagado'
            AND fecha_venta >= ?
            AND fecha_venta < ?
            """,
            Timestamp.valueOf(inicio.atStartOfDay()),
            Timestamp.valueOf(
                    fin.plusDays(1).atStartOfDay()));
    }

    public BigDecimal obtenerIngresosNetos(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        validarPeriodo(inicio, fin);

        return consultarImporte("""
            SELECT COALESCE(
                SUM(total - impuestos), 0
            )
            FROM ventas
            WHERE estado = 'Pagado'
            AND fecha_venta >= ?
            AND fecha_venta < ?
            """,
            Timestamp.valueOf(inicio.atStartOfDay()),
            Timestamp.valueOf(
                    fin.plusDays(1).atStartOfDay()));
    }

    public BigDecimal obtenerCostoVentas(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        validarPeriodo(inicio, fin);

        return consultarImporte("""
            SELECT CASE
                WHEN COUNT(*) = 0 THEN 0
                WHEN COUNT(costo_venta) < COUNT(*)
                    THEN NULL
                ELSE SUM(costo_venta)
            END
            FROM ventas
            WHERE estado = 'Pagado'
            AND fecha_venta >= ?
            AND fecha_venta < ?
            """,
            Timestamp.valueOf(inicio.atStartOfDay()),
            Timestamp.valueOf(
                    fin.plusDays(1).atStartOfDay()));
    }

    public BigDecimal obtenerUtilidadBruta(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        validarPeriodo(inicio, fin);

        return consultarImporte("""
            SELECT CASE
                WHEN COUNT(*) = 0 THEN 0
                WHEN COUNT(utilidad_bruta) < COUNT(*)
                    THEN NULL
                ELSE SUM(utilidad_bruta)
            END
            FROM ventas
            WHERE estado = 'Pagado'
            AND fecha_venta >= ?
            AND fecha_venta < ?
            """,
            Timestamp.valueOf(inicio.atStartOfDay()),
            Timestamp.valueOf(
                    fin.plusDays(1).atStartOfDay()));
    }

    public BigDecimal obtenerUtilidadHoy()
            throws SQLException {

        LocalDate hoy = LocalDate.now();

        return obtenerUtilidadBruta(hoy, hoy);
    }

    public BigDecimal obtenerUtilidadMes()
            throws SQLException {

        LocalDate hoy = LocalDate.now();

        return obtenerUtilidadBruta(
                hoy.withDayOfMonth(1),
                hoy.withDayOfMonth(
                        hoy.lengthOfMonth()));
    }

    public BigDecimal obtenerMargenBruto(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        validarPeriodo(inicio, fin);

        return consultarImporte("""
            SELECT CASE
                WHEN COUNT(*) = 0 THEN NULL
                WHEN COUNT(utilidad_bruta) < COUNT(*)
                    THEN NULL
                ELSE ROUND(
                    SUM(utilidad_bruta) * 100 /
                    NULLIF(
                        SUM(total - impuestos), 0
                    ), 2
                )
            END
            FROM ventas
            WHERE estado = 'Pagado'
            AND fecha_venta >= ?
            AND fecha_venta < ?
            """,
            Timestamp.valueOf(inicio.atStartOfDay()),
            Timestamp.valueOf(
                    fin.plusDays(1).atStartOfDay()));
    }

    public BigDecimal obtenerSaldoPendiente()
            throws SQLException {

        return consultarImporte("""
            SELECT COALESCE(SUM(total), 0)
            FROM ventas
            WHERE estado = 'Pendiente'
            """);
    }

    public BigDecimal obtenerTicketPromedio(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        validarPeriodo(inicio, fin);

        return consultarImporte("""
            SELECT COALESCE(
                ROUND(AVG(total), 2), 0
            )
            FROM ventas
            WHERE estado = 'Pagado'
            AND fecha_venta >= ?
            AND fecha_venta < ?
            """,
            Timestamp.valueOf(inicio.atStartOfDay()),
            Timestamp.valueOf(
                    fin.plusDays(1).atStartOfDay()));
    }

    public int contarVentas()
            throws SQLException {

        return consultarImporte("""
            SELECT COUNT(*)
            FROM ventas
            """).intValueExact();
    }

    public int contarVentasHoy()
            throws SQLException {

        return consultarImporte("""
            SELECT COUNT(*)
            FROM ventas
            WHERE estado = 'Pagado'
            AND fecha_venta >= CURRENT_DATE
            AND fecha_venta <
                CURRENT_DATE + INTERVAL 1 DAY
            """).intValueExact();
    }

    public int contarPendientes()
            throws SQLException {

        return consultarImporte("""
            SELECT COUNT(*)
            FROM ventas
            WHERE estado = 'Pendiente'
            """).intValueExact();
    }

    public int contarCanceladas()
            throws SQLException {

        return consultarImporte("""
            SELECT COUNT(*)
            FROM ventas
            WHERE estado = 'Cancelado'
            """).intValueExact();
    }

    public int contarVentasSinCosto()
            throws SQLException {

        return consultarImporte("""
            SELECT COUNT(*)
            FROM ventas
            WHERE estado = 'Pagado'
            AND costo_venta IS NULL
            """).intValueExact();
    }

    public Map<String, BigDecimal> obtenerVentasPorCanal(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        validarPeriodo(inicio, fin);

        Map<String, BigDecimal> resultado =
                new LinkedHashMap<>();

        resultado.put(
                "Establecimiento", BigDecimal.ZERO);

        resultado.put(
                "En línea", BigDecimal.ZERO);

        String sql = """
            SELECT canal,
                   SUM(total) AS total
            FROM ventas
            WHERE estado = 'Pagado'
            AND fecha_venta >= ?
            AND fecha_venta < ?
            GROUP BY canal
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setTimestamp(
                    1,
                    Timestamp.valueOf(
                            inicio.atStartOfDay()));

            ps.setTimestamp(
                    2,
                    Timestamp.valueOf(
                            fin.plusDays(1).atStartOfDay()));

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    resultado.put(
                            rs.getString("canal"),
                            rs.getBigDecimal("total"));
                }
            }
        }

        return resultado;
    }

    public Map<String, BigDecimal> obtenerVentasPorPago(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        validarPeriodo(inicio, fin);

        Map<String, BigDecimal> resultado =
                new LinkedHashMap<>();

        resultado.put("Efectivo", BigDecimal.ZERO);
        resultado.put("Transferencia", BigDecimal.ZERO);
        resultado.put("Tarjeta", BigDecimal.ZERO);

        String sql = """
            SELECT metodo_pago,
                   SUM(total) AS total
            FROM ventas
            WHERE estado = 'Pagado'
            AND fecha_venta >= ?
            AND fecha_venta < ?
            GROUP BY metodo_pago
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setTimestamp(
                    1,
                    Timestamp.valueOf(
                            inicio.atStartOfDay()));

            ps.setTimestamp(
                    2,
                    Timestamp.valueOf(
                            fin.plusDays(1).atStartOfDay()));

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    resultado.put(
                            rs.getString("metodo_pago"),
                            rs.getBigDecimal("total"));
                }
            }
        }

        return resultado;
    }

    public List<Map<String, Object>> obtenerProductosVendidos(
            LocalDate inicio,
            LocalDate fin,
            int limite)
            throws SQLException {

        validarPeriodo(inicio, fin);

        if (limite <= 0 || limite > 1000) {

            throw new IllegalArgumentException(
                    "Limite no valido");
        }

        List<Map<String, Object>> productos =
                new ArrayList<>();

        String sql = """
            SELECT p.id_producto,
                   p.codigo,
                   p.nombre,
                   SUM(dv.cantidad) AS cantidad_vendida,
                   SUM(dv.importe) AS ingresos,
                   CASE
                       WHEN COUNT(dv.costo_total) < COUNT(*)
                           THEN NULL
                       ELSE SUM(dv.costo_total)
                   END AS costo_total
            FROM detalle_ventas dv
            INNER JOIN ventas v
                ON dv.id_venta = v.id_venta
            INNER JOIN productos p
                ON dv.id_producto = p.id_producto
            WHERE v.estado = 'Pagado'
            AND v.fecha_venta >= ?
            AND v.fecha_venta < ?
            GROUP BY p.id_producto,
                     p.codigo,
                     p.nombre
            ORDER BY cantidad_vendida DESC
            LIMIT ?
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setTimestamp(
                    1,
                    Timestamp.valueOf(
                            inicio.atStartOfDay()));

            ps.setTimestamp(
                    2,
                    Timestamp.valueOf(
                            fin.plusDays(1).atStartOfDay()));

            ps.setInt(3, limite);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    Map<String, Object> producto =
                            new LinkedHashMap<>();

                    producto.put(
                            "idProducto",
                            rs.getInt("id_producto"));

                    producto.put(
                            "codigo",
                            rs.getString("codigo"));

                    producto.put(
                            "nombre",
                            rs.getString("nombre"));

                    producto.put(
                            "cantidadVendida",
                            rs.getLong("cantidad_vendida"));

                    BigDecimal ingresos =
                            rs.getBigDecimal("ingresos");

                    BigDecimal costo =
                            rs.getBigDecimal("costo_total");

                    producto.put("ingresos", ingresos);

                    producto.put("costoTotal", costo);

                    producto.put(
                            "utilidadBruta",
                            costo == null
                                ? null
                                : ingresos.subtract(costo));

                    productos.add(producto);
                }
            }
        }

        return productos;
    }

    public List<Map<String, Object>> obtenerVentasDiarias(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        validarPeriodo(inicio, fin);

        List<Map<String, Object>> resultado =
                new ArrayList<>();

        String sql = """
            SELECT fecha,
                   cantidad_ventas,
                   importe_ventas,
                   ingresos_netos,
                   costo_ventas,
                   utilidad_bruta
            FROM vista_ventas_diarias
            WHERE fecha BETWEEN ? AND ?
            ORDER BY fecha ASC
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setDate(
                    1, java.sql.Date.valueOf(inicio));

            ps.setDate(
                    2, java.sql.Date.valueOf(fin));

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    Map<String, Object> fila =
                            new LinkedHashMap<>();

                    fila.put(
                            "fecha",
                            rs.getDate("fecha").toLocalDate());

                    fila.put(
                            "cantidadVentas",
                            rs.getLong("cantidad_ventas"));

                    fila.put(
                            "importeVentas",
                            rs.getBigDecimal("importe_ventas"));

                    fila.put(
                            "ingresosNetos",
                            rs.getBigDecimal("ingresos_netos"));

                    fila.put(
                            "costoVentas",
                            rs.getBigDecimal("costo_ventas"));

                    fila.put(
                            "utilidadBruta",
                            rs.getBigDecimal("utilidad_bruta"));

                    resultado.add(fila);
                }
            }
        }

        return resultado;
    }
}