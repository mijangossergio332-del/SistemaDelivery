package controlador;

import dao.ProductoDAO;
import modelo.Producto;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

@WebServlet("/productos")
public class ProductoServlet extends HttpServlet {

    private static final Logger LOGGER =
            Logger.getLogger(ProductoServlet.class.getName());

    private static final Set<String> ESTADOS =
            Set.of("Disponible", "Agotado", "Inactivo");

    private final ProductoDAO productoDAO =
            new ProductoDAO();

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");

        String accion = obtenerParametro(request, "accion");

        try {

            switch (accion) {

                case "administrar":
                    if (verificarAdministrador(request, response)) {
                        administrar(request, response);
                    }
                    break;

                case "detalle":
                    mostrarDetalle(request, response);
                    break;

                case "editar":
                    if (verificarAdministrador(request, response)) {
                        mostrarEdicion(request, response);
                    }
                    break;

                case "nuevo":
                    if (verificarAdministrador(request, response)) {
                        mostrarFormulario(request, response);
                    }
                    break;

                case "buscar":
                case "categoria":
                case "catalogo":
                default:
                    mostrarCatalogo(request, response);
                    break;
            }

        } catch (IllegalArgumentException e) {

            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    e.getMessage());

        } catch (SQLException e) {

            LOGGER.log(
                    Level.SEVERE,
                    "Error al consultar productos",
                    e);

            response.sendError(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "No fue posible consultar los productos.");
        }
    }

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");

        if (!verificarAdministrador(request, response)) {

            return;
        }

        String accion = obtenerParametro(request, "accion");

        try {

            switch (accion) {

                case "registrar":
                    registrarProducto(request, response);
                    break;

                case "actualizar":
                    actualizarProducto(request, response);
                    break;

                case "cambiarEstado":
                    cambiarEstado(request, response);
                    break;

                case "activar":
                    actualizarEstado(
                            request, response, "Disponible");
                    break;

                case "desactivar":
                    actualizarEstado(
                            request, response, "Inactivo");
                    break;

                case "agotar":
                    actualizarEstado(
                            request, response, "Agotado");
                    break;

                default:

                    response.sendError(
                            HttpServletResponse.SC_BAD_REQUEST,
                            "Acción no válida.");

                    break;
            }

        } catch (IllegalArgumentException e) {

            mostrarError(
                    request,
                    response,
                    e.getMessage());

        } catch (SQLException e) {

            LOGGER.log(
                    Level.SEVERE,
                    "Error al gestionar productos",
                    e);

            mostrarError(
                    request,
                    response,
                    "No fue posible completar la operación.");
        }
    }

    private void mostrarCatalogo(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        String texto = obtenerParametro(request, "buscar");

        String categoria =
                obtenerParametro(request, "idCategoria");

        List<Producto> productos;

        if (texto.isBlank()) {

            productos = productoDAO.listar();

        } else {

            productos = productoDAO.buscar(texto);
        }

        productos = productos.stream()
                .filter(producto ->
                        "Disponible".equals(
                                producto.getEstado()))
                .collect(Collectors.toList());

        if (!categoria.isBlank()) {

            int idCategoria = convertirId(categoria);

            productos = productos.stream()
                    .filter(producto ->
                            producto.getIdCategoria()
                                    == idCategoria)
                    .collect(Collectors.toList());
        }

        List<java.util.Map<String, Object>> catalogo =
                new java.util.ArrayList<>();

        for (Producto producto : productos) {

            java.util.Map<String, Object> fila =
                    new java.util.LinkedHashMap<>();

            fila.put(
                    "idProducto",
                    producto.getIdProducto());

            fila.put(
                    "idCategoria",
                    producto.getIdCategoria());

            fila.put(
                    "codigo",
                    producto.getCodigo());

            fila.put(
                    "nombre",
                    producto.getNombre());

            fila.put(
                    "descripcion",
                    producto.getDescripcion());

            fila.put(
                    "presentacion",
                    producto.getPresentacion());

            fila.put(
                    "precio",
                    producto.getPrecio());

            fila.put(
                    "imagen",
                    producto.getImagen());

            fila.put(
                    "maxToppings",
                    producto.getMaxToppings());

            fila.put(
                    "estado",
                    producto.getEstado());

            catalogo.add(fila);
        }

        escribirJson(response, catalogo);
    }

    private void mostrarDetalle(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        int idProducto = obtenerId(request, "idProducto");

        Producto producto =
                productoDAO.buscarPorId(idProducto);

        if (producto == null ||
                !"Disponible".equals(producto.getEstado())) {

            response.sendError(
                    HttpServletResponse.SC_NOT_FOUND,
                    "Producto no disponible.");

            return;
        }

        java.util.Map<String, Object> detalle =
                new java.util.LinkedHashMap<>();

        detalle.put(
                "idProducto",
                producto.getIdProducto());

        detalle.put(
                "idCategoria",
                producto.getIdCategoria());

        detalle.put(
                "codigo",
                producto.getCodigo());

        detalle.put(
                "nombre",
                producto.getNombre());

        detalle.put(
                "descripcion",
                producto.getDescripcion());

        detalle.put(
                "presentacion",
                producto.getPresentacion());

        detalle.put(
                "precio",
                producto.getPrecio());

        detalle.put(
                "imagen",
                producto.getImagen());

        detalle.put(
                "maxToppings",
                producto.getMaxToppings());

        detalle.put(
                "estado",
                producto.getEstado());

        detalle.put(
                "opciones",
                productoDAO.listarOpcionesProducto(idProducto));

        escribirJson(response, detalle);
    }

    private void administrar(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, ServletException, IOException {

        String texto =
                obtenerParametro(request, "buscar");

        String estado =
                obtenerParametro(request, "estado");

        String categoria =
                obtenerParametro(request, "idCategoria");

        List<Producto> productos = texto.isBlank()
                ? productoDAO.listar()
                : productoDAO.buscar(texto);

        if (!estado.isBlank()) {

            validarEstado(estado);

            productos = productos.stream()
                    .filter(producto ->
                            estado.equals(producto.getEstado()))
                    .collect(Collectors.toList());
        }

        if (!categoria.isBlank()) {

            int idCategoria = convertirId(categoria);

            productos = productos.stream()
                    .filter(producto ->
                            producto.getIdCategoria()
                                    == idCategoria)
                    .collect(Collectors.toList());
        }

        request.setAttribute("productos", productos);

        request.setAttribute(
                "categorias",
                productoDAO.listarCategorias());

        request.setAttribute(
                "opciones",
                productoDAO.listarOpciones());

        request.setAttribute(
                "totalProductos",
                productos.size());

        request.setAttribute(
                "productosDisponibles",
                contarEstado(productos, "Disponible"));

        request.setAttribute(
                "productosAgotados",
                contarEstado(productos, "Agotado"));

        request.setAttribute(
                "productosInactivos",
                contarEstado(productos, "Inactivo"));

        request.setAttribute("buscar", texto);
        request.setAttribute("estadoSeleccionado", estado);
        request.setAttribute("categoriaSeleccionada", categoria);

        response.setHeader("Cache-Control", "no-store");

        request.getRequestDispatcher("/productos.jsp")
                .forward(request, response);
    }

    private void mostrarFormulario(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, ServletException, IOException {

        request.setAttribute("producto", new Producto());

        request.setAttribute("modo", "registrar");

        administrar(request, response);
    }

    private void mostrarEdicion(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, ServletException, IOException {

        int idProducto =
                obtenerId(request, "idProducto");

        Producto producto =
                productoDAO.buscarPorId(idProducto);

        if (producto == null) {

            response.sendError(
                    HttpServletResponse.SC_NOT_FOUND,
                    "Producto no encontrado.");

            return;
        }

        request.setAttribute("producto", producto);

        request.setAttribute("modo", "actualizar");

        request.setAttribute(
                "opcionesProducto",
                productoDAO.listarOpcionesProducto(idProducto));

        administrar(request, response);
    }

    private void registrarProducto(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, ServletException, IOException {

        Producto producto = obtenerDatosProducto(request);

        request.setAttribute("producto", producto);
        request.setAttribute("modo", "registrar");

        validarProducto(producto);

        Producto existente =
                productoDAO.buscarPorCodigo(
                        producto.getCodigo());

        if (existente != null) {

            throw new IllegalArgumentException(
                    "El código del producto ya existe.");
        }

        if (productoDAO.registrar(producto)) {

            redireccionar(
                    request,
                    response,
                    "registrado");

        } else {

            mostrarError(
                    request,
                    response,
                    "No fue posible registrar el producto.");
        }
    }

    private void actualizarProducto(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, ServletException, IOException {

        int idProducto =
                obtenerId(request, "idProducto");

        Producto original =
                productoDAO.buscarPorId(idProducto);

        if (original == null) {

            throw new IllegalArgumentException(
                    "El producto no existe.");
        }

        Producto producto = obtenerDatosProducto(request);

        producto.setIdProducto(idProducto);

        request.setAttribute("producto", producto);
        request.setAttribute("modo", "actualizar");

        validarProducto(producto);

        Producto existente =
                productoDAO.buscarPorCodigo(
                        producto.getCodigo());

        if (existente != null &&
                existente.getIdProducto() != idProducto) {

            throw new IllegalArgumentException(
                    "El código pertenece a otro producto.");
        }

        if (productoDAO.actualizar(producto)) {

            redireccionar(
                    request,
                    response,
                    "actualizado");

        } else {

            mostrarError(
                    request,
                    response,
                    "No fue posible actualizar el producto.");
        }
    }

    private void cambiarEstado(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, ServletException, IOException {

        String estado =
                obtenerParametro(request, "estado");

        actualizarEstado(request, response, estado);
    }

    private void actualizarEstado(
            HttpServletRequest request,
            HttpServletResponse response,
            String estado)
            throws SQLException, ServletException, IOException {

        int idProducto =
                obtenerId(request, "idProducto");

        validarEstado(estado);

        Producto producto =
                productoDAO.buscarPorId(idProducto);

        if (producto == null) {

            throw new IllegalArgumentException(
                    "El producto no existe.");
        }

        if (productoDAO.cambiarEstado(
                idProducto, estado)) {

            redireccionar(
                    request,
                    response,
                    "estadoActualizado");

        } else {

            mostrarError(
                    request,
                    response,
                    "No fue posible cambiar el estado.");
        }
    }

    private Producto obtenerDatosProducto(
            HttpServletRequest request) {

        Producto producto = new Producto();

        producto.setIdCategoria(
                obtenerId(request, "idCategoria"));

        producto.setCodigo(
                obtenerParametro(request, "codigo"));

        producto.setNombre(
                obtenerParametro(request, "nombre"));

        producto.setDescripcion(
                obtenerParametroOpcional(
                        request, "descripcion"));

        producto.setPresentacion(
                obtenerParametroOpcional(
                        request, "presentacion"));

        producto.setPrecio(
                obtenerDecimal(request, "precio", true));

        producto.setCosto(
                obtenerDecimal(request, "costo", false));

        producto.setImagen(
                obtenerParametroOpcional(
                        request, "imagen"));

        producto.setMaxToppings(
                obtenerEntero(request, "maxToppings", 0));

        String estado =
                obtenerParametro(request, "estado");

        producto.setEstado(
                estado.isBlank()
                        ? "Disponible"
                        : estado);

        return producto;
    }

    private void validarProducto(Producto producto)
            throws SQLException {

        if (producto.getIdCategoria() <= 0) {

            throw new IllegalArgumentException(
                    "Selecciona una categoría válida.");
        }

        if (productoDAO.buscarCategoriaPorId(
                producto.getIdCategoria()) == null) {

            throw new IllegalArgumentException(
                    "La categoría seleccionada no existe.");
        }

        if (producto.getCodigo() == null ||
                producto.getCodigo().isBlank() ||
                producto.getCodigo().length() > 20) {

            throw new IllegalArgumentException(
                    "El código debe contener entre 1 y 20 caracteres.");
        }

        if (producto.getNombre() == null ||
                producto.getNombre().isBlank() ||
                producto.getNombre().length() > 150) {

            throw new IllegalArgumentException(
                    "Ingresa un nombre de producto válido.");
        }

        validarLongitud(
                producto.getDescripcion(),
                500,
                "Descripción");

        validarLongitud(
                producto.getPresentacion(),
                100,
                "Presentación");

        validarLongitud(
                producto.getImagen(),
                255,
                "Imagen");

        if (producto.getPrecio() == null ||
                producto.getPrecio().signum() <= 0) {

            throw new IllegalArgumentException(
                    "El precio debe ser mayor que cero.");
        }

        validarImporte(
                producto.getPrecio(),
                "Precio");

        if (producto.getCosto() != null) {

            validarImporte(
                    producto.getCosto(),
                    "Costo");
        }

        if (producto.getMaxToppings() < 0) {

            throw new IllegalArgumentException(
                    "La cantidad de toppings no puede ser negativa.");
        }

        validarEstado(producto.getEstado());
    }

    private void validarImporte(
            BigDecimal importe,
            String campo) {

        if (importe.signum() < 0 ||
                importe.stripTrailingZeros().scale() > 2 ||
                importe.compareTo(
                        new BigDecimal("9999999999.99")) > 0) {

            throw new IllegalArgumentException(
                    campo + " no válido.");
        }
    }

    private void validarLongitud(
            String valor,
            int maximo,
            String campo) {

        if (valor != null &&
                valor.length() > maximo) {

            throw new IllegalArgumentException(
                    campo + " supera el límite permitido.");
        }
    }

    private void validarEstado(String estado) {

        if (estado == null ||
                !ESTADOS.contains(estado)) {

            throw new IllegalArgumentException(
                    "Estado de producto no válido.");
        }
    }

    private long contarEstado(
            List<Producto> productos,
            String estado) {

        return productos.stream()
                .filter(producto ->
                        estado.equals(producto.getEstado()))
                .count();
    }

    private boolean verificarAdministrador(
            HttpServletRequest request,
            HttpServletResponse response)
            throws IOException {

        HttpSession sesion =
                request.getSession(false);

        if (sesion == null ||
                sesion.getAttribute("usuario") == null) {

            response.sendRedirect(
                    request.getContextPath() + "/login");

            return false;
        }

        if (!"ADMINISTRADOR".equals(
                sesion.getAttribute("rol"))) {

            response.sendError(
                    HttpServletResponse.SC_FORBIDDEN,
                    "No tienes permisos para realizar esta operación.");

            return false;
        }

        return true;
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

    private String obtenerParametroOpcional(
            HttpServletRequest request,
            String nombre) {

        String valor =
                obtenerParametro(request, nombre);

        return valor.isBlank()
                ? null
                : valor;
    }

    private int convertirId(String valor) {

        try {

            int id = Integer.parseInt(valor);

            if (id <= 0) {

                throw new NumberFormatException();
            }

            return id;

        } catch (NumberFormatException e) {

            throw new IllegalArgumentException(
                    "Identificador no válido.");
        }
    }

    private int obtenerId(
            HttpServletRequest request,
            String nombre) {

        return convertirId(
                obtenerParametro(request, nombre));
    }

    private int obtenerEntero(
            HttpServletRequest request,
            String nombre,
            int valorPredeterminado) {

        String valor =
                obtenerParametro(request, nombre);

        if (valor.isBlank()) {

            return valorPredeterminado;
        }

        try {

            return Integer.parseInt(valor);

        } catch (NumberFormatException e) {

            throw new IllegalArgumentException(
                    "Valor numérico no válido: " + nombre);
        }
    }

    private BigDecimal obtenerDecimal(
            HttpServletRequest request,
            String nombre,
            boolean obligatorio) {

        String valor =
                obtenerParametro(request, nombre);

        if (valor.isBlank()) {

            if (obligatorio) {

                throw new IllegalArgumentException(
                        "El campo " + nombre + " es obligatorio.");
            }

            return null;
        }

        try {

            return new BigDecimal(valor);

        } catch (NumberFormatException e) {

            throw new IllegalArgumentException(
                    "Importe no válido: " + nombre);
        }
    }

    private void escribirJson(
            HttpServletResponse response,
            Object datos)
            throws IOException {

        response.setContentType(
                "application/json;charset=UTF-8");

        com.google.gson.Gson gson =
                new com.google.gson.GsonBuilder()
                        .serializeNulls()
                        .create();

        response.getWriter()
                .write(gson.toJson(datos));
    }

    private void redireccionar(
            HttpServletRequest request,
            HttpServletResponse response,
            String mensaje)
            throws IOException {

        response.sendRedirect(
                request.getContextPath()
                + "/productos?accion=administrar&mensaje="
                + mensaje);
    }

    private void mostrarError(
            HttpServletRequest request,
            HttpServletResponse response,
            String mensaje)
            throws ServletException, IOException {

        request.setAttribute("error", mensaje);

        try {

            administrar(request, response);

        } catch (SQLException e) {

            LOGGER.log(
                    Level.SEVERE,
                    "Error al cargar productos",
                    e);

            response.sendError(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "No fue posible cargar el módulo de productos.");
        }
    }

    @Override
    public String getServletInfo() {

        return "Controlador de productos de Dulce Placer";
    }
}