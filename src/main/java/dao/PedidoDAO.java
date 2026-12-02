package dao;

import conexion.Conexion;
import modelo.Pedido;
import modelo.DetallePedido;
import modelo.DetallePedidoOpcion;
import modelo.Producto;
import modelo.Opcion;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class PedidoDAO {

    private static final String CONSULTA_BASE = """
        SELECT p.*, u.nombre AS nombre_cliente
        FROM pedidos p
        INNER JOIN usuarios u
            ON p.id_cliente = u.id_usuario
        """;

    private Pedido mapearPedido(ResultSet rs)
            throws SQLException {

        Pedido pedido = new Pedido();

        pedido.setIdPedido(rs.getInt("id_pedido"));
        pedido.setFolio(rs.getString("folio"));
        pedido.setIdCliente(rs.getInt("id_cliente"));

        pedido.setIdVendedor(
                rs.getObject("id_vendedor", Integer.class));

        pedido.setNombreCliente(
                rs.getString("nombre_cliente"));

        pedido.setTipoEntrega(
                rs.getString("tipo_entrega"));

        pedido.setTelefono(rs.getString("telefono"));

        pedido.setDireccion(
                rs.getString("direccion_entrega"));

        pedido.setReferencias(rs.getString("referencias"));

        pedido.setMetodoPago(rs.getString("metodo_pago"));

        pedido.setEstadoPago(rs.getString("estado_pago"));

        pedido.setEstado(rs.getString("estado"));

        pedido.setSubtotal(rs.getBigDecimal("subtotal"));

        pedido.setCostoEnvio(
                rs.getBigDecimal("costo_envio"));

        pedido.setTotal(rs.getBigDecimal("total"));

        pedido.setObservaciones(
                rs.getString("observaciones"));

        pedido.setMotivoCancelacion(
                rs.getString("motivo_cancelacion"));

        Timestamp fechaPedido =
                rs.getTimestamp("fecha_pedido");

        Timestamp fechaEntrega =
                rs.getTimestamp("fecha_entrega");

        Timestamp fechaActualizacion =
                rs.getTimestamp("fecha_actualizacion");

        if (fechaPedido != null) {
            pedido.setFechaPedido(
                    fechaPedido.toLocalDateTime());
        }

        if (fechaEntrega != null) {
            pedido.setFechaEntrega(
                    fechaEntrega.toLocalDateTime());
        }

        if (fechaActualizacion != null) {
            pedido.setFechaActualizacion(
                    fechaActualizacion.toLocalDateTime());
        }

        return pedido;
    }

    private DetallePedido mapearDetalle(ResultSet rs)
            throws SQLException {

        DetallePedido detalle = new DetallePedido();

        detalle.setIdDetallePedido(
                rs.getInt("id_detalle_pedido"));

        detalle.setIdPedido(rs.getInt("id_pedido"));

        detalle.setIdProducto(rs.getInt("id_producto"));

        detalle.setCantidad(rs.getInt("cantidad"));

        detalle.setPrecioUnitario(
                rs.getBigDecimal("precio_unitario"));

        detalle.setCostoUnitario(
                rs.getBigDecimal("costo_unitario"));

        detalle.setSubtotal(
                rs.getBigDecimal("importe"));

        detalle.setObservaciones(
                rs.getString("observaciones"));

        Producto producto = new Producto();

        producto.setIdProducto(
                rs.getInt("id_producto"));

        producto.setNombre(
                rs.getString("nombre_producto"));

        producto.setCosto(
                rs.getBigDecimal("costo_unitario"));

        detalle.setProducto(producto);

        return detalle;
    }

    private DetallePedidoOpcion mapearOpcion(ResultSet rs)
            throws SQLException {

        DetallePedidoOpcion detalle =
                new DetallePedidoOpcion();

        detalle.setIdDetallePedidoOpcion(
                rs.getInt("id_detalle_opcion"));

        detalle.setIdDetallePedido(
                rs.getInt("id_detalle_pedido"));

        detalle.setIdOpcion(rs.getInt("id_opcion"));

        detalle.setCantidad(rs.getInt("cantidad"));

        detalle.setPrecioExtra(
                rs.getBigDecimal("precio_extra"));

        Opcion opcion = new Opcion();

        opcion.setIdOpcion(rs.getInt("id_opcion"));

        opcion.setNombre(
                rs.getString("nombre_opcion"));

        opcion.setTipo(rs.getString("tipo"));

        opcion.setPrecioExtra(
                rs.getBigDecimal("precio_extra"));

        detalle.setOpcion(opcion);

        return detalle;
    }

    public String generarFolio() {

        return "DP-" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 20)
                .toUpperCase();
    }

    private boolean validarCliente(Connection cn,
                                   int idCliente)
            throws SQLException {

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

    private Producto obtenerProducto(Connection cn,
                                     int idProducto)
            throws SQLException {

        String sql = """
            SELECT p.id_producto,
                   p.nombre,
                   p.precio,
                   p.costo,
                   p.max_toppings,
                   p.estado
            FROM productos p
            INNER JOIN categorias c
                ON p.id_categoria = c.id_categoria
            WHERE p.id_producto = ?
            AND p.estado = 'Disponible'
            AND c.activo = 1
            FOR UPDATE
            """;

        try (PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idProducto);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    Producto producto = new Producto();

                    producto.setIdProducto(
                            rs.getInt("id_producto"));

                    producto.setNombre(
                            rs.getString("nombre"));

                    producto.setPrecio(
                            rs.getBigDecimal("precio"));

                    producto.setCosto(
                            rs.getBigDecimal("costo"));

                    producto.setMaxToppings(
                            rs.getInt("max_toppings"));

                    producto.setEstado(
                            rs.getString("estado"));

                    return producto;
                }
            }
        }

        return null;
    }

    private Opcion obtenerOpcion(Connection cn,
                                 int idProducto,
                                 int idOpcion)
            throws SQLException {

        String sql = """
            SELECT o.*
            FROM opciones o
            INNER JOIN producto_opciones po
                ON o.id_opcion = po.id_opcion
            WHERE po.id_producto = ?
            AND o.id_opcion = ?
            AND o.activo = 1
            FOR UPDATE
            """;

        try (PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idProducto);
            ps.setInt(2, idOpcion);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    Opcion opcion = new Opcion();

                    opcion.setIdOpcion(
                            rs.getInt("id_opcion"));

                    opcion.setNombre(
                            rs.getString("nombre"));

                    opcion.setTipo(
                            rs.getString("tipo"));

                    opcion.setPrecioExtra(
                            rs.getBigDecimal("precio_extra"));

                    opcion.setActivo(
                            rs.getBoolean("activo"));

                    return opcion;
                }
            }
        }

        return null;
    }

    public boolean registrar(
            Pedido pedido,
            List<DetallePedido> detalles,
            Map<Integer, List<DetallePedidoOpcion>> opciones)
            throws SQLException {

        if (pedido == null ||
                detalles == null ||
                detalles.isEmpty() ||
                pedido.getIdCliente() == null ||
                pedido.getIdCliente() <= 0 ||
                !pedido.tieneDatosEntregaValidos()) {

            throw new IllegalArgumentException(
                    "Datos del pedido no validos");
        }

        if (!"Efectivo".equals(pedido.getMetodoPago()) &&
                !"Transferencia".equals(pedido.getMetodoPago()) &&
                !"Tarjeta".equals(pedido.getMetodoPago())) {

            throw new IllegalArgumentException(
                    "Metodo de pago no valido");
        }

        if (pedido.getDescuento() != null &&
                pedido.getDescuento().signum() != 0) {

            throw new IllegalArgumentException(
                    "La base de datos no admite descuentos en pedidos");
        }

        BigDecimal costoEnvio = pedido.esParaRecoger()
                ? BigDecimal.ZERO
                : pedido.getCostoEnvio();

        if (costoEnvio == null ||
                costoEnvio.signum() < 0) {

            throw new IllegalArgumentException(
                    "Costo de envio no valido");
        }

        costoEnvio = costoEnvio.setScale(
                2, RoundingMode.HALF_UP);

        String sqlPedido = """
            INSERT INTO pedidos (
                folio,
                id_cliente,
                id_vendedor,
                tipo_entrega,
                telefono,
                direccion_entrega,
                referencias,
                metodo_pago,
                estado_pago,
                estado,
                subtotal,
                costo_envio,
                total,
                observaciones
            ) VALUES (
                ?, ?, ?, ?, ?, ?, ?, ?,
                'Pendiente', 'Pendiente',
                0, ?, 0, ?
            )
            """;

        String sqlDetalle = """
            INSERT INTO detalle_pedidos (
                id_pedido,
                id_producto,
                cantidad,
                precio_unitario,
                costo_unitario,
                observaciones
            ) VALUES (?, ?, ?, ?, ?, ?)
            """;

        String sqlOpcion = """
            INSERT INTO detalle_pedido_opciones (
                id_detalle_pedido,
                id_opcion,
                cantidad,
                precio_extra
            ) VALUES (?, ?, ?, ?)
            """;

        String sqlTotal = """
            UPDATE pedidos
            SET subtotal = ?,
                total = ?,
                fecha_actualizacion = CURRENT_TIMESTAMP
            WHERE id_pedido = ?
            """;

        try (Connection cn = Conexion.getConexion()) {

            cn.setAutoCommit(false);

            try {

                if (!validarCliente(
                        cn, pedido.getIdCliente())) {

                    throw new SQLException(
                            "Cliente no encontrado o inactivo");
                }

                String folio = generarFolio();

                int idPedido;

                try (PreparedStatement ps =
                             cn.prepareStatement(
                                     sqlPedido,
                                     Statement.RETURN_GENERATED_KEYS)) {

                    ps.setString(1, folio);
                    ps.setInt(2, pedido.getIdCliente());

                    if (pedido.getIdVendedor() == null) {

                        ps.setNull(3, Types.INTEGER);

                    } else {

                        ps.setInt(3, pedido.getIdVendedor());
                    }

                    ps.setString(4, pedido.getTipoEntrega());
                    ps.setString(5, pedido.getTelefono());

                    ps.setString(6, pedido.esDomicilio()
                            ? pedido.getDireccion() : null);

                    ps.setString(7, pedido.getReferencias());
                    ps.setString(8, pedido.getMetodoPago());
                    ps.setBigDecimal(9, costoEnvio);
                    ps.setString(10, pedido.getObservaciones());

                    ps.executeUpdate();

                    try (ResultSet rs =
                                 ps.getGeneratedKeys()) {

                        if (!rs.next()) {

                            throw new SQLException(
                                    "No se genero el pedido");
                        }

                        idPedido = rs.getInt(1);
                    }
                }

                BigDecimal subtotal = BigDecimal.ZERO;

                for (int i = 0; i < detalles.size(); i++) {

                    DetallePedido detalle = detalles.get(i);

                    if (detalle == null ||
                            detalle.getCantidad() <= 0) {

                        throw new SQLException(
                                "Cantidad de producto no valida");
                    }

                    Producto producto = obtenerProducto(
                            cn, detalle.getIdProducto());

                    if (producto == null) {

                        throw new SQLException(
                                "Producto no disponible");
                    }

                    int idDetalle;

                    try (PreparedStatement ps =
                                 cn.prepareStatement(
                                         sqlDetalle,
                                         Statement.RETURN_GENERATED_KEYS)) {

                        ps.setInt(1, idPedido);

                        ps.setInt(2,
                                producto.getIdProducto());

                        ps.setInt(3, detalle.getCantidad());

                        ps.setBigDecimal(4,
                                producto.getPrecio());

                        ps.setBigDecimal(5,
                                producto.getCosto());

                        ps.setString(6,
                                detalle.getObservaciones());

                        ps.executeUpdate();

                        try (ResultSet rs =
                                     ps.getGeneratedKeys()) {

                            if (!rs.next()) {

                                throw new SQLException(
                                        "No se genero el detalle");
                            }

                            idDetalle = rs.getInt(1);
                        }
                    }

                    BigDecimal extras = BigDecimal.ZERO;

                    int totalToppings = 0;
                    int totalSalsas = 0;
                    int totalJarabes = 0;

                    List<DetallePedidoOpcion> listaOpciones =
                            opciones == null
                                    ? null : opciones.get(i);

                    if (listaOpciones != null) {

                        for (DetallePedidoOpcion detalleOpcion
                                : listaOpciones) {

                            if (detalleOpcion == null ||
                                    detalleOpcion.getCantidad() <= 0) {

                                throw new SQLException(
                                        "Cantidad de opcion no valida");
                            }

                            Opcion opcion = obtenerOpcion(
                                    cn,
                                    producto.getIdProducto(),
                                    detalleOpcion.getIdOpcion());

                            if (opcion == null) {

                                throw new SQLException(
                                        "Opcion no permitida");
                            }

                            if (opcion.esTopping()) {

                                totalToppings +=
                                        detalleOpcion.getCantidad();
                            }

                            if (opcion.esSalsa()) {

                                totalSalsas +=
                                        detalleOpcion.getCantidad();
                            }

                            if (opcion.esJarabe()) {

                                totalJarabes +=
                                        detalleOpcion.getCantidad();
                            }

                            if (totalToppings >
                                    producto.getMaxToppings()) {

                                throw new SQLException(
                                        "Limite de toppings excedido");
                            }

                            if (totalSalsas > 1 ||
                                    totalJarabes > 1) {

                                throw new SQLException(
                                        "Limite de salsas o jarabes excedido");
                            }

                            try (PreparedStatement ps =
                                         cn.prepareStatement(
                                                 sqlOpcion)) {

                                ps.setInt(1, idDetalle);

                                ps.setInt(2,
                                        opcion.getIdOpcion());

                                ps.setInt(3,
                                        detalleOpcion.getCantidad());

                                ps.setBigDecimal(4,
                                        opcion.getPrecioExtra());

                                ps.executeUpdate();
                            }

                            extras = extras.add(
                                    opcion.getPrecioExtra()
                                            .multiply(
                                                BigDecimal.valueOf(
                                                    detalleOpcion.getCantidad())));
                        }
                    }

                    BigDecimal importe =
                            producto.getPrecio()
                                    .add(extras)
                                    .multiply(
                                        BigDecimal.valueOf(
                                            detalle.getCantidad()))
                                    .setScale(
                                        2, RoundingMode.HALF_UP);

                    subtotal = subtotal.add(importe);
                }

                BigDecimal total = subtotal.add(costoEnvio)
                        .setScale(2, RoundingMode.HALF_UP);

                try (PreparedStatement ps =
                             cn.prepareStatement(sqlTotal)) {

                    ps.setBigDecimal(1, subtotal);
                    ps.setBigDecimal(2, total);
                    ps.setInt(3, idPedido);

                    ps.executeUpdate();
                }

                cn.commit();

                pedido.setIdPedido(idPedido);
                pedido.setFolio(folio);
                pedido.setSubtotal(subtotal);
                pedido.setCostoEnvio(costoEnvio);
                pedido.setTotal(total);
                pedido.setEstado("Pendiente");
                pedido.setEstadoPago("Pendiente");

                return true;

            } catch (SQLException | RuntimeException e) {

                cn.rollback();

                throw e;
            }
        }
    }

    public Pedido buscarPorId(int idPedido)
            throws SQLException {

        String sql = CONSULTA_BASE +
                " WHERE p.id_pedido = ?";

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idPedido);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return mapearPedido(rs);
                }
            }
        }

        return null;
    }

    public Pedido buscarPorFolio(String folio)
            throws SQLException {

        String sql = CONSULTA_BASE +
                " WHERE p.folio = ?";

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setString(1, folio);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return mapearPedido(rs);
                }
            }
        }

        return null;
    }

    public Pedido buscarPorFolioYCliente(
            String folio, int idCliente)
            throws SQLException {

        String sql = CONSULTA_BASE + """
            WHERE p.folio = ?
            AND p.id_cliente = ?
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setString(1, folio);
            ps.setInt(2, idCliente);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return mapearPedido(rs);
                }
            }
        }

        return null;
    }

    public List<Pedido> listar()
            throws SQLException {

        List<Pedido> pedidos = new ArrayList<>();

        String sql = CONSULTA_BASE +
                " ORDER BY p.fecha_pedido DESC";

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                pedidos.add(mapearPedido(rs));
            }
        }

        return pedidos;
    }

    public List<Pedido> listarPorCliente(int idCliente)
            throws SQLException {

        List<Pedido> pedidos = new ArrayList<>();

        String sql = CONSULTA_BASE + """
            WHERE p.id_cliente = ?
            ORDER BY p.fecha_pedido DESC
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idCliente);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    pedidos.add(mapearPedido(rs));
                }
            }
        }

        return pedidos;
    }

    public List<Pedido> listarPorEstado(String estado)
            throws SQLException {

        List<Pedido> pedidos = new ArrayList<>();

        String sql = CONSULTA_BASE + """
            WHERE p.estado = ?
            ORDER BY p.fecha_pedido ASC
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setString(1, estado);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    pedidos.add(mapearPedido(rs));
                }
            }
        }

        return pedidos;
    }

    public List<Pedido> listarActivos()
            throws SQLException {

        List<Pedido> pedidos = new ArrayList<>();

        String sql = CONSULTA_BASE + """
            WHERE p.estado NOT IN (
                'Entregado', 'Cancelado'
            )
            ORDER BY p.fecha_pedido ASC
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                pedidos.add(mapearPedido(rs));
            }
        }

        return pedidos;
    }

    public List<Pedido> listarPorVendedor(int idVendedor)
            throws SQLException {

        List<Pedido> pedidos = new ArrayList<>();

        String sql = CONSULTA_BASE + """
            WHERE p.id_vendedor = ?
            ORDER BY p.fecha_pedido DESC
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idVendedor);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    pedidos.add(mapearPedido(rs));
                }
            }
        }

        return pedidos;
    }

    public List<Pedido> buscar(String texto)
            throws SQLException {

        List<Pedido> pedidos = new ArrayList<>();

        String sql = CONSULTA_BASE + """
            WHERE p.folio LIKE ?
               OR u.nombre LIKE ?
               OR p.telefono LIKE ?
            ORDER BY p.fecha_pedido DESC
            """;

        String filtro = "%" +
                (texto == null ? "" : texto.trim()) + "%";

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setString(1, filtro);
            ps.setString(2, filtro);
            ps.setString(3, filtro);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    pedidos.add(mapearPedido(rs));
                }
            }
        }

        return pedidos;
    }

    public List<DetallePedido> listarDetalles(int idPedido)
            throws SQLException {

        List<DetallePedido> detalles = new ArrayList<>();

        String sql = """
            SELECT dp.*,
                   p.nombre AS nombre_producto,
                   COALESCE((
                       SELECT SUM(dpo.cantidad * dpo.precio_extra)
                       FROM detalle_pedido_opciones dpo
                       WHERE dpo.id_detalle_pedido =
                             dp.id_detalle_pedido
                   ), 0) AS extras
            FROM detalle_pedidos dp
            INNER JOIN productos p
                ON dp.id_producto = p.id_producto
            WHERE dp.id_pedido = ?
            ORDER BY dp.id_detalle_pedido
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idPedido);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    DetallePedido detalle =
                            mapearDetalle(rs);

                    detalle.setPrecioExtras(
                            rs.getBigDecimal("extras"));

                    detalle.calcularSubtotal();

                    detalles.add(detalle);
                }
            }
        }

        return detalles;
    }

    public List<DetallePedidoOpcion> listarOpcionesDetalle(
            int idDetallePedido)
            throws SQLException {

        List<DetallePedidoOpcion> opciones =
                new ArrayList<>();

        String sql = """
            SELECT dpo.*,
                   o.nombre AS nombre_opcion,
                   o.tipo
            FROM detalle_pedido_opciones dpo
            INNER JOIN opciones o
                ON dpo.id_opcion = o.id_opcion
            WHERE dpo.id_detalle_pedido = ?
            ORDER BY o.tipo, o.nombre
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idDetallePedido);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    opciones.add(mapearOpcion(rs));
                }
            }
        }

        return opciones;
    }

    public boolean asignarVendedor(int idPedido,
                                   int idVendedor)
            throws SQLException {

        String sql = """
            UPDATE pedidos p
            INNER JOIN usuarios u
                ON u.id_usuario = ?
            INNER JOIN roles r
                ON u.id_rol = r.id_rol
            SET p.id_vendedor = u.id_usuario,
                p.fecha_actualizacion = CURRENT_TIMESTAMP
            WHERE p.id_pedido = ?
            AND u.activo = 1
            AND UPPER(r.nombre) = 'VENDEDOR'
            AND p.estado NOT IN (
                'Entregado', 'Cancelado'
            )
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idVendedor);
            ps.setInt(2, idPedido);

            return ps.executeUpdate() > 0;
        }
    }

    public boolean actualizarEstado(int idPedido,
                                     String nuevoEstado)
            throws SQLException {

        Pedido pedido = buscarPorId(idPedido);

        if (pedido == null ||
                !pedido.puedeCambiarEstado(nuevoEstado)) {

            return false;
        }

        if ("En preparación".equals(nuevoEstado) ||
                "Entregado".equals(nuevoEstado)) {

            throw new IllegalStateException(
                    "Esta transicion requiere el modulo de inventario o ventas");
        }

        String sql = """
            UPDATE pedidos
            SET estado = ?,
                fecha_actualizacion = CURRENT_TIMESTAMP
            WHERE id_pedido = ?
            AND estado = ?
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setString(1, nuevoEstado);
            ps.setInt(2, idPedido);
            ps.setString(3, pedido.getEstado());

            return ps.executeUpdate() > 0;
        }
    }

    public boolean avanzarEstado(int idPedido)
            throws SQLException {

        Pedido pedido = buscarPorId(idPedido);

        if (pedido == null ||
                pedido.getSiguienteEstado() == null) {

            return false;
        }

        return actualizarEstado(
                idPedido, pedido.getSiguienteEstado());
    }

    public boolean cancelar(int idPedido,
                            String motivo)
            throws SQLException {

        if (motivo == null ||
                motivo.isBlank() ||
                motivo.length() > 500) {

            return false;
        }

        String sql = """
            UPDATE pedidos
            SET estado = 'Cancelado',
                motivo_cancelacion = ?,
                fecha_actualizacion = CURRENT_TIMESTAMP
            WHERE id_pedido = ?
            AND estado IN (
                'Pendiente', 'Confirmado'
            )
            AND estado_pago = 'Pendiente'
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setString(1, motivo.trim());
            ps.setInt(2, idPedido);

            return ps.executeUpdate() > 0;
        }
    }

    public boolean actualizarEstadoPago(int idPedido,
                                         String estadoPago)
            throws SQLException {

        if (!"Por verificar".equals(estadoPago) &&
                !"Pagado".equals(estadoPago)) {

            return false;
        }

        String sql = """
            UPDATE pedidos
            SET estado_pago = ?,
                fecha_actualizacion = CURRENT_TIMESTAMP
            WHERE id_pedido = ?
            AND estado <> 'Cancelado'
            AND (
                estado_pago = 'Pendiente'
                OR (
                    estado_pago = 'Por verificar'
                    AND ? = 'Pagado'
                )
            )
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setString(1, estadoPago);
            ps.setInt(2, idPedido);
            ps.setString(3, estadoPago);

            return ps.executeUpdate() > 0;
        }
    }

    public int contarPedidos()
            throws SQLException {

        String sql = """
            SELECT COUNT(*) AS total
            FROM pedidos
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return rs.getInt("total");
            }
        }

        return 0;
    }

    public int contarPorEstado(String estado)
            throws SQLException {

        String sql = """
            SELECT COUNT(*) AS total
            FROM pedidos
            WHERE estado = ?
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setString(1, estado);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return rs.getInt("total");
                }
            }
        }

        return 0;
    }

    public int contarPedidosHoy()
            throws SQLException {

        String sql = """
            SELECT COUNT(*) AS total
            FROM pedidos
            WHERE fecha_pedido >= CURRENT_DATE
            AND fecha_pedido <
                CURRENT_DATE + INTERVAL 1 DAY
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return rs.getInt("total");
            }
        }

        return 0;
    }

    public BigDecimal obtenerTotalPedidosHoy()
            throws SQLException {

        String sql = """
            SELECT COALESCE(SUM(total), 0) AS importe
            FROM pedidos
            WHERE fecha_pedido >= CURRENT_DATE
            AND fecha_pedido <
                CURRENT_DATE + INTERVAL 1 DAY
            AND estado <> 'Cancelado'
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return rs.getBigDecimal("importe");
            }
        }

        return BigDecimal.ZERO;
    }
}