package dao;

import conexion.Conexion;
import modelo.Ingrediente;
import modelo.MovimientoInventario;
import modelo.Usuario;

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
import java.util.TreeMap;

public class InventarioDAO {

    private static final String CONSULTA_BASE = """
        SELECT *
        FROM ingredientes
        """;

    private static final String CONSULTA_MOVIMIENTOS = """
        SELECT m.*,
               i.nombre AS nombre_ingrediente,
               i.codigo AS codigo_ingrediente,
               i.unidad,
               u.nombre AS nombre_usuario
        FROM movimientos_inventario m
        INNER JOIN ingredientes i
            ON m.id_ingrediente = i.id_ingrediente
        INNER JOIN usuarios u
            ON m.id_usuario = u.id_usuario
        """;

    private Ingrediente mapearIngrediente(ResultSet rs)
            throws SQLException {

        Ingrediente ingrediente = new Ingrediente();

        ingrediente.setIdIngrediente(
                rs.getInt("id_ingrediente"));

        ingrediente.setCodigo(rs.getString("codigo"));
        ingrediente.setNombre(rs.getString("nombre"));
        ingrediente.setCategoria(rs.getString("categoria"));
        ingrediente.setUnidad(rs.getString("unidad"));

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

        ingrediente.setActivo(rs.getBoolean("activo"));

        Timestamp fecha =
                rs.getTimestamp("fecha_registro");

        if (fecha != null) {

            ingrediente.setFechaRegistro(
                    fecha.toLocalDateTime());
        }

        return ingrediente;
    }

    private MovimientoInventario mapearMovimiento(
            ResultSet rs) throws SQLException {

        MovimientoInventario movimiento =
                new MovimientoInventario();

        movimiento.setIdMovimiento(
                rs.getInt("id_movimiento"));

        movimiento.setIdIngrediente(
                rs.getInt("id_ingrediente"));

        movimiento.setIdUsuario(
                rs.getInt("id_usuario"));

        movimiento.setIdCompra(
                rs.getObject("id_compra", Integer.class));

        movimiento.setIdPedido(
                rs.getObject("id_pedido", Integer.class));

        movimiento.setTipoMovimiento(
                rs.getString("tipo"));

        movimiento.setCantidad(
                rs.getBigDecimal("cantidad"));

        movimiento.setExistenciaAnterior(
                rs.getBigDecimal("existencia_anterior"));

        movimiento.setExistenciaNueva(
                rs.getBigDecimal("existencia_nueva"));

        movimiento.setCostoUnitario(
                rs.getBigDecimal("costo_unitario"));

        movimiento.setMotivo(rs.getString("motivo"));

        Timestamp fecha =
                rs.getTimestamp("fecha_movimiento");

        if (fecha != null) {

            movimiento.setFechaMovimiento(
                    fecha.toLocalDateTime());
        }

        Ingrediente ingrediente = new Ingrediente();

        ingrediente.setIdIngrediente(
                rs.getInt("id_ingrediente"));

        ingrediente.setNombre(
                rs.getString("nombre_ingrediente"));

        ingrediente.setCodigo(
                rs.getString("codigo_ingrediente"));

        ingrediente.setUnidad(rs.getString("unidad"));

        movimiento.setIngrediente(ingrediente);

        Usuario usuario = new Usuario();

        usuario.setIdUsuario(rs.getInt("id_usuario"));

        usuario.setNombre(
                rs.getString("nombre_usuario"));

        movimiento.setUsuario(usuario);

        return movimiento;
    }

    public boolean registrar(Ingrediente ingrediente)
            throws SQLException {

        if (ingrediente == null ||
                !ingrediente.esValido()) {

            throw new IllegalArgumentException(
                    "Datos del ingrediente no validos");
        }

        if (ingrediente.getExistencia().signum() != 0) {

            throw new IllegalArgumentException(
                    "La existencia inicial debe registrarse mediante una entrada");
        }

        String sql = """
            INSERT INTO ingredientes (
                codigo,
                nombre,
                categoria,
                unidad,
                existencia,
                stock_minimo,
                costo_unitario,
                ubicacion,
                observaciones,
                activo
            ) VALUES (?, ?, ?, ?, 0, ?, ?, ?, ?, ?)
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, ingrediente.getCodigo());
            ps.setString(2, ingrediente.getNombre());
            ps.setString(3, ingrediente.getCategoria());
            ps.setString(4, ingrediente.getUnidad());

            ps.setBigDecimal(5,
                    ingrediente.getStockMinimo());

            ps.setBigDecimal(6,
                    ingrediente.getCostoUnitario());

            ps.setString(7, ingrediente.getUbicacion());

            ps.setString(8,
                    ingrediente.getObservaciones());

            ps.setBoolean(9, ingrediente.isActivo());

            if (ps.executeUpdate() > 0) {

                try (ResultSet rs = ps.getGeneratedKeys()) {

                    if (rs.next()) {

                        ingrediente.setIdIngrediente(
                                rs.getInt(1));
                    }
                }

                return true;
            }
        }

        return false;
    }

    public boolean actualizar(Ingrediente ingrediente)
            throws SQLException {

        if (ingrediente == null ||
                ingrediente.getIdIngrediente() <= 0 ||
                !ingrediente.esValido()) {

            throw new IllegalArgumentException(
                    "Datos del ingrediente no validos");
        }

        String sql = """
            UPDATE ingredientes SET
                codigo = ?,
                nombre = ?,
                categoria = ?,
                stock_minimo = ?,
                ubicacion = ?,
                observaciones = ?
            WHERE id_ingrediente = ?
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setString(1, ingrediente.getCodigo());
            ps.setString(2, ingrediente.getNombre());
            ps.setString(3, ingrediente.getCategoria());

            ps.setBigDecimal(4,
                    ingrediente.getStockMinimo());

            ps.setString(5, ingrediente.getUbicacion());

            ps.setString(6,
                    ingrediente.getObservaciones());

            ps.setInt(7,
                    ingrediente.getIdIngrediente());

            return ps.executeUpdate() > 0;
        }
    }

    public Ingrediente buscarPorId(int idIngrediente)
            throws SQLException {

        String sql = CONSULTA_BASE +
                " WHERE id_ingrediente = ?";

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idIngrediente);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return mapearIngrediente(rs);
                }
            }
        }

        return null;
    }

    public Ingrediente buscarPorCodigo(String codigo)
            throws SQLException {

        String sql = CONSULTA_BASE +
                " WHERE codigo = ?";

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setString(1, codigo);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return mapearIngrediente(rs);
                }
            }
        }

        return null;
    }

    private Ingrediente bloquearIngrediente(
            Connection cn, int idIngrediente)
            throws SQLException {

        String sql = """
            SELECT *
            FROM ingredientes
            WHERE id_ingrediente = ?
            FOR UPDATE
            """;

        try (PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idIngrediente);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return mapearIngrediente(rs);
                }
            }
        }

        return null;
    }

    private List<Ingrediente> consultarIngredientes(
            String sql, Object... parametros)
            throws SQLException {

        List<Ingrediente> ingredientes =
                new ArrayList<>();

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            for (int i = 0; i < parametros.length; i++) {

                ps.setObject(i + 1, parametros[i]);
            }

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    ingredientes.add(
                            mapearIngrediente(rs));
                }
            }
        }

        return ingredientes;
    }

    public List<Ingrediente> listar()
            throws SQLException {

        return consultarIngredientes(
                CONSULTA_BASE +
                " ORDER BY categoria, nombre");
    }

    public List<Ingrediente> listarActivos()
            throws SQLException {

        return consultarIngredientes(
                CONSULTA_BASE + """
                WHERE activo = 1
                ORDER BY categoria, nombre
                """);
    }

    public List<Ingrediente> listarPorCategoria(
            String categoria) throws SQLException {

        return consultarIngredientes(
                CONSULTA_BASE + """
                WHERE categoria = ?
                ORDER BY nombre
                """, categoria);
    }

    public List<Ingrediente> listarStockBajo()
            throws SQLException {

        return consultarIngredientes(
                CONSULTA_BASE + """
                WHERE activo = 1
                AND existencia > 0
                AND existencia <= stock_minimo
                ORDER BY existencia ASC
                """);
    }

    public List<Ingrediente> listarAgotados()
            throws SQLException {

        return consultarIngredientes(
                CONSULTA_BASE + """
                WHERE activo = 1
                AND existencia = 0
                ORDER BY nombre
                """);
    }

    public List<Ingrediente> listarDisponibles()
            throws SQLException {

        return consultarIngredientes(
                CONSULTA_BASE + """
                WHERE activo = 1
                AND existencia > stock_minimo
                AND existencia > 0
                ORDER BY nombre
                """);
    }

    public List<Ingrediente> listarParaReposicion()
            throws SQLException {

        return consultarIngredientes(
                CONSULTA_BASE + """
                WHERE activo = 1
                AND (
                    existencia = 0
                    OR existencia <= stock_minimo
                )
                ORDER BY existencia ASC
                """);
    }

    public List<Ingrediente> buscar(String texto)
            throws SQLException {

        String filtro = "%" +
                (texto == null ? "" : texto.trim()) + "%";

        return consultarIngredientes(
                CONSULTA_BASE + """
                WHERE nombre LIKE ?
                   OR codigo LIKE ?
                   OR categoria LIKE ?
                ORDER BY nombre
                """, filtro, filtro, filtro);
    }

    public List<String> listarCategorias()
            throws SQLException {

        List<String> categorias = new ArrayList<>();

        String sql = """
            SELECT DISTINCT categoria
            FROM ingredientes
            ORDER BY categoria
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                categorias.add(
                        rs.getString("categoria"));
            }
        }

        return categorias;
    }

    public boolean existeCodigo(String codigo,
                                int idIngrediente)
            throws SQLException {

        String sql = """
            SELECT 1
            FROM ingredientes
            WHERE codigo = ?
            AND id_ingrediente <> ?
            LIMIT 1
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setString(1, codigo);
            ps.setInt(2, idIngrediente);

            try (ResultSet rs = ps.executeQuery()) {

                return rs.next();
            }
        }
    }

    public boolean existeNombre(String nombre,
                                int idIngrediente)
            throws SQLException {

        String sql = """
            SELECT 1
            FROM ingredientes
            WHERE nombre = ?
            AND id_ingrediente <> ?
            LIMIT 1
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setString(1, nombre);
            ps.setInt(2, idIngrediente);

            try (ResultSet rs = ps.executeQuery()) {

                return rs.next();
            }
        }
    }

    public boolean cambiarEstado(int idIngrediente,
                                 boolean activo)
            throws SQLException {

        String sql = """
            UPDATE ingredientes
            SET activo = ?
            WHERE id_ingrediente = ?
            AND (? = 1 OR existencia = 0)
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setBoolean(1, activo);
            ps.setInt(2, idIngrediente);
            ps.setBoolean(3, activo);

            return ps.executeUpdate() > 0;
        }
    }

    public boolean activar(int idIngrediente)
            throws SQLException {

        return cambiarEstado(idIngrediente, true);
    }

    public boolean desactivar(int idIngrediente)
            throws SQLException {

        return cambiarEstado(idIngrediente, false);
    }

    private void actualizarExistencia(
            Connection cn,
            Ingrediente ingrediente)
            throws SQLException {

        String sql = """
            UPDATE ingredientes
            SET existencia = ?,
                costo_unitario = ?
            WHERE id_ingrediente = ?
            """;

        try (PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setBigDecimal(1,
                    ingrediente.getExistencia());

            ps.setBigDecimal(2,
                    ingrediente.getCostoUnitario());

            ps.setInt(3,
                    ingrediente.getIdIngrediente());

            if (ps.executeUpdate() != 1) {

                throw new SQLException(
                        "No se pudo actualizar el inventario");
            }
        }
    }

    private int insertarMovimiento(
            Connection cn,
            MovimientoInventario movimiento)
            throws SQLException {

        String sql = """
            INSERT INTO movimientos_inventario (
                id_ingrediente,
                id_usuario,
                id_compra,
                id_pedido,
                tipo,
                cantidad,
                existencia_anterior,
                existencia_nueva,
                costo_unitario,
                motivo
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        try (PreparedStatement ps =
                     cn.prepareStatement(
                             sql,
                             Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1,
                    movimiento.getIdIngrediente());

            ps.setInt(2,
                    movimiento.getIdUsuario());

            if (movimiento.getIdCompra() == null) {

                ps.setNull(3, Types.INTEGER);

            } else {

                ps.setInt(3, movimiento.getIdCompra());
            }

            if (movimiento.getIdPedido() == null) {

                ps.setNull(4, Types.INTEGER);

            } else {

                ps.setInt(4, movimiento.getIdPedido());
            }

            ps.setString(5,
                    movimiento.getTipoMovimiento());

            ps.setBigDecimal(6,
                    movimiento.getCantidad());

            ps.setBigDecimal(7,
                    movimiento.getExistenciaAnterior());

            ps.setBigDecimal(8,
                    movimiento.getExistenciaNueva());

            ps.setBigDecimal(9,
                    movimiento.getCostoUnitario());

            ps.setString(10, movimiento.getMotivo());

            if (ps.executeUpdate() != 1) {

                throw new SQLException(
                        "No se pudo registrar el movimiento");
            }

            try (ResultSet rs = ps.getGeneratedKeys()) {

                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }

        throw new SQLException(
                "No se genero el identificador del movimiento");
    }

    private boolean validarUsuario(
            Connection cn, int idUsuario)
            throws SQLException {

        String sql = """
            SELECT u.id_usuario
            FROM usuarios u
            INNER JOIN roles r
                ON u.id_rol = r.id_rol
            WHERE u.id_usuario = ?
            AND u.activo = 1
            AND UPPER(r.nombre) IN (
                'ADMINISTRADOR', 'VENDEDOR'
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

    private int procesarMovimiento(
            Connection cn,
            MovimientoInventario movimiento)
            throws SQLException {

        if (movimiento == null ||
                movimiento.getIdIngrediente() <= 0 ||
                !movimiento.esTipoValido() ||
                !movimiento.esMotivoValido() ||
                !movimiento.esReferenciaValida()) {

            throw new IllegalArgumentException(
                    "Movimiento no valido");
        }

        if (!validarUsuario(
                cn, movimiento.getIdUsuario())) {

            throw new SQLException(
                    "Usuario no autorizado");
        }

        Ingrediente ingrediente =
                bloquearIngrediente(
                        cn,
                        movimiento.getIdIngrediente());

        if (ingrediente == null ||
                !ingrediente.isActivo()) {

            throw new SQLException(
                    "Ingrediente no encontrado o inactivo");
        }

        movimiento.setIngrediente(ingrediente);

        movimiento.setExistenciaAnterior(
                ingrediente.getExistencia());

        if (!movimiento.esCantidadValida() ||
                !movimiento.esCostoValido()) {

            throw new IllegalArgumentException(
                    "Cantidad o costo no valido");
        }

        BigDecimal cantidad =
                movimiento.getCantidad();

        BigDecimal costoAnterior =
                ingrediente.getCostoUnitario();

        boolean resultado;

        if (movimiento.esEntrada()) {

            if (movimiento.getCostoUnitario() == null) {

                throw new IllegalArgumentException(
                        "La entrada requiere costo unitario");
            }

            movimiento.setTipoMovimiento("Entrada");

            resultado = ingrediente.registrarEntrada(
                    cantidad,
                    movimiento.getCostoUnitario());

        } else if (movimiento.esSalida()) {

            movimiento.setTipoMovimiento("Salida");

            movimiento.setCostoUnitario(costoAnterior);

            resultado = ingrediente.registrarSalida(
                    cantidad);

        } else if (movimiento.esMerma()) {

            movimiento.setTipoMovimiento("Merma");

            movimiento.setCostoUnitario(costoAnterior);

            resultado = ingrediente.registrarMerma(
                    cantidad);

        } else {

            movimiento.setTipoMovimiento("Ajuste");

            movimiento.setCostoUnitario(costoAnterior);

            resultado = ingrediente.ajustarExistencia(
                    cantidad);
        }

        if (!resultado) {

            throw new SQLException(
                    "No se pudo realizar el movimiento: " +
                    ingrediente.getNombre());
        }

        movimiento.setExistenciaNueva(
                ingrediente.getExistencia());

        actualizarExistencia(cn, ingrediente);

        return insertarMovimiento(cn, movimiento);
    }

    public boolean registrarMovimiento(
            MovimientoInventario movimiento)
            throws SQLException {

        if (movimiento == null ||
                movimiento.tieneCompraAsociada() ||
                movimiento.tienePedidoAsociado()) {

            throw new IllegalArgumentException(
                    "Utilice el procedimiento correspondiente");
        }

        try (Connection cn = Conexion.getConexion()) {

            cn.setAutoCommit(false);

            try {

                int idMovimiento =
                        procesarMovimiento(cn, movimiento);

                cn.commit();

                movimiento.setIdMovimiento(idMovimiento);

                return true;

            } catch (SQLException | RuntimeException e) {

                cn.rollback();

                throw e;
            }
        }
    }

    public boolean registrarEntrada(
            int idIngrediente,
            int idUsuario,
            BigDecimal cantidad,
            BigDecimal costoUnitario,
            String motivo)
            throws SQLException {

        MovimientoInventario movimiento =
                new MovimientoInventario();

        movimiento.setIdIngrediente(idIngrediente);
        movimiento.setIdUsuario(idUsuario);
        movimiento.setTipoMovimiento("Entrada");
        movimiento.setCantidad(cantidad);
        movimiento.setCostoUnitario(costoUnitario);
        movimiento.setMotivo(motivo);

        return registrarMovimiento(movimiento);
    }

    public boolean registrarSalida(
            int idIngrediente,
            int idUsuario,
            BigDecimal cantidad,
            String motivo)
            throws SQLException {

        MovimientoInventario movimiento =
                new MovimientoInventario();

        movimiento.setIdIngrediente(idIngrediente);
        movimiento.setIdUsuario(idUsuario);
        movimiento.setTipoMovimiento("Salida");
        movimiento.setCantidad(cantidad);
        movimiento.setMotivo(motivo);

        return registrarMovimiento(movimiento);
    }

    public boolean registrarMerma(
            int idIngrediente,
            int idUsuario,
            BigDecimal cantidad,
            String motivo)
            throws SQLException {

        MovimientoInventario movimiento =
                new MovimientoInventario();

        movimiento.setIdIngrediente(idIngrediente);
        movimiento.setIdUsuario(idUsuario);
        movimiento.setTipoMovimiento("Merma");
        movimiento.setCantidad(cantidad);
        movimiento.setMotivo(motivo);

        return registrarMovimiento(movimiento);
    }

    public boolean registrarAjuste(
            int idIngrediente,
            int idUsuario,
            BigDecimal nuevaExistencia,
            String motivo)
            throws SQLException {

        MovimientoInventario movimiento =
                new MovimientoInventario();

        movimiento.setIdIngrediente(idIngrediente);
        movimiento.setIdUsuario(idUsuario);
        movimiento.setTipoMovimiento("Ajuste");
        movimiento.setCantidad(nuevaExistencia);
        movimiento.setMotivo(motivo);

        return registrarMovimiento(movimiento);
    }

    public int registrarEntradaCompra(
            Connection cn,
            int idCompra,
            int idIngrediente,
            int idUsuario,
            BigDecimal cantidad,
            BigDecimal costoUnitario)
            throws SQLException {

        if (cn == null ||
                cn.getAutoCommit() ||
                idCompra <= 0) {

            throw new IllegalArgumentException(
                    "Se requiere una transaccion de compra");
        }

        MovimientoInventario movimiento =
                new MovimientoInventario();

        movimiento.setIdCompra(idCompra);
        movimiento.setIdIngrediente(idIngrediente);
        movimiento.setIdUsuario(idUsuario);
        movimiento.setTipoMovimiento("Entrada");
        movimiento.setCantidad(cantidad);
        movimiento.setCostoUnitario(costoUnitario);

        movimiento.setMotivo(
                "Entrada por compra #" + idCompra);

        return procesarMovimiento(cn, movimiento);
    }

    private Map<Integer, BigDecimal> obtenerConsumoPedido(
            Connection cn, int idPedido)
            throws SQLException {

        Map<Integer, BigDecimal> consumo =
                new TreeMap<>();

        String sqlProductos = """
            SELECT r.id_ingrediente,
                   SUM(r.cantidad * dp.cantidad)
                       AS cantidad_total
            FROM detalle_pedidos dp
            INNER JOIN recetas r
                ON dp.id_producto = r.id_producto
            WHERE dp.id_pedido = ?
            GROUP BY r.id_ingrediente
            """;

        String sqlOpciones = """
            SELECT ro.id_ingrediente,
                   SUM(
                       ro.cantidad *
                       dpo.cantidad *
                       dp.cantidad
                   ) AS cantidad_total
            FROM detalle_pedidos dp
            INNER JOIN detalle_pedido_opciones dpo
                ON dp.id_detalle_pedido =
                   dpo.id_detalle_pedido
            INNER JOIN receta_opciones ro
                ON dpo.id_opcion = ro.id_opcion
            WHERE dp.id_pedido = ?
            GROUP BY ro.id_ingrediente
            """;

        for (String sql :
                List.of(sqlProductos, sqlOpciones)) {

            try (PreparedStatement ps =
                         cn.prepareStatement(sql)) {

                ps.setInt(1, idPedido);

                try (ResultSet rs = ps.executeQuery()) {

                    while (rs.next()) {

                        int idIngrediente =
                                rs.getInt("id_ingrediente");

                        BigDecimal cantidad =
                                rs.getBigDecimal(
                                        "cantidad_total");

                        if (cantidad == null ||
                                cantidad.signum() <= 0) {

                            throw new SQLException(
                                    "Cantidad de receta no valida");
                        }

                        consumo.merge(
                                idIngrediente,
                                cantidad,
                                BigDecimal::add);
                    }
                }
            }
        }

        return consumo;
    }

    public Map<Integer, BigDecimal> obtenerConsumoPedido(
            int idPedido) throws SQLException {

        try (Connection cn = Conexion.getConexion()) {

            return obtenerConsumoPedido(cn, idPedido);
        }
    }

    private boolean tieneConsumoRegistrado(
            Connection cn, int idPedido)
            throws SQLException {

        String sql = """
            SELECT 1
            FROM movimientos_inventario
            WHERE id_pedido = ?
            AND tipo = 'Salida'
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

    private void validarRecetasPedido(
            Connection cn, int idPedido)
            throws SQLException {

        String sql = """
            SELECT p.nombre
            FROM detalle_pedidos dp
            INNER JOIN productos p
                ON dp.id_producto = p.id_producto
            WHERE dp.id_pedido = ?
            AND NOT EXISTS (
                SELECT 1
                FROM recetas r
                WHERE r.id_producto = dp.id_producto
            )
            LIMIT 1
            """;

        try (PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idPedido);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    throw new SQLException(
                            "Producto sin receta: " +
                            rs.getString("nombre"));
                }
            }
        }

        String sqlOpciones = """
            SELECT o.nombre
            FROM detalle_pedidos dp
            INNER JOIN detalle_pedido_opciones dpo
                ON dp.id_detalle_pedido =
                   dpo.id_detalle_pedido
            INNER JOIN opciones o
                ON dpo.id_opcion = o.id_opcion
            WHERE dp.id_pedido = ?
            AND NOT EXISTS (
                SELECT 1
                FROM receta_opciones ro
                WHERE ro.id_opcion = dpo.id_opcion
            )
            LIMIT 1
            """;

        try (PreparedStatement ps =
                     cn.prepareStatement(sqlOpciones)) {

            ps.setInt(1, idPedido);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    throw new SQLException(
                            "Opcion sin receta: " +
                            rs.getString("nombre"));
                }
            }
        }
    }

    private void actualizarCostosPedido(
            Connection cn, int idPedido)
            throws SQLException {

        String consulta = """
            SELECT dp.id_detalle_pedido,
                   (
                       SELECT SUM(
                           r.cantidad * i.costo_unitario
                       )
                       FROM recetas r
                       INNER JOIN ingredientes i
                           ON r.id_ingrediente =
                              i.id_ingrediente
                       WHERE r.id_producto = dp.id_producto
                   ) AS costo_base,
                   COALESCE((
                       SELECT SUM(
                           ro.cantidad *
                           dpo.cantidad *
                           i.costo_unitario
                       )
                       FROM detalle_pedido_opciones dpo
                       INNER JOIN receta_opciones ro
                           ON dpo.id_opcion = ro.id_opcion
                       INNER JOIN ingredientes i
                           ON ro.id_ingrediente =
                              i.id_ingrediente
                       WHERE dpo.id_detalle_pedido =
                             dp.id_detalle_pedido
                   ), 0) AS costo_extras
            FROM detalle_pedidos dp
            WHERE dp.id_pedido = ?
            """;

        String actualizacion = """
            UPDATE detalle_pedidos
            SET costo_unitario = ?
            WHERE id_detalle_pedido = ?
            """;

        try (PreparedStatement ps =
                     cn.prepareStatement(consulta);
             PreparedStatement actualizar =
                     cn.prepareStatement(actualizacion)) {

            ps.setInt(1, idPedido);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    BigDecimal costoBase =
                            rs.getBigDecimal("costo_base");

                    BigDecimal costoExtras =
                            rs.getBigDecimal("costo_extras");

                    if (costoBase == null) {

                        throw new SQLException(
                                "No se pudo calcular el costo");
                    }

                    BigDecimal costoTotal =
                            costoBase.add(costoExtras)
                                    .setScale(
                                        4,
                                        RoundingMode.HALF_UP);

                    actualizar.setBigDecimal(
                            1, costoTotal);

                    actualizar.setInt(
                            2,
                            rs.getInt("id_detalle_pedido"));

                    actualizar.addBatch();
                }
            }

            actualizar.executeBatch();
        }
    }

    public boolean iniciarPreparacion(
            int idPedido, int idUsuario)
            throws SQLException {

        String sqlPedido = """
            SELECT estado, id_vendedor
            FROM pedidos
            WHERE id_pedido = ?
            FOR UPDATE
            """;

        String sqlActualizar = """
            UPDATE pedidos
            SET estado = 'En preparación',
                id_vendedor = COALESCE(id_vendedor, ?),
                fecha_actualizacion = CURRENT_TIMESTAMP
            WHERE id_pedido = ?
            AND estado = 'Confirmado'
            """;

        try (Connection cn = Conexion.getConexion()) {

            cn.setAutoCommit(false);

            try {

                if (!validarUsuario(cn, idUsuario)) {

                    throw new SQLException(
                            "Usuario no autorizado");
                }

                try (PreparedStatement ps =
                             cn.prepareStatement(sqlPedido)) {

                    ps.setInt(1, idPedido);

                    try (ResultSet rs = ps.executeQuery()) {

                        if (!rs.next() ||
                                !"Confirmado".equals(
                                        rs.getString("estado"))) {

                            throw new SQLException(
                                    "El pedido debe estar confirmado");
                        }
                    }
                }

                if (tieneConsumoRegistrado(cn, idPedido)) {

                    throw new SQLException(
                            "El pedido ya tiene consumo registrado");
                }

                validarRecetasPedido(cn, idPedido);

                Map<Integer, BigDecimal> consumo =
                        obtenerConsumoPedido(cn, idPedido);

                if (consumo.isEmpty()) {

                    throw new SQLException(
                            "El pedido no tiene ingredientes registrados");
                }

                for (Map.Entry<Integer, BigDecimal> entrada
                        : consumo.entrySet()) {

                    Ingrediente ingrediente =
                            bloquearIngrediente(
                                    cn, entrada.getKey());

                    if (ingrediente == null ||
                            !ingrediente
                                .tieneExistenciaSuficiente(
                                    entrada.getValue())) {

                        throw new SQLException(
                                "Inventario insuficiente: " +
                                (ingrediente == null
                                    ? entrada.getKey()
                                    : ingrediente.getNombre()));
                    }

                    if (ingrediente.getCostoUnitario() == null) {

                        throw new SQLException(
                                "Ingrediente sin costo: " +
                                ingrediente.getNombre());
                    }
                }

                actualizarCostosPedido(cn, idPedido);

                for (Map.Entry<Integer, BigDecimal> entrada
                        : consumo.entrySet()) {

                    MovimientoInventario movimiento =
                            new MovimientoInventario();

                    movimiento.setIdIngrediente(
                            entrada.getKey());

                    movimiento.setIdUsuario(idUsuario);

                    movimiento.setIdPedido(idPedido);

                    movimiento.setTipoMovimiento("Salida");

                    movimiento.setCantidad(
                            entrada.getValue());

                    movimiento.setMotivo(
                            "Consumo por pedido #" + idPedido);

                    procesarMovimiento(cn, movimiento);
                }

                try (PreparedStatement ps =
                             cn.prepareStatement(
                                     sqlActualizar)) {

                    ps.setInt(1, idUsuario);
                    ps.setInt(2, idPedido);

                    if (ps.executeUpdate() != 1) {

                        throw new SQLException(
                                "No se pudo iniciar la preparacion");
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

    private List<MovimientoInventario> consultarMovimientos(
            String sql, Object... parametros)
            throws SQLException {

        List<MovimientoInventario> movimientos =
                new ArrayList<>();

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            for (int i = 0; i < parametros.length; i++) {

                ps.setObject(i + 1, parametros[i]);
            }

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    movimientos.add(
                            mapearMovimiento(rs));
                }
            }
        }

        return movimientos;
    }

    public List<MovimientoInventario> listarMovimientos()
            throws SQLException {

        return consultarMovimientos(
                CONSULTA_MOVIMIENTOS +
                " ORDER BY m.fecha_movimiento DESC, " +
                "m.id_movimiento DESC");
    }

    public List<MovimientoInventario> listarMovimientos(
            int idIngrediente) throws SQLException {

        return consultarMovimientos(
                CONSULTA_MOVIMIENTOS + """
                WHERE m.id_ingrediente = ?
                ORDER BY m.fecha_movimiento DESC,
                         m.id_movimiento DESC
                """, idIngrediente);
    }

    public List<MovimientoInventario> listarPorTipo(
            String tipo) throws SQLException {

        return consultarMovimientos(
                CONSULTA_MOVIMIENTOS + """
                WHERE m.tipo = ?
                ORDER BY m.fecha_movimiento DESC
                """, tipo);
    }

    public List<MovimientoInventario> listarMovimientosPedido(
            int idPedido) throws SQLException {

        return consultarMovimientos(
                CONSULTA_MOVIMIENTOS + """
                WHERE m.id_pedido = ?
                ORDER BY m.id_movimiento
                """, idPedido);
    }

    public List<MovimientoInventario> listarMovimientosCompra(
            int idCompra) throws SQLException {

        return consultarMovimientos(
                CONSULTA_MOVIMIENTOS + """
                WHERE m.id_compra = ?
                ORDER BY m.id_movimiento
                """, idCompra);
    }

    public List<MovimientoInventario> listarMovimientosHoy()
            throws SQLException {

        return consultarMovimientos(
                CONSULTA_MOVIMIENTOS + """
                WHERE m.fecha_movimiento >= CURRENT_DATE
                AND m.fecha_movimiento <
                    CURRENT_DATE + INTERVAL 1 DAY
                ORDER BY m.fecha_movimiento DESC
                """);
    }

    public MovimientoInventario buscarMovimientoPorId(
            int idMovimiento) throws SQLException {

        List<MovimientoInventario> movimientos =
                consultarMovimientos(
                        CONSULTA_MOVIMIENTOS + """
                        WHERE m.id_movimiento = ?
                        """, idMovimiento);

        return movimientos.isEmpty()
                ? null : movimientos.get(0);
    }

    private int contar(String sql)
            throws SQLException {

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return rs.getInt(1);
            }
        }

        return 0;
    }

    public int contarIngredientes()
            throws SQLException {

        return contar("""
            SELECT COUNT(*)
            FROM ingredientes
            """);
    }

    public int contarActivos()
            throws SQLException {

        return contar("""
            SELECT COUNT(*)
            FROM ingredientes
            WHERE activo = 1
            """);
    }

    public int contarAgotados()
            throws SQLException {

        return contar("""
            SELECT COUNT(*)
            FROM ingredientes
            WHERE activo = 1
            AND existencia = 0
            """);
    }

    public int contarStockBajo()
            throws SQLException {

        return contar("""
            SELECT COUNT(*)
            FROM ingredientes
            WHERE activo = 1
            AND existencia > 0
            AND existencia <= stock_minimo
            """);
    }

    public int contarDisponibles()
            throws SQLException {

        return contar("""
            SELECT COUNT(*)
            FROM ingredientes
            WHERE activo = 1
            AND existencia > stock_minimo
            AND existencia > 0
            """);
    }

    public int contarIngredientesSinCosto()
            throws SQLException {

        return contar("""
            SELECT COUNT(*)
            FROM ingredientes
            WHERE activo = 1
            AND existencia > 0
            AND costo_unitario IS NULL
            """);
    }

    public BigDecimal obtenerValorInventario()
            throws SQLException {

        String sql = """
            SELECT COALESCE(
                SUM(valor_inventario), 0
            ) AS total
            FROM vista_inventario
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {

                return rs.getBigDecimal("total");
            }
        }

        return BigDecimal.ZERO;
    }

    public BigDecimal obtenerCostoMermasHoy()
            throws SQLException {

        String sql = """
            SELECT COALESCE(
                SUM(cantidad * costo_unitario), 0
            ) AS total
            FROM movimientos_inventario
            WHERE tipo = 'Merma'
            AND fecha_movimiento >= CURRENT_DATE
            AND fecha_movimiento <
                CURRENT_DATE + INTERVAL 1 DAY
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {

                return rs.getBigDecimal("total")
                        .setScale(
                            2, RoundingMode.HALF_UP);
            }
        }

        return BigDecimal.ZERO;
    }
}