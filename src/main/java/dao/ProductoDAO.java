package dao;

import conexion.Conexion;
import modelo.Producto;
import modelo.Categoria;
import modelo.Opcion;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class ProductoDAO {

    private static final String CONSULTA_BASE = """
        SELECT p.*,
               c.nombre AS nombre_categoria,
               c.descripcion AS descripcion_categoria,
               c.activo AS categoria_activa
        FROM productos p
        INNER JOIN categorias c
            ON p.id_categoria = c.id_categoria
        """;

    private Producto mapearProducto(ResultSet rs)
            throws SQLException {

        Producto producto = new Producto();

        producto.setIdProducto(rs.getInt("id_producto"));
        producto.setIdCategoria(rs.getInt("id_categoria"));
        producto.setCodigo(rs.getString("codigo"));
        producto.setNombre(rs.getString("nombre"));
        producto.setDescripcion(rs.getString("descripcion"));
        producto.setPresentacion(rs.getString("presentacion"));
        producto.setPrecio(rs.getBigDecimal("precio"));
        producto.setCosto(rs.getBigDecimal("costo"));
        producto.setImagen(rs.getString("imagen"));
        producto.setMaxToppings(rs.getInt("max_toppings"));
        producto.setEstado(rs.getString("estado"));

        Timestamp fechaRegistro =
                rs.getTimestamp("fecha_registro");

        Timestamp fechaActualizacion =
                rs.getTimestamp("fecha_actualizacion");

        if (fechaRegistro != null) {
            producto.setFechaRegistro(
                    fechaRegistro.toLocalDateTime());
        }

        if (fechaActualizacion != null) {
            producto.setFechaActualizacion(
                    fechaActualizacion.toLocalDateTime());
        }

        Categoria categoria = new Categoria();

        categoria.setIdCategoria(
                rs.getInt("id_categoria"));

        categoria.setNombre(
                rs.getString("nombre_categoria"));

        categoria.setDescripcion(
                rs.getString("descripcion_categoria"));

        categoria.setActivo(
                rs.getBoolean("categoria_activa"));

        producto.setCategoria(categoria);

        return producto;
    }

    private Categoria mapearCategoria(ResultSet rs)
            throws SQLException {

        Categoria categoria = new Categoria();

        categoria.setIdCategoria(
                rs.getInt("id_categoria"));

        categoria.setNombre(rs.getString("nombre"));

        categoria.setDescripcion(
                rs.getString("descripcion"));

        categoria.setActivo(rs.getBoolean("activo"));

        return categoria;
    }

    private Opcion mapearOpcion(ResultSet rs)
            throws SQLException {

        Opcion opcion = new Opcion();

        opcion.setIdOpcion(rs.getInt("id_opcion"));
        opcion.setNombre(rs.getString("nombre"));
        opcion.setTipo(rs.getString("tipo"));

        opcion.setPrecioExtra(
                rs.getBigDecimal("precio_extra"));

        opcion.setActivo(rs.getBoolean("activo"));

        return opcion;
    }

    private boolean esProductoValido(Producto producto) {

        return producto != null &&
                producto.getIdCategoria() > 0 &&
                producto.getCodigo() != null &&
                !producto.getCodigo().isBlank() &&
                producto.getCodigo().length() <= 20 &&
                producto.getNombre() != null &&
                !producto.getNombre().isBlank() &&
                producto.getNombre().length() <= 150 &&
                producto.getPrecio() != null &&
                producto.getPrecio().signum() > 0 &&
                (producto.getCosto() == null ||
                producto.getCosto().signum() >= 0) &&
                producto.getMaxToppings() >= 0;
    }

    public boolean registrar(Producto producto)
            throws SQLException {

        if (!esProductoValido(producto)) {
            throw new IllegalArgumentException(
                    "Datos del producto no validos");
        }

        String sql = """
            INSERT INTO productos (
                id_categoria,
                codigo,
                nombre,
                descripcion,
                presentacion,
                precio,
                costo,
                imagen,
                max_toppings
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, producto.getIdCategoria());
            ps.setString(2, producto.getCodigo());
            ps.setString(3, producto.getNombre());
            ps.setString(4, producto.getDescripcion());
            ps.setString(5, producto.getPresentacion());
            ps.setBigDecimal(6, producto.getPrecio());
            ps.setBigDecimal(7, producto.getCosto());
            ps.setString(8, producto.getImagen());
            ps.setInt(9, producto.getMaxToppings());

            if (ps.executeUpdate() > 0) {

                try (ResultSet rs = ps.getGeneratedKeys()) {

                    if (rs.next()) {
                        producto.setIdProducto(rs.getInt(1));
                    }
                }

                return true;
            }
        }

        return false;
    }

    public boolean actualizar(Producto producto)
            throws SQLException {

        if (!esProductoValido(producto) ||
                producto.getIdProducto() <= 0) {

            throw new IllegalArgumentException(
                    "Datos del producto no validos");
        }

        String sql = """
            UPDATE productos SET
                id_categoria = ?,
                codigo = ?,
                nombre = ?,
                descripcion = ?,
                presentacion = ?,
                precio = ?,
                costo = ?,
                imagen = ?,
                max_toppings = ?,
                fecha_actualizacion = CURRENT_TIMESTAMP
            WHERE id_producto = ?
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, producto.getIdCategoria());
            ps.setString(2, producto.getCodigo());
            ps.setString(3, producto.getNombre());
            ps.setString(4, producto.getDescripcion());
            ps.setString(5, producto.getPresentacion());
            ps.setBigDecimal(6, producto.getPrecio());
            ps.setBigDecimal(7, producto.getCosto());
            ps.setString(8, producto.getImagen());
            ps.setInt(9, producto.getMaxToppings());
            ps.setInt(10, producto.getIdProducto());

            return ps.executeUpdate() > 0;
        }
    }

    public Producto buscarPorId(int idProducto)
            throws SQLException {

        String sql = CONSULTA_BASE +
                " WHERE p.id_producto = ?";

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, idProducto);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return mapearProducto(rs);
                }
            }
        }

        return null;
    }

    public Producto buscarPorCodigo(String codigo)
            throws SQLException {

        String sql = CONSULTA_BASE +
                " WHERE p.codigo = ?";

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setString(1, codigo);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return mapearProducto(rs);
                }
            }
        }

        return null;
    }

    public List<Producto> listar()
            throws SQLException {

        List<Producto> productos = new ArrayList<>();

        String sql = CONSULTA_BASE +
                " ORDER BY c.nombre, p.nombre";

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                productos.add(mapearProducto(rs));
            }
        }

        return productos;
    }

    public List<Producto> listarDisponibles()
            throws SQLException {

        List<Producto> productos = new ArrayList<>();

        String sql = CONSULTA_BASE + """
            WHERE p.estado = 'Disponible'
            AND c.activo = 1
            ORDER BY c.nombre, p.nombre
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                productos.add(mapearProducto(rs));
            }
        }

        return productos;
    }

    public List<Producto> listarPorCategoria(int idCategoria)
            throws SQLException {

        List<Producto> productos = new ArrayList<>();

        String sql = CONSULTA_BASE + """
            WHERE p.id_categoria = ?
            ORDER BY p.nombre
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, idCategoria);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    productos.add(mapearProducto(rs));
                }
            }
        }

        return productos;
    }

    public List<Producto> listarDisponiblesPorCategoria(
            int idCategoria) throws SQLException {

        List<Producto> productos = new ArrayList<>();

        String sql = CONSULTA_BASE + """
            WHERE p.id_categoria = ?
            AND p.estado = 'Disponible'
            AND c.activo = 1
            ORDER BY p.nombre
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, idCategoria);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    productos.add(mapearProducto(rs));
                }
            }
        }

        return productos;
    }

    public List<Producto> listarPorEstado(String estado)
            throws SQLException {

        List<Producto> productos = new ArrayList<>();

        String sql = CONSULTA_BASE + """
            WHERE p.estado = ?
            ORDER BY p.nombre
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setString(1, estado);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    productos.add(mapearProducto(rs));
                }
            }
        }

        return productos;
    }

    public List<Producto> buscar(String texto)
            throws SQLException {

        List<Producto> productos = new ArrayList<>();

        String sql = CONSULTA_BASE + """
            WHERE p.nombre LIKE ?
               OR p.codigo LIKE ?
               OR p.descripcion LIKE ?
               OR c.nombre LIKE ?
            ORDER BY p.nombre
            """;

        String filtro = "%" +
                (texto == null ? "" : texto.trim()) + "%";

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setString(1, filtro);
            ps.setString(2, filtro);
            ps.setString(3, filtro);
            ps.setString(4, filtro);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    productos.add(mapearProducto(rs));
                }
            }
        }

        return productos;
    }

    public boolean existeCodigo(String codigo,
                                int idProducto)
            throws SQLException {

        String sql = """
            SELECT 1
            FROM productos
            WHERE codigo = ?
            AND id_producto <> ?
            LIMIT 1
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setString(1, codigo);
            ps.setInt(2, idProducto);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean existeNombre(String nombre,
                                int idProducto)
            throws SQLException {

        String sql = """
            SELECT 1
            FROM productos
            WHERE nombre = ?
            AND id_producto <> ?
            LIMIT 1
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setString(1, nombre);
            ps.setInt(2, idProducto);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean cambiarEstado(int idProducto,
                                 String estado)
            throws SQLException {

        if (estado == null || estado.isBlank()) {
            return false;
        }

        String sql = """
            UPDATE productos
            SET estado = ?,
                fecha_actualizacion = CURRENT_TIMESTAMP
            WHERE id_producto = ?
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setString(1, estado);
            ps.setInt(2, idProducto);

            return ps.executeUpdate() > 0;
        }
    }

    public boolean activar(int idProducto)
            throws SQLException {

        return cambiarEstado(idProducto, "Disponible");
    }

    public boolean marcarAgotado(int idProducto)
            throws SQLException {

        return cambiarEstado(idProducto, "Agotado");
    }

    public boolean desactivar(int idProducto)
            throws SQLException {

        return cambiarEstado(idProducto, "Inactivo");
    }

    public boolean actualizarPrecio(int idProducto,
                                    BigDecimal precio)
            throws SQLException {

        if (precio == null || precio.signum() <= 0) {
            return false;
        }

        String sql = """
            UPDATE productos
            SET precio = ?,
                fecha_actualizacion = CURRENT_TIMESTAMP
            WHERE id_producto = ?
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setBigDecimal(1, precio);
            ps.setInt(2, idProducto);

            return ps.executeUpdate() > 0;
        }
    }

    public boolean actualizarCosto(int idProducto,
                                   BigDecimal costo)
            throws SQLException {

        if (costo == null || costo.signum() < 0) {
            return false;
        }

        String sql = """
            UPDATE productos
            SET costo = ?,
                fecha_actualizacion = CURRENT_TIMESTAMP
            WHERE id_producto = ?
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setBigDecimal(1, costo);
            ps.setInt(2, idProducto);

            return ps.executeUpdate() > 0;
        }
    }

    public List<Categoria> listarCategorias()
            throws SQLException {

        List<Categoria> categorias = new ArrayList<>();

        String sql = """
            SELECT *
            FROM categorias
            ORDER BY nombre
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                categorias.add(mapearCategoria(rs));
            }
        }

        return categorias;
    }

    public List<Categoria> listarCategoriasActivas()
            throws SQLException {

        List<Categoria> categorias = new ArrayList<>();

        String sql = """
            SELECT *
            FROM categorias
            WHERE activo = 1
            ORDER BY nombre
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                categorias.add(mapearCategoria(rs));
            }
        }

        return categorias;
    }

    public Categoria buscarCategoriaPorId(int idCategoria)
            throws SQLException {

        String sql = """
            SELECT *
            FROM categorias
            WHERE id_categoria = ?
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, idCategoria);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return mapearCategoria(rs);
                }
            }
        }

        return null;
    }

    public boolean registrarCategoria(Categoria categoria)
            throws SQLException {

        String sql = """
            INSERT INTO categorias (
                nombre,
                descripcion,
                activo
            ) VALUES (?, ?, ?)
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, categoria.getNombre());
            ps.setString(2, categoria.getDescripcion());
            ps.setBoolean(3, categoria.isActivo());

            if (ps.executeUpdate() > 0) {

                try (ResultSet rs = ps.getGeneratedKeys()) {

                    if (rs.next()) {
                        categoria.setIdCategoria(rs.getInt(1));
                    }
                }

                return true;
            }
        }

        return false;
    }

    public boolean actualizarCategoria(Categoria categoria)
            throws SQLException {

        String sql = """
            UPDATE categorias SET
                nombre = ?,
                descripcion = ?,
                activo = ?
            WHERE id_categoria = ?
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setString(1, categoria.getNombre());
            ps.setString(2, categoria.getDescripcion());
            ps.setBoolean(3, categoria.isActivo());
            ps.setInt(4, categoria.getIdCategoria());

            return ps.executeUpdate() > 0;
        }
    }

    public boolean cambiarEstadoCategoria(int idCategoria,
                                          boolean activo)
            throws SQLException {

        String sql = """
            UPDATE categorias
            SET activo = ?
            WHERE id_categoria = ?
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setBoolean(1, activo);
            ps.setInt(2, idCategoria);

            return ps.executeUpdate() > 0;
        }
    }

    public List<Opcion> listarOpciones()
            throws SQLException {

        List<Opcion> opciones = new ArrayList<>();

        String sql = """
            SELECT *
            FROM opciones
            ORDER BY tipo, nombre
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                opciones.add(mapearOpcion(rs));
            }
        }

        return opciones;
    }

    public List<Opcion> listarOpcionesPorTipo(String tipo)
            throws SQLException {

        List<Opcion> opciones = new ArrayList<>();

        String sql = """
            SELECT *
            FROM opciones
            WHERE tipo = ?
            AND activo = 1
            ORDER BY nombre
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setString(1, tipo);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    opciones.add(mapearOpcion(rs));
                }
            }
        }

        return opciones;
    }

    public List<Opcion> listarOpcionesProducto(int idProducto)
            throws SQLException {

        List<Opcion> opciones = new ArrayList<>();

        String sql = """
            SELECT o.*
            FROM opciones o
            INNER JOIN producto_opciones po
                ON o.id_opcion = po.id_opcion
            WHERE po.id_producto = ?
            AND o.activo = 1
            ORDER BY o.tipo, o.nombre
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, idProducto);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    opciones.add(mapearOpcion(rs));
                }
            }
        }

        return opciones;
    }

    public List<Opcion> listarOpcionesProductoPorTipo(
            int idProducto, String tipo)
            throws SQLException {

        List<Opcion> opciones = new ArrayList<>();

        String sql = """
            SELECT o.*
            FROM opciones o
            INNER JOIN producto_opciones po
                ON o.id_opcion = po.id_opcion
            WHERE po.id_producto = ?
            AND o.tipo = ?
            AND o.activo = 1
            ORDER BY o.nombre
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, idProducto);
            ps.setString(2, tipo);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    opciones.add(mapearOpcion(rs));
                }
            }
        }

        return opciones;
    }

    public Opcion buscarOpcionPorId(int idOpcion)
            throws SQLException {

        String sql = """
            SELECT *
            FROM opciones
            WHERE id_opcion = ?
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, idOpcion);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return mapearOpcion(rs);
                }
            }
        }

        return null;
    }

    public boolean registrarOpcion(Opcion opcion)
            throws SQLException {

        if (opcion == null ||
                !opcion.esTipoValido() ||
                opcion.getNombre() == null ||
                opcion.getNombre().isBlank() ||
                opcion.getPrecioExtra() == null ||
                opcion.getPrecioExtra().signum() < 0) {

            throw new IllegalArgumentException(
                    "Datos de la opcion no validos");
        }

        String sql = """
            INSERT INTO opciones (
                nombre,
                tipo,
                precio_extra,
                activo
            ) VALUES (?, ?, ?, ?)
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, opcion.getNombre());
            ps.setString(2, opcion.getTipo());
            ps.setBigDecimal(3, opcion.getPrecioExtra());
            ps.setBoolean(4, opcion.isActivo());

            if (ps.executeUpdate() > 0) {

                try (ResultSet rs = ps.getGeneratedKeys()) {

                    if (rs.next()) {
                        opcion.setIdOpcion(rs.getInt(1));
                    }
                }

                return true;
            }
        }

        return false;
    }

    public boolean actualizarOpcion(Opcion opcion)
            throws SQLException {

        if (opcion == null ||
                !opcion.esTipoValido() ||
                opcion.getNombre() == null ||
                opcion.getNombre().isBlank() ||
                opcion.getPrecioExtra() == null ||
                opcion.getPrecioExtra().signum() < 0) {

            return false;
        }

        String sql = """
            UPDATE opciones SET
                nombre = ?,
                tipo = ?,
                precio_extra = ?,
                activo = ?
            WHERE id_opcion = ?
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setString(1, opcion.getNombre());
            ps.setString(2, opcion.getTipo());
            ps.setBigDecimal(3, opcion.getPrecioExtra());
            ps.setBoolean(4, opcion.isActivo());
            ps.setInt(5, opcion.getIdOpcion());

            return ps.executeUpdate() > 0;
        }
    }

    public boolean cambiarEstadoOpcion(int idOpcion,
                                       boolean activo)
            throws SQLException {

        String sql = """
            UPDATE opciones
            SET activo = ?
            WHERE id_opcion = ?
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setBoolean(1, activo);
            ps.setInt(2, idOpcion);

            return ps.executeUpdate() > 0;
        }
    }

    public boolean existeOpcionProducto(int idProducto,
                                        int idOpcion)
            throws SQLException {

        String sql = """
            SELECT 1
            FROM producto_opciones
            WHERE id_producto = ?
            AND id_opcion = ?
            LIMIT 1
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, idProducto);
            ps.setInt(2, idOpcion);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean asignarOpcionProducto(int idProducto,
                                         int idOpcion)
            throws SQLException {

        String sql = """
            INSERT INTO producto_opciones (
                id_producto,
                id_opcion
            ) VALUES (?, ?)
            ON DUPLICATE KEY UPDATE
                id_opcion = producto_opciones.id_opcion
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, idProducto);
            ps.setInt(2, idOpcion);

            ps.executeUpdate();

            return true;
        }
    }

    public int contarProductos()
            throws SQLException {

        String sql = """
            SELECT COUNT(*) AS total
            FROM productos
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

    public int contarPorEstado(String estado)
            throws SQLException {

        String sql = """
            SELECT COUNT(*) AS total
            FROM productos
            WHERE estado = ?
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setString(1, estado);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return rs.getInt("total");
                }
            }
        }

        return 0;
    }

    public int contarDisponibles()
            throws SQLException {

        return contarPorEstado("Disponible");
    }

    public int contarAgotados()
            throws SQLException {

        return contarPorEstado("Agotado");
    }

    public int contarInactivos()
            throws SQLException {

        return contarPorEstado("Inactivo");
    }
}