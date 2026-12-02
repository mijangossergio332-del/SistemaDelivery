package controlador;

import dao.CompraDAO;
import dao.ProveedorDAO;
import conexion.Conexion;
import modelo.Compra;
import modelo.DetalleCompra;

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
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/compras")
public class CompraServlet extends HttpServlet {

    private static final Logger LOGGER =
            Logger.getLogger(CompraServlet.class.getName());

    private static final Set<String> ESTADOS =
            Set.of(
                    "Pendiente",
                    "Recibida",
                    "Cancelada"
            );

    private static final Set<String> ESTADOS_PAGO =
            Set.of(
                    "Pendiente",
                    "Pagado",
                    "Reembolsado"
            );

    private static final Set<String> METODOS_PAGO =
            Set.of(
                    "Efectivo",
                    "Transferencia",
                    "Tarjeta"
            );

    private static final BigDecimal MAXIMO_IMPORTE =
            new BigDecimal("999999999999.99");

    private final CompraDAO compraDAO =
            new CompraDAO();

    private final ProveedorDAO proveedorDAO =
            new ProveedorDAO();

    private final Gson gson = new GsonBuilder()
            .serializeNulls()
            .registerTypeAdapter(
                    LocalDate.class,
                    (JsonSerializer<LocalDate>)
                            (fecha, tipo, contexto) ->
                                    new JsonPrimitive(fecha.toString()))
            .registerTypeAdapter(
                    LocalDateTime.class,
                    (JsonSerializer<LocalDateTime>)
                            (fecha, tipo, contexto) ->
                                    new JsonPrimitive(fecha.toString()))
            .create();

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        configurarRespuesta(request, response);

        try {

            HttpSession sesion =
                    obtenerSesion(request, response);

            if (sesion == null) {
                return;
            }

            String accion =
                    obtenerParametro(request, "accion");

            switch (accion) {

                case "detalle":

                    mostrarDetalle(request, response);

                    break;

                case "folio":

                    buscarPorFolio(request, response);

                    break;

                case "listar":
                case "buscar":
                case "estado":
                case "estadoPago":
                case "periodo":

                    escribirJson(
                            response,
                            convertirCompras(
                                    obtenerCompras(request)));

                    break;

                case "pendientes":

                    escribirJson(
                            response,
                            convertirCompras(
                                    compraDAO.listarPendientes()));

                    break;

                case "recibidas":

                    escribirJson(
                            response,
                            convertirCompras(
                                    compraDAO.listarRecibidas()));

                    break;

                case "canceladas":

                    escribirJson(
                            response,
                            convertirCompras(
                                    compraDAO.listarCanceladas()));

                    break;

                case "pagadas":

                    escribirJson(
                            response,
                            convertirCompras(
                                    compraDAO.listarPagadas()));

                    break;

                case "pagosPendientes":

                    escribirJson(
                            response,
                            convertirCompras(
                                    compraDAO.listarPagosPendientes()));

                    break;

                case "reembolsadas":

                    escribirJson(
                            response,
                            convertirCompras(
                                    compraDAO.listarReembolsadas()));

                    break;

                case "vencidas":

                    escribirJson(
                            response,
                            convertirCompras(
                                    compraDAO.listarVencidas()));

                    break;

                case "porVencer":

                    mostrarPorVencer(request, response);

                    break;

                case "proveedor":

                    mostrarComprasProveedor(
                            request,
                            response);

                    break;

                case "usuario":

                    escribirJson(
                            response,
                            convertirCompras(
                                    compraDAO.listarPorUsuario(
                                            obtenerId(
                                                    request,
                                                    "idUsuario"))));

                    break;

                case "pagadasPorPeriodo":

                    LocalDate[] periodoPagos =
                            obtenerPeriodo(request);

                    escribirJson(
                            response,
                            convertirCompras(
                                    compraDAO.listarPagadasPorPeriodo(
                                            periodoPagos[0],
                                            periodoPagos[1])));

                    break;

                case "hoy":

                    escribirJson(
                            response,
                            convertirCompras(
                                    compraDAO.listarHoy()));

                    break;

                case "mes":

                    escribirJson(
                            response,
                            convertirCompras(
                                    compraDAO.listarMes()));

                    break;

                case "resumen":

                    escribirJson(
                            response,
                            compraDAO.obtenerResumen());

                    break;

                case "resumenPeriodo":

                    mostrarResumenPeriodo(
                            request,
                            response);

                    break;

                case "comprasMensuales":

                    escribirJson(
                            response,
                            compraDAO.obtenerComprasMensuales(
                                    obtenerAnio(request)));

                    break;

                case "comprasAnuales":

                    escribirJson(
                            response,
                            Map.of(
                                    "total",
                                    compraDAO.obtenerComprasAnuales(
                                            obtenerAnio(request))));

                    break;

                case "comprasPorProveedor":

                    LocalDate[] periodoProveedor =
                            obtenerPeriodo(request);

                    escribirJson(
                            response,
                            compraDAO.obtenerComprasPorProveedor(
                                    periodoProveedor[0],
                                    periodoProveedor[1]));

                    break;

                case "historialIngrediente":

                    escribirJson(
                            response,
                            compraDAO.obtenerHistorialIngrediente(
                                    obtenerId(
                                            request,
                                            "idIngrediente")));

                    break;

                case "ultimoCosto":

                    mostrarUltimoCosto(
                            request,
                            response);

                    break;

                case "proveedores":

                    escribirJson(
                            response,
                            obtenerProveedoresActivos());

                    break;

                case "ingredientes":

                    escribirJson(
                            response,
                            obtenerIngredientesActivos());

                    break;

                case "nuevo":

                    request.setAttribute(
                            "compra",
                            new Compra());

                    request.setAttribute(
                            "modo",
                            "registrar");

                    administrar(request, response);

                    break;

                case "editar":

                    mostrarEdicion(request, response);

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

        } catch (IllegalStateException e) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    e.getMessage());

        } catch (SQLException e) {

            gestionarErrorSQL(response, e);
        }
    }

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        configurarRespuesta(request, response);

        try {

            HttpSession sesion =
                    obtenerSesion(request, response);

            if (sesion == null) {
                return;
            }

            int idUsuario =
                    obtenerIdUsuario(sesion);

            String accion =
                    obtenerParametro(request, "accion");

            switch (accion) {

                case "registrar":

                    registrarCompra(
                            request,
                            response,
                            idUsuario);

                    break;

                case "actualizar":

                    actualizarCompra(
                            request,
                            response,
                            idUsuario);

                    break;

                case "recibir":
                case "recibirCompra":

                    recibirCompra(
                            request,
                            response,
                            idUsuario);

                    break;

                case "registrarPago":

                    registrarPago(
                            request,
                            response,
                            idUsuario);

                    break;

                case "registrarReembolso":
                case "reembolsar":

                    registrarReembolso(
                            request,
                            response,
                            idUsuario);

                    break;

                case "cancelar":

                    cancelarCompra(
                            request,
                            response,
                            idUsuario);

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
                    "El formato de los datos de compra no es válido.");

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

    private void registrarCompra(
            HttpServletRequest request,
            HttpServletResponse response,
            int idUsuario)
            throws SQLException, IOException {

        DatosCompra datos =
                leerDatosCompra(request);

        Compra compra = new Compra();

        compra.setIdUsuario(idUsuario);

        compra.setFechaCompra(
                LocalDateTime.now());

        compra.setEstado("Pendiente");

        asignarDatosCompra(compra, datos);

        List<DetalleCompra> detalles =
                construirDetalles(datos.detalles);

        compra.setDetalles(detalles);

        String estadoPago =
                normalizar(datos.estadoPago);

        if (estadoPago.isBlank()) {

            estadoPago = "Pendiente";
        }

        if (!Set.of(
                "Pendiente",
                "Pagado").contains(estadoPago)) {

            throw new IllegalArgumentException(
                    "El estado inicial del pago no es válido.");
        }

        compra.setEstadoPago(estadoPago);

        if ("Pagado".equals(estadoPago)) {

            LocalDate fechaPago =
                    convertirFecha(
                            datos.fechaPago,
                            false);

            if (fechaPago == null) {

                fechaPago = LocalDate.now();
            }

            validarPago(
                    compra.getMetodoPago(),
                    fechaPago,
                    compra.getFechaCompra().toLocalDate());

            compra.setFechaPago(fechaPago);

        } else {

            compra.setFechaPago(null);
        }

        compra.calcularImportes();

        validarCompra(compra);

        boolean registrada =
                compraDAO.registrar(compra);

        if (!registrada) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    "No fue posible registrar la compra.");

            return;
        }

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put("exito", true);

        resultado.put(
                "mensaje",
                "Compra registrada correctamente.");

        resultado.put(
                "idCompra",
                compra.getIdCompra());

        resultado.put(
                "folio",
                compra.getFolio());

        resultado.put(
                "subtotal",
                compra.getSubtotal());

        resultado.put(
                "descuento",
                compra.getDescuento());

        resultado.put(
                "impuestos",
                compra.getImpuestos());

        resultado.put(
                "total",
                compra.getTotal());

        resultado.put(
                "estado",
                compra.getEstado());

        resultado.put(
                "estadoPago",
                compra.getEstadoPago());

        response.setStatus(
                HttpServletResponse.SC_CREATED);

        escribirJson(response, resultado);
    }

    private DatosCompra leerDatosCompra(
            HttpServletRequest request)
            throws IOException {

        DatosCompra datos;

        String contenido =
                request.getContentType();

        if (contenido != null &&
                contenido.toLowerCase()
                        .startsWith("application/json")) {

            StringBuilder cuerpo =
                    new StringBuilder();

            char[] buffer = new char[4096];

            int cantidad;

            try (var lector = request.getReader()) {

                while ((cantidad = lector.read(buffer)) != -1) {

                    cuerpo.append(
                            buffer,
                            0,
                            cantidad);

                    if (cuerpo.length() > 200000) {

                        throw new IllegalArgumentException(
                                "Los datos de la compra son demasiado grandes.");
                    }
                }
            }

            datos = gson.fromJson(
                    cuerpo.toString(),
                    DatosCompra.class);

        } else {

            String json =
                    obtenerParametro(
                            request,
                            "datosCompra");

            if (!json.isBlank()) {

                if (json.length() > 200000) {

                    throw new IllegalArgumentException(
                            "Los datos de la compra son demasiado grandes.");
                }

                datos = gson.fromJson(
                        json,
                        DatosCompra.class);

            } else {

                datos = new DatosCompra();

                datos.idProveedor =
                        obtenerId(
                                request,
                                "idProveedor");

                datos.descuento =
                        obtenerDecimal(
                                obtenerParametro(
                                        request,
                                        "descuento"),
                                12,
                                2,
                                false);

                datos.impuestos =
                        obtenerDecimal(
                                obtenerParametro(
                                        request,
                                        "impuestos"),
                                12,
                                2,
                                false);

                datos.fechaVencimiento =
                        obtenerParametro(
                                request,
                                "fechaVencimiento");

                datos.fechaPago =
                        obtenerParametro(
                                request,
                                "fechaPago");

                datos.metodoPago =
                        obtenerParametro(
                                request,
                                "metodoPago");

                datos.estadoPago =
                        obtenerParametro(
                                request,
                                "estadoPago");

                datos.comprobante =
                        obtenerParametro(
                                request,
                                "comprobante");

                datos.observaciones =
                        obtenerParametro(
                                request,
                                "observaciones");

                String detalles =
                        obtenerParametro(
                                request,
                                "detalles");

                if (!detalles.isBlank()) {

                    if (detalles.length() > 200000) {

                        throw new IllegalArgumentException(
                                "Los detalles son demasiado grandes.");
                    }

                    DatosDetalle[] arreglo =
                            gson.fromJson(
                                    detalles,
                                    DatosDetalle[].class);

                    if (arreglo != null) {

                        datos.detalles =
                                java.util.Arrays.asList(arreglo);
                    }
                }
            }
        }

        if (datos == null) {

            throw new IllegalArgumentException(
                    "No se recibieron datos de la compra.");
        }

        return datos;
    }

    private void asignarDatosCompra(
            Compra compra,
            DatosCompra datos) {

        if (datos.idProveedor <= 0) {

            throw new IllegalArgumentException(
                    "Debes seleccionar un proveedor.");
        }

        compra.setIdProveedor(
                datos.idProveedor);

        compra.setDescuento(
                validarDecimal(
                        datos.descuento,
                        12,
                        2,
                        false));

        compra.setImpuestos(
                validarDecimal(
                        datos.impuestos,
                        12,
                        2,
                        false));

        compra.setFechaVencimiento(
                convertirFecha(
                        datos.fechaVencimiento,
                        false));

        String metodoPago =
                validarTexto(
                        datos.metodoPago,
                        30,
                        false);

        if (metodoPago != null &&
                !METODOS_PAGO.contains(metodoPago)) {

            throw new IllegalArgumentException(
                    "Método de pago no válido.");
        }

        compra.setMetodoPago(metodoPago);

        compra.setComprobante(
                validarTexto(
                        datos.comprobante,
                        150,
                        false));

        compra.setObservaciones(
                validarTexto(
                        datos.observaciones,
                        500,
                        false));
    }

    private List<DetalleCompra> construirDetalles(
            List<DatosDetalle> datos) {

        if (datos == null ||
                datos.isEmpty()) {

            throw new IllegalArgumentException(
                    "La compra debe contener al menos un ingrediente.");
        }

        if (datos.size() > 200) {

            throw new IllegalArgumentException(
                    "La compra supera el máximo de 200 ingredientes.");
        }

        List<DetalleCompra> detalles =
                new ArrayList<>();

        Set<Integer> ingredientes =
                new HashSet<>();

        BigDecimal subtotal =
                BigDecimal.ZERO;

        for (DatosDetalle dato : datos) {

            if (dato == null ||
                    dato.idIngrediente <= 0) {

                throw new IllegalArgumentException(
                        "Ingrediente no válido.");
            }

            if (!ingredientes.add(
                    dato.idIngrediente)) {

                throw new IllegalArgumentException(
                        "No se permite repetir ingredientes en una compra.");
            }

            BigDecimal cantidad =
                    validarDecimal(
                            dato.cantidad,
                            11,
                            3,
                            true);

            if (cantidad.signum() <= 0) {

                throw new IllegalArgumentException(
                        "La cantidad debe ser mayor que cero.");
            }

            BigDecimal costoUnitario =
                    validarDecimal(
                            dato.costoUnitario,
                            10,
                            4,
                            true);

            BigDecimal importe =
                    cantidad.multiply(costoUnitario)
                            .setScale(
                                    2,
                                    RoundingMode.HALF_UP);

            if (importe.compareTo(
                    MAXIMO_IMPORTE) > 0) {

                throw new IllegalArgumentException(
                        "El importe del ingrediente supera el límite permitido.");
            }

            subtotal = subtotal.add(importe);

            if (subtotal.compareTo(
                    MAXIMO_IMPORTE) > 0) {

                throw new IllegalArgumentException(
                        "El subtotal supera el límite permitido.");
            }

            DetalleCompra detalle =
                    new DetalleCompra();

            detalle.setIdIngrediente(
                    dato.idIngrediente);

            detalle.setCantidad(cantidad);

            detalle.setCostoUnitario(
                    costoUnitario);

            detalle.calcularImporte();

            if (!detalle.esValido()) {

                throw new IllegalArgumentException(
                        "El detalle de compra no es válido.");
            }

            detalles.add(detalle);
        }

        return detalles;
    }

    private void validarCompra(
            Compra compra) {

        if (compra.getSubtotal() == null ||
                compra.getSubtotal().signum() < 0 ||
                compra.getSubtotal().compareTo(
                        MAXIMO_IMPORTE) > 0) {

            throw new IllegalArgumentException(
                    "Subtotal no válido.");
        }

        if (compra.getDescuento().compareTo(
                compra.getSubtotal()) > 0) {

            throw new IllegalArgumentException(
                    "El descuento no puede superar el subtotal.");
        }

        if (compra.getTotal() == null ||
                compra.getTotal().signum() < 0 ||
                compra.getTotal().compareTo(
                        MAXIMO_IMPORTE) > 0) {

            throw new IllegalArgumentException(
                    "El total de la compra no es válido.");
        }

        if (compra.getFechaCompra() == null) {

            throw new IllegalArgumentException(
                    "La fecha de compra es obligatoria.");
        }

        if (compra.getFechaVencimiento() != null &&
                compra.getFechaVencimiento().isBefore(
                        compra.getFechaCompra().toLocalDate())) {

            throw new IllegalArgumentException(
                    "El vencimiento no puede ser anterior a la compra.");
        }

        if (!compra.esValido()) {

            throw new IllegalArgumentException(
                    "Los datos de la compra no son válidos.");
        }
    }

    private void actualizarCompra(
            HttpServletRequest request,
            HttpServletResponse response,
            int idUsuario)
            throws SQLException, IOException {

        int idCompra =
                obtenerId(
                        request,
                        "idCompra");

        Compra compra =
                compraDAO.buscarPorId(idCompra);

        if (compra == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Compra no encontrada.");

            return;
        }

        if (!compra.puedeEditar()) {

            throw new IllegalStateException(
                    "Solo pueden editarse compras pendientes y sin pagar.");
        }

        DatosCompra datos =
                leerDatosCompra(request);

        if (datos.detalles != null &&
                !datos.detalles.isEmpty()) {

            throw new IllegalArgumentException(
                    "No se permite modificar los ingredientes de una compra registrada.");
        }

        asignarDatosCompra(compra, datos);

        compra.calcularTotal();

        validarCompra(compra);

        boolean actualizada =
                compraDAO.actualizar(
                        compra,
                        idUsuario);

        responderOperacion(
                response,
                actualizada,
                "Compra actualizada correctamente.",
                "No fue posible actualizar la compra.");
    }

    private void recibirCompra(
            HttpServletRequest request,
            HttpServletResponse response,
            int idUsuario)
            throws SQLException, IOException {

        int idCompra =
                obtenerId(
                        request,
                        "idCompra");

        Compra compra =
                compraDAO.buscarPorId(idCompra);

        if (compra == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Compra no encontrada.");

            return;
        }

        if (!compra.isPendiente() ||
                compra.isReembolsado()) {

            throw new IllegalStateException(
                    "La compra no puede recibirse.");
        }

        boolean recibida =
                compraDAO.recibirCompra(
                        idCompra,
                        idUsuario);

        responderOperacion(
                response,
                recibida,
                "Compra recibida e inventario actualizado correctamente.",
                "No fue posible recibir la compra.");
    }

    private void registrarPago(
            HttpServletRequest request,
            HttpServletResponse response,
            int idUsuario)
            throws SQLException, IOException {

        int idCompra =
                obtenerId(
                        request,
                        "idCompra");

        Compra compra =
                compraDAO.buscarPorId(idCompra);

        if (compra == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Compra no encontrada.");

            return;
        }

        if ("Cancelada".equals(
                compra.getEstado()) ||
                !"Pendiente".equals(
                        compra.getEstadoPago())) {

            throw new IllegalStateException(
                    "La compra no tiene un pago pendiente.");
        }

        String metodoPago =
                obtenerParametro(
                        request,
                        "metodoPago");

        LocalDate fechaPago =
                convertirFecha(
                        obtenerParametro(
                                request,
                                "fechaPago"),
                        false);

        if (fechaPago == null) {

            fechaPago = LocalDate.now();
        }

        validarPago(
                metodoPago,
                fechaPago,
                compra.getFechaCompra().toLocalDate());

        boolean registrado =
                compraDAO.registrarPago(
                        idCompra,
                        idUsuario,
                        metodoPago,
                        fechaPago);

        responderOperacion(
                response,
                registrado,
                "Pago registrado correctamente.",
                "No fue posible registrar el pago.");
    }

    private void validarPago(
            String metodoPago,
            LocalDate fechaPago,
            LocalDate fechaCompra) {

        if (metodoPago == null ||
                !METODOS_PAGO.contains(metodoPago)) {

            throw new IllegalArgumentException(
                    "Método de pago no válido.");
        }

        if (fechaPago == null ||
                fechaPago.isAfter(
                        LocalDate.now())) {

            throw new IllegalArgumentException(
                    "La fecha de pago no puede ser futura.");
        }

        if (fechaPago.isBefore(fechaCompra)) {

            throw new IllegalArgumentException(
                    "La fecha de pago no puede ser anterior a la compra.");
        }
    }

    private void registrarReembolso(
            HttpServletRequest request,
            HttpServletResponse response,
            int idUsuario)
            throws SQLException, IOException {

        int idCompra =
                obtenerId(
                        request,
                        "idCompra");

        String motivo =
                validarTexto(
                        obtenerParametro(
                                request,
                                "motivo"),
                        300,
                        true);

        Compra compra =
                compraDAO.buscarPorId(idCompra);

        if (compra == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Compra no encontrada.");

            return;
        }

        if (!"Pendiente".equals(
                compra.getEstado()) ||
                !"Pagado".equals(
                        compra.getEstadoPago())) {

            throw new IllegalStateException(
                    "Solo pueden reembolsarse compras pagadas que no se hayan recibido.");
        }

        validarObservacionesOperacion(
                compra,
                "Reembolso: ",
                motivo);

        boolean reembolsada =
                compraDAO.registrarReembolso(
                        idCompra,
                        idUsuario,
                        motivo);

        responderOperacion(
                response,
                reembolsada,
                "Reembolso registrado y compra cancelada correctamente.",
                "No fue posible registrar el reembolso.");
    }

    private void cancelarCompra(
            HttpServletRequest request,
            HttpServletResponse response,
            int idUsuario)
            throws SQLException, IOException {

        int idCompra =
                obtenerId(
                        request,
                        "idCompra");

        String motivo =
                validarTexto(
                        obtenerParametro(
                                request,
                                "motivo"),
                        300,
                        true);

        Compra compra =
                compraDAO.buscarPorId(idCompra);

        if (compra == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Compra no encontrada.");

            return;
        }

        if (!"Pendiente".equals(
                compra.getEstado()) ||
                !"Pendiente".equals(
                        compra.getEstadoPago())) {

            throw new IllegalStateException(
                    "Solo pueden cancelarse compras pendientes y sin pagar.");
        }

        validarObservacionesOperacion(
                compra,
                "Cancelacion: ",
                motivo);

        boolean cancelada =
                compraDAO.cancelar(
                        idCompra,
                        idUsuario,
                        motivo);

        responderOperacion(
                response,
                cancelada,
                "Compra cancelada correctamente.",
                "No fue posible cancelar la compra.");
    }

    private void validarObservacionesOperacion(
            Compra compra,
            String prefijo,
            String motivo) {

        String observaciones =
                compra.getObservaciones();

        String texto =
                prefijo + motivo;

        if (observaciones != null &&
                !observaciones.isEmpty()) {

            texto += " | " + observaciones;
        }

        if (texto.length() > 500) {

            throw new IllegalArgumentException(
                    "El motivo y las observaciones superan los 500 caracteres.");
        }
    }

    private List<Compra> obtenerCompras(
            HttpServletRequest request)
            throws SQLException {

        String buscar =
                obtenerParametro(
                        request,
                        "buscar");

        String estado =
                obtenerFiltro(
                        request,
                        "estado");

        String estadoPago =
                obtenerFiltro(
                        request,
                        "estadoPago");

        String metodoPago =
                obtenerFiltro(
                        request,
                        "metodoPago");

        Integer idProveedor =
                obtenerIdOpcional(
                        request,
                        "idProveedor");

        if (buscar.length() > 200) {

            throw new IllegalArgumentException(
                    "El texto de búsqueda es demasiado largo.");
        }

        if (!estado.isBlank() &&
                !ESTADOS.contains(estado)) {

            throw new IllegalArgumentException(
                    "Estado de compra no válido.");
        }

        if (!estadoPago.isBlank() &&
                !ESTADOS_PAGO.contains(estadoPago) &&
                !"Vencido".equals(estadoPago)) {

            throw new IllegalArgumentException(
                    "Estado de pago no válido.");
        }

        if (!metodoPago.isBlank() &&
                !METODOS_PAGO.contains(metodoPago)) {

            throw new IllegalArgumentException(
                    "Método de pago no válido.");
        }

        LocalDate[] periodo = null;

        if (!obtenerParametro(
                request,
                "fechaInicio").isBlank() ||
                !obtenerParametro(
                        request,
                        "fechaFin").isBlank()) {

            periodo = obtenerPeriodo(request);
        }

        List<Compra> compras;

        if (!buscar.isBlank()) {

            compras = compraDAO.buscar(buscar);

        } else if (periodo != null) {

            compras = compraDAO.listarPorPeriodo(
                    periodo[0],
                    periodo[1]);

        } else if (!estado.isBlank()) {

            compras = compraDAO.listarPorEstado(
                    estado);

        } else if ("Vencido".equals(estadoPago)) {

            compras = compraDAO.listarVencidas();

        } else if ("Reembolsado".equals(estadoPago)) {

            compras = compraDAO.listarReembolsadas();

        } else if (!estadoPago.isBlank()) {

            compras = compraDAO.listarPorEstadoPago(
                    estadoPago);

        } else if (idProveedor != null) {

            compras = compraDAO.listarPorProveedor(
                    idProveedor);

        } else {

            compras = compraDAO.listar();
        }

        if (!estado.isBlank()) {

            compras = compras.stream()
                    .filter(compra ->
                            estado.equals(
                                    compra.getEstado()))
                    .toList();
        }

        if (!estadoPago.isBlank()) {

            compras = compras.stream()
                    .filter(compra -> {

                        if ("Vencido".equals(estadoPago)) {

                            return "Vencido".equals(
                                    obtenerEstadoPagoActual(
                                            compra));
                        }

                        if ("Reembolsado".equals(
                                estadoPago)) {

                            return estadoPago.equals(
                                    compra.getEstadoPago());
                        }

                        return estadoPago.equals(
                                compra.getEstadoPago()) &&
                                !"Cancelada".equals(
                                        compra.getEstado());
                    })
                    .toList();
        }

        if (!metodoPago.isBlank()) {

            compras = compras.stream()
                    .filter(compra ->
                            metodoPago.equals(
                                    compra.getMetodoPago()))
                    .toList();
        }

        if (idProveedor != null) {

            compras = compras.stream()
                    .filter(compra ->
                            idProveedor.equals(
                                    compra.getIdProveedor()))
                    .toList();
        }

        if (periodo != null) {

            LocalDate inicio = periodo[0];

            LocalDate fin = periodo[1];

            compras = compras.stream()
                    .filter(compra ->
                            compra.getFechaCompra() != null &&
                            !compra.getFechaCompra()
                                    .toLocalDate()
                                    .isBefore(inicio) &&
                            !compra.getFechaCompra()
                                    .toLocalDate()
                                    .isAfter(fin))
                    .toList();
        }

        return compras;
    }

    private String obtenerEstadoPagoActual(
            Compra compra) {

        if ("Reembolsado".equals(
                compra.getEstadoPago())) {

            return "Reembolsado";
        }

        if ("Cancelada".equals(
                compra.getEstado())) {

            return "Cancelado";
        }

        if ("Pendiente".equals(
                compra.getEstadoPago()) &&
                compra.getFechaVencimiento() != null &&
                compra.getFechaVencimiento().isBefore(
                        LocalDate.now())) {

            return "Vencido";
        }

        return compra.getEstadoPago();
    }

    private void administrar(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, ServletException, IOException {

        request.setAttribute(
                "compras",
                obtenerCompras(request));

        request.setAttribute(
                "proveedores",
                proveedorDAO.listarActivos());

        request.setAttribute(
                "ingredientes",
                obtenerIngredientesActivos());

        request.setAttribute(
                "estados",
                ESTADOS);

        request.setAttribute(
                "estadosPago",
                ESTADOS_PAGO);

        request.setAttribute(
                "metodosPago",
                METODOS_PAGO);

        Map<String, Object> resumen =
                compraDAO.obtenerResumen();

        for (Map.Entry<String, Object> entrada :
                resumen.entrySet()) {

            request.setAttribute(
                    entrada.getKey(),
                    entrada.getValue());
        }

        request.setAttribute(
                "comprasPorVencer",
                compraDAO.listarPorVencer(7));

        request.setAttribute(
                "comprasVencidas",
                compraDAO.listarVencidas());

        request.setAttribute(
                "buscar",
                obtenerParametro(
                        request,
                        "buscar"));

        request.setAttribute(
                "estadoSeleccionado",
                obtenerParametro(
                        request,
                        "estado"));

        request.setAttribute(
                "estadoPagoSeleccionado",
                obtenerParametro(
                        request,
                        "estadoPago"));

        request.setAttribute(
                "proveedorSeleccionado",
                obtenerParametro(
                        request,
                        "idProveedor"));

        request.setAttribute(
                "metodoPagoSeleccionado",
                obtenerParametro(
                        request,
                        "metodoPago"));

        request.setAttribute(
                "fechaInicio",
                obtenerParametro(
                        request,
                        "fechaInicio"));

        request.setAttribute(
                "fechaFin",
                obtenerParametro(
                        request,
                        "fechaFin"));

        LocalDate hoy =
                LocalDate.now();

        request.setAttribute(
                "comprasMensuales",
                compraDAO.obtenerComprasMensuales(
                        hoy.getYear()));

        request.setAttribute(
                "comprasPorProveedor",
                compraDAO.obtenerComprasPorProveedor(
                        hoy.withDayOfMonth(1),
                        hoy));

        request.getRequestDispatcher("/compras.jsp")
                .forward(request, response);
    }

    private void mostrarDetalle(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        Compra compra =
                compraDAO.buscarPorId(
                        obtenerId(
                                request,
                                "idCompra"));

        responderDetalle(response, compra);
    }

    private void buscarPorFolio(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        String folio =
                validarTexto(
                        obtenerParametro(
                                request,
                                "folio"),
                        25,
                        true);

        Compra compra =
                compraDAO.buscarPorFolio(folio);

        responderDetalle(response, compra);
    }

    private void responderDetalle(
            HttpServletResponse response,
            Compra compra)
            throws IOException {

        if (compra == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Compra no encontrada.");

            return;
        }

        escribirJson(
                response,
                convertirCompra(
                        compra,
                        true));
    }

    private void mostrarEdicion(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, ServletException, IOException {

        Compra compra =
                compraDAO.buscarPorId(
                        obtenerId(
                                request,
                                "idCompra"));

        if (compra == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Compra no encontrada.");

            return;
        }

        if (!compra.puedeEditar()) {

            throw new IllegalStateException(
                    "La compra no puede modificarse.");
        }

        request.setAttribute(
                "compra",
                compra);

        request.setAttribute(
                "detalles",
                compra.getDetalles());

        request.setAttribute(
                "modo",
                "actualizar");

        administrar(request, response);
    }

    private void mostrarPorVencer(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        String valor =
                obtenerParametro(
                        request,
                        "dias");

        int dias = 7;

        if (!valor.isBlank()) {

            try {

                dias = Integer.parseInt(valor);

            } catch (NumberFormatException e) {

                throw new IllegalArgumentException(
                        "Número de días no válido.");
            }
        }

        if (dias < 0 || dias > 365) {

            throw new IllegalArgumentException(
                    "El número de días debe estar entre 0 y 365.");
        }

        List<Compra> compras =
                compraDAO.listarPorVencer(dias);

        BigDecimal total =
                compras.stream()
                        .map(Compra::getTotal)
                        .reduce(
                                BigDecimal.ZERO,
                                BigDecimal::add);

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put(
                "dias",
                dias);

        resultado.put(
                "fechaInicio",
                LocalDate.now());

        resultado.put(
                "fechaFin",
                LocalDate.now().plusDays(dias));

        resultado.put(
                "compras",
                convertirCompras(compras));

        resultado.put(
                "cantidad",
                compras.size());

        resultado.put(
                "total",
                total);

        escribirJson(response, resultado);
    }

    private void mostrarComprasProveedor(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        int idProveedor =
                obtenerId(
                        request,
                        "idProveedor");

        if (proveedorDAO.buscarPorId(
                idProveedor) == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Proveedor no encontrado.");

            return;
        }

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put(
                "idProveedor",
                idProveedor);

        resultado.put(
                "compras",
                convertirCompras(
                        compraDAO.listarPorProveedor(
                                idProveedor)));

        resultado.put(
                "totalCompras",
                compraDAO.obtenerComprasProveedor(
                        idProveedor));

        resultado.put(
                "saldoPendiente",
                compraDAO.obtenerSaldoProveedor(
                        idProveedor));

        escribirJson(response, resultado);
    }

    private void mostrarUltimoCosto(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        int idIngrediente =
                obtenerId(
                        request,
                        "idIngrediente");

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put(
                "idIngrediente",
                idIngrediente);

        resultado.put(
                "ultimoCosto",
                compraDAO.obtenerUltimoCosto(
                        idIngrediente));

        escribirJson(response, resultado);
    }

    private void mostrarResumenPeriodo(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        LocalDate[] periodo =
                obtenerPeriodo(request);

        LocalDate inicio = periodo[0];

        LocalDate fin = periodo[1];

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put(
                "fechaInicio",
                inicio);

        resultado.put(
                "fechaFin",
                fin);

        resultado.put(
                "totalCompras",
                compraDAO.obtenerComprasPeriodo(
                        inicio,
                        fin));

        resultado.put(
                "totalPagos",
                compraDAO.obtenerPagosPeriodo(
                        inicio,
                        fin));

        resultado.put(
                "compras",
                convertirCompras(
                        compraDAO.listarPorPeriodo(
                                inicio,
                                fin)));

        resultado.put(
                "pagos",
                convertirCompras(
                        compraDAO.listarPagadasPorPeriodo(
                                inicio,
                                fin)));

        resultado.put(
                "comprasPorProveedor",
                compraDAO.obtenerComprasPorProveedor(
                        inicio,
                        fin));

        escribirJson(response, resultado);
    }

    private List<Map<String, Object>>
            obtenerProveedoresActivos()
            throws SQLException {

        List<Map<String, Object>> resultado =
                new ArrayList<>();

        for (var proveedor :
                proveedorDAO.listarActivos()) {

            Map<String, Object> datos =
                    new LinkedHashMap<>();

            datos.put(
                    "idProveedor",
                    proveedor.getIdProveedor());

            datos.put(
                    "nombre",
                    proveedor.getNombre());

            resultado.add(datos);
        }

        return resultado;
    }

    private List<Map<String, Object>>
            obtenerIngredientesActivos()
            throws SQLException {

        List<Map<String, Object>> ingredientes =
                new ArrayList<>();

        String sql = """
            SELECT id_ingrediente,
                   codigo,
                   nombre,
                   categoria,
                   unidad,
                   existencia,
                   stock_minimo,
                   costo_unitario
            FROM ingredientes
            WHERE activo = 1
            ORDER BY categoria, nombre
            """;

        try (Connection cn =
                     Conexion.getConexion();

             PreparedStatement ps =
                     cn.prepareStatement(sql);

             ResultSet rs =
                     ps.executeQuery()) {

            while (rs.next()) {

                Map<String, Object> datos =
                        new LinkedHashMap<>();

                datos.put(
                        "idIngrediente",
                        rs.getInt("id_ingrediente"));

                datos.put(
                        "codigo",
                        rs.getString("codigo"));

                datos.put(
                        "nombre",
                        rs.getString("nombre"));

                datos.put(
                        "categoria",
                        rs.getString("categoria"));

                datos.put(
                        "unidad",
                        rs.getString("unidad"));

                datos.put(
                        "existencia",
                        rs.getBigDecimal("existencia"));

                datos.put(
                        "stockMinimo",
                        rs.getBigDecimal("stock_minimo"));

                datos.put(
                        "costoUnitario",
                        rs.getBigDecimal("costo_unitario"));

                ingredientes.add(datos);
            }
        }

        return ingredientes;
    }

    private List<Map<String, Object>> convertirCompras(
            List<Compra> compras) {

        List<Map<String, Object>> resultado =
                new ArrayList<>();

        for (Compra compra : compras) {

            resultado.add(
                    convertirCompra(
                            compra,
                            false));
        }

        return resultado;
    }

    private Map<String, Object> convertirCompra(
            Compra compra,
            boolean incluirDetalles) {

        Map<String, Object> datos =
                new LinkedHashMap<>();

        datos.put(
                "idCompra",
                compra.getIdCompra());

        datos.put(
                "folio",
                compra.getFolio());

        datos.put(
                "idProveedor",
                compra.getIdProveedor());

        datos.put(
                "nombreProveedor",
                compra.getProveedor() == null
                        ? null
                        : compra.getProveedor().getNombre());

        datos.put(
                "idUsuario",
                compra.getIdUsuario());

        datos.put(
                "nombreUsuario",
                compra.getUsuario() == null
                        ? null
                        : compra.getUsuario().getNombre());

        datos.put(
                "fechaCompra",
                compra.getFechaCompra());

        datos.put(
                "fechaRecepcion",
                compra.getFechaRecepcion());

        datos.put(
                "fechaVencimiento",
                compra.getFechaVencimiento());

        datos.put(
                "fechaPago",
                compra.getFechaPago());

        datos.put(
                "subtotal",
                compra.getSubtotal());

        datos.put(
                "descuento",
                compra.getDescuento());

        datos.put(
                "impuestos",
                compra.getImpuestos());

        datos.put(
                "total",
                compra.getTotal());

        datos.put(
                "metodoPago",
                compra.getMetodoPago());

        datos.put(
                "estado",
                compra.getEstado());

        datos.put(
                "estadoPago",
                compra.getEstadoPago());

        datos.put(
                "estadoPagoActual",
                obtenerEstadoPagoActual(compra));

        datos.put(
                "comprobante",
                compra.getComprobante());

        datos.put(
                "observaciones",
                compra.getObservaciones());

        datos.put(
                "puedeEditar",
                compra.puedeEditar());

        datos.put(
                "puedeRecibir",
                "Pendiente".equals(
                        compra.getEstado()) &&
                        !"Reembolsado".equals(
                                compra.getEstadoPago()));

        datos.put(
                "puedePagar",
                !"Cancelada".equals(
                        compra.getEstado()) &&
                        "Pendiente".equals(
                                compra.getEstadoPago()));

        datos.put(
                "puedeCancelar",
                "Pendiente".equals(
                        compra.getEstado()) &&
                        "Pendiente".equals(
                                compra.getEstadoPago()));

        datos.put(
                "puedeReembolsar",
                "Pendiente".equals(
                        compra.getEstado()) &&
                        "Pagado".equals(
                                compra.getEstadoPago()));

        if (incluirDetalles) {

            List<Map<String, Object>> detalles =
                    new ArrayList<>();

            if (compra.getDetalles() != null) {

                for (DetalleCompra detalle :
                        compra.getDetalles()) {

                    detalles.add(
                            convertirDetalle(detalle));
                }
            }

            datos.put(
                    "detalles",
                    detalles);
        }

        return datos;
    }

    private Map<String, Object> convertirDetalle(
            DetalleCompra detalle) {

        Map<String, Object> datos =
                new LinkedHashMap<>();

        datos.put(
                "idDetalleCompra",
                detalle.getIdDetalleCompra());

        datos.put(
                "idCompra",
                detalle.getIdCompra());

        datos.put(
                "idIngrediente",
                detalle.getIdIngrediente());

        datos.put(
                "nombreIngrediente",
                detalle.getIngrediente() == null
                        ? null
                        : detalle.getIngrediente().getNombre());

        datos.put(
                "unidad",
                detalle.getIngrediente() == null
                        ? null
                        : detalle.getIngrediente().getUnidad());

        datos.put(
                "cantidad",
                detalle.getCantidad());

        datos.put(
                "costoUnitario",
                detalle.getCostoUnitario());

        datos.put(
                "importe",
                detalle.getImporte());

        return datos;
    }

    private LocalDate[] obtenerPeriodo(
            HttpServletRequest request) {

        LocalDate inicio =
                convertirFecha(
                        obtenerParametro(
                                request,
                                "fechaInicio"),
                        false);

        LocalDate fin =
                convertirFecha(
                        obtenerParametro(
                                request,
                                "fechaFin"),
                        false);

        if (inicio == null &&
                fin == null) {

            LocalDate hoy =
                    LocalDate.now();

            inicio =
                    hoy.withDayOfMonth(1);

            fin = hoy;
        }

        if (inicio == null ||
                fin == null) {

            throw new IllegalArgumentException(
                    "Debes proporcionar ambas fechas.");
        }

        if (inicio.isAfter(fin)) {

            throw new IllegalArgumentException(
                    "La fecha inicial no puede ser posterior a la final.");
        }

        return new LocalDate[]{
            inicio,
            fin
        };
    }

    private LocalDate convertirFecha(
            String valor,
            boolean obligatorio) {

        valor = normalizar(valor);

        if (valor.isBlank()) {

            if (obligatorio) {

                throw new IllegalArgumentException(
                        "La fecha es obligatoria.");
            }

            return null;
        }

        try {

            LocalDate fecha =
                    LocalDate.parse(valor);

            if (fecha.getYear() < 1000 ||
                    fecha.getYear() > 9998) {

                throw new IllegalArgumentException(
                        "Fecha fuera del rango permitido.");
            }

            return fecha;

        } catch (DateTimeParseException e) {

            throw new IllegalArgumentException(
                    "Formato de fecha no válido.");
        }
    }

    private int obtenerAnio(
            HttpServletRequest request) {

        String valor =
                obtenerParametro(
                        request,
                        "anio");

        if (valor.isBlank()) {

            return LocalDate.now().getYear();
        }

        int anio =
                convertirId(valor);

        if (anio < 1000 ||
                anio > 9998) {

            throw new IllegalArgumentException(
                    "Año no válido.");
        }

        return anio;
    }

    private BigDecimal obtenerDecimal(
            String valor,
            int enteros,
            int decimales,
            boolean obligatorio) {

        valor = normalizar(valor);

        if (valor.isBlank()) {

            if (obligatorio) {

                throw new IllegalArgumentException(
                        "El importe es obligatorio.");
            }

            return BigDecimal.ZERO;
        }

        if (valor.length() > 30 ||
                !valor.matches(
                        "[0-9]+(\\.[0-9]+)?")) {

            throw new IllegalArgumentException(
                    "Valor numérico no válido.");
        }

        try {

            return validarDecimal(
                    new BigDecimal(valor),
                    enteros,
                    decimales,
                    obligatorio);

        } catch (NumberFormatException e) {

            throw new IllegalArgumentException(
                    "Valor numérico no válido.");
        }
    }

    private BigDecimal validarDecimal(
            BigDecimal valor,
            int enteros,
            int decimales,
            boolean obligatorio) {

        if (valor == null) {

            if (obligatorio) {

                throw new IllegalArgumentException(
                        "Falta un valor numérico obligatorio.");
            }

            return BigDecimal.ZERO.setScale(
                    decimales);
        }

        if (valor.signum() < 0) {

            throw new IllegalArgumentException(
                    "No se permiten valores negativos.");
        }

        if (valor.scale() > decimales ||
                valor.compareTo(
                        BigDecimal.TEN.pow(enteros)) >= 0) {

            throw new IllegalArgumentException(
                    "El valor supera la precisión permitida.");
        }

        return valor.setScale(
                decimales,
                RoundingMode.UNNECESSARY);
    }

    private HttpSession obtenerSesion(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        HttpSession sesion =
                request.getSession(false);

        if (sesion == null ||
                sesion.getAttribute("usuario") == null ||
                !(sesion.getAttribute("idUsuario")
                        instanceof Number)) {

            if ("POST".equals(
                    request.getMethod())) {

                escribirError(
                        response,
                        HttpServletResponse.SC_UNAUTHORIZED,
                        "Debes iniciar sesión.");

            } else {

                response.sendRedirect(
                        request.getContextPath() +
                        "/login");
            }

            return null;
        }

        if (!"ADMINISTRADOR".equals(
                sesion.getAttribute("rol"))) {

            escribirError(
                    response,
                    HttpServletResponse.SC_FORBIDDEN,
                    "No tienes permisos para gestionar compras.");

            return null;
        }

        int idUsuario =
                obtenerIdUsuario(sesion);

        String sql = """
            SELECT u.id_usuario
            FROM usuarios u
            INNER JOIN roles r
                ON u.id_rol = r.id_rol
            WHERE u.id_usuario = ?
            AND u.activo = 1
            AND UPPER(r.nombre) = 'ADMINISTRADOR'
            """;

        try (Connection cn =
                     Conexion.getConexion();

             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idUsuario);

            try (ResultSet rs =
                         ps.executeQuery()) {

                if (!rs.next()) {

                    sesion.invalidate();

                    escribirError(
                            response,
                            HttpServletResponse.SC_FORBIDDEN,
                            "Tu usuario ya no está autorizado.");

                    return null;
                }
            }
        }

        return sesion;
    }

    private int obtenerIdUsuario(
            HttpSession sesion) {

        Object valor =
                sesion.getAttribute("idUsuario");

        if (!(valor instanceof Number)) {

            throw new IllegalStateException(
                    "Sesión no válida.");
        }

        int idUsuario =
                ((Number) valor).intValue();

        if (idUsuario <= 0) {

            throw new IllegalStateException(
                    "Usuario no válido.");
        }

        return idUsuario;
    }

    private String normalizar(
            String valor) {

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

    private String obtenerFiltro(
            HttpServletRequest request,
            String nombre) {

        String valor =
                obtenerParametro(
                        request,
                        nombre);

        return "Todos".equalsIgnoreCase(valor) ||
                "Todas".equalsIgnoreCase(valor)
                ? ""
                : valor;
    }

    private String validarTexto(
            String valor,
            int maximo,
            boolean obligatorio) {

        valor = normalizar(valor);

        if (valor.isBlank()) {

            if (obligatorio) {

                throw new IllegalArgumentException(
                        "Falta un campo obligatorio.");
            }

            return null;
        }

        if (valor.length() > maximo) {

            throw new IllegalArgumentException(
                    "El texto supera el límite de " +
                    maximo + " caracteres.");
        }

        return valor;
    }

    private int convertirId(
            String valor) {

        try {

            int id =
                    Integer.parseInt(valor);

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
                obtenerParametro(
                        request,
                        nombre));
    }

    private Integer obtenerIdOpcional(
            HttpServletRequest request,
            String nombre) {

        String valor =
                obtenerParametro(
                        request,
                        nombre);

        if (valor.isBlank() ||
                "0".equals(valor)) {

            return null;
        }

        return convertirId(valor);
    }

    private void configurarRespuesta(
            HttpServletRequest request,
            HttpServletResponse response)
            throws java.io.UnsupportedEncodingException {

        request.setCharacterEncoding(
                "UTF-8");

        response.setCharacterEncoding(
                "UTF-8");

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
                "Error al gestionar compras",
                e);

        String mensaje =
                e.getMessage();

        if ("Usuario no autorizado".equals(
                mensaje)) {

            escribirError(
                    response,
                    HttpServletResponse.SC_FORBIDDEN,
                    "Usuario no autorizado.");

            return;
        }

        if ("Compra no encontrada".equals(
                mensaje)) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Compra no encontrada.");

            return;
        }

        if ("Proveedor inexistente o inactivo".equals(
                mensaje) ||
                "Ingrediente inexistente o inactivo".equals(
                        mensaje) ||
                "Ingrediente inactivo".equals(
                        mensaje) ||
                "Ingrediente no encontrado".equals(
                        mensaje)) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    "El proveedor o ingrediente seleccionado no está disponible.");

            return;
        }

        if ("La compra no esta pendiente".equals(
                mensaje) ||
                "La compra fue reembolsada".equals(
                        mensaje) ||
                "La compra no puede editarse".equals(
                        mensaje) ||
                "La compra no tiene detalles".equals(
                        mensaje) ||
                "Existencia superior al limite permitido".equals(
                        mensaje)) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    "La compra no puede procesarse en su estado actual.");

            return;
        }

        if (e.getErrorCode() == 1062) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    "El registro ya existe.");

            return;
        }

        if (e.getErrorCode() == 1205 ||
                e.getErrorCode() == 1213) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    "La operación entró en conflicto con otra transacción. Verifica el estado de la compra antes de reintentar.");

            return;
        }

        escribirError(
                response,
                HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                "No fue posible completar la operación de compras.");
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

        resultado.put(
                "exito",
                true);

        resultado.put(
                "mensaje",
                mensajeExito);

        escribirJson(
                response,
                resultado);
    }

    private void escribirError(
            HttpServletResponse response,
            int estado,
            String mensaje)
            throws IOException {

        response.setStatus(estado);

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put(
                "exito",
                false);

        resultado.put(
                "mensaje",
                mensaje);

        escribirJson(
                response,
                resultado);
    }

    private void escribirJson(
            HttpServletResponse response,
            Object datos)
            throws IOException {

        response.setContentType(
                "application/json;charset=UTF-8");

        response.getWriter()
                .write(
                        gson.toJson(datos));
    }

    private static class DatosCompra {

        private int idProveedor;

        private BigDecimal descuento;

        private BigDecimal impuestos;

        private String fechaVencimiento;

        private String fechaPago;

        private String metodoPago;

        private String estadoPago;

        private String comprobante;

        private String observaciones;

        private List<DatosDetalle> detalles;
    }

    private static class DatosDetalle {

        private int idIngrediente;

        private BigDecimal cantidad;

        private BigDecimal costoUnitario;
    }

    @Override
    public String getServletInfo() {

        return "Controlador de compras de Dulce Placer";
    }
}