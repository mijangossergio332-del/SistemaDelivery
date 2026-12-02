package controlador;

import dao.GastoDAO;
import modelo.Gasto;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;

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
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/gastos")
public class GastoServlet extends HttpServlet {

    private static final Logger LOGGER =
            Logger.getLogger(GastoServlet.class.getName());

    private static final Set<String> ESTADOS =
            Set.of(
                    "Pendiente",
                    "Pagado",
                    "Cancelado",
                    "Vencido"
            );

    private static final Set<String> CLASIFICACIONES =
            Set.of(
                    "Administrativo",
                    "Venta",
                    "Operativo",
                    "Financiero"
            );

    private static final Set<String> TIPOS =
            Set.of(
                    "Fijo",
                    "Variable"
            );

    private static final Set<String> METODOS_PAGO =
            Set.of(
                    "Efectivo",
                    "Transferencia",
                    "Tarjeta"
            );

    private final GastoDAO gastoDAO =
            new GastoDAO();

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

                case "listar":
                case "buscar":
                case "estado":
                case "categoria":
                case "clasificacion":
                case "tipo":
                case "periodo":

                    escribirJson(
                            response,
                            convertirGastos(
                                    obtenerGastos(request)));

                    break;

                case "pendientes":

                    escribirJson(
                            response,
                            convertirGastos(
                                    gastoDAO.listarPendientes()));

                    break;

                case "pagados":

                    escribirJson(
                            response,
                            convertirGastos(
                                    gastoDAO.listarPagados()));

                    break;

                case "cancelados":

                    escribirJson(
                            response,
                            convertirGastos(
                                    gastoDAO.listarCancelados()));

                    break;

                case "vencidos":

                    escribirJson(
                            response,
                            convertirGastos(
                                    gastoDAO.listarVencidos()));

                    break;

                case "porVencer":

                    mostrarPorVencer(request, response);

                    break;

                case "vencimientosHoy":

                    escribirJson(
                            response,
                            convertirGastos(
                                    gastoDAO.listarVencimientosHoy()));

                    break;

                case "fijos":

                    escribirJson(
                            response,
                            convertirGastos(
                                    gastoDAO.listarFijos()));

                    break;

                case "variables":

                    escribirJson(
                            response,
                            convertirGastos(
                                    gastoDAO.listarVariables()));

                    break;

                case "proveedor":

                    escribirJson(
                            response,
                            convertirGastos(
                                    gastoDAO.listarPorProveedor(
                                            obtenerId(
                                                    request,
                                                    "idProveedor"))));

                    break;

                case "usuario":

                    escribirJson(
                            response,
                            convertirGastos(
                                    gastoDAO.listarPorUsuario(
                                            obtenerId(
                                                    request,
                                                    "idUsuario"))));

                    break;

                case "metodoPago":

                    mostrarPorMetodoPago(request, response);

                    break;

                case "pagadosPorPeriodo":

                    LocalDate[] periodoPagos =
                            obtenerPeriodo(request);

                    escribirJson(
                            response,
                            convertirGastos(
                                    gastoDAO.listarPagadosPorPeriodo(
                                            periodoPagos[0],
                                            periodoPagos[1])));

                    break;

                case "hoy":

                    escribirJson(
                            response,
                            convertirGastos(
                                    gastoDAO.listarHoy()));

                    break;

                case "mes":

                    escribirJson(
                            response,
                            convertirGastos(
                                    gastoDAO.listarMes()));

                    break;

                case "categorias":

                    escribirJson(
                            response,
                            gastoDAO.listarCategorias());

                    break;

                case "resumen":

                    escribirJson(
                            response,
                            gastoDAO.obtenerResumen());

                    break;

                case "resumenPeriodo":

                    mostrarResumenPeriodo(request, response);

                    break;

                case "gastosPorCategoria":

                    LocalDate[] periodoCategoria =
                            obtenerPeriodo(request);

                    escribirJson(
                            response,
                            gastoDAO.obtenerGastosPorCategoria(
                                    periodoCategoria[0],
                                    periodoCategoria[1]));

                    break;

                case "gastosPorClasificacion":

                    LocalDate[] periodoClasificacion =
                            obtenerPeriodo(request);

                    escribirJson(
                            response,
                            gastoDAO.obtenerGastosPorClasificacion(
                                    periodoClasificacion[0],
                                    periodoClasificacion[1]));

                    break;

                case "gastosPorTipo":

                    LocalDate[] periodoTipo =
                            obtenerPeriodo(request);

                    escribirJson(
                            response,
                            gastoDAO.obtenerGastosPorTipo(
                                    periodoTipo[0],
                                    periodoTipo[1]));

                    break;

                case "egresosPorMetodoPago":

                    LocalDate[] periodoEgresos =
                            obtenerPeriodo(request);

                    escribirJson(
                            response,
                            gastoDAO.obtenerEgresosPorMetodoPago(
                                    periodoEgresos[0],
                                    periodoEgresos[1]));

                    break;

                case "gastosMensuales":

                    escribirJson(
                            response,
                            gastoDAO.obtenerGastosMensuales(
                                    obtenerAnio(request)));

                    break;

                case "gastosAnuales":

                    escribirJson(
                            response,
                            Map.of(
                                    "total",
                                    gastoDAO.obtenerGastosAnuales(
                                            obtenerAnio(request))));

                    break;

                case "vistaGastos":

                    LocalDate[] periodoVista =
                            obtenerPeriodo(request);

                    escribirJson(
                            response,
                            gastoDAO.obtenerVistaGastos(
                                    periodoVista[0],
                                    periodoVista[1]));

                    break;

                case "nuevo":

                    request.setAttribute(
                            "gasto",
                            new Gasto());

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

                    registrarGasto(
                            request,
                            response,
                            sesion);

                    break;

                case "actualizar":

                    actualizarGasto(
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

                    cancelarGasto(
                            request,
                            response,
                            sesion);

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

    private void registrarGasto(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpSession sesion)
            throws SQLException, IOException {

        Gasto gasto = new Gasto();

        gasto.setIdUsuario(
                obtenerIdUsuario(sesion));

        asignarDatosGasto(request, gasto);

        String estado =
                obtenerParametro(request, "estado");

        if (estado.isBlank()) {

            estado = "Pendiente";
        }

        if (!Set.of(
                "Pendiente",
                "Pagado").contains(estado)) {

            throw new IllegalArgumentException(
                    "El estado inicial del gasto no es válido.");
        }

        gasto.setEstado(estado);

        if ("Pagado".equals(estado)) {

            LocalDate fechaPago =
                    obtenerFecha(
                            request,
                            "fechaPago",
                            false);

            if (fechaPago == null) {

                fechaPago = LocalDate.now();
            }

            gasto.setFechaPago(fechaPago);

            gasto.setReferenciaPago(
                    obtenerTexto(
                            request,
                            "referenciaPago",
                            150,
                            false));

            validarDatosPago(
                    gasto.getMetodoPago(),
                    fechaPago,
                    gasto.getFechaGasto());

        } else {

            gasto.setFechaPago(null);

            gasto.setReferenciaPago(null);
        }

        validarGasto(gasto);

        boolean registrado =
                gastoDAO.registrar(gasto);

        if (!registrado) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    "No fue posible registrar el gasto.");

            return;
        }

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put("exito", true);

        resultado.put(
                "mensaje",
                "Gasto registrado correctamente.");

        resultado.put(
                "idGasto",
                gasto.getIdGasto());

        resultado.put(
                "folio",
                gasto.getFolio());

        resultado.put(
                "gasto",
                convertirGasto(gasto));

        response.setStatus(
                HttpServletResponse.SC_CREATED);

        escribirJson(response, resultado);
    }

    private void actualizarGasto(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpSession sesion)
            throws SQLException, IOException {

        int idGasto =
                obtenerId(request, "idGasto");

        Gasto gasto =
                gastoDAO.buscarPorId(idGasto);

        if (gasto == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Gasto no encontrado.");

            return;
        }

        if (!gasto.isPendiente()) {

            throw new IllegalStateException(
                    "Solo pueden modificarse los gastos pendientes.");
        }

        asignarDatosGasto(request, gasto);

        validarGasto(gasto);

        boolean actualizado =
                gastoDAO.actualizar(
                        gasto,
                        obtenerIdUsuario(sesion));

        responderOperacion(
                response,
                actualizado,
                "Gasto actualizado correctamente.",
                "No fue posible actualizar el gasto.");
    }

    private void asignarDatosGasto(
            HttpServletRequest request,
            Gasto gasto) {

        gasto.setIdProveedor(
                obtenerIdOpcional(
                        request,
                        "idProveedor"));

        gasto.setConcepto(
                obtenerTexto(
                        request,
                        "concepto",
                        200,
                        true));

        gasto.setCategoria(
                obtenerTexto(
                        request,
                        "categoria",
                        100,
                        true));

        gasto.setClasificacion(
                obtenerParametro(
                        request,
                        "clasificacion"));

        gasto.setTipo(
                obtenerParametro(
                        request,
                        "tipo"));

        gasto.setBeneficiario(
                obtenerTexto(
                        request,
                        "beneficiario",
                        150,
                        false));

        gasto.setImporte(
                obtenerImporte(
                        request,
                        "importe"));

        gasto.setFechaGasto(
                obtenerFecha(
                        request,
                        "fechaGasto",
                        true));

        gasto.setFechaVencimiento(
                obtenerFecha(
                        request,
                        "fechaVencimiento",
                        false));

        gasto.setMetodoPago(
                obtenerTexto(
                        request,
                        "metodoPago",
                        30,
                        false));

        gasto.setComprobante(
                obtenerTexto(
                        request,
                        "comprobante",
                        100,
                        false));

        gasto.setReferencia(
                obtenerTexto(
                        request,
                        "referencia",
                        150,
                        false));

        gasto.setObservaciones(
                obtenerTexto(
                        request,
                        "observaciones",
                        500,
                        false));
    }

    private void validarGasto(
            Gasto gasto) {

        if (!CLASIFICACIONES.contains(
                gasto.getClasificacion())) {

            throw new IllegalArgumentException(
                    "Clasificación de gasto no válida.");
        }

        if (!TIPOS.contains(
                gasto.getTipo())) {

            throw new IllegalArgumentException(
                    "Tipo de gasto no válido.");
        }

        if (gasto.getImporte() == null ||
                gasto.getImporte().signum() <= 0) {

            throw new IllegalArgumentException(
                    "El importe debe ser mayor que cero.");
        }

        if (gasto.getFechaGasto() == null) {

            throw new IllegalArgumentException(
                    "Debes indicar la fecha del gasto.");
        }

        if (gasto.getFechaGasto().isAfter(
                LocalDate.now())) {

            throw new IllegalArgumentException(
                    "La fecha del gasto no puede ser futura.");
        }

        if (gasto.getFechaVencimiento() != null &&
                gasto.getFechaVencimiento().isBefore(
                        gasto.getFechaGasto())) {

            throw new IllegalArgumentException(
                    "El vencimiento no puede ser anterior al gasto.");
        }

        if (gasto.getMetodoPago() != null &&
                !METODOS_PAGO.contains(
                        gasto.getMetodoPago())) {

            throw new IllegalArgumentException(
                    "Método de pago no válido.");
        }

        if (!gasto.esValido()) {

            throw new IllegalArgumentException(
                    "Los datos del gasto no son válidos.");
        }
    }

    private void registrarPago(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpSession sesion)
            throws SQLException, IOException {

        int idGasto =
                obtenerId(request, "idGasto");

        Gasto gasto =
                gastoDAO.buscarPorId(idGasto);

        if (gasto == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Gasto no encontrado.");

            return;
        }

        if (!gasto.isPendiente()) {

            throw new IllegalStateException(
                    "Solo pueden pagarse los gastos pendientes.");
        }

        String metodoPago =
                obtenerParametro(
                        request,
                        "metodoPago");

        LocalDate fechaPago =
                obtenerFecha(
                        request,
                        "fechaPago",
                        false);

        if (fechaPago == null) {

            fechaPago = LocalDate.now();
        }

        String referenciaPago =
                obtenerTexto(
                        request,
                        "referenciaPago",
                        150,
                        false);

        validarDatosPago(
                metodoPago,
                fechaPago,
                gasto.getFechaGasto());

        boolean registrado =
                gastoDAO.registrarPago(
                        idGasto,
                        obtenerIdUsuario(sesion),
                        metodoPago,
                        fechaPago,
                        referenciaPago);

        responderOperacion(
                response,
                registrado,
                "Pago del gasto registrado correctamente.",
                "No fue posible registrar el pago.");
    }

    private void validarDatosPago(
            String metodoPago,
            LocalDate fechaPago,
            LocalDate fechaGasto) {

        if (metodoPago == null ||
                !METODOS_PAGO.contains(metodoPago)) {

            throw new IllegalArgumentException(
                    "Método de pago no válido.");
        }

        if (fechaPago == null ||
                fechaPago.isAfter(LocalDate.now())) {

            throw new IllegalArgumentException(
                    "La fecha de pago no es válida.");
        }

        if (fechaGasto == null ||
                fechaPago.isBefore(fechaGasto)) {

            throw new IllegalArgumentException(
                    "La fecha de pago no puede ser anterior al gasto.");
        }
    }

    private void cancelarGasto(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpSession sesion)
            throws SQLException, IOException {

        int idGasto =
                obtenerId(request, "idGasto");

        String motivo =
                obtenerTexto(
                        request,
                        "motivo",
                        300,
                        true);

        Gasto gasto =
                gastoDAO.buscarPorId(idGasto);

        if (gasto == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Gasto no encontrado.");

            return;
        }

        if (!gasto.isPendiente()) {

            throw new IllegalStateException(
                    "Solo pueden cancelarse los gastos pendientes.");
        }

        String observaciones =
                gasto.getObservaciones();

        String textoCancelacion =
                "Cancelacion: " + motivo;

        if (observaciones != null &&
                !observaciones.isEmpty()) {

            textoCancelacion +=
                    " | " + observaciones;
        }

        if (textoCancelacion.length() > 500) {

            throw new IllegalArgumentException(
                    "El motivo y las observaciones superan los 500 caracteres.");
        }

        boolean cancelado =
                gastoDAO.cancelar(
                        idGasto,
                        obtenerIdUsuario(sesion),
                        motivo);

        responderOperacion(
                response,
                cancelado,
                "Gasto cancelado correctamente.",
                "No fue posible cancelar el gasto.");
    }

    private List<Gasto> obtenerGastos(
            HttpServletRequest request)
            throws SQLException {

        String buscar =
                obtenerParametro(request, "buscar");

        String estado =
                obtenerFiltro(request, "estado");

        String categoria =
                obtenerFiltro(request, "categoria");

        String clasificacion =
                obtenerFiltro(request, "clasificacion");

        String tipo =
                obtenerFiltro(request, "tipo");

        String metodoPago =
                obtenerFiltro(request, "metodoPago");

        Integer idProveedor =
                obtenerIdOpcional(
                        request,
                        "idProveedor");

        if (buscar.length() > 200 ||
                categoria.length() > 100) {

            throw new IllegalArgumentException(
                    "El texto de búsqueda es demasiado largo.");
        }

        if (!estado.isBlank() &&
                !ESTADOS.contains(estado)) {

            throw new IllegalArgumentException(
                    "Estado no válido.");
        }

        if (!clasificacion.isBlank() &&
                !CLASIFICACIONES.contains(clasificacion)) {

            throw new IllegalArgumentException(
                    "Clasificación no válida.");
        }

        if (!tipo.isBlank() &&
                !TIPOS.contains(tipo)) {

            throw new IllegalArgumentException(
                    "Tipo de gasto no válido.");
        }

        if (!metodoPago.isBlank() &&
                !METODOS_PAGO.contains(metodoPago)) {

            throw new IllegalArgumentException(
                    "Método de pago no válido.");
        }

        LocalDate[] periodo = null;

        if (!obtenerParametro(
                request, "fechaInicio").isBlank() ||
                !obtenerParametro(
                        request, "fechaFin").isBlank()) {

            periodo = obtenerPeriodo(request);
        }

        List<Gasto> gastos;

        if (!buscar.isBlank()) {

            gastos = gastoDAO.buscar(buscar);

        } else if (periodo != null) {

            gastos = gastoDAO.listarPorPeriodo(
                    periodo[0],
                    periodo[1]);

        } else if (!estado.isBlank()) {

            gastos = gastoDAO.listarPorEstado(estado);

        } else if (!categoria.isBlank()) {

            gastos = gastoDAO.listarPorCategoria(categoria);

        } else if (!clasificacion.isBlank()) {

            gastos = gastoDAO.listarPorClasificacion(
                    clasificacion);

        } else if (!tipo.isBlank()) {

            gastos = gastoDAO.listarPorTipo(tipo);

        } else if (idProveedor != null) {

            gastos = gastoDAO.listarPorProveedor(
                    idProveedor);

        } else if (!metodoPago.isBlank()) {

            gastos = gastoDAO.listarPorMetodoPago(
                    metodoPago);

        } else {

            gastos = gastoDAO.listar();
        }

        if (!estado.isBlank()) {

            gastos = gastos.stream()
                    .filter(gasto -> {

                        if ("Vencido".equals(estado)) {

                            return "Vencido".equals(
                                    obtenerEstadoActual(gasto));
                        }

                        return estado.equals(
                                gasto.getEstado());
                    })
                    .toList();
        }

        if (!categoria.isBlank()) {

            gastos = gastos.stream()
                    .filter(gasto ->
                            categoria.equalsIgnoreCase(
                                    gasto.getCategoria()))
                    .toList();
        }

        if (!clasificacion.isBlank()) {

            gastos = gastos.stream()
                    .filter(gasto ->
                            clasificacion.equals(
                                    gasto.getClasificacion()))
                    .toList();
        }

        if (!tipo.isBlank()) {

            gastos = gastos.stream()
                    .filter(gasto ->
                            tipo.equals(
                                    gasto.getTipo()))
                    .toList();
        }

        if (!metodoPago.isBlank()) {

            gastos = gastos.stream()
                    .filter(gasto ->
                            metodoPago.equals(
                                    gasto.getMetodoPago()) &&
                            "Pagado".equals(
                                    gasto.getEstado()))
                    .toList();
        }

        if (idProveedor != null) {

            gastos = gastos.stream()
                    .filter(gasto ->
                            idProveedor.equals(
                                    gasto.getIdProveedor()))
                    .toList();
        }

        if (periodo != null) {

            LocalDate inicio = periodo[0];
            LocalDate fin = periodo[1];

            gastos = gastos.stream()
                    .filter(gasto ->
                            gasto.getFechaGasto() != null &&
                            !gasto.getFechaGasto().isBefore(inicio) &&
                            !gasto.getFechaGasto().isAfter(fin))
                    .toList();
        }

        return gastos;
    }

    private String obtenerEstadoActual(
            Gasto gasto) {

        if ("Pendiente".equals(
                gasto.getEstado()) &&
                gasto.getFechaVencimiento() != null &&
                gasto.getFechaVencimiento().isBefore(
                        LocalDate.now())) {

            return "Vencido";
        }

        return gasto.getEstado();
    }

    private void administrar(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, ServletException, IOException {

        List<Gasto> gastos =
                obtenerGastos(request);

        request.setAttribute(
                "gastos",
                gastos);

        request.setAttribute(
                "categorias",
                gastoDAO.listarCategorias());

        request.setAttribute(
                "clasificaciones",
                CLASIFICACIONES);

        request.setAttribute(
                "tipos",
                TIPOS);

        request.setAttribute(
                "metodosPago",
                METODOS_PAGO);

        Map<String, Object> resumen =
                gastoDAO.obtenerResumen();

        for (Map.Entry<String, Object> entrada :
                resumen.entrySet()) {

            request.setAttribute(
                    entrada.getKey(),
                    entrada.getValue());
        }

        request.setAttribute(
                "gastosPorVencer",
                gastoDAO.listarPorVencer(7));

        request.setAttribute(
                "totalPorVencer",
                gastoDAO.obtenerTotalPorVencer(7));

        request.setAttribute(
                "gastosVencidos",
                gastoDAO.listarVencidos());

        request.setAttribute(
                "buscar",
                obtenerParametro(request, "buscar"));

        request.setAttribute(
                "estadoSeleccionado",
                obtenerParametro(request, "estado"));

        request.setAttribute(
                "categoriaSeleccionada",
                obtenerParametro(request, "categoria"));

        request.setAttribute(
                "clasificacionSeleccionada",
                obtenerParametro(request, "clasificacion"));

        request.setAttribute(
                "tipoSeleccionado",
                obtenerParametro(request, "tipo"));

        request.setAttribute(
                "metodoPagoSeleccionado",
                obtenerParametro(request, "metodoPago"));

        request.setAttribute(
                "fechaInicio",
                obtenerParametro(request, "fechaInicio"));

        request.setAttribute(
                "fechaFin",
                obtenerParametro(request, "fechaFin"));

        LocalDate hoy =
                LocalDate.now();

        LocalDate inicioMes =
                hoy.withDayOfMonth(1);

        LocalDate finMes =
                hoy.withDayOfMonth(
                        hoy.lengthOfMonth());

        request.setAttribute(
                "gastosFijosMes",
                gastoDAO.obtenerGastosFijos(
                        inicioMes,
                        finMes));

        request.setAttribute(
                "gastosVariablesMes",
                gastoDAO.obtenerGastosVariables(
                        inicioMes,
                        finMes));

        request.setAttribute(
                "gastosPorCategoria",
                gastoDAO.obtenerGastosPorCategoria(
                        inicioMes,
                        finMes));

        request.setAttribute(
                "gastosPorClasificacion",
                gastoDAO.obtenerGastosPorClasificacion(
                        inicioMes,
                        finMes));

        request.getRequestDispatcher("/gastos.jsp")
                .forward(request, response);
    }

    private void mostrarDetalle(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        int idGasto =
                obtenerId(request, "idGasto");

        Gasto gasto =
                gastoDAO.buscarPorId(idGasto);

        responderDetalle(response, gasto);
    }

    private void buscarPorFolio(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        String folio =
                obtenerTexto(
                        request,
                        "folio",
                        25,
                        true);

        Gasto gasto =
                gastoDAO.buscarPorFolio(folio);

        responderDetalle(response, gasto);
    }

    private void responderDetalle(
            HttpServletResponse response,
            Gasto gasto)
            throws IOException {

        if (gasto == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Gasto no encontrado.");

            return;
        }

        escribirJson(
                response,
                convertirGasto(gasto));
    }

    private void mostrarEdicion(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, ServletException, IOException {

        int idGasto =
                obtenerId(request, "idGasto");

        Gasto gasto =
                gastoDAO.buscarPorId(idGasto);

        if (gasto == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Gasto no encontrado.");

            return;
        }

        if (!gasto.isPendiente()) {

            throw new IllegalStateException(
                    "El gasto no puede modificarse.");
        }

        request.setAttribute(
                "gasto",
                gasto);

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
                obtenerParametro(request, "dias");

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
                "gastos",
                convertirGastos(
                        gastoDAO.listarPorVencer(dias)));

        resultado.put(
                "total",
                gastoDAO.obtenerTotalPorVencer(dias));

        escribirJson(response, resultado);
    }

    private void mostrarPorMetodoPago(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        String metodoPago =
                obtenerParametro(
                        request,
                        "metodoPago");

        if (!METODOS_PAGO.contains(metodoPago)) {

            throw new IllegalArgumentException(
                    "Método de pago no válido.");
        }

        escribirJson(
                response,
                convertirGastos(
                        gastoDAO.listarPorMetodoPago(
                                metodoPago)));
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
                "totalGastos",
                gastoDAO.obtenerGastosPeriodo(
                        inicio,
                        fin));

        resumen.put(
                "totalEgresos",
                gastoDAO.obtenerEgresosPeriodo(
                        inicio,
                        fin));

        resumen.put(
                "gastosFijos",
                gastoDAO.obtenerGastosFijos(
                        inicio,
                        fin));

        resumen.put(
                "gastosVariables",
                gastoDAO.obtenerGastosVariables(
                        inicio,
                        fin));

        resumen.put(
                "gastosAdministrativos",
                gastoDAO.obtenerGastosAdministrativos(
                        inicio,
                        fin));

        resumen.put(
                "gastosVenta",
                gastoDAO.obtenerGastosVenta(
                        inicio,
                        fin));

        resumen.put(
                "gastosOperativos",
                gastoDAO.obtenerGastosOperativos(
                        inicio,
                        fin));

        resumen.put(
                "gastosFinancieros",
                gastoDAO.obtenerGastosFinancieros(
                        inicio,
                        fin));

        resumen.put(
                "gastosPorCategoria",
                gastoDAO.obtenerGastosPorCategoria(
                        inicio,
                        fin));

        resumen.put(
                "gastosPorClasificacion",
                gastoDAO.obtenerGastosPorClasificacion(
                        inicio,
                        fin));

        resumen.put(
                "gastosPorTipo",
                gastoDAO.obtenerGastosPorTipo(
                        inicio,
                        fin));

        resumen.put(
                "egresosPorMetodoPago",
                gastoDAO.obtenerEgresosPorMetodoPago(
                        inicio,
                        fin));

        escribirJson(response, resumen);
    }

    private List<Map<String, Object>> convertirGastos(
            List<Gasto> gastos) {

        List<Map<String, Object>> resultado =
                new ArrayList<>();

        for (Gasto gasto : gastos) {

            resultado.add(
                    convertirGasto(gasto));
        }

        return resultado;
    }

    private Map<String, Object> convertirGasto(
            Gasto gasto) {

        Map<String, Object> datos =
                new LinkedHashMap<>();

        datos.put(
                "idGasto",
                gasto.getIdGasto());

        datos.put(
                "folio",
                gasto.getFolio());

        datos.put(
                "idUsuario",
                gasto.getIdUsuario());

        datos.put(
                "idProveedor",
                gasto.getIdProveedor());

        datos.put(
                "concepto",
                gasto.getConcepto());

        datos.put(
                "categoria",
                gasto.getCategoria());

        datos.put(
                "clasificacion",
                gasto.getClasificacion());

        datos.put(
                "tipo",
                gasto.getTipo());

        datos.put(
                "beneficiario",
                gasto.getBeneficiario());

        datos.put(
                "importe",
                gasto.getImporte());

        datos.put(
                "fechaGasto",
                gasto.getFechaGasto());

        datos.put(
                "fechaVencimiento",
                gasto.getFechaVencimiento());

        datos.put(
                "fechaPago",
                gasto.getFechaPago());

        datos.put(
                "metodoPago",
                gasto.getMetodoPago());

        datos.put(
                "estado",
                gasto.getEstado());

        datos.put(
                "estadoActual",
                obtenerEstadoActual(gasto));

        datos.put(
                "comprobante",
                gasto.getComprobante());

        datos.put(
                "referencia",
                gasto.getReferencia());

        datos.put(
                "referenciaPago",
                gasto.getReferenciaPago());

        datos.put(
                "observaciones",
                gasto.getObservaciones());

        datos.put(
                "fechaRegistro",
                gasto.getFechaRegistro());

        datos.put(
                "nombreUsuario",
                gasto.getUsuario() == null
                        ? null
                        : gasto.getUsuario().getNombre());

        return datos;
    }

    private LocalDate[] obtenerPeriodo(
            HttpServletRequest request) {

        LocalDate inicio =
                obtenerFecha(
                        request,
                        "fechaInicio",
                        false);

        LocalDate fin =
                obtenerFecha(
                        request,
                        "fechaFin",
                        false);

        if (inicio == null && fin == null) {

            LocalDate hoy = LocalDate.now();

            inicio = hoy.withDayOfMonth(1);

            fin = hoy;
        }

        if (inicio == null || fin == null) {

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

    private LocalDate obtenerFecha(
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

            LocalDate fecha =
                    LocalDate.parse(valor);

            if (fecha.getYear() < 1000 ||
                    fecha.getYear() > 9999) {

                throw new IllegalArgumentException(
                        "Fecha fuera del rango permitido.");
            }

            return fecha;

        } catch (DateTimeParseException e) {

            throw new IllegalArgumentException(
                    "Fecha no válida: " + nombre);
        }
    }

    private int obtenerAnio(
            HttpServletRequest request) {

        String valor =
                obtenerParametro(request, "anio");

        if (valor.isBlank()) {

            return LocalDate.now().getYear();
        }

        int anio = convertirId(valor);

        if (anio < 1000 || anio > 9999) {

            throw new IllegalArgumentException(
                    "Año no válido.");
        }

        return anio;
    }

    private BigDecimal obtenerImporte(
            HttpServletRequest request,
            String nombre) {

        String valor =
                obtenerParametro(request, nombre);

        if (valor.isBlank() ||
                valor.length() > 15 ||
                !valor.matches("[0-9]+(\\.[0-9]{1,2})?")) {

            throw new IllegalArgumentException(
                    "Importe no válido.");
        }

        try {

            BigDecimal importe =
                    new BigDecimal(valor);

            if (importe.signum() <= 0 ||
                    importe.compareTo(
                            new BigDecimal(
                                    "999999999999.99")) > 0) {

                throw new IllegalArgumentException(
                        "El importe está fuera del rango permitido.");
            }

            return importe;

        } catch (NumberFormatException e) {

            throw new IllegalArgumentException(
                    "Importe no válido.");
        }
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

        if (!"ADMINISTRADOR".equals(
                sesion.getAttribute("rol"))) {

            escribirError(
                    response,
                    HttpServletResponse.SC_FORBIDDEN,
                    "No tienes permisos para acceder al módulo de gastos.");

            return null;
        }

        if (((Number) sesion.getAttribute(
                "idUsuario")).intValue() <= 0) {

            escribirError(
                    response,
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Sesión no válida.");

            return null;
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

        int id =
                ((Number) valor).intValue();

        if (id <= 0) {

            throw new IllegalStateException(
                    "Usuario no válido.");
        }

        return id;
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

    private String obtenerFiltro(
            HttpServletRequest request,
            String nombre) {

        String valor =
                obtenerParametro(request, nombre);

        return "Todos".equalsIgnoreCase(valor)
                || "Todas".equalsIgnoreCase(valor)
                ? ""
                : valor;
    }

    private String obtenerTexto(
            HttpServletRequest request,
            String nombre,
            int maximo,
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

        if (valor.length() > maximo) {

            throw new IllegalArgumentException(
                    "El campo " + nombre +
                    " supera el límite permitido.");
        }

        return valor;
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
                    "Identificador no válido.");
        }
    }

    private int obtenerId(
            HttpServletRequest request,
            String nombre) {

        return convertirId(
                obtenerParametro(request, nombre));
    }

    private Integer obtenerIdOpcional(
            HttpServletRequest request,
            String nombre) {

        String valor =
                obtenerParametro(request, nombre);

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
                "Error al gestionar gastos",
                e);

        String mensaje =
                e.getMessage();

        if ("Usuario no autorizado para gestionar gastos"
                .equals(mensaje)) {

            escribirError(
                    response,
                    HttpServletResponse.SC_FORBIDDEN,
                    "Usuario no autorizado.");

            return;
        }

        if ("Proveedor no encontrado".equals(mensaje)) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Proveedor no encontrado.");

            return;
        }

        if (e.getErrorCode() == 1062) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    "El registro ya existe.");

            return;
        }

        escribirError(
                response,
                HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                "No fue posible completar la operación de gastos.");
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

        return "Controlador de gastos de Dulce Placer";
    }
}