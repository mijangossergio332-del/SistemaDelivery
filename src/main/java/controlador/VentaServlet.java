package controlador;

import dao.VentaDAO;
import modelo.Venta;
import modelo.DetalleVenta;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/ventas")
public class VentaServlet extends HttpServlet {

    private static final Logger LOGGER =
            Logger.getLogger(VentaServlet.class.getName());

    private static final Set<String> ESTADOS =
            Set.of(
                    "Pendiente",
                    "Pagado",
                    "Cancelado"
            );

    private static final Set<String> CANALES =
            Set.of(
                    "Establecimiento",
                    "En línea"
            );

    private static final Set<String> METODOS_PAGO =
            Set.of(
                    "Efectivo",
                    "Transferencia",
                    "Tarjeta"
            );

    private final VentaDAO ventaDAO =
            new VentaDAO();

    private final Gson gson = new GsonBuilder()
            .serializeNulls()
            .registerTypeAdapter(
                    LocalDateTime.class,
                    (JsonSerializer<LocalDateTime>)
                            (fecha, tipo, contexto) ->
                                    new JsonPrimitive(fecha.toString()))
            .registerTypeAdapter(
                    LocalDate.class,
                    (JsonSerializer<LocalDate>)
                            (fecha, tipo, contexto) ->
                                    new JsonPrimitive(fecha.toString()))
            .create();

    private static class SolicitudVenta {

        Integer idCliente;
        String metodoPago;
        String estado;
        BigDecimal descuento;
        BigDecimal impuestos;
        String observaciones;
        List<SolicitudDetalle> productos;
    }

    private static class SolicitudDetalle {

        int idProducto;
        int cantidad;
    }

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        configurarRespuesta(request, response);

        HttpSession sesion =
                obtenerSesion(request, response);

        if (sesion == null) {
            return;
        }

        String accion =
                obtenerParametro(request, "accion");

        try {

            switch (accion) {

                case "detalle":
                    mostrarDetalle(request, response);
                    break;

                case "folio":
                    buscarPorFolio(request, response);
                    break;

                case "pedido":
                    buscarPorPedido(request, response);
                    break;

                case "listar":
                case "buscar":
                case "periodo":
                case "estado":
                case "canal":
                case "metodoPago":

                    escribirJson(
                            response,
                            convertirVentas(
                                    obtenerVentas(request)));

                    break;

                case "hoy":

                    escribirJson(
                            response,
                            convertirVentas(
                                    ventaDAO.listarHoy()));

                    break;

                case "pendientes":

                    escribirJson(
                            response,
                            convertirVentas(
                                    ventaDAO.listarPendientes()));

                    break;

                case "pagadas":

                    escribirJson(
                            response,
                            convertirVentas(
                                    ventaDAO.listarPagadas()));

                    break;

                case "canceladas":

                    escribirJson(
                            response,
                            convertirVentas(
                                    ventaDAO.listarCanceladas()));

                    break;

                case "cliente":

                    escribirJson(
                            response,
                            convertirVentas(
                                    ventaDAO.listarPorCliente(
                                            obtenerId(
                                                    request,
                                                    "idCliente"))));

                    break;

                case "usuario":

                    if (verificarAdministrador(sesion, response)) {

                        escribirJson(
                                response,
                                convertirVentas(
                                        ventaDAO.listarPorUsuario(
                                                obtenerId(
                                                        request,
                                                        "idUsuario"))));
                    }

                    break;

                case "misVentas":

                    escribirJson(
                            response,
                            convertirVentas(
                                    ventaDAO.listarPorUsuario(
                                            obtenerIdUsuario(sesion))));

                    break;

                case "resumen":

                    escribirJson(
                            response,
                            obtenerResumen());

                    break;

                case "resumenPeriodo":

                    mostrarResumenPeriodo(request, response);

                    break;

                case "ventasPorCanal":

                    LocalDate[] periodoCanal =
                            obtenerPeriodo(request);

                    escribirJson(
                            response,
                            ventaDAO.obtenerVentasPorCanal(
                                    periodoCanal[0],
                                    periodoCanal[1]));

                    break;

                case "ventasPorPago":

                    LocalDate[] periodoPago =
                            obtenerPeriodo(request);

                    escribirJson(
                            response,
                            ventaDAO.obtenerVentasPorPago(
                                    periodoPago[0],
                                    periodoPago[1]));

                    break;

                case "productosVendidos":

                    mostrarProductosVendidos(request, response);

                    break;

                case "ventasDiarias":

                    LocalDate[] periodoDiario =
                            obtenerPeriodo(request);

                    escribirJson(
                            response,
                            ventaDAO.obtenerVentasDiarias(
                                    periodoDiario[0],
                                    periodoDiario[1]));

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

        } catch (SQLException e) {

            LOGGER.log(
                    Level.SEVERE,
                    "Error al consultar ventas",
                    e);

            escribirError(
                    response,
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "No fue posible consultar las ventas.");
        }
    }

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        configurarRespuesta(request, response);

        HttpSession sesion =
                obtenerSesion(request, response);

        if (sesion == null) {
            return;
        }

        String accion =
                obtenerParametro(request, "accion");

        try {

            switch (accion) {

                case "registrar":

                    registrarVenta(
                            request,
                            response,
                            sesion);

                    break;

                case "registrarDesdePedido":

                    registrarDesdePedido(
                            request,
                            response,
                            sesion);

                    break;

                case "registrarPago":

                    registrarPago(
                            request,
                            response,
                            sesion);

                    break;

                case "cancelar":

                    if (verificarAdministrador(sesion, response)) {

                        cancelarVenta(
                                request,
                                response,
                                sesion);
                    }

                    break;

                default:

                    escribirError(
                            response,
                            HttpServletResponse.SC_BAD_REQUEST,
                            "Acción no válida.");

                    break;
            }

        } catch (JsonParseException e) {

            escribirError(
                    response,
                    HttpServletResponse.SC_BAD_REQUEST,
                    "El formato de los datos no es válido.");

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

    private void registrarVenta(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpSession sesion)
            throws SQLException, IOException {

        SolicitudVenta solicitud;

        String contenido =
                request.getContentType();

        if (contenido != null &&
                contenido.toLowerCase(Locale.ROOT)
                        .startsWith("application/json")) {

            solicitud = gson.fromJson(
                    request.getReader(),
                    SolicitudVenta.class);

        } else {

            String datos =
                    request.getParameter("datosVenta");

            if (datos == null || datos.isBlank()) {

                throw new IllegalArgumentException(
                        "No se recibieron los datos de la venta.");
            }

            solicitud = gson.fromJson(
                    datos,
                    SolicitudVenta.class);
        }

        validarSolicitud(solicitud);

        Venta venta = new Venta();

        venta.setIdPedido(null);

        venta.setIdCliente(
                solicitud.idCliente);

        venta.setIdUsuario(
                obtenerIdUsuario(sesion));

        venta.setCanal(
                "Establecimiento");

        venta.setMetodoPago(
                normalizar(solicitud.metodoPago));

        venta.setEstado(
                normalizar(solicitud.estado));

        BigDecimal descuento =
                solicitud.descuento == null
                        ? BigDecimal.ZERO
                        : solicitud.descuento;

        BigDecimal impuestos =
                solicitud.impuestos == null
                        ? BigDecimal.ZERO
                        : solicitud.impuestos;

        if ((descuento.signum() > 0 ||
                impuestos.signum() > 0) &&
                !verificarAdministrador(sesion, response)) {

            return;
        }

        venta.setDescuento(descuento);

        venta.setImpuestos(impuestos);

        venta.setCostoEnvio(
                BigDecimal.ZERO);

        venta.setObservaciones(
                normalizar(solicitud.observaciones));

        List<DetalleVenta> detalles =
                new ArrayList<>();

        for (SolicitudDetalle producto :
                solicitud.productos) {

            DetalleVenta detalle =
                    new DetalleVenta();

            detalle.setIdProducto(
                    producto.idProducto);

            detalle.setCantidad(
                    producto.cantidad);

            detalles.add(detalle);
        }

        venta.setDetalles(detalles);

        boolean registrado =
                ventaDAO.registrar(venta);

        if (!registrado) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    "No fue posible registrar la venta.");

            return;
        }

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put("exito", true);

        resultado.put(
                "mensaje",
                "Venta registrada correctamente.");

        resultado.put(
                "idVenta",
                venta.getIdVenta());

        resultado.put(
                "folio",
                venta.getFolio());

        resultado.put(
                "subtotal",
                venta.getSubtotal());

        resultado.put(
                "descuento",
                venta.getDescuento());

        resultado.put(
                "impuestos",
                venta.getImpuestos());

        resultado.put(
                "total",
                venta.getTotal());

        resultado.put(
                "costoVenta",
                venta.getCostoVenta());

        resultado.put(
                "estado",
                venta.getEstado());

        response.setStatus(
                HttpServletResponse.SC_CREATED);

        escribirJson(response, resultado);
    }

    private void validarSolicitud(
            SolicitudVenta solicitud) {

        if (solicitud == null) {

            throw new IllegalArgumentException(
                    "Los datos de la venta no son válidos.");
        }

        if (solicitud.idCliente != null &&
                solicitud.idCliente <= 0) {

            throw new IllegalArgumentException(
                    "El cliente no es válido.");
        }

        if (!METODOS_PAGO.contains(
                normalizar(solicitud.metodoPago))) {

            throw new IllegalArgumentException(
                    "Método de pago no válido.");
        }

        if (!Set.of(
                "Pendiente",
                "Pagado").contains(
                        normalizar(solicitud.estado))) {

            throw new IllegalArgumentException(
                    "Estado de venta no válido.");
        }

        validarImporte(
                solicitud.descuento,
                "Descuento");

        validarImporte(
                solicitud.impuestos,
                "Impuestos");

        if (solicitud.observaciones != null &&
                solicitud.observaciones.length() > 500) {

            throw new IllegalArgumentException(
                    "Las observaciones superan los 500 caracteres.");
        }

        if (solicitud.productos == null ||
                solicitud.productos.isEmpty() ||
                solicitud.productos.size() > 100) {

            throw new IllegalArgumentException(
                    "Debes agregar entre 1 y 100 productos.");
        }

        for (SolicitudDetalle producto :
                solicitud.productos) {

            if (producto == null ||
                    producto.idProducto <= 0 ||
                    producto.cantidad <= 0 ||
                    producto.cantidad > 1000) {

                throw new IllegalArgumentException(
                        "Producto o cantidad no válida.");
            }
        }
    }

    private void validarImporte(
            BigDecimal importe,
            String campo) {

        if (importe == null) {
            return;
        }

        if (importe.signum() < 0 ||
                importe.stripTrailingZeros().scale() > 2 ||
                importe.compareTo(
                        new BigDecimal("999999999999.99")) > 0) {

            throw new IllegalArgumentException(
                    campo + " no válido.");
        }
    }

    private void registrarDesdePedido(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpSession sesion)
            throws SQLException, IOException {

        int idPedido =
                obtenerId(request, "idPedido");

        int idUsuario =
                obtenerIdUsuario(sesion);

        Venta existente =
                ventaDAO.buscarPorPedido(idPedido);

        if (existente != null) {

            responderVentaExistente(
                    response,
                    existente);

            return;
        }

        int idVenta;

        try {

            idVenta = ventaDAO.registrarDesdePedido(
                    idPedido,
                    idUsuario);

        } catch (SQLException e) {

            if ("El pedido ya tiene una venta registrada"
                    .equals(e.getMessage()) ||
                    e.getErrorCode() == 1062) {

                Venta registrada =
                        ventaDAO.buscarPorPedido(idPedido);

                if (registrada != null) {

                    responderVentaExistente(
                            response,
                            registrada);

                    return;
                }
            }

            throw e;
        }

        if (idVenta <= 0) {

            throw new IllegalStateException(
                    "No fue posible generar la venta del pedido.");
        }

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put("exito", true);

        resultado.put(
                "mensaje",
                "Venta del pedido registrada correctamente.");

        resultado.put(
                "idPedido",
                idPedido);

        resultado.put(
                "idVenta",
                idVenta);

        resultado.put(
                "estado",
                "Pagado");

        response.setStatus(
                HttpServletResponse.SC_CREATED);

        escribirJson(response, resultado);
    }

    private void responderVentaExistente(
            HttpServletResponse response,
            Venta venta)
            throws IOException {

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put("exito", true);

        resultado.put(
                "mensaje",
                "El pedido ya tiene una venta registrada.");

        resultado.put(
                "ventaExistente",
                true);

        resultado.put(
                "idVenta",
                venta.getIdVenta());

        resultado.put(
                "folio",
                venta.getFolio());

        resultado.put(
                "idPedido",
                venta.getIdPedido());

        resultado.put(
                "estado",
                venta.getEstado());

        escribirJson(response, resultado);
    }

    private void registrarPago(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpSession sesion)
            throws SQLException, IOException {

        int idVenta =
                obtenerId(request, "idVenta");

        int idUsuario =
                obtenerIdUsuario(sesion);

        String metodoPago =
                obtenerParametro(request, "metodoPago");

        if (!METODOS_PAGO.contains(metodoPago)) {

            throw new IllegalArgumentException(
                    "Método de pago no válido.");
        }

        Venta venta =
                ventaDAO.buscarPorId(idVenta);

        if (venta == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Venta no encontrada.");

            return;
        }

        if (venta.getIdPedido() != null) {

            throw new IllegalStateException(
                    "El pago debe gestionarse desde el módulo de pedidos.");
        }

        if (!"Pendiente".equals(venta.getEstado())) {

            throw new IllegalStateException(
                    "Solo pueden pagarse las ventas pendientes.");
        }

        boolean registrado =
                ventaDAO.registrarPago(
                        idVenta,
                        idUsuario,
                        metodoPago);

        responderOperacion(
                response,
                registrado,
                "Pago registrado correctamente.",
                "No fue posible registrar el pago.");
    }

    private void cancelarVenta(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpSession sesion)
            throws SQLException, IOException {

        int idVenta =
                obtenerId(request, "idVenta");

        int idUsuario =
                obtenerIdUsuario(sesion);

        String motivo =
                obtenerParametro(request, "motivo");

        if (motivo.isBlank() ||
                motivo.length() > 300) {

            throw new IllegalArgumentException(
                    "Ingresa un motivo de cancelación válido.");
        }

        Venta venta =
                ventaDAO.buscarPorId(idVenta);

        if (venta == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Venta no encontrada.");

            return;
        }

        if (venta.getIdPedido() != null) {

            throw new IllegalStateException(
                    "No se permite cancelar directamente una venta asociada a un pedido.");
        }

        if (!"Pendiente".equals(venta.getEstado())) {

            throw new IllegalStateException(
                    "Solo pueden cancelarse las ventas pendientes.");
        }

        boolean cancelado =
                ventaDAO.cancelar(
                        idVenta,
                        idUsuario,
                        motivo);

        responderOperacion(
                response,
                cancelado,
                "Venta cancelada correctamente.",
                "No fue posible cancelar la venta.");
    }

    private List<Venta> obtenerVentas(
            HttpServletRequest request)
            throws SQLException {

        String buscar =
                obtenerParametro(request, "buscar");

        String estado =
                obtenerParametro(request, "estado");

        String canal =
                obtenerParametro(request, "canal");

        String metodoPago =
                obtenerParametro(request, "metodoPago");

        String inicio =
                obtenerParametro(request, "fechaInicio");

        String fin =
                obtenerParametro(request, "fechaFin");

        if (buscar.length() > 150) {

            throw new IllegalArgumentException(
                    "El texto de búsqueda es demasiado largo.");
        }

        if (!estado.isBlank() &&
                !"Todos".equals(estado) &&
                !ESTADOS.contains(estado)) {

            throw new IllegalArgumentException(
                    "Estado no válido.");
        }

        if (!canal.isBlank() &&
                !"Todos".equals(canal) &&
                !CANALES.contains(canal)) {

            throw new IllegalArgumentException(
                    "Canal de venta no válido.");
        }

        if (!metodoPago.isBlank() &&
                !"Todos".equals(metodoPago) &&
                !METODOS_PAGO.contains(metodoPago)) {

            throw new IllegalArgumentException(
                    "Método de pago no válido.");
        }

        List<Venta> ventas;

        LocalDate[] periodo = null;

        if (!inicio.isBlank() || !fin.isBlank()) {

            periodo = obtenerPeriodo(request);
        }

        if (!buscar.isBlank()) {

            ventas = ventaDAO.buscar(buscar);

        } else if (periodo != null) {

            ventas = ventaDAO.listarPorPeriodo(
                    periodo[0],
                    periodo[1]);

        } else if (!estado.isBlank() &&
                !"Todos".equals(estado)) {

            ventas = ventaDAO.listarPorEstado(estado);

        } else if (!canal.isBlank() &&
                !"Todos".equals(canal)) {

            ventas = ventaDAO.listarPorCanal(canal);

        } else if (!metodoPago.isBlank() &&
                !"Todos".equals(metodoPago)) {

            ventas = ventaDAO.listarPorMetodoPago(
                    metodoPago);

        } else {

            ventas = ventaDAO.listar();
        }

        if (!estado.isBlank() &&
                !"Todos".equals(estado)) {

            ventas = ventas.stream()
                    .filter(venta ->
                            estado.equals(venta.getEstado()))
                    .toList();
        }

        if (!canal.isBlank() &&
                !"Todos".equals(canal)) {

            ventas = ventas.stream()
                    .filter(venta ->
                            canal.equals(venta.getCanal()))
                    .toList();
        }

        if (!metodoPago.isBlank() &&
                !"Todos".equals(metodoPago)) {

            ventas = ventas.stream()
                    .filter(venta ->
                            metodoPago.equals(
                                    venta.getMetodoPago()))
                    .toList();
        }

        if (periodo != null) {

            LocalDate fechaInicio = periodo[0];
            LocalDate fechaFin = periodo[1];

            ventas = ventas.stream()
                    .filter(venta -> {

                        if (venta.getFechaVenta() == null) {
                            return false;
                        }

                        LocalDate fecha =
                                venta.getFechaVenta()
                                        .toLocalDate();

                        return !fecha.isBefore(fechaInicio) &&
                                !fecha.isAfter(fechaFin);
                    })
                    .toList();
        }

        return ventas;
    }

    private void administrar(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, ServletException, IOException {

        List<Venta> ventas =
                obtenerVentas(request);

        request.setAttribute(
                "ventas",
                ventas);

        Map<String, Object> resumen =
                obtenerResumen();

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
                "estadoSeleccionado",
                obtenerParametro(request, "estado"));

        request.setAttribute(
                "canalSeleccionado",
                obtenerParametro(request, "canal"));

        request.setAttribute(
                "metodoPagoSeleccionado",
                obtenerParametro(request, "metodoPago"));

        request.setAttribute(
                "fechaInicio",
                obtenerParametro(request, "fechaInicio"));

        request.setAttribute(
                "fechaFin",
                obtenerParametro(request, "fechaFin"));

        request.getRequestDispatcher("/ventas.jsp")
                .forward(request, response);
    }

    private Map<String, Object> obtenerResumen()
            throws SQLException {

        Map<String, Object> resumen =
                new LinkedHashMap<>();

        LocalDate hoy =
                LocalDate.now();

        LocalDate inicioMes =
                hoy.withDayOfMonth(1);

        LocalDate finMes =
                hoy.withDayOfMonth(
                        hoy.lengthOfMonth());

        resumen.put(
                "totalVentas",
                ventaDAO.contarVentas());

        resumen.put(
                "cantidadVentasHoy",
                ventaDAO.contarVentasHoy());

        resumen.put(
                "ventasPendientes",
                ventaDAO.contarPendientes());

        resumen.put(
                "ventasCanceladas",
                ventaDAO.contarCanceladas());

        resumen.put(
                "ventasSinCosto",
                ventaDAO.contarVentasSinCosto());

        resumen.put(
                "ventasHoy",
                ventaDAO.obtenerVentasHoy());

        resumen.put(
                "cobrosHoy",
                ventaDAO.obtenerCobrosHoy());

        resumen.put(
                "ventasMes",
                ventaDAO.obtenerVentasMes());

        resumen.put(
                "saldoPendiente",
                ventaDAO.obtenerSaldoPendiente());

        resumen.put(
                "utilidadHoy",
                ventaDAO.obtenerUtilidadHoy());

        resumen.put(
                "utilidadMes",
                ventaDAO.obtenerUtilidadMes());

        resumen.put(
                "costoVentasMes",
                ventaDAO.obtenerCostoVentas(
                        inicioMes,
                        finMes));

        resumen.put(
                "ingresosNetosMes",
                ventaDAO.obtenerIngresosNetos(
                        inicioMes,
                        finMes));

        resumen.put(
                "margenBrutoMes",
                ventaDAO.obtenerMargenBruto(
                        inicioMes,
                        finMes));

        resumen.put(
                "ticketPromedioMes",
                ventaDAO.obtenerTicketPromedio(
                        inicioMes,
                        finMes));

        resumen.put(
                "ventasPorCanal",
                ventaDAO.obtenerVentasPorCanal(
                        inicioMes,
                        finMes));

        resumen.put(
                "ventasPorPago",
                ventaDAO.obtenerVentasPorPago(
                        inicioMes,
                        finMes));

        resumen.put(
                "productosMasVendidos",
                ventaDAO.obtenerProductosVendidos(
                        inicioMes,
                        finMes,
                        10));

        return resumen;
    }

    private void mostrarResumenPeriodo(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        LocalDate[] periodo =
                obtenerPeriodo(request);

        LocalDate inicio = periodo[0];
        LocalDate fin = periodo[1];

        Map<String, Object> resumen =
                new LinkedHashMap<>();

        resumen.put(
                "fechaInicio",
                inicio);

        resumen.put(
                "fechaFin",
                fin);

        resumen.put(
                "ventas",
                ventaDAO.obtenerVentasPeriodo(
                        inicio,
                        fin));

        resumen.put(
                "ingresosNetos",
                ventaDAO.obtenerIngresosNetos(
                        inicio,
                        fin));

        resumen.put(
                "costoVentas",
                ventaDAO.obtenerCostoVentas(
                        inicio,
                        fin));

        resumen.put(
                "utilidadBruta",
                ventaDAO.obtenerUtilidadBruta(
                        inicio,
                        fin));

        resumen.put(
                "margenBruto",
                ventaDAO.obtenerMargenBruto(
                        inicio,
                        fin));

        resumen.put(
                "ticketPromedio",
                ventaDAO.obtenerTicketPromedio(
                        inicio,
                        fin));

        resumen.put(
                "ventasPorCanal",
                ventaDAO.obtenerVentasPorCanal(
                        inicio,
                        fin));

        resumen.put(
                "ventasPorPago",
                ventaDAO.obtenerVentasPorPago(
                        inicio,
                        fin));

        resumen.put(
                "ventasDiarias",
                ventaDAO.obtenerVentasDiarias(
                        inicio,
                        fin));

        resumen.put(
                "productosMasVendidos",
                ventaDAO.obtenerProductosVendidos(
                        inicio,
                        fin,
                        10));

        escribirJson(response, resumen);
    }

    private void mostrarProductosVendidos(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        LocalDate[] periodo =
                obtenerPeriodo(request);

        String valor =
                obtenerParametro(request, "limite");

        int limite = valor.isBlank()
                ? 10
                : convertirId(valor);

        if (limite > 1000) {

            throw new IllegalArgumentException(
                    "El límite máximo es de 1000 productos.");
        }

        escribirJson(
                response,
                ventaDAO.obtenerProductosVendidos(
                        periodo[0],
                        periodo[1],
                        limite));
    }

    private void mostrarDetalle(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        int idVenta =
                obtenerId(request, "idVenta");

        Venta venta =
                ventaDAO.buscarPorId(idVenta);

        responderDetalle(response, venta);
    }

    private void buscarPorFolio(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        String folio =
                obtenerParametro(request, "folio");

        if (folio.isBlank() ||
                folio.length() > 25) {

            throw new IllegalArgumentException(
                    "Folio no válido.");
        }

        Venta venta =
                ventaDAO.buscarPorFolio(folio);

        responderDetalle(response, venta);
    }

    private void buscarPorPedido(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        int idPedido =
                obtenerId(request, "idPedido");

        Venta venta =
                ventaDAO.buscarPorPedido(idPedido);

        responderDetalle(response, venta);
    }

    private void responderDetalle(
            HttpServletResponse response,
            Venta venta)
            throws IOException {

        if (venta == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Venta no encontrada.");

            return;
        }

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put(
                "venta",
                convertirVenta(venta));

        List<Map<String, Object>> productos =
                new ArrayList<>();

        if (venta.getDetalles() != null) {

            for (DetalleVenta detalle :
                    venta.getDetalles()) {

                productos.add(
                        convertirDetalle(detalle));
            }
        }

        resultado.put(
                "productos",
                productos);

        escribirJson(response, resultado);
    }

    private List<Map<String, Object>> convertirVentas(
            List<Venta> ventas) {

        List<Map<String, Object>> resultado =
                new ArrayList<>();

        for (Venta venta : ventas) {

            resultado.add(
                    convertirVenta(venta));
        }

        return resultado;
    }

    private Map<String, Object> convertirVenta(
            Venta venta) {

        Map<String, Object> datos =
                new LinkedHashMap<>();

        datos.put(
                "idVenta",
                venta.getIdVenta());

        datos.put(
                "folio",
                venta.getFolio());

        datos.put(
                "idPedido",
                venta.getIdPedido());

        datos.put(
                "idCliente",
                venta.getIdCliente());

        datos.put(
                "idUsuario",
                venta.getIdUsuario());

        datos.put(
                "canal",
                venta.getCanal());

        datos.put(
                "metodoPago",
                venta.getMetodoPago());

        datos.put(
                "estado",
                venta.getEstado());

        datos.put(
                "subtotal",
                venta.getSubtotal());

        datos.put(
                "descuento",
                venta.getDescuento());

        datos.put(
                "costoEnvio",
                venta.getCostoEnvio());

        datos.put(
                "impuestos",
                venta.getImpuestos());

        datos.put(
                "total",
                venta.getTotal());

        datos.put(
                "costoVenta",
                venta.getCostoVenta());

        datos.put(
                "utilidadBruta",
                venta.getUtilidadBruta());

        datos.put(
                "observaciones",
                venta.getObservaciones());

        datos.put(
                "fechaVenta",
                venta.getFechaVenta());

        datos.put(
                "fechaPago",
                venta.getFechaPago());

        datos.put(
                "nombreCliente",
                venta.getCliente() == null
                        ? "Público general"
                        : venta.getCliente().getNombre());

        datos.put(
                "nombreUsuario",
                venta.getUsuario() == null
                        ? null
                        : venta.getUsuario().getNombre());

        datos.put(
                "folioPedido",
                venta.getPedido() == null
                        ? null
                        : venta.getPedido().getFolio());

        return datos;
    }

    private Map<String, Object> convertirDetalle(
            DetalleVenta detalle) {

        Map<String, Object> datos =
                new LinkedHashMap<>();

        datos.put(
                "idDetalleVenta",
                detalle.getIdDetalleVenta());

        datos.put(
                "idVenta",
                detalle.getIdVenta());

        datos.put(
                "idProducto",
                detalle.getIdProducto());

        datos.put(
                "nombreProducto",
                detalle.getNombreProducto());

        datos.put(
                "cantidad",
                detalle.getCantidad());

        datos.put(
                "precioUnitario",
                detalle.getPrecioUnitario());

        datos.put(
                "costoUnitario",
                detalle.getCostoUnitario());

        datos.put(
                "importe",
                detalle.getImporte());

        datos.put(
                "costoTotal",
                detalle.getCostoTotal());

        return datos;
    }

    private LocalDate[] obtenerPeriodo(
            HttpServletRequest request) {

        String inicio =
                obtenerParametro(request, "fechaInicio");

        String fin =
                obtenerParametro(request, "fechaFin");

        LocalDate hoy =
                LocalDate.now();

        LocalDate fechaInicio;
        LocalDate fechaFin;

        try {

            if (inicio.isBlank() && fin.isBlank()) {

                fechaInicio =
                        hoy.withDayOfMonth(1);

                fechaFin = hoy;

            } else {

                if (inicio.isBlank() || fin.isBlank()) {

                    throw new IllegalArgumentException(
                            "Debes proporcionar ambas fechas.");
                }

                fechaInicio =
                        LocalDate.parse(inicio);

                fechaFin =
                        LocalDate.parse(fin);
            }

        } catch (DateTimeParseException e) {

            throw new IllegalArgumentException(
                    "El formato de fecha debe ser AAAA-MM-DD.");
        }

        if (fechaInicio.isAfter(fechaFin)) {

            throw new IllegalArgumentException(
                    "La fecha inicial no puede ser posterior a la final.");
        }

        if (fechaInicio.getYear() < 1000 ||
                fechaFin.getYear() > 9998) {

            throw new IllegalArgumentException(
                    "El periodo está fuera del rango permitido.");
        }

        return new LocalDate[]{
            fechaInicio,
            fechaFin
        };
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

        Object rol =
                sesion.getAttribute("rol");

        if (!"ADMINISTRADOR".equals(rol) &&
                !"VENDEDOR".equals(rol)) {

            escribirError(
                    response,
                    HttpServletResponse.SC_FORBIDDEN,
                    "No tienes acceso al módulo de ventas.");

            return null;
        }

        return sesion;
    }

    private boolean verificarAdministrador(
            HttpSession sesion,
            HttpServletResponse response)
            throws IOException {

        if (!"ADMINISTRADOR".equals(
                sesion.getAttribute("rol"))) {

            escribirError(
                    response,
                    HttpServletResponse.SC_FORBIDDEN,
                    "Esta operación requiere permisos de administrador.");

            return false;
        }

        return true;
    }

    private int obtenerIdUsuario(
            HttpSession sesion) {

        Object valor =
                sesion.getAttribute("idUsuario");

        if (!(valor instanceof Number)) {

            throw new IllegalStateException(
                    "Sesión no válida.");
        }

        int id =
                ((Number) valor).intValue();

        if (id <= 0) {

            throw new IllegalStateException(
                    "Usuario no válido.");
        }

        return id;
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

    private int convertirId(String valor) {

        try {

            int id =
                    Integer.parseInt(valor);

            if (id <= 0) {

                throw new NumberFormatException();
            }

            return id;

        } catch (NumberFormatException e) {

            throw new IllegalArgumentException(
                    "Identificador o cantidad no válida.");
        }
    }

    private int obtenerId(
            HttpServletRequest request,
            String nombre) {

        return convertirId(
                obtenerParametro(request, nombre));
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

    private void gestionarErrorSQL(
            HttpServletResponse response,
            SQLException e)
            throws IOException {

        LOGGER.log(
                Level.SEVERE,
                "Error al gestionar ventas",
                e);

        String mensaje =
                e.getMessage();

        if ("Usuario no autorizado".equals(mensaje)) {

            escribirError(
                    response,
                    HttpServletResponse.SC_FORBIDDEN,
                    "Usuario no autorizado.");

            return;
        }

        if ("Pedido no encontrado".equals(mensaje) ||
                "Producto no encontrado".equals(mensaje)) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    mensaje);

            return;
        }

        if (mensaje != null &&
                (mensaje.equals("Cliente no valido") ||
                 mensaje.equals("El pedido debe estar entregado") ||
                 mensaje.equals("El pedido debe estar pagado") ||
                 mensaje.equals("El pedido ya tiene una venta registrada") ||
                 mensaje.equals("El pedido no contiene productos") ||
                 mensaje.equals("Los importes no coinciden con el pedido") ||
                 mensaje.startsWith("Producto no disponible:") ||
                 mensaje.startsWith("Producto sin costo registrado:"))) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    mensaje);

            return;
        }

        if (e.getErrorCode() == 1062) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    "La operación ya se encuentra registrada.");

            return;
        }

        escribirError(
                response,
                HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                "No fue posible completar la operación de venta.");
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

        resultado.put(
                "mensaje",
                mensaje);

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

        return "Controlador de ventas de Dulce Placer";
    }
}