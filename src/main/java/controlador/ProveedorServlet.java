package controlador;

import conexion.Conexion;
import dao.ProveedorDAO;
import dao.InventarioDAO;
import modelo.Proveedor;
import modelo.Compra;
import modelo.Ingrediente;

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
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/proveedores")
public class ProveedorServlet extends HttpServlet {

    private static final Logger LOGGER =
            Logger.getLogger(
                    ProveedorServlet.class.getName());

    private static final BigDecimal PRECIO_MAXIMO =
            new BigDecimal("9999999999.9999");

    private final ProveedorDAO proveedorDAO =
            new ProveedorDAO();

    private final InventarioDAO inventarioDAO =
            new InventarioDAO();

    private final Gson gson = new GsonBuilder()
            .serializeNulls()
            .registerTypeAdapter(
                    LocalDate.class,
                    (JsonSerializer<LocalDate>)
                            (fecha, tipo, contexto) ->
                                    new JsonPrimitive(
                                            fecha.toString()))
            .registerTypeAdapter(
                    LocalDateTime.class,
                    (JsonSerializer<LocalDateTime>)
                            (fecha, tipo, contexto) ->
                                    new JsonPrimitive(
                                            fecha.toString()))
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
                    obtenerParametro(
                            request,
                            "accion");

            switch (accion) {

                case "detalle":

                    mostrarDetalle(
                            request,
                            response);

                    break;

                case "codigo":

                    buscarPorCodigo(
                            request,
                            response);

                    break;

                case "rfc":

                    buscarPorRfc(
                            request,
                            response);

                    break;

                case "listar":
                case "buscar":
                case "ciudad":

                    escribirJson(
                            response,
                            convertirProveedores(
                                    obtenerProveedores(
                                            request)));

                    break;

                case "activos":

                    escribirJson(
                            response,
                            convertirProveedores(
                                    proveedorDAO.listarActivos()));

                    break;

                case "inactivos":

                    escribirJson(
                            response,
                            convertirProveedores(
                                    proveedorDAO.listarInactivos()));

                    break;

                case "conCredito":

                    escribirJson(
                            response,
                            convertirProveedores(
                                    proveedorDAO.listarConCredito()));

                    break;

                case "deContado":

                    escribirJson(
                            response,
                            convertirProveedores(
                                    proveedorDAO.listarDeContado()));

                    break;

                case "conAdeudos":

                    escribirJson(
                            response,
                            convertirProveedores(
                                    proveedorDAO.listarConAdeudos()));

                    break;

                case "conAdeudosVencidos":

                    escribirJson(
                            response,
                            convertirProveedores(
                                    proveedorDAO.listarConAdeudosVencidos()));

                    break;

                case "ingredientes":

                    mostrarIngredientes(
                            request,
                            response,
                            false);

                    break;

                case "ingredientesActivos":

                    mostrarIngredientes(
                            request,
                            response,
                            true);

                    break;

                case "ingredientesDisponibles":

                    escribirJson(
                            response,
                            convertirIngredientes(
                                    inventarioDAO.listarActivos()));

                    break;

                case "catalogo":

                    mostrarCatalogo(
                            request,
                            response);

                    break;

                case "precios":

                    mostrarPrecios(
                            request,
                            response);

                    break;

                case "ultimoPrecio":

                    mostrarUltimoPrecio(
                            request,
                            response);

                    break;

                case "porIngrediente":

                    mostrarProveedoresIngrediente(
                            request,
                            response);

                    break;

                case "compararPrecios":

                    compararPrecios(
                            request,
                            response);

                    break;

                case "proveedorMasEconomico":

                    mostrarProveedorMasEconomico(
                            request,
                            response);

                    break;

                case "precioMinimo":

                    mostrarPrecioMinimo(
                            request,
                            response);

                    break;

                case "historialCompras":

                    mostrarHistorialCompras(
                            request,
                            response);

                    break;

                case "resumenProveedor":

                    mostrarResumenProveedor(
                            request,
                            response);

                    break;

                case "cuentasPorPagar":

                    mostrarCuentasPorPagar(
                            request,
                            response);

                    break;

                case "ranking":

                    escribirJson(
                            response,
                            proveedorDAO.obtenerRankingProveedores());

                    break;

                case "resumen":

                    escribirJson(
                            response,
                            proveedorDAO.obtenerResumen());

                    break;

                case "nuevo":

                    request.setAttribute(
                            "proveedor",
                            new Proveedor());

                    request.setAttribute(
                            "modo",
                            "registrar");

                    administrar(
                            request,
                            response);

                    break;

                case "editar":

                    mostrarEdicion(
                            request,
                            response);

                    break;

                case "administrar":
                case "":

                    administrar(
                            request,
                            response);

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

            gestionarErrorSQL(
                    response,
                    e);
        }
    }

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        configurarRespuesta(
                request,
                response);

        try {

            HttpSession sesion =
                    obtenerSesion(
                            request,
                            response);

            if (sesion == null) {

                return;
            }

            int idUsuario =
                    obtenerIdUsuario(sesion);

            String accion =
                    obtenerParametro(
                            request,
                            "accion");

            switch (accion) {

                case "registrar":

                    registrarProveedor(
                            request,
                            response,
                            idUsuario);

                    break;

                case "actualizar":

                    actualizarProveedor(
                            request,
                            response,
                            idUsuario);

                    break;

                case "activar":

                    cambiarEstado(
                            request,
                            response,
                            idUsuario,
                            true);

                    break;

                case "desactivar":

                    cambiarEstado(
                            request,
                            response,
                            idUsuario,
                            false);

                    break;

                case "cambiarEstado":

                    cambiarEstado(
                            request,
                            response,
                            idUsuario,
                            obtenerEstadoActivo(
                                    request));

                    break;

                case "asociarIngrediente":

                    asociarIngrediente(
                            request,
                            response,
                            idUsuario);

                    break;

                case "actualizarPrecio":

                    actualizarPrecio(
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

            gestionarErrorSQL(
                    response,
                    e);
        }
    }

    private void registrarProveedor(
            HttpServletRequest request,
            HttpServletResponse response,
            int idUsuario)
            throws SQLException, IOException {

        Proveedor proveedor =
                new Proveedor();

        asignarDatosProveedor(
                request,
                proveedor);

        proveedor.setActivo(true);

        proveedor.normalizarDatos();

        validarProveedor(proveedor);

        if (proveedor.getCodigo() != null &&
                !proveedor.getCodigo().isBlank() &&
                proveedorDAO.existeCodigo(
                        proveedor.getCodigo())) {

            throw new IllegalStateException(
                    "El código del proveedor ya existe.");
        }

        boolean registrado =
                proveedorDAO.registrar(
                        proveedor,
                        idUsuario);

        if (!registrado) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    "No fue posible registrar el proveedor.");

            return;
        }

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put(
                "exito",
                true);

        resultado.put(
                "mensaje",
                "Proveedor registrado correctamente.");

        resultado.put(
                "idProveedor",
                proveedor.getIdProveedor());

        resultado.put(
                "codigo",
                proveedor.getCodigo());

        resultado.put(
                "nombre",
                proveedor.getNombre());

        resultado.put(
                "activo",
                true);

        response.setStatus(
                HttpServletResponse.SC_CREATED);

        escribirJson(
                response,
                resultado);
    }

    private void actualizarProveedor(
            HttpServletRequest request,
            HttpServletResponse response,
            int idUsuario)
            throws SQLException, IOException {

        int idProveedor =
                obtenerId(
                        request,
                        "idProveedor");

        Proveedor proveedor =
                proveedorDAO.buscarPorId(
                        idProveedor);

        if (proveedor == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Proveedor no encontrado.");

            return;
        }

        String codigoAnterior =
                proveedor.getCodigo();

        asignarDatosProveedor(
                request,
                proveedor);

        if (proveedor.getCodigo() == null ||
                proveedor.getCodigo().isBlank()) {

            proveedor.setCodigo(
                    codigoAnterior);
        }

        proveedor.normalizarDatos();

        validarProveedor(proveedor);

        if (proveedorDAO.existeCodigo(
                proveedor.getCodigo(),
                idProveedor)) {

            throw new IllegalStateException(
                    "El código pertenece a otro proveedor.");
        }

        boolean actualizado =
                proveedorDAO.actualizar(
                        proveedor,
                        idUsuario);

        responderOperacion(
                response,
                actualizado,
                "Proveedor actualizado correctamente.",
                "No fue posible actualizar el proveedor.");
    }

    private void asignarDatosProveedor(
            HttpServletRequest request,
            Proveedor proveedor) {

        String codigo =
                validarTexto(
                        obtenerParametro(
                                request,
                                "codigo"),
                        20,
                        false);

        if (codigo != null) {

            codigo =
                    codigo.toUpperCase(
                            Locale.ROOT);

            if (!codigo.matches(
                    "[A-Z0-9_-]+")) {

                throw new IllegalArgumentException(
                        "El código contiene caracteres no permitidos.");
            }
        }

        proveedor.setCodigo(codigo);

        proveedor.setNombre(
                validarTexto(
                        obtenerParametro(
                                request,
                                "nombre"),
                        150,
                        true));

        proveedor.setRazonSocial(
                validarTexto(
                        obtenerParametro(
                                request,
                                "razonSocial"),
                        200,
                        false));

        String rfc =
                validarTexto(
                        obtenerParametro(
                                request,
                                "rfc"),
                        13,
                        false);

        if (rfc != null) {

            rfc = rfc.toUpperCase(
                    Locale.ROOT);

            if (!rfc.matches(
                    "[A-ZÑ&]{3,4}[0-9]{6}[A-Z0-9]{3}")) {

                throw new IllegalArgumentException(
                        "El formato del RFC no es válido.");
            }
        }

        proveedor.setRfc(rfc);

        proveedor.setContacto(
                validarTexto(
                        obtenerParametro(
                                request,
                                "contacto"),
                        120,
                        false));

        String telefono =
                validarTexto(
                        obtenerParametro(
                                request,
                                "telefono"),
                        20,
                        false);

        if (telefono != null &&
                !telefono.matches(
                        "[0-9+()\\s-]{7,20}")) {

            throw new IllegalArgumentException(
                    "Número telefónico no válido.");
        }

        proveedor.setTelefono(telefono);

        String correo =
                validarTexto(
                        obtenerParametro(
                                request,
                                "correo"),
                        150,
                        false);

        if (correo != null) {

            correo = correo.toLowerCase(
                    Locale.ROOT);

            if (!correo.matches(
                    "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

                throw new IllegalArgumentException(
                        "Correo electrónico no válido.");
            }
        }

        proveedor.setCorreo(correo);

        proveedor.setDireccion(
                validarTexto(
                        obtenerParametro(
                                request,
                                "direccion"),
                        250,
                        false));

        proveedor.setCiudad(
                validarTexto(
                        obtenerParametro(
                                request,
                                "ciudad"),
                        100,
                        false));

        int diasCredito =
                obtenerDiasCredito(request);

        String condicionesPago =
                validarTexto(
                        obtenerParametro(
                                request,
                                "condicionesPago"),
                        150,
                        false);

        if (condicionesPago == null) {

            condicionesPago =
                    diasCredito > 0
                            ? "Crédito"
                            : "Contado";
        }

        if ("Contado".equalsIgnoreCase(
                condicionesPago) &&
                diasCredito > 0) {

            throw new IllegalArgumentException(
                    "Una condición de contado no puede tener días de crédito.");
        }

        if (("Crédito".equalsIgnoreCase(
                condicionesPago) ||
                "Credito".equalsIgnoreCase(
                        condicionesPago)) &&
                diasCredito == 0) {

            throw new IllegalArgumentException(
                    "Debes indicar los días de crédito.");
        }

        proveedor.setCondicionesPago(
                condicionesPago);

        proveedor.setDiasCredito(
                diasCredito);

        proveedor.setTiempoEntrega(
                validarTexto(
                        obtenerParametro(
                                request,
                                "tiempoEntrega"),
                        100,
                        false));

        proveedor.setObservaciones(
                validarTexto(
                        obtenerParametro(
                                request,
                                "observaciones"),
                        500,
                        false));
    }

    private void validarProveedor(
            Proveedor proveedor) {

        if (proveedor.getNombre() == null ||
                proveedor.getNombre().length() < 2) {

            throw new IllegalArgumentException(
                    "El nombre debe contener al menos dos caracteres.");
        }

        if (proveedor.getCodigo() != null &&
                !proveedor.esValido()) {

            throw new IllegalArgumentException(
                    String.join(
                            ", ",
                            proveedor.obtenerErroresValidacion()));
        }
    }

    private int obtenerDiasCredito(
            HttpServletRequest request) {

        String valor =
                obtenerParametro(
                        request,
                        "diasCredito");

        if (valor.isBlank()) {

            return 0;
        }

        try {

            int dias =
                    Integer.parseInt(valor);

            if (dias < 0 ||
                    dias > 365) {

                throw new IllegalArgumentException(
                        "Los días de crédito deben estar entre 0 y 365.");
            }

            return dias;

        } catch (NumberFormatException e) {

            throw new IllegalArgumentException(
                    "Número de días de crédito no válido.");
        }
    }

    private void cambiarEstado(
            HttpServletRequest request,
            HttpServletResponse response,
            int idUsuario,
            boolean activo)
            throws SQLException, IOException {

        int idProveedor =
                obtenerId(
                        request,
                        "idProveedor");

        Proveedor proveedor =
                proveedorDAO.buscarPorId(
                        idProveedor);

        if (proveedor == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Proveedor no encontrado.");

            return;
        }

        if (proveedor.isActivo() == activo) {

            responderOperacion(
                    response,
                    true,
                    activo
                            ? "El proveedor ya se encuentra activo."
                            : "El proveedor ya se encuentra inactivo.",
                    "");

            return;
        }

        boolean actualizado =
                proveedorDAO.cambiarEstado(
                        idProveedor,
                        activo,
                        idUsuario);

        if (!actualizado) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    "No fue posible cambiar el estado.");

            return;
        }

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put(
                "exito",
                true);

        resultado.put(
                "mensaje",
                activo
                        ? "Proveedor activado correctamente."
                        : "Proveedor desactivado correctamente.");

        resultado.put(
                "idProveedor",
                idProveedor);

        resultado.put(
                "activo",
                activo);

        resultado.put(
                "saldoPendiente",
                proveedor.getSaldoPendiente());

        resultado.put(
                "saldoVencido",
                proveedor.getSaldoVencido());

        if (!activo &&
                proveedor.getSaldoPendiente() != null &&
                proveedor.getSaldoPendiente().signum() > 0) {

            resultado.put(
                    "advertencia",
                    "El proveedor conserva obligaciones pendientes de pago.");
        }

        escribirJson(
                response,
                resultado);
    }

    private boolean obtenerEstadoActivo(
            HttpServletRequest request) {

        String valor =
                obtenerParametro(
                        request,
                        "activo")
                        .toLowerCase(Locale.ROOT);

        return switch (valor) {

            case "true", "1", "activo" -> true;

            case "false", "0", "inactivo" -> false;

            default -> throw new IllegalArgumentException(
                    "Estado del proveedor no válido.");
        };
    }

    private void asociarIngrediente(
            HttpServletRequest request,
            HttpServletResponse response,
            int idUsuario)
            throws SQLException, IOException {

        int idProveedor =
                obtenerId(
                        request,
                        "idProveedor");

        int idIngrediente =
                obtenerId(
                        request,
                        "idIngrediente");

        Proveedor proveedor =
                proveedorDAO.buscarPorId(
                        idProveedor);

        Ingrediente ingrediente =
                inventarioDAO.buscarPorId(
                        idIngrediente);

        if (proveedor == null ||
                ingrediente == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Proveedor o ingrediente no encontrado.");

            return;
        }

        if (!proveedor.isActivo() ||
                !ingrediente.isActivo()) {

            throw new IllegalStateException(
                    "El proveedor y el ingrediente deben estar activos.");
        }

        BigDecimal ultimoPrecio =
                obtenerPrecio(
                        request,
                        "ultimoPrecio",
                        false);

        if (proveedorDAO.suministraIngrediente(
                idProveedor,
                idIngrediente)) {

            throw new IllegalStateException(
                    "El ingrediente ya está asociado. Utiliza la opción de actualizar precio.");
        }

        boolean asociado =
                proveedorDAO.asociarIngrediente(
                        idProveedor,
                        idIngrediente,
                        ultimoPrecio,
                        idUsuario);

        if (!asociado) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    "No fue posible asociar el ingrediente.");

            return;
        }

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put(
                "exito",
                true);

        resultado.put(
                "mensaje",
                "Ingrediente asociado correctamente.");

        resultado.put(
                "idProveedor",
                idProveedor);

        resultado.put(
                "idIngrediente",
                idIngrediente);

        resultado.put(
                "ultimoPrecio",
                ultimoPrecio);

        response.setStatus(
                HttpServletResponse.SC_CREATED);

        escribirJson(
                response,
                resultado);
    }

    private void actualizarPrecio(
            HttpServletRequest request,
            HttpServletResponse response,
            int idUsuario)
            throws SQLException, IOException {

        int idProveedor =
                obtenerId(
                        request,
                        "idProveedor");

        int idIngrediente =
                obtenerId(
                        request,
                        "idIngrediente");

        Proveedor proveedor =
                proveedorDAO.buscarPorId(
                        idProveedor);

        Ingrediente ingrediente =
                inventarioDAO.buscarPorId(
                        idIngrediente);

        if (proveedor == null ||
                ingrediente == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Proveedor o ingrediente no encontrado.");

            return;
        }

        if (!proveedor.isActivo() ||
                !ingrediente.isActivo()) {

            throw new IllegalStateException(
                    "No se pueden actualizar precios de registros inactivos.");
        }

        if (!proveedorDAO.suministraIngrediente(
                idProveedor,
                idIngrediente)) {

            throw new IllegalStateException(
                    "El ingrediente no está asociado al proveedor.");
        }

        BigDecimal nuevoPrecio =
                obtenerPrecio(
                        request,
                        "ultimoPrecio",
                        true);

        BigDecimal precioAnterior =
                proveedorDAO.obtenerUltimoPrecio(
                        idProveedor,
                        idIngrediente);

        boolean actualizado =
                proveedorDAO.actualizarPrecioIngrediente(
                        idProveedor,
                        idIngrediente,
                        nuevoPrecio,
                        idUsuario);

        if (!actualizado) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    "No fue posible actualizar el precio.");

            return;
        }

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put(
                "exito",
                true);

        resultado.put(
                "mensaje",
                "Precio actualizado correctamente.");

        resultado.put(
                "idProveedor",
                idProveedor);

        resultado.put(
                "idIngrediente",
                idIngrediente);

        resultado.put(
                "precioAnterior",
                precioAnterior);

        resultado.put(
                "ultimoPrecio",
                nuevoPrecio);

        resultado.put(
                "diferencia",
                precioAnterior == null
                        ? null
                        : nuevoPrecio.subtract(
                                precioAnterior));

        escribirJson(
                response,
                resultado);
    }

    private BigDecimal obtenerPrecio(
            HttpServletRequest request,
            String nombre,
            boolean obligatorio) {

        String valor =
                obtenerParametro(
                        request,
                        nombre);

        if (valor.isBlank()) {

            if (obligatorio) {

                throw new IllegalArgumentException(
                        "El precio es obligatorio.");
            }

            return null;
        }

        if (valor.length() > 25 ||
                !valor.matches(
                        "[0-9]+(\\.[0-9]{1,4})?")) {

            throw new IllegalArgumentException(
                    "Formato de precio no válido.");
        }

        try {

            BigDecimal precio =
                    new BigDecimal(valor);

            if (precio.signum() < 0 ||
                    precio.compareTo(
                            PRECIO_MAXIMO) > 0) {

                throw new IllegalArgumentException(
                        "El precio está fuera del límite permitido.");
            }

            return precio;

        } catch (NumberFormatException e) {

            throw new IllegalArgumentException(
                    "Precio no válido.");
        }
    }

    private List<Proveedor> obtenerProveedores(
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

        String ciudad =
                obtenerFiltro(
                        request,
                        "ciudad");

        String condicion =
                obtenerFiltro(
                        request,
                        "condicionPago");

        String adeudo =
                obtenerFiltro(
                        request,
                        "adeudo");

        if (buscar.length() > 200 ||
                ciudad.length() > 100) {

            throw new IllegalArgumentException(
                    "El filtro de búsqueda es demasiado largo.");
        }

        if (!estado.isBlank() &&
                !Set.of(
                        "Activo",
                        "Inactivo").contains(estado)) {

            throw new IllegalArgumentException(
                    "Estado no válido.");
        }

        if (!condicion.isBlank() &&
                !Set.of(
                        "Contado",
                        "Crédito",
                        "Credito").contains(condicion)) {

            throw new IllegalArgumentException(
                    "Condición de pago no válida.");
        }

        if (!adeudo.isBlank() &&
                !Set.of(
                        "Con adeudos",
                        "Sin adeudos",
                        "Vencidos").contains(adeudo)) {

            throw new IllegalArgumentException(
                    "Filtro de adeudos no válido.");
        }

        List<Proveedor> proveedores;

        if (!buscar.isBlank()) {

            proveedores =
                    proveedorDAO.buscar(buscar);

        } else if (!ciudad.isBlank()) {

            proveedores =
                    proveedorDAO.listarPorCiudad(
                            ciudad);

        } else if ("Activo".equals(estado)) {

            proveedores =
                    proveedorDAO.listarActivos();

        } else if ("Inactivo".equals(estado)) {

            proveedores =
                    proveedorDAO.listarInactivos();

        } else if ("Con adeudos".equals(adeudo)) {

            proveedores =
                    proveedorDAO.listarConAdeudos();

        } else if ("Vencidos".equals(adeudo)) {

            proveedores =
                    proveedorDAO.listarConAdeudosVencidos();

        } else {

            proveedores =
                    proveedorDAO.listar();
        }

        if (!estado.isBlank()) {

            proveedores =
                    proveedores.stream()
                            .filter(proveedor ->
                                    "Activo".equals(estado)
                                            == proveedor.isActivo())
                            .toList();
        }

        if (!ciudad.isBlank()) {

            proveedores =
                    proveedores.stream()
                            .filter(proveedor ->
                                    proveedor.getCiudad() != null &&
                                    ciudad.equalsIgnoreCase(
                                            proveedor.getCiudad()))
                            .toList();
        }

        if (!condicion.isBlank()) {

            proveedores =
                    proveedores.stream()
                            .filter(proveedor -> {

                                if ("Contado".equals(condicion)) {

                                    return proveedor.getDiasCredito() == 0;
                                }

                                return proveedor.getDiasCredito() > 0;
                            })
                            .toList();
        }

        if (!adeudo.isBlank()) {

            proveedores =
                    proveedores.stream()
                            .filter(proveedor -> {

                                BigDecimal pendiente =
                                        valorSeguro(
                                                proveedor.getSaldoPendiente());

                                BigDecimal vencido =
                                        valorSeguro(
                                                proveedor.getSaldoVencido());

                                return switch (adeudo) {

                                    case "Con adeudos" ->
                                            pendiente.signum() > 0;

                                    case "Sin adeudos" ->
                                            pendiente.signum() == 0;

                                    case "Vencidos" ->
                                            vencido.signum() > 0;

                                    default -> true;
                                };
                            })
                            .toList();
        }

        return proveedores;
    }

    private void administrar(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, ServletException, IOException {

        request.setAttribute(
                "proveedores",
                obtenerProveedores(request));

        request.setAttribute(
                "ingredientes",
                inventarioDAO.listarActivos());

        request.setAttribute(
                "rankingProveedores",
                proveedorDAO.obtenerRankingProveedores());

        request.setAttribute(
                "cuentasPorPagar",
                proveedorDAO.obtenerCuentasPorPagar());

        request.setAttribute(
                "proveedoresConAdeudos",
                proveedorDAO.listarConAdeudos());

        request.setAttribute(
                "proveedoresVencidos",
                proveedorDAO.listarConAdeudosVencidos());

        Map<String, Object> resumen =
                proveedorDAO.obtenerResumen();

        request.setAttribute(
                "resumen",
                resumen);

        for (Map.Entry<String, Object> entrada :
                resumen.entrySet()) {

            request.setAttribute(
                    entrada.getKey(),
                    entrada.getValue());
        }

        List<String> ciudades =
                proveedorDAO.listar()
                        .stream()
                        .map(Proveedor::getCiudad)
                        .filter(ciudad ->
                                ciudad != null &&
                                !ciudad.isBlank())
                        .distinct()
                        .sorted(
                                String.CASE_INSENSITIVE_ORDER)
                        .toList();

        request.setAttribute(
                "ciudades",
                ciudades);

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
                "ciudadSeleccionada",
                obtenerParametro(
                        request,
                        "ciudad"));

        request.setAttribute(
                "condicionSeleccionada",
                obtenerParametro(
                        request,
                        "condicionPago"));

        request.setAttribute(
                "adeudoSeleccionado",
                obtenerParametro(
                        request,
                        "adeudo"));

        request.getRequestDispatcher(
                "/proveedores.jsp")
                .forward(
                        request,
                        response);
    }

    private void mostrarDetalle(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        int idProveedor =
                obtenerId(
                        request,
                        "idProveedor");

        Proveedor proveedor =
                proveedorDAO.buscarPorId(
                        idProveedor);

        responderDetalle(
                response,
                proveedor);
    }

    private void buscarPorCodigo(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        String codigo =
                validarTexto(
                        obtenerParametro(
                                request,
                                "codigo"),
                        20,
                        true);

        Proveedor proveedor =
                proveedorDAO.buscarPorCodigo(
                        codigo.toUpperCase(
                                Locale.ROOT));

        responderDetalle(
                response,
                proveedor);
    }

    private void buscarPorRfc(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        String rfc =
                validarTexto(
                        obtenerParametro(
                                request,
                                "rfc"),
                        13,
                        true);

        escribirJson(
                response,
                convertirProveedores(
                        proveedorDAO.buscarPorRfc(
                                rfc.toUpperCase(
                                        Locale.ROOT))));
    }

    private void responderDetalle(
            HttpServletResponse response,
            Proveedor proveedor)
            throws SQLException, IOException {

        if (proveedor == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Proveedor no encontrado.");

            return;
        }

        int idProveedor =
                proveedor.getIdProveedor();

        Map<String, Object> resultado =
                convertirProveedor(
                        proveedor);

        resultado.put(
                "catalogo",
                proveedorDAO.obtenerCatalogoProveedor(
                        idProveedor));

        resultado.put(
                "cantidadIngredientes",
                proveedorDAO.contarIngredientes(
                        idProveedor));

        resultado.put(
                "cantidadCompras",
                proveedorDAO.contarCompras(
                        idProveedor));

        resultado.put(
                "totalPagado",
                proveedorDAO.obtenerTotalPagado(
                        idProveedor));

        escribirJson(
                response,
                resultado);
    }

    private void mostrarEdicion(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, ServletException, IOException {

        int idProveedor =
                obtenerId(
                        request,
                        "idProveedor");

        Proveedor proveedor =
                proveedorDAO.buscarPorId(
                        idProveedor);

        if (proveedor == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Proveedor no encontrado.");

            return;
        }

        request.setAttribute(
                "proveedor",
                proveedor);

        request.setAttribute(
                "catalogoProveedor",
                proveedorDAO.obtenerCatalogoProveedor(
                        idProveedor));

        request.setAttribute(
                "modo",
                "actualizar");

        administrar(
                request,
                response);
    }

    private void mostrarIngredientes(
            HttpServletRequest request,
            HttpServletResponse response,
            boolean soloActivos)
            throws SQLException, IOException {

        int idProveedor =
                obtenerId(
                        request,
                        "idProveedor");

        if (!verificarProveedor(
                idProveedor,
                response)) {

            return;
        }

        List<Ingrediente> ingredientes =
                soloActivos
                        ? proveedorDAO.obtenerIngredientesActivos(
                                idProveedor)
                        : proveedorDAO.obtenerIngredientes(
                                idProveedor);

        escribirJson(
                response,
                convertirIngredientes(
                        ingredientes));
    }

    private void mostrarCatalogo(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        int idProveedor =
                obtenerId(
                        request,
                        "idProveedor");

        if (!verificarProveedor(
                idProveedor,
                response)) {

            return;
        }

        escribirJson(
                response,
                proveedorDAO.obtenerCatalogoProveedor(
                        idProveedor));
    }

    private void mostrarPrecios(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        int idProveedor =
                obtenerId(
                        request,
                        "idProveedor");

        if (!verificarProveedor(
                idProveedor,
                response)) {

            return;
        }

        escribirJson(
                response,
                proveedorDAO.obtenerPreciosProveedor(
                        idProveedor));
    }

    private void mostrarUltimoPrecio(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        int idProveedor =
                obtenerId(
                        request,
                        "idProveedor");

        int idIngrediente =
                obtenerId(
                        request,
                        "idIngrediente");

        if (!verificarProveedor(
                idProveedor,
                response) ||
                !verificarIngrediente(
                        idIngrediente,
                        response)) {

            return;
        }

        boolean asociado =
                proveedorDAO.suministraIngrediente(
                        idProveedor,
                        idIngrediente);

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put(
                "idProveedor",
                idProveedor);

        resultado.put(
                "idIngrediente",
                idIngrediente);

        resultado.put(
                "asociado",
                asociado);

        resultado.put(
                "ultimoPrecio",
                asociado
                        ? proveedorDAO.obtenerUltimoPrecio(
                                idProveedor,
                                idIngrediente)
                        : null);

        escribirJson(
                response,
                resultado);
    }

    private void mostrarProveedoresIngrediente(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        int idIngrediente =
                obtenerId(
                        request,
                        "idIngrediente");

        if (!verificarIngrediente(
                idIngrediente,
                response)) {

            return;
        }

        escribirJson(
                response,
                convertirProveedores(
                        proveedorDAO.listarPorIngrediente(
                                idIngrediente)));
    }

    private void compararPrecios(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        int idIngrediente =
                obtenerId(
                        request,
                        "idIngrediente");

        Ingrediente ingrediente =
                inventarioDAO.buscarPorId(
                        idIngrediente);

        if (ingrediente == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Ingrediente no encontrado.");

            return;
        }

        List<Map<String, Object>> precios =
                proveedorDAO.compararPreciosIngrediente(
                        idIngrediente);

        BigDecimal precioMinimo = null;

        BigDecimal precioMaximo = null;

        Map<String, Object> proveedorEconomico =
                null;

        int proveedoresConPrecio = 0;

        for (Map<String, Object> fila : precios) {

            Object valor =
                    fila.get("ultimoPrecio");

            if (valor instanceof BigDecimal precio) {

                proveedoresConPrecio++;

                if (precioMinimo == null ||
                        precio.compareTo(
                                precioMinimo) < 0) {

                    precioMinimo = precio;

                    proveedorEconomico =
                            fila;
                }

                if (precioMaximo == null ||
                        precio.compareTo(
                                precioMaximo) > 0) {

                    precioMaximo = precio;
                }
            }
        }

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put(
                "idIngrediente",
                idIngrediente);

        resultado.put(
                "ingrediente",
                ingrediente.getNombre());

        resultado.put(
                "unidad",
                ingrediente.getUnidad());

        resultado.put(
                "costoInventario",
                ingrediente.getCostoUnitario());

        resultado.put(
                "proveedores",
                precios);

        resultado.put(
                "cantidadProveedores",
                precios.size());

        resultado.put(
                "proveedoresConPrecio",
                proveedoresConPrecio);

        resultado.put(
                "precioMinimo",
                precioMinimo);

        resultado.put(
                "precioMaximo",
                precioMaximo);

        resultado.put(
                "proveedorMasEconomico",
                proveedorEconomico);

        resultado.put(
                "diferenciaPrecios",
                precioMinimo == null ||
                        precioMaximo == null
                        ? null
                        : precioMaximo.subtract(
                                precioMinimo));

        escribirJson(
                response,
                resultado);
    }

    private void mostrarProveedorMasEconomico(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        int idIngrediente =
                obtenerId(
                        request,
                        "idIngrediente");

        if (!verificarIngrediente(
                idIngrediente,
                response)) {

            return;
        }

        Map<String, Object> proveedor =
                proveedorDAO.obtenerProveedorMasEconomico(
                        idIngrediente);

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put(
                "idIngrediente",
                idIngrediente);

        resultado.put(
                "encontrado",
                proveedor != null);

        resultado.put(
                "proveedor",
                proveedor);

        escribirJson(
                response,
                resultado);
    }

    private void mostrarPrecioMinimo(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        int idIngrediente =
                obtenerId(
                        request,
                        "idIngrediente");

        if (!verificarIngrediente(
                idIngrediente,
                response)) {

            return;
        }

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put(
                "idIngrediente",
                idIngrediente);

        resultado.put(
                "precioMinimo",
                proveedorDAO.obtenerPrecioMinimo(
                        idIngrediente));

        escribirJson(
                response,
                resultado);
    }

    private void mostrarHistorialCompras(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        int idProveedor =
                obtenerId(
                        request,
                        "idProveedor");

        if (!verificarProveedor(
                idProveedor,
                response)) {

            return;
        }

        List<Compra> compras =
                proveedorDAO.obtenerHistorialCompras(
                        idProveedor);

        List<Map<String, Object>> resultado =
                new ArrayList<>();

        for (Compra compra : compras) {

            resultado.add(
                    convertirCompra(compra));
        }

        escribirJson(
                response,
                resultado);
    }

    private void mostrarResumenProveedor(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        int idProveedor =
                obtenerId(
                        request,
                        "idProveedor");

        Proveedor proveedor =
                proveedorDAO.buscarPorId(
                        idProveedor);

        if (proveedor == null) {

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
                "nombre",
                proveedor.getNombre());

        resultado.put(
                "activo",
                proveedor.isActivo());

        resultado.put(
                "cantidadIngredientes",
                proveedorDAO.contarIngredientes(
                        idProveedor));

        resultado.put(
                "cantidadCompras",
                proveedorDAO.contarCompras(
                        idProveedor));

        resultado.put(
                "totalCompras",
                proveedorDAO.obtenerTotalCompras(
                        idProveedor));

        resultado.put(
                "totalPagado",
                proveedorDAO.obtenerTotalPagado(
                        idProveedor));

        resultado.put(
                "saldoPendiente",
                proveedorDAO.obtenerSaldoPendiente(
                        idProveedor));

        resultado.put(
                "saldoVencido",
                proveedorDAO.obtenerSaldoVencido(
                        idProveedor));

        resultado.put(
                "diasCredito",
                proveedor.getDiasCredito());

        resultado.put(
                "condicionesPago",
                proveedor.getCondicionesPago());

        escribirJson(
                response,
                resultado);
    }

    private void mostrarCuentasPorPagar(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        List<Map<String, Object>> cuentas =
                proveedorDAO.obtenerCuentasPorPagar();

        Integer idProveedor =
                obtenerIdOpcional(
                        request,
                        "idProveedor");

        String estado =
                obtenerFiltro(
                        request,
                        "estado");

        if (!estado.isBlank() &&
                !Set.of(
                        "Pendiente",
                        "Vencido").contains(estado)) {

            throw new IllegalArgumentException(
                    "Estado de cuenta no válido.");
        }

        if (idProveedor != null) {

            if (!verificarProveedor(
                    idProveedor,
                    response)) {

                return;
            }

            cuentas =
                    cuentas.stream()
                            .filter(cuenta ->
                                    idProveedor.equals(
                                            cuenta.get(
                                                    "idProveedor")))
                            .toList();
        }

        if (!estado.isBlank()) {

            cuentas =
                    cuentas.stream()
                            .filter(cuenta ->
                                    estado.equals(
                                            cuenta.get(
                                                    "estado")))
                            .toList();
        }

        BigDecimal saldoPendiente =
                BigDecimal.ZERO;

        BigDecimal saldoVencido =
                BigDecimal.ZERO;

        for (Map<String, Object> cuenta :
                cuentas) {

            BigDecimal total =
                    (BigDecimal) cuenta.get(
                            "total");

            if (total == null) {

                continue;
            }

            saldoPendiente =
                    saldoPendiente.add(total);

            if ("Vencido".equals(
                    cuenta.get("estado"))) {

                saldoVencido =
                        saldoVencido.add(total);
            }
        }

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put(
                "cuentas",
                cuentas);

        resultado.put(
                "cantidad",
                cuentas.size());

        resultado.put(
                "saldoPendiente",
                saldoPendiente);

        resultado.put(
                "saldoVencido",
                saldoVencido);

        resultado.put(
                "saldoPorVencer",
                saldoPendiente.subtract(
                        saldoVencido));

        escribirJson(
                response,
                resultado);
    }

    private boolean verificarProveedor(
            int idProveedor,
            HttpServletResponse response)
            throws SQLException, IOException {

        if (proveedorDAO.buscarPorId(
                idProveedor) == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Proveedor no encontrado.");

            return false;
        }

        return true;
    }

    private boolean verificarIngrediente(
            int idIngrediente,
            HttpServletResponse response)
            throws SQLException, IOException {

        if (inventarioDAO.buscarPorId(
                idIngrediente) == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Ingrediente no encontrado.");

            return false;
        }

        return true;
    }

    private List<Map<String, Object>>
            convertirProveedores(
                    List<Proveedor> proveedores) {

        List<Map<String, Object>> resultado =
                new ArrayList<>();

        for (Proveedor proveedor :
                proveedores) {

            resultado.add(
                    convertirProveedor(
                            proveedor));
        }

        return resultado;
    }

    private Map<String, Object> convertirProveedor(
            Proveedor proveedor) {

        Map<String, Object> datos =
                new LinkedHashMap<>();

        datos.put(
                "idProveedor",
                proveedor.getIdProveedor());

        datos.put(
                "codigo",
                proveedor.getCodigo());

        datos.put(
                "nombre",
                proveedor.getNombre());

        datos.put(
                "razonSocial",
                proveedor.getRazonSocial());

        datos.put(
                "rfc",
                proveedor.getRfc());

        datos.put(
                "contacto",
                proveedor.getContacto());

        datos.put(
                "telefono",
                proveedor.getTelefono());

        datos.put(
                "correo",
                proveedor.getCorreo());

        datos.put(
                "direccion",
                proveedor.getDireccion());

        datos.put(
                "ciudad",
                proveedor.getCiudad());

        datos.put(
                "condicionesPago",
                proveedor.getCondicionesPago());

        datos.put(
                "diasCredito",
                proveedor.getDiasCredito());

        datos.put(
                "tiempoEntrega",
                proveedor.getTiempoEntrega());

        datos.put(
                "observaciones",
                proveedor.getObservaciones());

        datos.put(
                "activo",
                proveedor.isActivo());

        datos.put(
                "estado",
                proveedor.isActivo()
                        ? "Activo"
                        : "Inactivo");

        datos.put(
                "fechaRegistro",
                proveedor.getFechaRegistro());

        datos.put(
                "totalCompras",
                valorSeguro(
                        proveedor.getTotalCompras()));

        datos.put(
                "saldoPendiente",
                valorSeguro(
                        proveedor.getSaldoPendiente()));

        datos.put(
                "saldoVencido",
                valorSeguro(
                        proveedor.getSaldoVencido()));

        datos.put(
                "tieneCredito",
                proveedor.getDiasCredito() > 0);

        datos.put(
                "tieneAdeudos",
                valorSeguro(
                        proveedor.getSaldoPendiente())
                        .signum() > 0);

        datos.put(
                "tieneAdeudosVencidos",
                valorSeguro(
                        proveedor.getSaldoVencido())
                        .signum() > 0);

        return datos;
    }

    private List<Map<String, Object>>
            convertirIngredientes(
                    List<Ingrediente> ingredientes) {

        List<Map<String, Object>> resultado =
                new ArrayList<>();

        for (Ingrediente ingrediente :
                ingredientes) {

            Map<String, Object> datos =
                    new LinkedHashMap<>();

            datos.put(
                    "idIngrediente",
                    ingrediente.getIdIngrediente());

            datos.put(
                    "codigo",
                    ingrediente.getCodigo());

            datos.put(
                    "nombre",
                    ingrediente.getNombre());

            datos.put(
                    "categoria",
                    ingrediente.getCategoria());

            datos.put(
                    "unidad",
                    ingrediente.getUnidad());

            datos.put(
                    "existencia",
                    ingrediente.getExistencia());

            datos.put(
                    "stockMinimo",
                    ingrediente.getStockMinimo());

            datos.put(
                    "costoUnitario",
                    ingrediente.getCostoUnitario());

            datos.put(
                    "activo",
                    ingrediente.isActivo());

            resultado.add(datos);
        }

        return resultado;
    }

    private Map<String, Object> convertirCompra(
            Compra compra) {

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
                "estado",
                compra.getEstado());

        datos.put(
                "estadoPago",
                compra.getEstadoPago());

        datos.put(
                "metodoPago",
                compra.getMetodoPago());

        datos.put(
                "comprobante",
                compra.getComprobante());

        return datos;
    }

    private BigDecimal valorSeguro(
            BigDecimal valor) {

        return valor == null
                ? BigDecimal.ZERO
                : valor;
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
                    "No tienes permisos para administrar proveedores.");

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

            ps.setInt(
                    1,
                    idUsuario);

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
                sesion.getAttribute(
                        "idUsuario");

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

    private String obtenerParametro(
            HttpServletRequest request,
            String nombre) {

        String valor =
                request.getParameter(
                        nombre);

        return valor == null
                ? ""
                : valor.trim();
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

        valor =
                valor == null
                        ? ""
                        : valor.trim();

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
                    maximo +
                    " caracteres.");
        }

        return valor;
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
                "Error al gestionar proveedores",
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

        if ("Proveedor inexistente o inactivo".equals(
                mensaje) ||
                "Ingrediente inexistente o inactivo".equals(
                        mensaje)) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    "El proveedor o ingrediente no está disponible.");

            return;
        }

        if (e.getErrorCode() == 1062) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    "El registro ya existe.");

            return;
        }

        if (e.getErrorCode() == 1452) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    "No existe el registro relacionado.");

            return;
        }

        if (e.getErrorCode() == 1205 ||
                e.getErrorCode() == 1213) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    "La operación entró en conflicto con otra transacción. Verifica los datos antes de reintentar.");

            return;
        }

        escribirError(
                response,
                HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                "No fue posible completar la operación de proveedores.");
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

    @Override
    public String getServletInfo() {

        return "Controlador de proveedores de Dulce Placer";
    }
}