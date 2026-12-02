package controlador;

import dao.PedidoDAO;
import modelo.Pedido;
import modelo.DetallePedido;
import modelo.DetallePedidoOpcion;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/pedidos")
public class PedidoServlet extends HttpServlet {

    private static final Logger LOGGER =
            Logger.getLogger(PedidoServlet.class.getName());

    private static final Set<String> ESTADOS = Set.of(
            "Pendiente",
            "Confirmado",
            "En preparación",
            "Listo",
            "En camino",
            "Entregado",
            "Cancelado"
    );

    private static final Set<String> METODOS_PAGO = Set.of(
            "Efectivo",
            "Transferencia",
            "Tarjeta"
    );

    private static final Set<String> TIPOS_ENTREGA = Set.of(
            "Domicilio",
            "Recoger"
    );

    private final PedidoDAO pedidoDAO = new PedidoDAO();

    private final Gson gson = new GsonBuilder()
            .serializeNulls()
            .registerTypeAdapter(
                    LocalDateTime.class,
                    (com.google.gson.JsonSerializer<LocalDateTime>)
                            (fecha, tipo, contexto) ->
                                    new com.google.gson.JsonPrimitive(
                                            fecha.toString()))
            .create();

    private static class SolicitudPedido {

        Integer idCliente;
        String tipoEntrega;
        String telefono;
        String direccion;
        String referencias;
        String metodoPago;
        String observaciones;
        List<SolicitudDetalle> productos;
    }

    private static class SolicitudDetalle {

        int idProducto;
        int cantidad;
        String observaciones;
        List<SolicitudOpcion> opciones;
    }

    private static class SolicitudOpcion {

        int idOpcion;
        int cantidad;
    }

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        configurarRespuesta(request, response);

        HttpSession sesion = obtenerSesion(request, response);

        if (sesion == null) {
            return;
        }

        String accion = obtenerParametro(request, "accion");

        try {

            switch (accion) {

                case "detalle":
                    mostrarDetalle(request, response, sesion);
                    break;

                case "seguimiento":
                    mostrarSeguimiento(request, response, sesion);
                    break;

                case "misPedidos":
                    mostrarMisPedidos(request, response, sesion);
                    break;

                case "activos":
                    if (verificarPersonal(sesion, response)) {
                        mostrarActivos(request, response);
                    }
                    break;

                case "buscar":
                case "listar":
                case "administrar":
                case "":
                    if (esPersonal(sesion)) {
                        administrar(request, response);
                    } else {
                        mostrarMisPedidos(request, response, sesion);
                    }
                    break;

                default:
                    response.sendError(
                            HttpServletResponse.SC_BAD_REQUEST,
                            "Acción no válida.");
                    break;
            }

        } catch (IllegalArgumentException e) {

            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    e.getMessage());

        } catch (SQLException e) {

            LOGGER.log(
                    Level.SEVERE,
                    "Error al consultar pedidos",
                    e);

            response.sendError(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "No fue posible consultar los pedidos.");
        }
    }

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        configurarRespuesta(request, response);

        HttpSession sesion = obtenerSesion(request, response);

        if (sesion == null) {
            return;
        }

        String accion = obtenerParametro(request, "accion");

        try {

            switch (accion) {

                case "registrar":
                    registrarPedido(request, response, sesion);
                    break;

                case "cancelar":
                    if (verificarPersonal(sesion, response)) {
                        cancelarPedido(request, response);
                    }
                    break;

                case "cambiarEstado":
                    if (verificarPersonal(sesion, response)) {
                        cambiarEstado(request, response);
                    }
                    break;

                case "avanzarEstado":
                    if (verificarPersonal(sesion, response)) {
                        avanzarEstado(request, response);
                    }
                    break;

                case "asignarVendedor":
                    if (verificarPersonal(sesion, response)) {
                        asignarVendedor(request, response, sesion);
                    }
                    break;

                case "actualizarPago":
                    if (verificarPersonal(sesion, response)) {
                        actualizarPago(request, response);
                    }
                    break;

                default:
                    escribirError(
                            response,
                            HttpServletResponse.SC_BAD_REQUEST,
                            "Acción no válida.");
                    break;
            }

        } catch (IllegalArgumentException | JsonParseException e) {

            escribirError(
                    response,
                    HttpServletResponse.SC_BAD_REQUEST,
                    "Los datos proporcionados no son válidos.");

        } catch (IllegalStateException e) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    e.getMessage());

        } catch (SQLException e) {

            LOGGER.log(
                    Level.SEVERE,
                    "Error al gestionar pedidos",
                    e);

            escribirError(
                    response,
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "No fue posible completar la operación.");
        }
    }

    private void registrarPedido(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpSession sesion)
            throws IOException, SQLException {

        SolicitudPedido solicitud;

        String contenido = request.getContentType();

        if (contenido != null &&
                contenido.startsWith("application/json")) {

            solicitud = gson.fromJson(
                    request.getReader(),
                    SolicitudPedido.class);

        } else {

            String datos = request.getParameter("datosPedido");

            if (datos == null || datos.isBlank()) {

                throw new IllegalArgumentException(
                        "No se recibieron los datos del pedido.");
            }

            solicitud = gson.fromJson(
                    datos,
                    SolicitudPedido.class);
        }

        validarSolicitud(solicitud);

        Pedido pedido = new Pedido();

        int idUsuario = obtenerIdUsuario(sesion);

        if (esPersonal(sesion)) {

            if (solicitud.idCliente == null ||
                    solicitud.idCliente <= 0) {

                throw new IllegalArgumentException(
                        "Selecciona un cliente válido.");
            }

            pedido.setIdCliente(solicitud.idCliente);

            if ("VENDEDOR".equals(sesion.getAttribute("rol"))) {

                pedido.setIdVendedor(idUsuario);

            } else {

                pedido.setIdVendedor(null);
            }

        } else {

            pedido.setIdCliente(idUsuario);
            pedido.setIdVendedor(null);
        }

        pedido.setTipoEntrega(
                normalizar(solicitud.tipoEntrega));

        pedido.setTelefono(
                normalizar(solicitud.telefono));

        pedido.setDireccion(
                normalizar(solicitud.direccion));

        pedido.setReferencias(
                normalizar(solicitud.referencias));

        pedido.setMetodoPago(
                normalizar(solicitud.metodoPago));

        pedido.setObservaciones(
                normalizar(solicitud.observaciones));

        pedido.setEstado("Pendiente");

        pedido.setEstadoPago("Pendiente");

        pedido.setDescuento(BigDecimal.ZERO);

        pedido.setCostoEnvio(
                calcularCostoEnvio(pedido));

        List<DetallePedido> detalles =
                new ArrayList<>();

        Map<Integer, List<DetallePedidoOpcion>> opciones =
                new HashMap<>();

        for (int i = 0; i < solicitud.productos.size(); i++) {

            SolicitudDetalle producto =
                    solicitud.productos.get(i);

            DetallePedido detalle =
                    new DetallePedido();

            detalle.setIdProducto(
                    producto.idProducto);

            detalle.setCantidad(
                    producto.cantidad);

            detalle.setObservaciones(
                    normalizar(producto.observaciones));

            detalles.add(detalle);

            List<DetallePedidoOpcion> listaOpciones =
                    new ArrayList<>();

            if (producto.opciones != null) {

                for (SolicitudOpcion opcion :
                        producto.opciones) {

                    DetallePedidoOpcion detalleOpcion =
                            new DetallePedidoOpcion();

                    detalleOpcion.setIdOpcion(
                            opcion.idOpcion);

                    detalleOpcion.setCantidad(
                            opcion.cantidad);

                    listaOpciones.add(detalleOpcion);
                }
            }

            opciones.put(i, listaOpciones);
        }

        boolean registrado = pedidoDAO.registrar(
                pedido,
                detalles,
                opciones);

        if (!registrado) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    "No fue posible registrar el pedido.");

            return;
        }

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put("exito", true);

        resultado.put(
                "mensaje",
                "Pedido registrado correctamente.");

        resultado.put(
                "idPedido",
                pedido.getIdPedido());

        resultado.put(
                "folio",
                pedido.getFolio());

        resultado.put(
                "subtotal",
                pedido.getSubtotal());

        resultado.put(
                "costoEnvio",
                pedido.getCostoEnvio());

        resultado.put(
                "total",
                pedido.getTotal());

        resultado.put(
                "estado",
                pedido.getEstado());

        resultado.put(
                "seguimiento",
                request.getContextPath()
                        + "/pedidos?accion=seguimiento&folio="
                        + pedido.getFolio());

        response.setStatus(
                HttpServletResponse.SC_CREATED);

        escribirJson(response, resultado);
    }

    private void validarSolicitud(
            SolicitudPedido solicitud) {

        if (solicitud == null) {

            throw new IllegalArgumentException(
                    "Pedido no válido.");
        }

        if (!TIPOS_ENTREGA.contains(
                normalizar(solicitud.tipoEntrega))) {

            throw new IllegalArgumentException(
                    "Tipo de entrega no válido.");
        }

        if (!METODOS_PAGO.contains(
                normalizar(solicitud.metodoPago))) {

            throw new IllegalArgumentException(
                    "Método de pago no válido.");
        }

        if (!normalizar(solicitud.telefono)
                .matches("[0-9]{10}")) {

            throw new IllegalArgumentException(
                    "Teléfono no válido.");
        }

        if ("Domicilio".equals(solicitud.tipoEntrega) &&
                normalizar(solicitud.direccion).isBlank()) {

            throw new IllegalArgumentException(
                    "Ingresa la dirección de entrega.");
        }

        validarLongitud(
                solicitud.direccion,
                250,
                "Dirección");

        validarLongitud(
                solicitud.referencias,
                300,
                "Referencias");

        validarLongitud(
                solicitud.observaciones,
                500,
                "Observaciones");

        if (solicitud.productos == null ||
                solicitud.productos.isEmpty() ||
                solicitud.productos.size() > 100) {

            throw new IllegalArgumentException(
                    "Cantidad de productos no válida.");
        }

        for (SolicitudDetalle producto :
                solicitud.productos) {

            if (producto == null ||
                    producto.idProducto <= 0 ||
                    producto.cantidad <= 0 ||
                    producto.cantidad > 100) {

                throw new IllegalArgumentException(
                        "Producto o cantidad no válida.");
            }

            validarLongitud(
                    producto.observaciones,
                    500,
                    "Observaciones del producto");

            if (producto.opciones != null) {

                if (producto.opciones.size() > 30) {

                    throw new IllegalArgumentException(
                            "Demasiadas opciones.");
                }

                for (SolicitudOpcion opcion :
                        producto.opciones) {

                    if (opcion == null ||
                            opcion.idOpcion <= 0 ||
                            opcion.cantidad <= 0 ||
                            opcion.cantidad > 30) {

                        throw new IllegalArgumentException(
                                "Opción no válida.");
                    }
                }
            }
        }
    }

    private BigDecimal calcularCostoEnvio(
            Pedido pedido) {

        if (pedido.esParaRecoger()) {

            return BigDecimal.ZERO;
        }

        String tarifa =
                System.getenv("DULCE_COSTO_ENVIO");

        if (tarifa == null || tarifa.isBlank()) {

            throw new IllegalStateException(
                    "La tarifa de envío todavía no está configurada.");
        }

        BigDecimal costo;

        try {

            costo = new BigDecimal(tarifa);

        } catch (NumberFormatException e) {

            throw new IllegalStateException(
                    "La tarifa de envío no es válida.");
        }

        if (costo.signum() < 0 ||
                costo.stripTrailingZeros().scale() > 2 ||
                costo.compareTo(
                        new BigDecimal("999999.99")) > 0) {

            throw new IllegalStateException(
                    "La tarifa de envío no es válida.");
        }

        return costo;
    }

    private void administrar(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, ServletException, IOException {

        String estado =
                obtenerParametro(request, "estado");

        String buscar =
                obtenerParametro(request, "buscar");

        List<Pedido> pedidos;

        if (!buscar.isBlank()) {

            pedidos = pedidoDAO.buscar(buscar);

        } else if (!estado.isBlank()) {

            validarEstado(estado);

            pedidos = pedidoDAO.listarPorEstado(estado);

        } else {

            pedidos = pedidoDAO.listar();
        }

        if (!estado.isBlank() && !buscar.isBlank()) {

            validarEstado(estado);

            pedidos = pedidos.stream()
                    .filter(pedido ->
                            estado.equals(pedido.getEstado()))
                    .toList();
        }

        request.setAttribute(
                "pedidos",
                pedidos);

        request.setAttribute(
                "totalPedidos",
                pedidoDAO.contarPedidos());

        request.setAttribute(
                "pedidosHoy",
                pedidoDAO.contarPedidosHoy());

        request.setAttribute(
                "totalPedidosHoy",
                pedidoDAO.obtenerTotalPedidosHoy());

        request.setAttribute(
                "pedidosPendientes",
                pedidoDAO.contarPorEstado("Pendiente"));

        request.setAttribute(
                "pedidosConfirmados",
                pedidoDAO.contarPorEstado("Confirmado"));

        request.setAttribute(
                "pedidosPreparacion",
                pedidoDAO.contarPorEstado("En preparación"));

        request.setAttribute(
                "pedidosListos",
                pedidoDAO.contarPorEstado("Listo"));

        request.setAttribute(
                "pedidosEnCamino",
                pedidoDAO.contarPorEstado("En camino"));

        request.setAttribute(
                "pedidosEntregados",
                pedidoDAO.contarPorEstado("Entregado"));

        request.setAttribute(
                "pedidosCancelados",
                pedidoDAO.contarPorEstado("Cancelado"));

        request.setAttribute(
                "estadoSeleccionado",
                estado);

        request.setAttribute(
                "buscar",
                buscar);

        request.getRequestDispatcher("/pedidos.jsp")
                .forward(request, response);
    }

    private void mostrarActivos(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, ServletException, IOException {

        request.setAttribute(
                "pedidos",
                pedidoDAO.listarActivos());

        request.getRequestDispatcher("/vendedor.jsp")
                .forward(request, response);
    }

    private void mostrarMisPedidos(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpSession sesion)
            throws SQLException, ServletException, IOException {

        int idCliente = obtenerIdUsuario(sesion);

        List<Pedido> pedidos =
                pedidoDAO.listarPorCliente(idCliente);

        List<Map<String, Object>> resultado =
                new ArrayList<>();

        for (Pedido pedido : pedidos) {

            resultado.add(convertirPedido(pedido));
        }

        if ("json".equals(
                obtenerParametro(request, "formato"))) {

            escribirJson(response, resultado);

            return;
        }

        request.setAttribute(
                "pedidos",
                pedidos);

        request.getRequestDispatcher("/seguimiento.jsp")
                .forward(request, response);
    }

    private void mostrarDetalle(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpSession sesion)
            throws SQLException, IOException {

        int idPedido =
                obtenerId(request, "idPedido");

        Pedido pedido =
                pedidoDAO.buscarPorId(idPedido);

        if (pedido == null ||
                !puedeConsultar(pedido, sesion)) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Pedido no encontrado.");

            return;
        }

        escribirJson(
                response,
                construirDetallePedido(pedido));
    }

    private void mostrarSeguimiento(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpSession sesion)
            throws SQLException, ServletException, IOException {

        String folio =
                obtenerParametro(request, "folio");

        if (folio.isBlank() || folio.length() > 30) {

            throw new IllegalArgumentException(
                    "Folio no válido.");
        }

        Pedido pedido;

        if (esPersonal(sesion)) {

            pedido = pedidoDAO.buscarPorFolio(folio);

        } else {

            pedido = pedidoDAO.buscarPorFolioYCliente(
                    folio,
                    obtenerIdUsuario(sesion));
        }

        if (pedido == null) {

            response.sendError(
                    HttpServletResponse.SC_NOT_FOUND,
                    "Pedido no encontrado.");

            return;
        }

        if ("json".equals(
                obtenerParametro(request, "formato"))) {

            escribirJson(
                    response,
                    construirDetallePedido(pedido));

            return;
        }

        request.setAttribute(
                "pedido",
                convertirPedido(pedido));

        request.setAttribute(
                "detalles",
                construirDetalles(pedido.getIdPedido()));

        request.getRequestDispatcher("/seguimiento.jsp")
                .forward(request, response);
    }

    private Map<String, Object> convertirPedido(
            Pedido pedido) {

        Map<String, Object> datos =
                new LinkedHashMap<>();

        datos.put(
                "idPedido",
                pedido.getIdPedido());

        datos.put(
                "folio",
                pedido.getFolio());

        datos.put(
                "nombreCliente",
                pedido.getNombreCliente());

        datos.put(
                "tipoEntrega",
                pedido.getTipoEntrega());

        datos.put(
                "telefono",
                pedido.getTelefono());

        datos.put(
                "direccion",
                pedido.getDireccion());

        datos.put(
                "referencias",
                pedido.getReferencias());

        datos.put(
                "metodoPago",
                pedido.getMetodoPago());

        datos.put(
                "estadoPago",
                pedido.getEstadoPago());

        datos.put(
                "estado",
                pedido.getEstado());

        datos.put(
                "subtotal",
                pedido.getSubtotal());

        datos.put(
                "costoEnvio",
                pedido.getCostoEnvio());

        datos.put(
                "total",
                pedido.getTotal());

        datos.put(
                "observaciones",
                pedido.getObservaciones());

        datos.put(
                "motivoCancelacion",
                pedido.getMotivoCancelacion());

        datos.put(
                "fechaPedido",
                pedido.getFechaPedido());

        datos.put(
                "fechaEntrega",
                pedido.getFechaEntrega());

        datos.put(
                "fechaActualizacion",
                pedido.getFechaActualizacion());

        return datos;
    }

    private Map<String, Object> construirDetallePedido(
            Pedido pedido)
            throws SQLException {

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put(
                "pedido",
                convertirPedido(pedido));

        resultado.put(
                "productos",
                construirDetalles(pedido.getIdPedido()));

        return resultado;
    }

    private List<Map<String, Object>> construirDetalles(
            int idPedido)
            throws SQLException {

        List<Map<String, Object>> resultado =
                new ArrayList<>();

        List<DetallePedido> detalles =
                pedidoDAO.listarDetalles(idPedido);

        for (DetallePedido detalle : detalles) {

            Map<String, Object> fila =
                    new LinkedHashMap<>();

            fila.put(
                    "idDetallePedido",
                    detalle.getIdDetallePedido());

            fila.put(
                    "idProducto",
                    detalle.getIdProducto());

            fila.put(
                    "nombre",
                    detalle.getProducto() == null
                            ? null
                            : detalle.getProducto().getNombre());

            fila.put(
                    "cantidad",
                    detalle.getCantidad());

            fila.put(
                    "precioUnitario",
                    detalle.getPrecioUnitario());

            fila.put(
                    "subtotal",
                    detalle.getSubtotal());

            fila.put(
                    "observaciones",
                    detalle.getObservaciones());

            List<Map<String, Object>> opciones =
                    new ArrayList<>();

            for (DetallePedidoOpcion opcion :
                    pedidoDAO.listarOpcionesDetalle(
                            detalle.getIdDetallePedido())) {

                Map<String, Object> datosOpcion =
                        new LinkedHashMap<>();

                datosOpcion.put(
                        "idOpcion",
                        opcion.getIdOpcion());

                datosOpcion.put(
                        "cantidad",
                        opcion.getCantidad());

                datosOpcion.put(
                        "precioExtra",
                        opcion.getPrecioExtra());

                if (opcion.getOpcion() != null) {

                    datosOpcion.put(
                            "nombre",
                            opcion.getOpcion().getNombre());

                    datosOpcion.put(
                            "tipo",
                            opcion.getOpcion().getTipo());
                }

                opciones.add(datosOpcion);
            }

            fila.put("opciones", opciones);

            resultado.add(fila);
        }

        return resultado;
    }

    private void cambiarEstado(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        int idPedido =
                obtenerId(request, "idPedido");

        String estado =
                obtenerParametro(request, "estado");

        validarEstado(estado);

        if ("Cancelado".equals(estado)) {

            throw new IllegalStateException(
                    "Utiliza la operación de cancelación.");
        }

        if ("En preparación".equals(estado)) {

            throw new IllegalStateException(
                    "Esta operación requiere el módulo de inventario.");
        }

        if ("Entregado".equals(estado)) {

            throw new IllegalStateException(
                    "Esta operación requiere el módulo de ventas.");
        }

        boolean actualizado =
                pedidoDAO.actualizarEstado(
                        idPedido,
                        estado);

        responderOperacion(
                response,
                actualizado,
                "Estado actualizado correctamente.",
                "No se permite el cambio de estado.");
    }

    private void avanzarEstado(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        int idPedido =
                obtenerId(request, "idPedido");

        Pedido pedido =
                pedidoDAO.buscarPorId(idPedido);

        if (pedido == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Pedido no encontrado.");

            return;
        }

        String siguiente =
                pedido.getSiguienteEstado();

        if (siguiente == null) {

            throw new IllegalStateException(
                    "El pedido no tiene un estado siguiente.");
        }

        if ("Cancelado".equals(siguiente)) {

            throw new IllegalStateException(
                    "Utiliza la operación de cancelación.");
        }

        if ("En preparación".equals(siguiente)) {

            throw new IllegalStateException(
                    "Se requiere registrar la salida de inventario.");
        }

        if ("Entregado".equals(siguiente)) {

            throw new IllegalStateException(
                    "Se requiere registrar la venta.");
        }

        boolean actualizado =
                pedidoDAO.actualizarEstado(
                        idPedido,
                        siguiente);

        responderOperacion(
                response,
                actualizado,
                "El pedido avanzó correctamente.",
                "No fue posible avanzar el pedido.");
    }

    private void cancelarPedido(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        int idPedido =
                obtenerId(request, "idPedido");

        String motivo =
                obtenerParametro(request, "motivo");

        if (motivo.isBlank() ||
                motivo.length() > 500) {

            throw new IllegalArgumentException(
                    "Ingresa un motivo de cancelación válido.");
        }

        boolean cancelado =
                pedidoDAO.cancelar(
                        idPedido,
                        motivo);

        responderOperacion(
                response,
                cancelado,
                "Pedido cancelado correctamente.",
                "El pedido no puede cancelarse en su estado actual.");
    }

    private void asignarVendedor(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpSession sesion)
            throws SQLException, IOException {

        int idPedido =
                obtenerId(request, "idPedido");

        int idVendedor;

        if ("ADMINISTRADOR".equals(
                sesion.getAttribute("rol"))) {

            idVendedor =
                    obtenerId(request, "idVendedor");

        } else {

            idVendedor =
                    obtenerIdUsuario(sesion);
        }

        boolean asignado =
                pedidoDAO.asignarVendedor(
                        idPedido,
                        idVendedor);

        responderOperacion(
                response,
                asignado,
                "Vendedor asignado correctamente.",
                "No fue posible asignar al vendedor.");
    }

    private void actualizarPago(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        int idPedido =
                obtenerId(request, "idPedido");

        String estadoPago =
                obtenerParametro(request, "estadoPago");

        if (!"Por verificar".equals(estadoPago) &&
                !"Pagado".equals(estadoPago)) {

            throw new IllegalArgumentException(
                    "Estado de pago no válido.");
        }

        boolean actualizado =
                pedidoDAO.actualizarEstadoPago(
                        idPedido,
                        estadoPago);

        responderOperacion(
                response,
                actualizado,
                "Estado de pago actualizado correctamente.",
                "No fue posible actualizar el pago.");
    }

    private boolean puedeConsultar(
            Pedido pedido,
            HttpSession sesion) {

        if (esPersonal(sesion)) {

            return true;
        }

        return pedido.getIdCliente() != null &&
                pedido.getIdCliente() ==
                        obtenerIdUsuario(sesion);
    }

    private HttpSession obtenerSesion(
            HttpServletRequest request,
            HttpServletResponse response)
            throws IOException {

        HttpSession sesion =
                request.getSession(false);

        if (sesion == null ||
                sesion.getAttribute("usuario") == null ||
                !(sesion.getAttribute("idUsuario")
                        instanceof Number)) {

            if ("POST".equals(request.getMethod())) {

                escribirError(
                        response,
                        HttpServletResponse.SC_UNAUTHORIZED,
                        "Debes iniciar sesión.");

            } else {

                response.sendRedirect(
                        request.getContextPath() + "/login");
            }

            return null;
        }

        Object rol = sesion.getAttribute("rol");

        if (!"ADMINISTRADOR".equals(rol) &&
                !"VENDEDOR".equals(rol) &&
                !"CLIENTE".equals(rol)) {

            response.sendError(
                    HttpServletResponse.SC_FORBIDDEN);

            return null;
        }

        return sesion;
    }

    private boolean esPersonal(HttpSession sesion) {

        Object rol = sesion.getAttribute("rol");

        return "ADMINISTRADOR".equals(rol) ||
                "VENDEDOR".equals(rol);
    }

    private boolean verificarPersonal(
            HttpSession sesion,
            HttpServletResponse response)
            throws IOException {

        if (!esPersonal(sesion)) {

            escribirError(
                    response,
                    HttpServletResponse.SC_FORBIDDEN,
                    "No tienes permisos para realizar esta operación.");

            return false;
        }

        return true;
    }

    private int obtenerIdUsuario(HttpSession sesion) {

        Object valor =
                sesion.getAttribute("idUsuario");

        if (!(valor instanceof Number)) {

            throw new IllegalStateException(
                    "Sesión no válida.");
        }

        int id = ((Number) valor).intValue();

        if (id <= 0) {

            throw new IllegalStateException(
                    "Usuario no válido.");
        }

        return id;
    }

    private void validarEstado(String estado) {

        if (!ESTADOS.contains(estado)) {

            throw new IllegalArgumentException(
                    "Estado de pedido no válido.");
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

    private String normalizar(String valor) {

        return valor == null
                ? ""
                : valor.trim();
    }

    private String obtenerParametro(
            HttpServletRequest request,
            String nombre) {

        return normalizar(
                request.getParameter(nombre));
    }

    private int obtenerId(
            HttpServletRequest request,
            String nombre) {

        try {

            int id = Integer.parseInt(
                    obtenerParametro(request, nombre));

            if (id <= 0) {

                throw new NumberFormatException();
            }

            return id;

        } catch (NumberFormatException e) {

            throw new IllegalArgumentException(
                    "Identificador no válido: " + nombre);
        }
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

        resultado.put("mensaje", mensajeExito);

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

        return "Controlador de pedidos de Dulce Placer";
    }
}