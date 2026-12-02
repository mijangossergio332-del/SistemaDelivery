package controlador;

import conexion.Conexion;
import dao.VentaDAO;
import dao.GastoDAO;
import dao.CompraDAO;
import dao.InventarioDAO;
import dao.ProveedorDAO;
import dao.PedidoDAO;
import dao.UsuarioDAO;
import modelo.Usuario;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/reportes")
public class ReporteServlet extends HttpServlet {

    private static final Logger LOGGER =
            Logger.getLogger(ReporteServlet.class.getName());

    private static final Color COLOR_PRINCIPAL =
            new Color(217, 79, 112);

    private static final Color COLOR_SECUNDARIO =
            new Color(73, 48, 43);

    private static final Set<String> TIPOS_REPORTE =
            Set.of(
                    "general",
                    "ventas",
                    "gastos",
                    "compras",
                    "inventario",
                    "rentabilidad",
                    "recetas",
                    "proveedores",
                    "cuentasPorPagar",
                    "estadoResultados",
                    "flujoEfectivo",
                    "productosVendidos",
                    "pedidos"
            );

    private final VentaDAO ventaDAO =
            new VentaDAO();

    private final GastoDAO gastoDAO =
            new GastoDAO();

    private final CompraDAO compraDAO =
            new CompraDAO();

    private final InventarioDAO inventarioDAO =
            new InventarioDAO();

    private final ProveedorDAO proveedorDAO =
            new ProveedorDAO();

    private final PedidoDAO pedidoDAO =
            new PedidoDAO();

    private final UsuarioDAO usuarioDAO =
            new UsuarioDAO();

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

    private record Periodo(
            LocalDate inicio,
            LocalDate fin) {
    }

    private record Seccion(
            String titulo,
            List<Map<String, Object>> filas) {
    }

    private record Reporte(
            String titulo,
            Periodo periodo,
            List<Seccion> secciones) {
    }

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        configurarRespuesta(request, response);

        try {

            Usuario administrador =
                    verificarAdministrador(
                            request,
                            response);

            if (administrador == null) {
                return;
            }

            String accion =
                    obtenerParametro(
                            request,
                            "accion");

            Periodo periodo =
                    obtenerPeriodo(request);

            switch (accion) {

                case "":
                case "administrar":

                    administrar(
                            request,
                            response,
                            periodo);

                    break;

                case "dashboard":
                case "resumen":

                    escribirJson(
                            response,
                            obtenerResumenGeneral(periodo));

                    break;

                case "ventas":

                    escribirJson(
                            response,
                            obtenerReporteVentas(periodo));

                    break;

                case "gastos":

                    escribirJson(
                            response,
                            obtenerReporteGastos(periodo));

                    break;

                case "compras":

                    escribirJson(
                            response,
                            obtenerReporteCompras(periodo));

                    break;

                case "inventario":

                    escribirJson(
                            response,
                            obtenerReporteInventario());

                    break;

                case "rentabilidad":

                    escribirJson(
                            response,
                            obtenerRentabilidad());

                    break;

                case "recetas":

                    escribirJson(
                            response,
                            obtenerCostosRecetas());

                    break;

                case "proveedores":

                    escribirJson(
                            response,
                            obtenerReporteProveedores(periodo));

                    break;

                case "cuentasPorPagar":

                    escribirJson(
                            response,
                            proveedorDAO.obtenerCuentasPorPagar());

                    break;

                case "estadoResultados":

                    escribirJson(
                            response,
                            obtenerEstadoResultados(periodo));

                    break;

                case "flujoEfectivo":

                    escribirJson(
                            response,
                            obtenerFlujoEfectivo(periodo));

                    break;

                case "productosVendidos":

                    escribirJson(
                            response,
                            ventaDAO.obtenerProductosVendidos(
                                    periodo.inicio(),
                                    periodo.fin(),
                                    obtenerLimite(request)));

                    break;

                case "pedidos":

                    escribirJson(
                            response,
                            obtenerReportePedidos(periodo));

                    break;

                case "ventasDiarias":

                    escribirJson(
                            response,
                            obtenerVentasDiarias(periodo));

                    break;

                case "ventasPorCanal":

                    escribirJson(
                            response,
                            ventaDAO.obtenerVentasPorCanal(
                                    periodo.inicio(),
                                    periodo.fin()));

                    break;

                case "ventasPorPago":

                    escribirJson(
                            response,
                            ventaDAO.obtenerVentasPorPago(
                                    periodo.inicio(),
                                    periodo.fin()));

                    break;

                case "gastosPorCategoria":

                    escribirJson(
                            response,
                            gastoDAO.obtenerGastosPorCategoria(
                                    periodo.inicio(),
                                    periodo.fin()));

                    break;

                case "gastosPorClasificacion":

                    escribirJson(
                            response,
                            gastoDAO.obtenerGastosPorClasificacion(
                                    periodo.inicio(),
                                    periodo.fin()));

                    break;

                case "gastosPorTipo":

                    escribirJson(
                            response,
                            gastoDAO.obtenerGastosPorTipo(
                                    periodo.inicio(),
                                    periodo.fin()));

                    break;

                case "comprasPorProveedor":

                    escribirJson(
                            response,
                            compraDAO.obtenerComprasPorProveedor(
                                    periodo.inicio(),
                                    periodo.fin()));

                    break;

                case "tendencias":

                    escribirJson(
                            response,
                            obtenerTendencias(
                                    obtenerAnio(request)));

                    break;

                case "exportarPDF":

                    exportarPDF(
                            request,
                            response,
                            periodo,
                            administrador);

                    break;

                case "exportarExcel":

                    exportarExcel(
                            request,
                            response,
                            periodo,
                            administrador);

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
                    "Error al consultar reportes",
                    e);

            escribirError(
                    response,
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "No fue posible consultar la información.");

        } catch (DocumentException e) {

            LOGGER.log(
                    Level.SEVERE,
                    "Error al generar PDF",
                    e);

            escribirError(
                    response,
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "No fue posible generar el documento PDF.");
        }
    }

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response)
            throws IOException {

        configurarRespuesta(request, response);

        response.setHeader(
                "Allow",
                "GET");

        escribirError(
                response,
                HttpServletResponse.SC_METHOD_NOT_ALLOWED,
                "Este módulo únicamente permite consultas.");
    }

    private void administrar(
            HttpServletRequest request,
            HttpServletResponse response,
            Periodo periodo)
            throws SQLException, ServletException, IOException {

        Map<String, Object> resumen =
                obtenerResumenGeneral(periodo);

        request.setAttribute(
                "resumen",
                resumen);

        for (Map.Entry<String, Object> entrada :
                resumen.entrySet()) {

            request.setAttribute(
                    entrada.getKey(),
                    entrada.getValue());
        }

        request.setAttribute(
                "estadoResultados",
                obtenerEstadoResultados(periodo));

        request.setAttribute(
                "flujoEfectivo",
                obtenerFlujoEfectivo(periodo));

        request.setAttribute(
                "ventasDiarias",
                obtenerVentasDiarias(periodo));

        request.setAttribute(
                "productosVendidos",
                ventaDAO.obtenerProductosVendidos(
                        periodo.inicio(),
                        periodo.fin(),
                        10));

        request.setAttribute(
                "gastosPorCategoria",
                gastoDAO.obtenerGastosPorCategoria(
                        periodo.inicio(),
                        periodo.fin()));

        request.setAttribute(
                "comprasPorProveedor",
                compraDAO.obtenerComprasPorProveedor(
                        periodo.inicio(),
                        periodo.fin()));

        request.setAttribute(
                "rentabilidadProductos",
                obtenerRentabilidad());

        request.setAttribute(
                "inventario",
                obtenerReporteInventario());

        request.setAttribute(
                "cuentasPorPagar",
                proveedorDAO.obtenerCuentasPorPagar());

        request.setAttribute(
                "fechaInicio",
                periodo.inicio().toString());

        request.setAttribute(
                "fechaFin",
                periodo.fin().toString());

        request.getRequestDispatcher("/reportes.jsp")
                .forward(request, response);
    }

    private Map<String, Object> obtenerResumenGeneral(
            Periodo periodo)
            throws SQLException {

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put(
                "fechaInicio",
                periodo.inicio());

        resultado.put(
                "fechaFin",
                periodo.fin());

        resultado.put(
                "ventasPeriodo",
                ventaDAO.obtenerVentasPeriodo(
                        periodo.inicio(),
                        periodo.fin()));

        resultado.put(
                "ingresosNetos",
                ventaDAO.obtenerIngresosNetos(
                        periodo.inicio(),
                        periodo.fin()));

        resultado.put(
                "costoVentas",
                ventaDAO.obtenerCostoVentas(
                        periodo.inicio(),
                        periodo.fin()));

        resultado.put(
                "utilidadBruta",
                ventaDAO.obtenerUtilidadBruta(
                        periodo.inicio(),
                        periodo.fin()));

        resultado.put(
                "margenBruto",
                ventaDAO.obtenerMargenBruto(
                        periodo.inicio(),
                        periodo.fin()));

        resultado.put(
                "ticketPromedio",
                ventaDAO.obtenerTicketPromedio(
                        periodo.inicio(),
                        periodo.fin()));

        resultado.put(
                "gastosPeriodo",
                gastoDAO.obtenerGastosPeriodo(
                        periodo.inicio(),
                        periodo.fin()));

        resultado.put(
                "comprasPeriodo",
                compraDAO.obtenerComprasPeriodo(
                        periodo.inicio(),
                        periodo.fin()));

        resultado.put(
                "egresosGastos",
                gastoDAO.obtenerEgresosPeriodo(
                        periodo.inicio(),
                        periodo.fin()));

        resultado.put(
                "pagosCompras",
                compraDAO.obtenerPagosPeriodo(
                        periodo.inicio(),
                        periodo.fin()));

        resultado.put(
                "ventasHoy",
                ventaDAO.obtenerVentasHoy());

        resultado.put(
                "ventasMes",
                ventaDAO.obtenerVentasMes());

        resultado.put(
                "pedidosHoy",
                pedidoDAO.contarPedidosHoy());

        resultado.put(
                "pedidosPendientes",
                pedidoDAO.contarPorEstado("Pendiente"));

        resultado.put(
                "pedidosEnPreparacion",
                pedidoDAO.contarPorEstado("En preparación"));

        resultado.put(
                "valorInventario",
                inventarioDAO.obtenerValorInventario());

        resultado.put(
                "ingredientesActivos",
                inventarioDAO.contarActivos());

        resultado.put(
                "ingredientesStockBajo",
                inventarioDAO.contarStockBajo());

        resultado.put(
                "ingredientesAgotados",
                inventarioDAO.contarAgotados());

        resultado.put(
                "ingredientesSinCosto",
                inventarioDAO.contarIngredientesSinCosto());

        resultado.put(
                "ventasSinCosto",
                ventaDAO.contarVentasSinCosto());

        resultado.put(
                "proveedoresActivos",
                proveedorDAO.contarActivos());

        resultado.put(
                "cuentasPorPagar",
                proveedorDAO.obtenerSaldoTotalPendiente());

        resultado.put(
                "cuentasVencidas",
                proveedorDAO.obtenerSaldoTotalVencido());

        resultado.put(
                "gastosPendientes",
                gastoDAO.obtenerTotalPendiente());

        resultado.put(
                "gastosVencidos",
                gastoDAO.obtenerTotalVencido());

        resultado.put(
                "totalUsuarios",
                usuarioDAO.contarUsuarios());

        resultado.put(
                "usuariosActivos",
                usuarioDAO.contarUsuariosActivos());

        resultado.put(
                "totalClientes",
                usuarioDAO.contarPorRol("CLIENTE"));

        resultado.put(
                "estadoResultados",
                obtenerEstadoResultados(periodo));

        resultado.put(
                "flujoEfectivo",
                obtenerFlujoEfectivo(periodo));

        return resultado;
    }

    private Map<String, Object> obtenerReporteVentas(
            Periodo periodo)
            throws SQLException {

        Map<String, Object> reporte =
                new LinkedHashMap<>();

        reporte.put(
                "fechaInicio",
                periodo.inicio());

        reporte.put(
                "fechaFin",
                periodo.fin());

        reporte.put(
                "totalVentas",
                ventaDAO.obtenerVentasPeriodo(
                        periodo.inicio(),
                        periodo.fin()));

        reporte.put(
                "ingresosNetos",
                ventaDAO.obtenerIngresosNetos(
                        periodo.inicio(),
                        periodo.fin()));

        reporte.put(
                "costoVentas",
                ventaDAO.obtenerCostoVentas(
                        periodo.inicio(),
                        periodo.fin()));

        reporte.put(
                "utilidadBruta",
                ventaDAO.obtenerUtilidadBruta(
                        periodo.inicio(),
                        periodo.fin()));

        reporte.put(
                "margenBruto",
                ventaDAO.obtenerMargenBruto(
                        periodo.inicio(),
                        periodo.fin()));

        reporte.put(
                "ticketPromedio",
                ventaDAO.obtenerTicketPromedio(
                        periodo.inicio(),
                        periodo.fin()));

        reporte.put(
                "ventasDiarias",
                obtenerVentasDiarias(periodo));

        reporte.put(
                "ventasPorCanal",
                ventaDAO.obtenerVentasPorCanal(
                        periodo.inicio(),
                        periodo.fin()));

        reporte.put(
                "ventasPorPago",
                ventaDAO.obtenerVentasPorPago(
                        periodo.inicio(),
                        periodo.fin()));

        reporte.put(
                "productosVendidos",
                ventaDAO.obtenerProductosVendidos(
                        periodo.inicio(),
                        periodo.fin(),
                        10));

        reporte.put(
                "detalleVentas",
                obtenerDetalleVentas(periodo));

        return reporte;
    }

    private Map<String, Object> obtenerReporteGastos(
            Periodo periodo)
            throws SQLException {

        Map<String, Object> reporte =
                new LinkedHashMap<>();

        reporte.put(
                "totalGastos",
                gastoDAO.obtenerGastosPeriodo(
                        periodo.inicio(),
                        periodo.fin()));

        reporte.put(
                "totalPagadoPeriodo",
                gastoDAO.obtenerEgresosPeriodo(
                        periodo.inicio(),
                        periodo.fin()));

        reporte.put(
                "gastosFijos",
                gastoDAO.obtenerGastosFijos(
                        periodo.inicio(),
                        periodo.fin()));

        reporte.put(
                "gastosVariables",
                gastoDAO.obtenerGastosVariables(
                        periodo.inicio(),
                        periodo.fin()));

        reporte.put(
                "gastosAdministrativos",
                gastoDAO.obtenerGastosAdministrativos(
                        periodo.inicio(),
                        periodo.fin()));

        reporte.put(
                "gastosVenta",
                gastoDAO.obtenerGastosVenta(
                        periodo.inicio(),
                        periodo.fin()));

        reporte.put(
                "gastosOperativos",
                gastoDAO.obtenerGastosOperativos(
                        periodo.inicio(),
                        periodo.fin()));

        reporte.put(
                "gastosFinancieros",
                gastoDAO.obtenerGastosFinancieros(
                        periodo.inicio(),
                        periodo.fin()));

        reporte.put(
                "gastosPorCategoria",
                gastoDAO.obtenerGastosPorCategoria(
                        periodo.inicio(),
                        periodo.fin()));

        reporte.put(
                "gastosPorClasificacion",
                gastoDAO.obtenerGastosPorClasificacion(
                        periodo.inicio(),
                        periodo.fin()));

        reporte.put(
                "gastosPorTipo",
                gastoDAO.obtenerGastosPorTipo(
                        periodo.inicio(),
                        periodo.fin()));

        reporte.put(
                "detalleGastos",
                obtenerDetalleGastos(periodo));

        return reporte;
    }

    private Map<String, Object> obtenerReporteCompras(
            Periodo periodo)
            throws SQLException {

        Map<String, Object> reporte =
                new LinkedHashMap<>();

        reporte.put(
                "totalCompras",
                compraDAO.obtenerComprasPeriodo(
                        periodo.inicio(),
                        periodo.fin()));

        reporte.put(
                "totalPagadoPeriodo",
                compraDAO.obtenerPagosPeriodo(
                        periodo.inicio(),
                        periodo.fin()));

        reporte.put(
                "saldoPendienteActual",
                compraDAO.obtenerTotalPendiente());

        reporte.put(
                "saldoVencidoActual",
                compraDAO.obtenerTotalVencido());

        reporte.put(
                "comprasPorProveedor",
                compraDAO.obtenerComprasPorProveedor(
                        periodo.inicio(),
                        periodo.fin()));

        reporte.put(
                "detalleCompras",
                obtenerDetalleCompras(periodo));

        return reporte;
    }

    private Map<String, Object> obtenerReporteInventario()
            throws SQLException {

        Map<String, Object> reporte =
                new LinkedHashMap<>();

        reporte.put(
                "fechaConsulta",
                LocalDateTime.now());

        reporte.put(
                "totalIngredientes",
                inventarioDAO.contarIngredientes());

        reporte.put(
                "ingredientesActivos",
                inventarioDAO.contarActivos());

        reporte.put(
                "ingredientesDisponibles",
                inventarioDAO.contarDisponibles());

        reporte.put(
                "ingredientesAgotados",
                inventarioDAO.contarAgotados());

        reporte.put(
                "ingredientesStockBajo",
                inventarioDAO.contarStockBajo());

        reporte.put(
                "ingredientesSinCosto",
                inventarioDAO.contarIngredientesSinCosto());

        reporte.put(
                "valorInventario",
                inventarioDAO.obtenerValorInventario());

        reporte.put(
                "costoMermasHoy",
                inventarioDAO.obtenerCostoMermasHoy());

        reporte.put(
                "detalleInventario",
                obtenerDetalleInventario());

        reporte.put(
                "inventarioPorCategoria",
                consultar("""
                    SELECT categoria,
                           COUNT(*) AS cantidad_ingredientes,
                           SUM(valor_inventario) AS valor_total,
                           SUM(
                               CASE
                                   WHEN costo_unitario IS NULL
                                   THEN 1
                                   ELSE 0
                               END
                           ) AS ingredientes_sin_costo
                    FROM vista_inventario
                    GROUP BY categoria
                    ORDER BY categoria
                    """));

        return reporte;
    }

    private Map<String, Object> obtenerReporteProveedores(
            Periodo periodo)
            throws SQLException {

        Map<String, Object> reporte =
                new LinkedHashMap<>();

        reporte.put(
                "resumen",
                proveedorDAO.obtenerResumen());

        reporte.put(
                "rankingHistorico",
                proveedorDAO.obtenerRankingProveedores());

        reporte.put(
                "comprasPorProveedor",
                compraDAO.obtenerComprasPorProveedor(
                        periodo.inicio(),
                        periodo.fin()));

        reporte.put(
                "cuentasPorPagar",
                proveedorDAO.obtenerCuentasPorPagar());

        return reporte;
    }

    private Map<String, Object> obtenerEstadoResultados(
            Periodo periodo)
            throws SQLException {

        BigDecimal ventas =
                valorSeguro(
                        ventaDAO.obtenerVentasPeriodo(
                                periodo.inicio(),
                                periodo.fin()));

        BigDecimal ingresosNetos =
                valorSeguro(
                        ventaDAO.obtenerIngresosNetos(
                                periodo.inicio(),
                                periodo.fin()));

        BigDecimal costoVentas =
                ventaDAO.obtenerCostoVentas(
                        periodo.inicio(),
                        periodo.fin());

        BigDecimal gastosAdministrativos =
                valorSeguro(
                        gastoDAO.obtenerGastosAdministrativos(
                                periodo.inicio(),
                                periodo.fin()));

        BigDecimal gastosVenta =
                valorSeguro(
                        gastoDAO.obtenerGastosVenta(
                                periodo.inicio(),
                                periodo.fin()));

        BigDecimal gastosOperativos =
                valorSeguro(
                        gastoDAO.obtenerGastosOperativos(
                                periodo.inicio(),
                                periodo.fin()));

        BigDecimal gastosFinancieros =
                valorSeguro(
                        gastoDAO.obtenerGastosFinancieros(
                                periodo.inicio(),
                                periodo.fin()));

        BigDecimal totalGastosOperacion =
                gastosAdministrativos
                        .add(gastosVenta)
                        .add(gastosOperativos);

        BigDecimal utilidadBruta =
                costoVentas == null
                        ? null
                        : ingresosNetos.subtract(costoVentas);

        BigDecimal utilidadOperacion =
                utilidadBruta == null
                        ? null
                        : utilidadBruta.subtract(
                                totalGastosOperacion);

        BigDecimal resultadoAntesImpuestos =
                utilidadOperacion == null
                        ? null
                        : utilidadOperacion.subtract(
                                gastosFinancieros);

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put(
                "fechaInicio",
                periodo.inicio());

        resultado.put(
                "fechaFin",
                periodo.fin());

        resultado.put(
                "ventasTotales",
                ventas);

        resultado.put(
                "impuestosSobreVentas",
                ventas.subtract(ingresosNetos));

        resultado.put(
                "ingresosNetos",
                ingresosNetos);

        resultado.put(
                "costoVentas",
                costoVentas);

        resultado.put(
                "utilidadBruta",
                utilidadBruta);

        resultado.put(
                "gastosAdministrativos",
                gastosAdministrativos);

        resultado.put(
                "gastosVenta",
                gastosVenta);

        resultado.put(
                "gastosOperativos",
                gastosOperativos);

        resultado.put(
                "totalGastosOperacion",
                totalGastosOperacion);

        resultado.put(
                "utilidadOperacion",
                utilidadOperacion);

        resultado.put(
                "gastosFinancieros",
                gastosFinancieros);

        resultado.put(
                "resultadoAntesImpuestos",
                resultadoAntesImpuestos);

        resultado.put(
                "margenBruto",
                calcularPorcentaje(
                        utilidadBruta,
                        ingresosNetos));

        resultado.put(
                "margenOperativo",
                calcularPorcentaje(
                        utilidadOperacion,
                        ingresosNetos));

        resultado.put(
                "margenAntesImpuestos",
                calcularPorcentaje(
                        resultadoAntesImpuestos,
                        ingresosNetos));

        resultado.put(
                "costosCompletos",
                costoVentas != null);

        resultado.put(
                "advertencia",
                costoVentas == null
                        ? "Existen costos no determinados. El resultado no puede calcularse completamente."
                        : "Reporte administrativo antes de impuestos sobre la renta.");

        return resultado;
    }

    private Map<String, Object> obtenerFlujoEfectivo(
            Periodo periodo)
            throws SQLException {

        BigDecimal cobrosVentas =
                consultarImporte("""
                    SELECT COALESCE(SUM(total), 0)
                    FROM ventas
                    WHERE estado = 'Pagado'
                    AND fecha_pago >= ?
                    AND fecha_pago < ?
                    """,
                        periodo.inicio().atStartOfDay(),
                        periodo.fin().plusDays(1).atStartOfDay());

        BigDecimal pagosCompras =
                valorSeguro(
                        compraDAO.obtenerPagosPeriodo(
                                periodo.inicio(),
                                periodo.fin()));

        BigDecimal pagosGastos =
                valorSeguro(
                        gastoDAO.obtenerEgresosPeriodo(
                                periodo.inicio(),
                                periodo.fin()));

        BigDecimal totalSalidas =
                pagosCompras.add(pagosGastos);

        BigDecimal flujoNeto =
                cobrosVentas.subtract(totalSalidas);

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put(
                "fechaInicio",
                periodo.inicio());

        resultado.put(
                "fechaFin",
                periodo.fin());

        resultado.put(
                "cobrosVentas",
                cobrosVentas);

        resultado.put(
                "pagosCompras",
                pagosCompras);

        resultado.put(
                "pagosGastos",
                pagosGastos);

        resultado.put(
                "totalEntradas",
                cobrosVentas);

        resultado.put(
                "totalSalidas",
                totalSalidas);

        resultado.put(
                "flujoNetoRegistrado",
                flujoNeto);

        resultado.put(
                "advertencia",
                "Flujo parcial basado en cobros y pagos registrados. No incluye saldos iniciales ni movimientos sin fecha de reembolso.");

        return resultado;
    }

    private List<Map<String, Object>> obtenerVentasDiarias(
            Periodo periodo)
            throws SQLException {

        return consultar("""
            SELECT fecha,
                   cantidad_ventas,
                   importe_ventas,
                   ingresos_netos,
                   costo_ventas,
                   utilidad_bruta
            FROM vista_ventas_diarias
            WHERE fecha BETWEEN ? AND ?
            ORDER BY fecha ASC
            """,
                periodo.inicio(),
                periodo.fin());
    }

    private List<Map<String, Object>> obtenerDetalleVentas(
            Periodo periodo)
            throws SQLException {

        return consultar("""
            SELECT folio,
                   fecha_venta,
                   fecha_pago,
                   canal,
                   metodo_pago,
                   estado,
                   subtotal,
                   descuento,
                   costo_envio,
                   impuestos,
                   total,
                   costo_venta,
                   utilidad_bruta
            FROM ventas
            WHERE fecha_venta >= ?
            AND fecha_venta < ?
            ORDER BY fecha_venta DESC
            """,
                periodo.inicio().atStartOfDay(),
                periodo.fin().plusDays(1).atStartOfDay());
    }

    private List<Map<String, Object>> obtenerDetalleGastos(
            Periodo periodo)
            throws SQLException {

        return consultar("""
            SELECT id_gasto,
                   folio,
                   concepto,
                   categoria,
                   clasificacion,
                   tipo,
                   importe,
                   fecha_gasto,
                   fecha_vencimiento,
                   fecha_pago,
                   estado_actual
            FROM vista_gastos
            WHERE fecha_gasto BETWEEN ? AND ?
            ORDER BY fecha_gasto DESC
            """,
                periodo.inicio(),
                periodo.fin());
    }

    private List<Map<String, Object>> obtenerDetalleCompras(
            Periodo periodo)
            throws SQLException {

        return consultar("""
            SELECT c.folio,
                   p.nombre AS proveedor,
                   c.fecha_compra,
                   c.fecha_recepcion,
                   c.fecha_vencimiento,
                   c.fecha_pago,
                   c.subtotal,
                   c.descuento,
                   c.impuestos,
                   c.total,
                   c.metodo_pago,
                   c.estado,
                   c.estado_pago
            FROM compras c
            INNER JOIN proveedores p
                ON c.id_proveedor = p.id_proveedor
            WHERE c.fecha_compra >= ?
            AND c.fecha_compra < ?
            ORDER BY c.fecha_compra DESC
            """,
                periodo.inicio().atStartOfDay(),
                periodo.fin().plusDays(1).atStartOfDay());
    }

    private List<Map<String, Object>> obtenerDetalleInventario()
            throws SQLException {

        return consultar("""
            SELECT id_ingrediente,
                   codigo,
                   nombre,
                   categoria,
                   unidad,
                   existencia,
                   stock_minimo,
                   costo_unitario,
                   valor_inventario,
                   estado
            FROM vista_inventario
            ORDER BY categoria, nombre
            """);
    }

    private List<Map<String, Object>> obtenerRentabilidad()
            throws SQLException {

        return consultar("""
            SELECT id_producto,
                   codigo,
                   nombre,
                   categoria,
                   precio,
                   costo,
                   utilidad_bruta,
                   porcentaje_costo,
                   margen_bruto,
                   estado
            FROM vista_rentabilidad_productos
            ORDER BY margen_bruto IS NULL,
                     margen_bruto DESC,
                     nombre ASC
            """);
    }

    private List<Map<String, Object>> obtenerCostosRecetas()
            throws SQLException {

        return consultar("""
            SELECT id_producto,
                   nombre,
                   cantidad_ingredientes,
                   costo_receta_base
            FROM vista_costos_recetas
            ORDER BY nombre ASC
            """);
    }

    private Map<String, Object> obtenerReportePedidos(
            Periodo periodo)
            throws SQLException {

        List<Map<String, Object>> estados =
                consultar("""
                    SELECT estado,
                           COUNT(*) AS cantidad_pedidos,
                           COALESCE(SUM(total), 0) AS importe
                    FROM pedidos
                    WHERE fecha_pedido >= ?
                    AND fecha_pedido < ?
                    GROUP BY estado
                    ORDER BY estado
                    """,
                        periodo.inicio().atStartOfDay(),
                        periodo.fin().plusDays(1).atStartOfDay());

        List<Map<String, Object>> tiposEntrega =
                consultar("""
                    SELECT tipo_entrega,
                           COUNT(*) AS cantidad_pedidos,
                           COALESCE(SUM(total), 0) AS importe
                    FROM pedidos
                    WHERE fecha_pedido >= ?
                    AND fecha_pedido < ?
                    AND estado <> 'Cancelado'
                    GROUP BY tipo_entrega
                    """,
                        periodo.inicio().atStartOfDay(),
                        periodo.fin().plusDays(1).atStartOfDay());

        List<Map<String, Object>> detalle =
                consultar("""
                    SELECT folio,
                           fecha_pedido,
                           tipo_entrega,
                           metodo_pago,
                           estado_pago,
                           estado,
                           subtotal,
                           costo_envio,
                           total,
                           fecha_entrega
                    FROM pedidos
                    WHERE fecha_pedido >= ?
                    AND fecha_pedido < ?
                    ORDER BY fecha_pedido DESC
                    """,
                        periodo.inicio().atStartOfDay(),
                        periodo.fin().plusDays(1).atStartOfDay());

        Map<String, Object> resultado =
                new LinkedHashMap<>();

        resultado.put(
                "totalPedidos",
                detalle.size());

        resultado.put(
                "pedidosPorEstado",
                estados);

        resultado.put(
                "pedidosPorEntrega",
                tiposEntrega);

        resultado.put(
                "detallePedidos",
                detalle);

        return resultado;
    }

    private List<Map<String, Object>> obtenerTendencias(
            int anio)
            throws SQLException {

        List<Map<String, Object>> tendencias =
                new ArrayList<>();

        String[] meses = {
                "Enero",
                "Febrero",
                "Marzo",
                "Abril",
                "Mayo",
                "Junio",
                "Julio",
                "Agosto",
                "Septiembre",
                "Octubre",
                "Noviembre",
                "Diciembre"
        };

        for (int mes = 1; mes <= 12; mes++) {

            LocalDate inicio =
                    LocalDate.of(anio, mes, 1);

            LocalDate fin =
                    inicio.plusMonths(1).minusDays(1);

            if (inicio.isAfter(LocalDate.now())) {
                break;
            }

            if (fin.isAfter(LocalDate.now())) {

                fin = LocalDate.now();
            }

            Periodo periodo =
                    new Periodo(inicio, fin);

            Map<String, Object> estado =
                    obtenerEstadoResultados(periodo);

            Map<String, Object> fila =
                    new LinkedHashMap<>();

            fila.put(
                    "mes",
                    meses[mes - 1]);

            fila.put(
                    "numeroMes",
                    mes);

            fila.put(
                    "ventas",
                    estado.get("ventasTotales"));

            fila.put(
                    "ingresosNetos",
                    estado.get("ingresosNetos"));

            fila.put(
                    "costoVentas",
                    estado.get("costoVentas"));

            fila.put(
                    "utilidadBruta",
                    estado.get("utilidadBruta"));

            fila.put(
                    "gastos",
                    gastoDAO.obtenerGastosPeriodo(
                            inicio,
                            fin));

            fila.put(
                    "compras",
                    compraDAO.obtenerComprasPeriodo(
                            inicio,
                            fin));

            fila.put(
                    "utilidadOperacion",
                    estado.get("utilidadOperacion"));

            fila.put(
                    "resultadoAntesImpuestos",
                    estado.get("resultadoAntesImpuestos"));

            tendencias.add(fila);
        }

        return tendencias;
    }

    private List<Map<String, Object>> consultar(
            String sql,
            Object... parametros)
            throws SQLException {

        List<Map<String, Object>> filas =
                new ArrayList<>();

        try (Connection cn =
                     Conexion.getConexion();

             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            for (int i = 0;
                    i < parametros.length;
                    i++) {

                ps.setObject(
                        i + 1,
                        parametros[i]);
            }

            try (ResultSet rs =
                         ps.executeQuery()) {

                ResultSetMetaData metadata =
                        rs.getMetaData();

                int columnas =
                        metadata.getColumnCount();

                while (rs.next()) {

                    Map<String, Object> fila =
                            new LinkedHashMap<>();

                    for (int i = 1;
                            i <= columnas;
                            i++) {

                        String nombre =
                                metadata.getColumnLabel(i);

                        Object valor =
                                rs.getObject(i);

                        if (valor instanceof java.sql.Date fecha) {

                            valor =
                                    fecha.toLocalDate();

                        } else if (
                                valor instanceof java.sql.Timestamp fecha) {

                            valor =
                                    fecha.toLocalDateTime();

                        } else if (
                                valor instanceof java.sql.Time hora) {

                            valor =
                                    hora.toString();
                        }

                        fila.put(
                                nombre,
                                valor);
                    }

                    filas.add(fila);
                }
            }
        }

        return filas;
    }

    private BigDecimal consultarImporte(
            String sql,
            Object... parametros)
            throws SQLException {

        try (Connection cn =
                     Conexion.getConexion();

             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            for (int i = 0;
                    i < parametros.length;
                    i++) {

                ps.setObject(
                        i + 1,
                        parametros[i]);
            }

            try (ResultSet rs =
                         ps.executeQuery()) {

                if (rs.next()) {

                    return valorSeguro(
                            rs.getBigDecimal(1));
                }
            }
        }

        return BigDecimal.ZERO;
    }

    private Reporte construirReporte(
            String tipo,
            Periodo periodo)
            throws SQLException {

        if (!TIPOS_REPORTE.contains(tipo)) {

            throw new IllegalArgumentException(
                    "Tipo de reporte no válido.");
        }

        List<Seccion> secciones =
                new ArrayList<>();

        String titulo;

        switch (tipo) {

            case "ventas":

                titulo = "Reporte de ventas";

                Map<String, Object> ventas =
                        obtenerReporteVentas(periodo);

                secciones.add(
                        new Seccion(
                                "Indicadores de ventas",
                                convertirIndicadores(ventas)));

                secciones.add(
                        new Seccion(
                                "Ventas diarias",
                                obtenerVentasDiarias(periodo)));

                secciones.add(
                        new Seccion(
                                "Detalle de ventas",
                                obtenerDetalleVentas(periodo)));

                secciones.add(
                        new Seccion(
                                "Productos más vendidos",
                                ventaDAO.obtenerProductosVendidos(
                                        periodo.inicio(),
                                        periodo.fin(),
                                        20)));

                break;

            case "gastos":

                titulo = "Reporte de gastos";

                secciones.add(
                        new Seccion(
                                "Indicadores de gastos",
                                convertirIndicadores(
                                        obtenerReporteGastos(periodo))));

                secciones.add(
                        new Seccion(
                                "Detalle de gastos",
                                obtenerDetalleGastos(periodo)));

                secciones.add(
                        new Seccion(
                                "Gastos por categoría",
                                convertirIndicadores(
                                        gastoDAO.obtenerGastosPorCategoria(
                                                periodo.inicio(),
                                                periodo.fin()))));

                break;

            case "compras":

                titulo = "Reporte de compras";

                secciones.add(
                        new Seccion(
                                "Indicadores de compras",
                                convertirIndicadores(
                                        obtenerReporteCompras(periodo))));

                secciones.add(
                        new Seccion(
                                "Detalle de compras",
                                obtenerDetalleCompras(periodo)));

                secciones.add(
                        new Seccion(
                                "Compras por proveedor",
                                compraDAO.obtenerComprasPorProveedor(
                                        periodo.inicio(),
                                        periodo.fin())));

                break;

            case "inventario":

                titulo = "Reporte de inventario actual";

                secciones.add(
                        new Seccion(
                                "Indicadores de inventario",
                                convertirIndicadores(
                                        obtenerReporteInventario())));

                secciones.add(
                        new Seccion(
                                "Existencias y costos",
                                obtenerDetalleInventario()));

                break;

            case "rentabilidad":

                titulo = "Rentabilidad actual de productos";

                secciones.add(
                        new Seccion(
                                "Rentabilidad por producto",
                                obtenerRentabilidad()));

                break;

            case "recetas":

                titulo = "Costos actuales de recetas";

                secciones.add(
                        new Seccion(
                                "Costos de recetas base",
                                obtenerCostosRecetas()));

                break;

            case "proveedores":

                titulo = "Reporte de proveedores";

                secciones.add(
                        new Seccion(
                                "Indicadores actuales",
                                convertirIndicadores(
                                        proveedorDAO.obtenerResumen())));

                secciones.add(
                        new Seccion(
                                "Ranking histórico de proveedores",
                                proveedorDAO.obtenerRankingProveedores()));

                secciones.add(
                        new Seccion(
                                "Compras por proveedor del periodo",
                                compraDAO.obtenerComprasPorProveedor(
                                        periodo.inicio(),
                                        periodo.fin())));

                break;

            case "cuentasPorPagar":

                titulo = "Cuentas por pagar actuales";

                secciones.add(
                        new Seccion(
                                "Obligaciones pendientes",
                                proveedorDAO.obtenerCuentasPorPagar()));

                break;

            case "estadoResultados":

                titulo = "Estado de resultados administrativo";

                secciones.add(
                        new Seccion(
                                "Resultados del periodo",
                                convertirIndicadores(
                                        obtenerEstadoResultados(periodo))));

                break;

            case "flujoEfectivo":

                titulo = "Flujo de efectivo registrado";

                secciones.add(
                        new Seccion(
                                "Entradas y salidas registradas",
                                convertirIndicadores(
                                        obtenerFlujoEfectivo(periodo))));

                break;

            case "productosVendidos":

                titulo = "Productos más vendidos";

                secciones.add(
                        new Seccion(
                                "Clasificación por ventas",
                                ventaDAO.obtenerProductosVendidos(
                                        periodo.inicio(),
                                        periodo.fin(),
                                        1000)));

                break;

            case "pedidos":

                titulo = "Reporte de pedidos";

                Map<String, Object> pedidos =
                        obtenerReportePedidos(periodo);

                secciones.add(
                        new Seccion(
                                "Indicadores de pedidos",
                                convertirIndicadores(pedidos)));

                secciones.add(
                        new Seccion(
                                "Detalle de pedidos",
                                consultar("""
                                    SELECT folio,
                                           fecha_pedido,
                                           tipo_entrega,
                                           estado_pago,
                                           estado,
                                           total
                                    FROM pedidos
                                    WHERE fecha_pedido >= ?
                                    AND fecha_pedido < ?
                                    ORDER BY fecha_pedido DESC
                                    """,
                                        periodo.inicio().atStartOfDay(),
                                        periodo.fin().plusDays(1).atStartOfDay())));

                break;

            default:

                titulo = "Reporte general administrativo";

                secciones.add(
                        new Seccion(
                                "Indicadores generales",
                                convertirIndicadores(
                                        obtenerResumenGeneral(periodo))));

                secciones.add(
                        new Seccion(
                                "Estado de resultados administrativo",
                                convertirIndicadores(
                                        obtenerEstadoResultados(periodo))));

                secciones.add(
                        new Seccion(
                                "Flujo de efectivo registrado",
                                convertirIndicadores(
                                        obtenerFlujoEfectivo(periodo))));

                secciones.add(
                        new Seccion(
                                "Ventas diarias",
                                obtenerVentasDiarias(periodo)));

                secciones.add(
                        new Seccion(
                                "Productos más vendidos",
                                ventaDAO.obtenerProductosVendidos(
                                        periodo.inicio(),
                                        periodo.fin(),
                                        20)));

                secciones.add(
                        new Seccion(
                                "Inventario actual",
                                obtenerDetalleInventario()));

                secciones.add(
                        new Seccion(
                                "Cuentas por pagar actuales",
                                proveedorDAO.obtenerCuentasPorPagar()));

                break;
        }

        return new Reporte(
                titulo,
                periodo,
                secciones);
    }

    private List<Map<String, Object>> convertirIndicadores(
            Map<String, ?> indicadores) {

        List<Map<String, Object>> filas =
                new ArrayList<>();

        for (Map.Entry<String, ?> entrada :
                indicadores.entrySet()) {

            Object valor =
                    entrada.getValue();

            if (valor instanceof Map ||
                    valor instanceof List) {

                continue;
            }

            Map<String, Object> fila =
                    new LinkedHashMap<>();

            fila.put(
                    "concepto",
                    formatearEncabezado(
                            entrada.getKey()));

            fila.put(
                    "valor",
                    valor);

            filas.add(fila);
        }

        return filas;
    }

    private void exportarPDF(
            HttpServletRequest request,
            HttpServletResponse response,
            Periodo periodo,
            Usuario administrador)
            throws SQLException, DocumentException, IOException {

        String tipo =
                obtenerTipoReporte(request);

        Reporte reporte =
                construirReporte(tipo, periodo);

        ByteArrayOutputStream salida =
                new ByteArrayOutputStream();

        Document documento =
                new Document(
                        PageSize.A4.rotate(),
                        30,
                        30,
                        35,
                        35);

        PdfWriter.getInstance(
                documento,
                salida);

        documento.addTitle(
                reporte.titulo());

        documento.addAuthor(
                "Dulce Placer");

        documento.open();

        try {

            Font fuenteMarca =
                    FontFactory.getFont(
                            FontFactory.HELVETICA_BOLD,
                            25,
                            COLOR_PRINCIPAL);

            Font fuenteTitulo =
                    FontFactory.getFont(
                            FontFactory.HELVETICA_BOLD,
                            17,
                            COLOR_SECUNDARIO);

            Font fuenteNormal =
                    FontFactory.getFont(
                            FontFactory.HELVETICA,
                            10,
                            Color.DARK_GRAY);

            Paragraph marca =
                    new Paragraph(
                            "DULCE PLACER",
                            fuenteMarca);

            marca.setAlignment(
                    Element.ALIGN_CENTER);

            documento.add(marca);

            Paragraph titulo =
                    new Paragraph(
                            reporte.titulo(),
                            fuenteTitulo);

            titulo.setAlignment(
                    Element.ALIGN_CENTER);

            titulo.setSpacingAfter(12);

            documento.add(titulo);

            documento.add(
                    new Paragraph(
                            "Periodo de operaciones: " +
                            periodo.inicio() +
                            " al " +
                            periodo.fin(),
                            fuenteNormal));

            documento.add(
                    new Paragraph(
                            "Generado por: " +
                            administrador.getNombre(),
                            fuenteNormal));

            documento.add(
                    new Paragraph(
                            "Fecha de generación: " +
                            LocalDateTime.now()
                                    .withNano(0),
                            fuenteNormal));

            Paragraph nota =
                    new Paragraph(
                            "Importes monetarios en MXN. Los inventarios, saldos actuales y costos de catálogo corresponden a la fecha de consulta.",
                            fuenteNormal);

            nota.setSpacingAfter(15);

            documento.add(nota);

            for (Seccion seccion :
                    reporte.secciones()) {

                agregarSeccionPDF(
                        documento,
                        seccion);
            }

        } finally {

            documento.close();
        }

        byte[] archivo =
                salida.toByteArray();

        response.setContentType(
                "application/pdf");

        response.setHeader(
                "Content-Disposition",
                "attachment; filename=\"DulcePlacer_" +
                tipo +
                "_" +
                LocalDate.now() +
                ".pdf\"");

        response.setContentLength(
                archivo.length);

        response.getOutputStream()
                .write(archivo);
    }

    private void agregarSeccionPDF(
            Document documento,
            Seccion seccion)
            throws DocumentException {

        Font fuenteTitulo =
                FontFactory.getFont(
                        FontFactory.HELVETICA_BOLD,
                        13,
                        COLOR_SECUNDARIO);

        Font fuenteEncabezado =
                FontFactory.getFont(
                        FontFactory.HELVETICA_BOLD,
                        8,
                        Color.WHITE);

        Font fuenteContenido =
                FontFactory.getFont(
                        FontFactory.HELVETICA,
                        8,
                        Color.BLACK);

        Paragraph titulo =
                new Paragraph(
                        seccion.titulo(),
                        fuenteTitulo);

        titulo.setSpacingBefore(12);

        titulo.setSpacingAfter(7);

        titulo.setKeepTogether(true);

        documento.add(titulo);

        if (seccion.filas().isEmpty()) {

            documento.add(
                    new Paragraph(
                            "No existen registros.",
                            fuenteContenido));

            return;
        }

        List<String> columnas =
                new ArrayList<>(
                        seccion.filas()
                                .get(0)
                                .keySet());

        PdfPTable tabla =
                new PdfPTable(columnas.size());

        tabla.setWidthPercentage(100);

        tabla.setHeaderRows(1);

        tabla.setSplitLate(false);

        for (String columna : columnas) {

            PdfPCell celda =
                    new PdfPCell(
                            new Phrase(
                                    formatearEncabezado(columna),
                                    fuenteEncabezado));

            celda.setBackgroundColor(
                    COLOR_PRINCIPAL);

            celda.setPadding(5);

            celda.setHorizontalAlignment(
                    Element.ALIGN_CENTER);

            tabla.addCell(celda);
        }

        int numeroFila = 0;

        for (Map<String, Object> fila :
                seccion.filas()) {

            for (String columna :
                    columnas) {

                Object valor =
                        fila.get(columna);

                PdfPCell celda =
                        new PdfPCell(
                                new Phrase(
                                        formatearValor(valor),
                                        fuenteContenido));

                celda.setPadding(4);

                celda.setBorderColor(
                        new Color(225, 225, 225));

                if (numeroFila % 2 == 0) {

                    celda.setBackgroundColor(
                            new Color(255, 248, 242));
                }

                if (valor instanceof Number) {

                    celda.setHorizontalAlignment(
                            Element.ALIGN_RIGHT);
                }

                tabla.addCell(celda);
            }

            numeroFila++;
        }

        documento.add(tabla);
    }

    private void exportarExcel(
            HttpServletRequest request,
            HttpServletResponse response,
            Periodo periodo,
            Usuario administrador)
            throws SQLException, IOException {

        String tipo =
                obtenerTipoReporte(request);

        Reporte reporte =
                construirReporte(tipo, periodo);

        ByteArrayOutputStream salida =
                new ByteArrayOutputStream();

        try (XSSFWorkbook libro =
                     new XSSFWorkbook()) {

            CellStyle estiloTitulo =
                    libro.createCellStyle();

            org.apache.poi.ss.usermodel.Font fuenteTitulo =
                    libro.createFont();

            fuenteTitulo.setBold(true);

            fuenteTitulo.setFontHeightInPoints(
                    (short) 16);

            fuenteTitulo.setColor(
                    IndexedColors.DARK_RED.getIndex());

            estiloTitulo.setFont(
                    fuenteTitulo);

            CellStyle estiloEncabezado =
                    libro.createCellStyle();

            org.apache.poi.ss.usermodel.Font fuenteEncabezado =
                    libro.createFont();

            fuenteEncabezado.setBold(true);

            fuenteEncabezado.setColor(
                    IndexedColors.WHITE.getIndex());

            estiloEncabezado.setFont(
                    fuenteEncabezado);

            estiloEncabezado.setFillForegroundColor(
                    IndexedColors.ROSE.getIndex());

            estiloEncabezado.setFillPattern(
                    FillPatternType.SOLID_FOREGROUND);

            estiloEncabezado.setWrapText(true);

            CellStyle estiloDecimal =
                    libro.createCellStyle();

            estiloDecimal.setDataFormat(
                    libro.createDataFormat()
                            .getFormat("#,##0.00##"));

            CellStyle estiloEntero =
                    libro.createCellStyle();

            estiloEntero.setDataFormat(
                    libro.createDataFormat()
                            .getFormat("#,##0"));

            CellStyle estiloFecha =
                    libro.createCellStyle();

            estiloFecha.setDataFormat(
                    libro.createDataFormat()
                            .getFormat("dd/mm/yyyy"));

            CellStyle estiloFechaHora =
                    libro.createCellStyle();

            estiloFechaHora.setDataFormat(
                    libro.createDataFormat()
                            .getFormat("dd/mm/yyyy hh:mm"));

            Sheet portada =
                    libro.createSheet("Información");

            crearFilaInformacion(
                    portada,
                    0,
                    "DULCE PLACER",
                    reporte.titulo(),
                    estiloTitulo);

            crearFilaInformacion(
                    portada,
                    2,
                    "Fecha inicial",
                    periodo.inicio().toString(),
                    null);

            crearFilaInformacion(
                    portada,
                    3,
                    "Fecha final",
                    periodo.fin().toString(),
                    null);

            crearFilaInformacion(
                    portada,
                    4,
                    "Generado por",
                    administrador.getNombre(),
                    null);

            crearFilaInformacion(
                    portada,
                    5,
                    "Fecha de generación",
                    LocalDateTime.now()
                            .withNano(0)
                            .toString(),
                    null);

            crearFilaInformacion(
                    portada,
                    6,
                    "Moneda",
                    "MXN",
                    null);

            crearFilaInformacion(
                    portada,
                    7,
                    "Nota",
                    "Inventarios, saldos y costos actuales corresponden a la fecha de consulta.",
                    null);

            portada.setColumnWidth(
                    0,
                    28 * 256);

            portada.setColumnWidth(
                    1,
                    85 * 256);

            int indice = 1;

            for (Seccion seccion :
                    reporte.secciones()) {

                String nombreHoja =
                        indice + " " +
                        seccion.titulo();

                nombreHoja =
                        org.apache.poi.ss.util.WorkbookUtil
                                .createSafeSheetName(nombreHoja);

                if (nombreHoja.length() > 31) {

                    nombreHoja =
                            nombreHoja.substring(0, 31);
                }

                Sheet hoja =
                        libro.createSheet(nombreHoja);

                agregarSeccionExcel(
                        hoja,
                        seccion,
                        estiloEncabezado,
                        estiloDecimal,
                        estiloEntero,
                        estiloFecha,
                        estiloFechaHora);

                indice++;
            }

            libro.write(salida);
        }

        byte[] archivo =
                salida.toByteArray();

        response.setContentType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

        response.setHeader(
                "Content-Disposition",
                "attachment; filename=\"DulcePlacer_" +
                tipo +
                "_" +
                LocalDate.now() +
                ".xlsx\"");

        response.setContentLength(
                archivo.length);

        response.getOutputStream()
                .write(archivo);
    }

    private void crearFilaInformacion(
            Sheet hoja,
            int numero,
            String concepto,
            String valor,
            CellStyle estilo) {

        Row fila =
                hoja.createRow(numero);

        Cell celdaConcepto =
                fila.createCell(0);

        Cell celdaValor =
                fila.createCell(1);

        celdaConcepto.setCellValue(
                concepto);

        celdaValor.setCellValue(
                valor);

        if (estilo != null) {

            celdaConcepto.setCellStyle(estilo);

            celdaValor.setCellStyle(estilo);
        }
    }

    private void agregarSeccionExcel(
            Sheet hoja,
            Seccion seccion,
            CellStyle estiloEncabezado,
            CellStyle estiloDecimal,
            CellStyle estiloEntero,
            CellStyle estiloFecha,
            CellStyle estiloFechaHora) {

        if (seccion.filas().isEmpty()) {

            hoja.createRow(0)
                    .createCell(0)
                    .setCellValue(
                            "No existen registros.");

            hoja.setColumnWidth(
                    0,
                    35 * 256);

            return;
        }

        List<String> columnas =
                new ArrayList<>(
                        seccion.filas()
                                .get(0)
                                .keySet());

        Row encabezado =
                hoja.createRow(0);

        for (int i = 0;
                i < columnas.size();
                i++) {

            Cell celda =
                    encabezado.createCell(i);

            celda.setCellValue(
                    formatearEncabezado(
                            columnas.get(i)));

            celda.setCellStyle(
                    estiloEncabezado);
        }

        int numeroFila = 1;

        for (Map<String, Object> datos :
                seccion.filas()) {

            Row fila =
                    hoja.createRow(numeroFila++);

            for (int i = 0;
                    i < columnas.size();
                    i++) {

                Cell celda =
                        fila.createCell(i);

                Object valor =
                        datos.get(
                                columnas.get(i));

                if (valor == null) {

                    celda.setCellValue(
                            "No determinado");

                } else if (
                        valor instanceof BigDecimal decimal) {

                    if (decimal.precision() > 15) {

                        celda.setCellValue(
                                decimal.toPlainString());

                    } else {

                        celda.setCellValue(
                                decimal.doubleValue());

                        celda.setCellStyle(
                                estiloDecimal);
                    }

                } else if (
                        valor instanceof Integer ||
                        valor instanceof Long ||
                        valor instanceof Short) {

                    celda.setCellValue(
                            ((Number) valor).doubleValue());

                    celda.setCellStyle(
                            estiloEntero);

                } else if (
                        valor instanceof Number numero) {

                    celda.setCellValue(
                            numero.doubleValue());

                    celda.setCellStyle(
                            estiloDecimal);

                } else if (
                        valor instanceof LocalDate fecha) {

                    celda.setCellValue(
                            fecha);

                    celda.setCellStyle(
                            estiloFecha);

                } else if (
                        valor instanceof LocalDateTime fecha) {

                    celda.setCellValue(
                            fecha);

                    celda.setCellStyle(
                            estiloFechaHora);

                } else if (
                        valor instanceof Boolean booleano) {

                    celda.setCellValue(
                            booleano ? "Sí" : "No");

                } else {

                    celda.setCellValue(
                            String.valueOf(valor));
                }
            }
        }

        hoja.createFreezePane(0, 1);

        hoja.setAutoFilter(
                new org.apache.poi.ss.util.CellRangeAddress(
                        0,
                        numeroFila - 1,
                        0,
                        columnas.size() - 1));

        for (int i = 0;
                i < columnas.size();
                i++) {

            hoja.autoSizeColumn(i);

            int ancho =
                    hoja.getColumnWidth(i);

            hoja.setColumnWidth(
                    i,
                    Math.min(
                            Math.max(
                                    ancho + 512,
                                    14 * 256),
                            55 * 256));
        }
    }

    private String obtenerTipoReporte(
            HttpServletRequest request) {

        String tipo =
                obtenerParametro(
                        request,
                        "tipo");

        if (tipo.isBlank()) {

            tipo = "general";
        }

        if (!TIPOS_REPORTE.contains(tipo)) {

            throw new IllegalArgumentException(
                    "Tipo de reporte no válido.");
        }

        return tipo;
    }

    private String formatearEncabezado(
            String texto) {

        if (texto == null ||
                texto.isBlank()) {

            return "";
        }

        String resultado =
                texto.replace("_", " ")
                        .replaceAll(
                                "([a-záéíóúñ])([A-Z])",
                                "$1 $2")
                        .toLowerCase(Locale.ROOT);

        return resultado.substring(0, 1)
                .toUpperCase(Locale.ROOT) +
                resultado.substring(1);
    }

    private String formatearValor(
            Object valor) {

        if (valor == null) {

            return "No determinado";
        }

        if (valor instanceof BigDecimal decimal) {

            return decimal
                    .stripTrailingZeros()
                    .toPlainString();
        }

        if (valor instanceof Boolean booleano) {

            return booleano
                    ? "Sí"
                    : "No";
        }

        if (valor instanceof LocalDateTime fecha) {

            return fecha
                    .withNano(0)
                    .toString()
                    .replace("T", " ");
        }

        return String.valueOf(valor);
    }

    private BigDecimal calcularPorcentaje(
            BigDecimal numerador,
            BigDecimal denominador) {

        if (numerador == null ||
                denominador == null ||
                denominador.signum() == 0) {

            return null;
        }

        return numerador
                .multiply(
                        BigDecimal.valueOf(100))
                .divide(
                        denominador,
                        2,
                        RoundingMode.HALF_UP);
    }

    private BigDecimal valorSeguro(
            BigDecimal valor) {

        return valor == null
                ? BigDecimal.ZERO
                : valor;
    }

    private Periodo obtenerPeriodo(
            HttpServletRequest request) {

        String fechaInicio =
                obtenerParametro(
                        request,
                        "fechaInicio");

        String fechaFin =
                obtenerParametro(
                        request,
                        "fechaFin");

        String tipoPeriodo =
                obtenerParametro(
                        request,
                        "periodo");

        LocalDate hoy =
                LocalDate.now();

        LocalDate inicio;

        LocalDate fin;

        if (!fechaInicio.isBlank() ||
                !fechaFin.isBlank()) {

            if (fechaInicio.isBlank() ||
                    fechaFin.isBlank()) {

                throw new IllegalArgumentException(
                        "Debes indicar ambas fechas.");
            }

            inicio =
                    convertirFecha(fechaInicio);

            fin =
                    convertirFecha(fechaFin);

        } else {

            switch (tipoPeriodo) {

                case "hoy":

                    inicio = hoy;

                    fin = hoy;

                    break;

                case "semana":

                    inicio =
                            hoy.minusDays(
                                    hoy.getDayOfWeek()
                                            .getValue() - 1);

                    fin = hoy;

                    break;

                case "mesAnterior":

                    inicio =
                            hoy.minusMonths(1)
                                    .withDayOfMonth(1);

                    fin =
                            hoy.withDayOfMonth(1)
                                    .minusDays(1);

                    break;

                case "anio":

                    inicio =
                            hoy.withDayOfYear(1);

                    fin = hoy;

                    break;

                case "anioAnterior":

                    inicio =
                            LocalDate.of(
                                    hoy.getYear() - 1,
                                    1,
                                    1);

                    fin =
                            LocalDate.of(
                                    hoy.getYear() - 1,
                                    12,
                                    31);

                    break;

                case "mes":
                case "":

                    inicio =
                            hoy.withDayOfMonth(1);

                    fin = hoy;

                    break;

                default:

                    throw new IllegalArgumentException(
                            "Periodo no válido.");
            }
        }

        if (inicio.isAfter(fin)) {

            throw new IllegalArgumentException(
                    "La fecha inicial no puede ser posterior a la final.");
        }

        if (inicio.getYear() < 1000 ||
                fin.isAfter(hoy)) {

            throw new IllegalArgumentException(
                    "El periodo contiene fechas no válidas.");
        }

        if (inicio.plusYears(5).isBefore(fin)) {

            throw new IllegalArgumentException(
                    "El periodo máximo de consulta es de cinco años.");
        }

        return new Periodo(
                inicio,
                fin);
    }

    private LocalDate convertirFecha(
            String valor) {

        try {

            return LocalDate.parse(valor);

        } catch (DateTimeParseException e) {

            throw new IllegalArgumentException(
                    "Formato de fecha no válido. Utiliza AAAA-MM-DD.");
        }
    }

    private int obtenerAnio(
            HttpServletRequest request) {

        String valor =
                obtenerParametro(
                        request,
                        "anio");

        if (valor.isBlank()) {

            return LocalDate.now()
                    .getYear();
        }

        try {

            int anio =
                    Integer.parseInt(valor);

            if (anio < 1000 ||
                    anio > LocalDate.now().getYear()) {

                throw new IllegalArgumentException(
                        "Año no válido.");
            }

            return anio;

        } catch (NumberFormatException e) {

            throw new IllegalArgumentException(
                    "Año no válido.");
        }
    }

    private int obtenerLimite(
            HttpServletRequest request) {

        String valor =
                obtenerParametro(
                        request,
                        "limite");

        if (valor.isBlank()) {

            return 10;
        }

        try {

            int limite =
                    Integer.parseInt(valor);

            if (limite < 1 ||
                    limite > 1000) {

                throw new IllegalArgumentException(
                        "El límite debe estar entre 1 y 1000.");
            }

            return limite;

        } catch (NumberFormatException e) {

            throw new IllegalArgumentException(
                    "Límite no válido.");
        }
    }

    private Usuario verificarAdministrador(
            HttpServletRequest request,
            HttpServletResponse response)
            throws SQLException, IOException {

        HttpSession sesion =
                request.getSession(false);

        if (sesion == null ||
                sesion.getAttribute("usuario") == null ||
                !(sesion.getAttribute("idUsuario")
                        instanceof Number)) {

            response.sendRedirect(
                    request.getContextPath() +
                    "/login");

            return null;
        }

        if (!"ADMINISTRADOR".equals(
                sesion.getAttribute("rol"))) {

            escribirError(
                    response,
                    HttpServletResponse.SC_FORBIDDEN,
                    "No tienes permisos para consultar reportes.");

            return null;
        }

        int idUsuario =
                ((Number) sesion.getAttribute(
                        "idUsuario")).intValue();

        Usuario usuario =
                usuarioDAO.buscarPorId(idUsuario);

        if (usuario == null ||
                !usuario.isActivo() ||
                usuario.getRol() == null ||
                !"ADMINISTRADOR".equalsIgnoreCase(
                        usuario.getRol().getNombre())) {

            sesion.invalidate();

            escribirError(
                    response,
                    HttpServletResponse.SC_FORBIDDEN,
                    "Tu usuario ya no está autorizado.");

            return null;
        }

        return usuario;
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

        response.setHeader(
                "X-Content-Type-Options",
                "nosniff");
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

    private void escribirError(
            HttpServletResponse response,
            int estado,
            String mensaje)
            throws IOException {

        if (response.isCommitted()) {

            return;
        }

        response.resetBuffer();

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

    @Override
    public String getServletInfo() {

        return "Controlador de reportes administrativos y financieros de Dulce Placer";
    }
}