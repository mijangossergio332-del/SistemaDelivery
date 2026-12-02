package controlador;

import dao.InventarioDAO;
import modelo.Ingrediente;
import modelo.MovimientoInventario;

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
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/inventario")
public class InventarioServlet extends HttpServlet {

    private static final Logger LOGGER =
            Logger.getLogger(InventarioServlet.class.getName());

    private static final Set<String> TIPOS_MOVIMIENTO =
            Set.of("Entrada", "Salida", "Merma", "Ajuste");

    private static final Set<String> UNIDADES_ENTERAS =
            Set.of("Pieza", "Paquete", "Caja", "Botella", "Porción");

    private final InventarioDAO inventarioDAO =
            new InventarioDAO();

    private final Gson gson = new GsonBuilder()
            .serializeNulls()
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

        HttpSession sesion = obtenerSesion(request, response);

        if (sesion == null) {
            return;
        }

        String accion = obtenerParametro(request, "accion");

        try {

            switch (accion) {

                case "detalle":
                    mostrarDetalle(request, response);
                    break;

                case "listar":
                case "buscar":
                case "categoria":
                    escribirJson(
                            response,
                            obtenerIngredientes(request));
                    break;

                case "activos":
                    escribirJson(
                            response,
                            inventarioDAO.listarActivos());
                    break;

                case "stockBajo":
                    escribirJson(
                            response,
                            inventarioDAO.listarStockBajo());
                    break;

                case "agotados":
                    escribirJson(
                            response,
                            inventarioDAO.listarAgotados());
                    break;

                case "disponibles":
                    escribirJson(
                            response,
                            inventarioDAO.listarDisponibles());
                    break;

                case "reposicion":
                    escribirJson(
                            response,
                            inventarioDAO.listarParaReposicion());
                    break;

                case "categorias":
                    escribirJson(
                            response,
                            inventarioDAO.listarCategorias());
                    break;

                case "movimientos":
                    mostrarMovimientos(request, response);
                    break;

                case "movimientosHoy":
                    escribirJson(
                            response,
                            convertirMovimientos(
                                    inventarioDAO.listarMovimientosHoy()));
                    break;

                case "movimientoDetalle":
                    mostrarDetalleMovimiento(request, response);
                    break;

                case "movimientosPedido":
                    escribirJson(
                            response,
                            convertirMovimientos(
                                    inventarioDAO.listarMovimientosPedido(
                                            obtenerId(request, "idPedido"))));
                    break;

                case "movimientosCompra":
                    escribirJson(
                            response,
                            convertirMovimientos(
                                    inventarioDAO.listarMovimientosCompra(
                                            obtenerId(request, "idCompra"))));
                    break;

                case "consumoPedido":
                    mostrarConsumoPedido(request, response);
                    break;

                case "resumen":
                    escribirJson(
                            response,
                            obtenerResumen());
                    break;

                case "nuevo":
                    if (verificarAdministrador(sesion, response)) {

                        request.setAttribute(
                                "ingrediente",
                                new Ingrediente());

                        request.setAttribute(
                                "modo",
                                "registrar");

                        administrar(request, response);
                    }
                    break;

                case "editar":
                    if (verificarAdministrador(sesion, response)) {
                        mostrarEdicion(request, response);
                    }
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
                    "Error al consultar inventario",
                    e);

            escribirError(
                    response,
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "No fue posible consultar el inventario.");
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
                    if (verificarAdministrador(sesion, response)) {
                        registrarIngrediente(request, response);
                    }
                    break;

                case "actualizar":
                    if (verificarAdministrador(sesion, response)) {
                        actualizarIngrediente(request, response);
                    }
                    break;

                case "activar":
                    if (verificarAdministrador(sesion, response)) {
                        cambiarEstado(request, response, true);
                    }
                    break;

                case "desactivar":
                    if (verificarAdministrador(sesion, response)) {
                        cambiarEstado(request, response, false);
                    }
                    break;

                case "cambiarEstado":
                    if (verificarAdministrador(sesion, response)) {

                        boolean activo =
                                obtenerBooleano(request, "activo");

                        cambiarEstado(request, response, activo);
                    }
                    break;

                case "entrada":
                    if (verificarAdministrador(sesion, response)) {
                        registrarMovimiento(
                                request, response, sesion, "Entrada");
                    }
                    break;

                case "salida":
                    registrarMovimiento(
                            request, response, sesion, "Salida");
                    break;

                case "merma":
                    registrarMovimiento(
                            request, response, sesion, "Merma");
                    break;

                case "ajuste":
                    if (verificarAdministrador(sesion, response)) {
                        registrarMovimiento(
                                request, response, sesion, "Ajuste");
                    }
                    break;

                case "registrarMovimiento":

                    String tipo =
                            obtenerParametro(request, "tipoMovimiento");

                    validarTipoMovimiento(tipo);

                    if (("Entrada".equals(tipo) ||
                            "Ajuste".equals(tipo)) &&
                            !verificarAdministrador(sesion, response)) {

                        return;
                    }

                    registrarMovimiento(
                            request, response, sesion, tipo);

                    break;

                case "iniciarPreparacion":
                    iniciarPreparacion(request, response, sesion);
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

            LOGGER.log(
                    Level.SEVERE,
                    "Error al gestionar inventario",
                    e);

            if (e.getErrorCode() == 1062) {

                escribirError(
                        response,
                        HttpServletResponse.SC_CONFLICT,
                        "El código o nombre ya se encuentra registrado.");

                return;
            }

            String mensaje = e.getMessage();

            if (mensaje != null &&
                    (mensaje.startsWith("Inventario insuficiente:") ||
                     mensaje.startsWith("Producto sin receta:") ||
                     mensaje.startsWith("Opcion sin receta:") ||
                     mensaje.startsWith("Ingrediente sin costo:") ||
                     mensaje.equals("El pedido debe estar confirmado") ||
                     mensaje.equals("El pedido ya tiene consumo registrado") ||
                     mensaje.equals("El pedido no tiene ingredientes registrados") ||
                     mensaje.equals("Ingrediente no encontrado o inactivo"))) {

                escribirError(
                        response,
                        HttpServletResponse.SC_CONFLICT,
                        mensaje);

                return;
            }

            escribirError(
                    response,
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "No fue posible completar la operación de inventario.");
        }
    }

    private List<Ingrediente> obtenerIngredientes(
            HttpServletRequest request)
            throws SQLException {

        String buscar =
                obtenerParametro(request, "buscar");

        String categoria =
                obtenerParametro(request, "categoria");

        String estado =
                obtenerParametro(request, "estado");

        List<Ingrediente> ingredientes;

        if (!buscar.isBlank()) {

            ingredientes =
                    inventarioDAO.buscar(buscar);

        } else if (!categoria.isBlank()) {

            ingredientes =
                    inventarioDAO.listarPorCategoria(categoria);

        } else {

            ingredientes =
                    inventarioDAO.listar();
        }

        if (!categoria.isBlank() && !buscar.isBlank()) {

            ingredientes = ingredientes.stream()
                    .filter(ingrediente ->
                            categoria.equalsIgnoreCase(
                                    ingrediente.getCategoria()))
                    .toList();
        }

        if (!estado.isBlank() && !"Todos".equals(estado)) {

            if (!Set.of(
                    "Disponible",
                    "Stock bajo",
                    "Agotado",
                    "Inactivo").contains(estado)) {

                throw new IllegalArgumentException(
                        "Estado de inventario no válido.");
            }

            ingredientes = ingredientes.stream()
                    .filter(ingrediente ->
                            estado.equals(
                                    obtenerEstado(ingrediente)))
                    .toList();
        }

        return ingredientes;
    }

    private String obtenerEstado(
            Ingrediente ingrediente) {

        if (!ingrediente.isActivo()) {

            return "Inactivo";
        }

        if (ingrediente.getExistencia().signum() == 0) {

            return "Agotado";
        }

        if (ingrediente.getExistencia().compareTo(
                ingrediente.getStockMinimo()) <= 0) {

            return "Stock bajo";
        }

        return "Disponible";
    }

    private void administrar(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, ServletException, IOException {

        List<Ingrediente> ingredientes =
                obtenerIngredientes(request);

        request.setAttribute(
                "ingredientes",
                ingredientes);

        request.setAttribute(
                "categorias",
                inventarioDAO.listarCategorias());

        request.setAttribute(
                "movimientos",
                inventarioDAO.listarMovimientosHoy());

        request.setAttribute(
                "totalIngredientes",
                inventarioDAO.contarIngredientes());

        request.setAttribute(
                "ingredientesActivos",
                inventarioDAO.contarActivos());

        request.setAttribute(
                "ingredientesDisponibles",
                inventarioDAO.contarDisponibles());

        request.setAttribute(
                "ingredientesAgotados",
                inventarioDAO.contarAgotados());

        request.setAttribute(
                "ingredientesStockBajo",
                inventarioDAO.contarStockBajo());

        request.setAttribute(
                "ingredientesSinCosto",
                inventarioDAO.contarIngredientesSinCosto());

        request.setAttribute(
                "valorInventario",
                inventarioDAO.obtenerValorInventario());

        request.setAttribute(
                "costoMermasHoy",
                inventarioDAO.obtenerCostoMermasHoy());

        request.setAttribute(
                "ingredientesReposicion",
                inventarioDAO.listarParaReposicion());

        request.setAttribute(
                "buscar",
                obtenerParametro(request, "buscar"));

        request.setAttribute(
                "categoriaSeleccionada",
                obtenerParametro(request, "categoria"));

        request.setAttribute(
                "estadoSeleccionado",
                obtenerParametro(request, "estado"));

        request.getRequestDispatcher("/inventario.jsp")
                .forward(request, response);
    }

    private Map<String, Object> obtenerResumen()
            throws SQLException {

        Map<String, Object> resumen =
                new LinkedHashMap<>();

        resumen.put(
                "totalIngredientes",
                inventarioDAO.contarIngredientes());

        resumen.put(
                "activos",
                inventarioDAO.contarActivos());

        resumen.put(
                "disponibles",
                inventarioDAO.contarDisponibles());

        resumen.put(
                "agotados",
                inventarioDAO.contarAgotados());

        resumen.put(
                "stockBajo",
                inventarioDAO.contarStockBajo());

        resumen.put(
                "sinCosto",
                inventarioDAO.contarIngredientesSinCosto());

        resumen.put(
                "valorInventario",
                inventarioDAO.obtenerValorInventario());

        resumen.put(
                "costoMermasHoy",
                inventarioDAO.obtenerCostoMermasHoy());

        return resumen;
    }

    private void mostrarDetalle(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        int idIngrediente =
                obtenerId(request, "idIngrediente");

        Ingrediente ingrediente =
                inventarioDAO.buscarPorId(idIngrediente);

        if (ingrediente == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Ingrediente no encontrado.");

            return;
        }

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put(
                "ingrediente",
                ingrediente);

        resultado.put(
                "estado",
                obtenerEstado(ingrediente));

        resultado.put(
                "movimientos",
                convertirMovimientos(
                        inventarioDAO.listarMovimientos(
                                idIngrediente)));

        escribirJson(response, resultado);
    }

    private void mostrarEdicion(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, ServletException, IOException {

        int idIngrediente =
                obtenerId(request, "idIngrediente");

        Ingrediente ingrediente =
                inventarioDAO.buscarPorId(idIngrediente);

        if (ingrediente == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Ingrediente no encontrado.");

            return;
        }

        request.setAttribute(
                "ingrediente",
                ingrediente);

        request.setAttribute(
                "modo",
                "actualizar");

        administrar(request, response);
    }

    private void registrarIngrediente(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        Ingrediente ingrediente =
                new Ingrediente();

        asignarDatosIngrediente(request, ingrediente);

        ingrediente.setUnidad(
                obtenerParametro(request, "unidad"));

        ingrediente.setExistencia(BigDecimal.ZERO);

        ingrediente.setCostoUnitario(
                obtenerDecimal(
                        request,
                        "costoUnitario",
                        false));

        ingrediente.setActivo(true);

        validarIngrediente(ingrediente);

        validarDuplicados(ingrediente, 0);

        boolean registrado =
                inventarioDAO.registrar(ingrediente);

        if (!registrado) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    "No fue posible registrar el ingrediente.");

            return;
        }

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put("exito", true);

        resultado.put(
                "mensaje",
                "Ingrediente registrado correctamente.");

        resultado.put(
                "idIngrediente",
                ingrediente.getIdIngrediente());

        resultado.put(
                "ingrediente",
                ingrediente);

        response.setStatus(
                HttpServletResponse.SC_CREATED);

        escribirJson(response, resultado);
    }

    private void actualizarIngrediente(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        int idIngrediente =
                obtenerId(request, "idIngrediente");

        Ingrediente ingrediente =
                inventarioDAO.buscarPorId(idIngrediente);

        if (ingrediente == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Ingrediente no encontrado.");

            return;
        }

        asignarDatosIngrediente(request, ingrediente);

        validarIngrediente(ingrediente);

        validarDuplicados(
                ingrediente,
                idIngrediente);

        boolean actualizado =
                inventarioDAO.actualizar(ingrediente);

        responderOperacion(
                response,
                actualizado,
                "Ingrediente actualizado correctamente.",
                "No fue posible actualizar el ingrediente.");
    }

    private void asignarDatosIngrediente(
            HttpServletRequest request,
            Ingrediente ingrediente) {

        ingrediente.setCodigo(
                obtenerParametro(request, "codigo"));

        ingrediente.setNombre(
                obtenerParametro(request, "nombre"));

        ingrediente.setCategoria(
                obtenerParametro(request, "categoria"));

        ingrediente.setStockMinimo(
                obtenerDecimal(
                        request,
                        "stockMinimo",
                        true));

        ingrediente.setUbicacion(
                obtenerParametroOpcional(
                        request,
                        "ubicacion"));

        ingrediente.setObservaciones(
                obtenerParametroOpcional(
                        request,
                        "observaciones"));
    }

    private void validarIngrediente(
            Ingrediente ingrediente) {

        if (!ingrediente.esValido()) {

            throw new IllegalArgumentException(
                    "Los datos del ingrediente no son válidos.");
        }

        if (ingrediente.getStockMinimo() == null ||
                ingrediente.getStockMinimo().signum() < 0) {

            throw new IllegalArgumentException(
                    "El stock mínimo no puede ser negativo.");
        }

        if (ingrediente.getCostoUnitario() != null &&
                ingrediente.getCostoUnitario().signum() < 0) {

            throw new IllegalArgumentException(
                    "El costo unitario no puede ser negativo.");
        }

        validarCantidadPorUnidad(
                ingrediente.getUnidad(),
                ingrediente.getStockMinimo());
    }

    private void validarDuplicados(
            Ingrediente ingrediente,
            int idIngrediente)
            throws SQLException {

        if (inventarioDAO.existeCodigo(
                ingrediente.getCodigo(),
                idIngrediente)) {

            throw new IllegalArgumentException(
                    "El código del ingrediente ya existe.");
        }

        if (inventarioDAO.existeNombre(
                ingrediente.getNombre(),
                idIngrediente)) {

            throw new IllegalArgumentException(
                    "El nombre del ingrediente ya existe.");
        }
    }

    private void cambiarEstado(
            HttpServletRequest request,
            HttpServletResponse response,
            boolean activo)
            throws SQLException, IOException {

        int idIngrediente =
                obtenerId(request, "idIngrediente");

        Ingrediente ingrediente =
                inventarioDAO.buscarPorId(idIngrediente);

        if (ingrediente == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Ingrediente no encontrado.");

            return;
        }

        if (!activo &&
                ingrediente.getExistencia().signum() != 0) {

            throw new IllegalStateException(
                    "No puedes desactivar un ingrediente con existencias.");
        }

        boolean actualizado =
                inventarioDAO.cambiarEstado(
                        idIngrediente,
                        activo);

        responderOperacion(
                response,
                actualizado,
                activo
                        ? "Ingrediente activado correctamente."
                        : "Ingrediente desactivado correctamente.",
                "No fue posible cambiar el estado del ingrediente.");
    }

    private void registrarMovimiento(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpSession sesion,
            String tipo)
            throws SQLException, IOException {

        validarTipoMovimiento(tipo);

        int idIngrediente =
                obtenerId(request, "idIngrediente");

        int idUsuario =
                obtenerIdUsuario(sesion);

        Ingrediente ingrediente =
                inventarioDAO.buscarPorId(idIngrediente);

        if (ingrediente == null ||
                !ingrediente.isActivo()) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Ingrediente no encontrado o inactivo.");

            return;
        }

        String motivo =
                obtenerParametro(request, "motivo");

        if (motivo.isBlank()) {

            throw new IllegalArgumentException(
                    "Debes indicar el motivo del movimiento.");
        }

        BigDecimal cantidad;

        if ("Ajuste".equals(tipo)) {

            cantidad = obtenerDecimal(
                    request,
                    "nuevaExistencia",
                    true);

        } else {

            cantidad = obtenerDecimal(
                    request,
                    "cantidad",
                    true);
        }

        if (cantidad.signum() < 0 ||
                (!"Ajuste".equals(tipo) &&
                        cantidad.signum() == 0)) {

            throw new IllegalArgumentException(
                    "La cantidad del movimiento no es válida.");
        }

        validarCantidadPorUnidad(
                ingrediente.getUnidad(),
                cantidad);

        if (("Salida".equals(tipo) ||
                "Merma".equals(tipo)) &&
                cantidad.compareTo(
                        ingrediente.getExistencia()) > 0) {

            throw new IllegalStateException(
                    "No existe inventario suficiente.");
        }

        boolean registrado;

        switch (tipo) {

            case "Entrada":

                BigDecimal costoUnitario =
                        obtenerDecimal(
                                request,
                                "costoUnitario",
                                true);

                if (costoUnitario.signum() < 0) {

                    throw new IllegalArgumentException(
                            "El costo unitario no puede ser negativo.");
                }

                registrado =
                        inventarioDAO.registrarEntrada(
                                idIngrediente,
                                idUsuario,
                                cantidad,
                                costoUnitario,
                                motivo);

                break;

            case "Salida":

                registrado =
                        inventarioDAO.registrarSalida(
                                idIngrediente,
                                idUsuario,
                                cantidad,
                                motivo);

                break;

            case "Merma":

                registrado =
                        inventarioDAO.registrarMerma(
                                idIngrediente,
                                idUsuario,
                                cantidad,
                                motivo);

                break;

            case "Ajuste":

                registrado =
                        inventarioDAO.registrarAjuste(
                                idIngrediente,
                                idUsuario,
                                cantidad,
                                motivo);

                break;

            default:

                throw new IllegalArgumentException(
                        "Tipo de movimiento no válido.");
        }

        if (!registrado) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    "No fue posible registrar el movimiento.");

            return;
        }

        Ingrediente actualizado =
                inventarioDAO.buscarPorId(idIngrediente);

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put("exito", true);

        resultado.put(
                "mensaje",
                "Movimiento registrado correctamente.");

        resultado.put(
                "tipoMovimiento",
                tipo);

        resultado.put(
                "idIngrediente",
                idIngrediente);

        resultado.put(
                "cantidad",
                cantidad);

        resultado.put(
                "ingrediente",
                actualizado);

        if (actualizado != null) {

            resultado.put(
                    "existenciaActual",
                    actualizado.getExistencia());

            resultado.put(
                    "costoUnitario",
                    actualizado.getCostoUnitario());

            resultado.put(
                    "estado",
                    obtenerEstado(actualizado));
        }

        response.setStatus(
                HttpServletResponse.SC_CREATED);

        escribirJson(response, resultado);
    }

    private void iniciarPreparacion(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpSession sesion)
            throws SQLException, IOException {

        int idPedido =
                obtenerId(request, "idPedido");

        int idUsuario =
                obtenerIdUsuario(sesion);

        boolean preparado =
                inventarioDAO.iniciarPreparacion(
                        idPedido,
                        idUsuario);

        if (!preparado) {

            escribirError(
                    response,
                    HttpServletResponse.SC_CONFLICT,
                    "No fue posible iniciar la preparación.");

            return;
        }

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put("exito", true);

        resultado.put(
                "mensaje",
                "Preparación iniciada e inventario descontado correctamente.");

        resultado.put(
                "idPedido",
                idPedido);

        resultado.put(
                "estado",
                "En preparación");

        escribirJson(response, resultado);
    }

    private void mostrarConsumoPedido(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        int idPedido =
                obtenerId(request, "idPedido");

        Map<Integer, BigDecimal> consumo =
                inventarioDAO.obtenerConsumoPedido(idPedido);

        List<Map<String, Object>> ingredientes =
                new ArrayList<>();

        boolean existenciaSuficiente =
                !consumo.isEmpty();

        BigDecimal costoEstimado =
                BigDecimal.ZERO;

        boolean costoCompleto =
                !consumo.isEmpty();

        for (Map.Entry<Integer, BigDecimal> entrada :
                consumo.entrySet()) {

            Ingrediente ingrediente =
                    inventarioDAO.buscarPorId(
                            entrada.getKey());

            BigDecimal cantidadRequerida =
                    entrada.getValue();

            Map<String, Object> fila =
                    new LinkedHashMap<>();

            fila.put(
                    "idIngrediente",
                    entrada.getKey());

            fila.put(
                    "cantidadRequerida",
                    cantidadRequerida);

            if (ingrediente == null) {

                fila.put("suficiente", false);

                existenciaSuficiente = false;
                costoCompleto = false;

            } else {

                BigDecimal existencia =
                        ingrediente.getExistencia();

                boolean suficiente =
                        ingrediente.isActivo() &&
                        existencia.compareTo(
                                cantidadRequerida) >= 0;

                fila.put(
                        "nombre",
                        ingrediente.getNombre());

                fila.put(
                        "unidad",
                        ingrediente.getUnidad());

                fila.put(
                        "existencia",
                        existencia);

                fila.put(
                        "suficiente",
                        suficiente);

                fila.put(
                        "faltante",
                        cantidadRequerida
                                .subtract(existencia)
                                .max(BigDecimal.ZERO));

                if (!suficiente) {

                    existenciaSuficiente = false;
                }

                if (ingrediente.getCostoUnitario() != null) {

                    BigDecimal costo =
                            cantidadRequerida.multiply(
                                    ingrediente.getCostoUnitario());

                    fila.put(
                            "costoEstimado",
                            costo);

                    costoEstimado =
                            costoEstimado.add(costo);

                } else {

                    fila.put(
                            "costoEstimado",
                            null);

                    costoCompleto = false;
                }
            }

            ingredientes.add(fila);
        }

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put(
                "idPedido",
                idPedido);

        resultado.put(
                "ingredientes",
                ingredientes);

        resultado.put(
                "existenciaSuficiente",
                existenciaSuficiente);

        resultado.put(
                "costoCompleto",
                costoCompleto);

        resultado.put(
                "costoEstimado",
                costoCompleto
                        ? costoEstimado
                        : null);

        escribirJson(response, resultado);
    }

    private void mostrarMovimientos(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        String idIngrediente =
                obtenerParametro(request, "idIngrediente");

        String tipo =
                obtenerParametro(request, "tipoMovimiento");

        List<MovimientoInventario> movimientos;

        if (!idIngrediente.isBlank()) {

            movimientos =
                    inventarioDAO.listarMovimientos(
                            convertirId(idIngrediente));

        } else if (!tipo.isBlank()) {

            validarTipoMovimiento(tipo);

            movimientos =
                    inventarioDAO.listarPorTipo(tipo);

        } else {

            movimientos =
                    inventarioDAO.listarMovimientos();
        }

        if (!idIngrediente.isBlank() &&
                !tipo.isBlank()) {

            validarTipoMovimiento(tipo);

            movimientos = movimientos.stream()
                    .filter(movimiento ->
                            tipo.equals(
                                    movimiento.getTipoMovimiento()))
                    .toList();
        }

        escribirJson(
                response,
                convertirMovimientos(movimientos));
    }

    private void mostrarDetalleMovimiento(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        int idMovimiento =
                obtenerId(request, "idMovimiento");

        MovimientoInventario movimiento =
                inventarioDAO.buscarMovimientoPorId(
                        idMovimiento);

        if (movimiento == null) {

            escribirError(
                    response,
                    HttpServletResponse.SC_NOT_FOUND,
                    "Movimiento no encontrado.");

            return;
        }

        escribirJson(
                response,
                convertirMovimiento(movimiento));
    }

    private List<Map<String, Object>> convertirMovimientos(
            List<MovimientoInventario> movimientos) {

        List<Map<String, Object>> resultado =
                new ArrayList<>();

        for (MovimientoInventario movimiento :
                movimientos) {

            resultado.add(
                    convertirMovimiento(movimiento));
        }

        return resultado;
    }

    private Map<String, Object> convertirMovimiento(
            MovimientoInventario movimiento) {

        Map<String, Object> datos =
                new LinkedHashMap<>();

        datos.put(
                "idMovimiento",
                movimiento.getIdMovimiento());

        datos.put(
                "idIngrediente",
                movimiento.getIdIngrediente());

        datos.put(
                "idUsuario",
                movimiento.getIdUsuario());

        datos.put(
                "idCompra",
                movimiento.getIdCompra());

        datos.put(
                "idPedido",
                movimiento.getIdPedido());

        datos.put(
                "tipoMovimiento",
                movimiento.getTipoMovimiento());

        datos.put(
                "cantidad",
                movimiento.getCantidad());

        datos.put(
                "existenciaAnterior",
                movimiento.getExistenciaAnterior());

        datos.put(
                "existenciaNueva",
                movimiento.getExistenciaNueva());

        datos.put(
                "costoUnitario",
                movimiento.getCostoUnitario());

        datos.put(
                "motivo",
                movimiento.getMotivo());

        datos.put(
                "fechaMovimiento",
                movimiento.getFechaMovimiento());

        if (movimiento.getIngrediente() != null) {

            datos.put(
                    "nombreIngrediente",
                    movimiento.getIngrediente().getNombre());

            datos.put(
                    "codigoIngrediente",
                    movimiento.getIngrediente().getCodigo());

            datos.put(
                    "unidad",
                    movimiento.getIngrediente().getUnidad());
        }

        if (movimiento.getUsuario() != null) {

            datos.put(
                    "nombreUsuario",
                    movimiento.getUsuario().getNombre());
        }

        return datos;
    }

    private void validarCantidadPorUnidad(
            String unidad,
            BigDecimal cantidad) {

        if (unidad != null &&
                UNIDADES_ENTERAS.contains(unidad) &&
                cantidad.stripTrailingZeros().scale() > 0) {

            throw new IllegalArgumentException(
                    "La unidad seleccionada requiere cantidades enteras.");
        }
    }

    private void validarTipoMovimiento(
            String tipo) {

        if (!TIPOS_MOVIMIENTO.contains(tipo)) {

            throw new IllegalArgumentException(
                    "Tipo de movimiento no válido.");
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

        Object rol =
                sesion.getAttribute("rol");

        if (!"ADMINISTRADOR".equals(rol) &&
                !"VENDEDOR".equals(rol)) {

            escribirError(
                    response,
                    HttpServletResponse.SC_FORBIDDEN,
                    "No tienes acceso al módulo de inventario.");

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

    private boolean obtenerBooleano(
            HttpServletRequest request,
            String nombre) {

        String valor =
                obtenerParametro(request, nombre);

        if ("true".equalsIgnoreCase(valor) ||
                "1".equals(valor)) {

            return true;
        }

        if ("false".equalsIgnoreCase(valor) ||
                "0".equals(valor)) {

            return false;
        }

        throw new IllegalArgumentException(
                "Valor de estado no válido.");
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

        if (valor.length() > 30 ||
                !valor.matches("[0-9]+(\\.[0-9]+)?")) {

            throw new IllegalArgumentException(
                    "Valor numérico no válido: " + nombre);
        }

        try {

            BigDecimal numero =
                    new BigDecimal(valor);

            if (numero.signum() < 0) {

                throw new IllegalArgumentException(
                        "No se permiten valores negativos.");
            }

            return numero;

        } catch (NumberFormatException e) {

            throw new IllegalArgumentException(
                    "Valor numérico no válido: " + nombre);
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

        return "Controlador de inventario de Dulce Placer";
    }
}