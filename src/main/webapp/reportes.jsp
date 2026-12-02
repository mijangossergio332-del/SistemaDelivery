<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="seguridad.SesionUtil"%>
<%@page import="seguridad.CsrfFilter"%>
<%@page import="conexion.Conexion"%>
<%@page import="java.sql.Connection"%>
<%@page import="java.sql.PreparedStatement"%>
<%@page import="java.sql.ResultSet"%>
<%@page import="java.time.LocalDate"%>
<%@page import="java.math.BigDecimal"%>
<%@page import="java.math.RoundingMode"%>
<%@page import="java.util.List"%>
<%@page import="java.util.ArrayList"%>
<%@page import="java.util.Map"%>
<%@page import="java.util.LinkedHashMap"%>
<%@taglib prefix="c" uri="jakarta.tags.core"%>
<%@taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@taglib prefix="fmt" uri="jakarta.tags.fmt"%>

<%!
    private BigDecimal consultarImporte(
        Connection cn,
        String sql,
        Object... parametros
    ) throws java.sql.SQLException {

        try (
            PreparedStatement ps =
                cn.prepareStatement(sql)
        ) {

            for (int i = 0; i < parametros.length; i++) {

                ps.setObject(i + 1, parametros[i]);

            }

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    return rs.getBigDecimal(1);

                }

            }

        }

        return null;

    }

    private List<Map<String, Object>> consultarTabla(
        Connection cn,
        String sql,
        Object... parametros
    ) throws java.sql.SQLException {

        List<Map<String, Object>> registros =
            new ArrayList<>();

        try (
            PreparedStatement ps =
                cn.prepareStatement(sql)
        ) {

            for (int i = 0; i < parametros.length; i++) {

                ps.setObject(i + 1, parametros[i]);

            }

            try (ResultSet rs = ps.executeQuery()) {

                java.sql.ResultSetMetaData meta =
                    rs.getMetaData();

                while (rs.next()) {

                    Map<String, Object> fila =
                        new LinkedHashMap<>();

                    for (
                        int i = 1;
                        i <= meta.getColumnCount();
                        i++
                    ) {

                        fila.put(
                            meta.getColumnLabel(i),
                            rs.getObject(i)
                        );

                    }

                    registros.add(fila);

                }

            }

        }

        return registros;

    }

    private BigDecimal calcularPorcentaje(
        BigDecimal numerador,
        BigDecimal denominador
    ) {

        if (
            numerador == null ||
            denominador == null ||
            denominador.signum() == 0
        ) {

            return null;

        }

        return numerador.multiply(
            BigDecimal.valueOf(100)
        ).divide(
            denominador,
            2,
            RoundingMode.HALF_UP
        );

    }
%>

<%
    if (!SesionUtil.estaAutenticado(request)) {

        response.sendRedirect(
            request.getContextPath() + "/login"
        );

        return;

    }

    if (!SesionUtil.esAdministrador(request)) {

        response.sendError(403);

        return;

    }

    response.setHeader(
        "Cache-Control",
        "no-store, no-cache, must-revalidate"
    );

    request.setAttribute(
        "nombrePersonal",
        SesionUtil.obtenerNombreUsuario(request)
    );

    request.setAttribute(
        "tokenFormulario",
        CsrfFilter.obtenerOCrearToken(request)
    );

    LocalDate hoy = LocalDate.now();

    LocalDate fechaInicio =
        hoy.withDayOfMonth(1);

    LocalDate fechaFin = hoy;

    String periodo =
        request.getParameter("periodo");

    periodo = periodo == null
        ? "mes" : periodo.trim();

    List<String> errores =
        new ArrayList<>();

    switch (periodo) {

        case "hoy":

            fechaInicio = hoy;

            break;

        case "semana":

            fechaInicio = hoy.minusDays(6);

            break;

        case "mesAnterior":

            fechaInicio =
                hoy.minusMonths(1).withDayOfMonth(1);

            fechaFin =
                hoy.withDayOfMonth(1).minusDays(1);

            break;

        case "anio":

            fechaInicio =
                hoy.withDayOfYear(1);

            break;

        case "anioAnterior":

            fechaInicio =
                hoy.minusYears(1).withDayOfYear(1);

            fechaFin =
                hoy.withDayOfYear(1).minusDays(1);

            break;

        case "personalizado":

            try {

                fechaInicio = LocalDate.parse(
                    request.getParameter("fechaInicio")
                );

                fechaFin = LocalDate.parse(
                    request.getParameter("fechaFin")
                );

                if (
                    fechaInicio.isAfter(fechaFin) ||
                    fechaFin.isAfter(hoy) ||
                    fechaInicio.isBefore(hoy.minusYears(5))
                ) {

                    throw new IllegalArgumentException();

                }

            } catch (Exception e) {

                fechaInicio =
                    hoy.withDayOfMonth(1);

                fechaFin = hoy;

                periodo = "mes";

                errores.add(
                    "El periodo seleccionado no es válido."
                );

            }

            break;

        default:

            periodo = "mes";

            break;

    }

    java.sql.Date inicioSQL =
        java.sql.Date.valueOf(fechaInicio);

    java.sql.Date finSQL =
        java.sql.Date.valueOf(fechaFin.plusDays(1));

    BigDecimal ventasTotales = null;

    BigDecimal ingresosNetos = null;

    BigDecimal costoVentas = null;

    BigDecimal utilidadBruta = null;

    BigDecimal gastosTotales = null;

    BigDecimal gastosAdministrativos = null;

    BigDecimal gastosVenta = null;

    BigDecimal gastosOperativos = null;

    BigDecimal gastosFinancieros = null;

    BigDecimal resultadoOperativo = null;

    BigDecimal resultadoAntesImpuestos = null;

    BigDecimal margenBruto = null;

    BigDecimal margenResultado = null;

    BigDecimal ticketPromedio = null;

    BigDecimal comprasPeriodo = null;

    BigDecimal comprasPagadas = null;

    BigDecimal gastosPagados = null;

    BigDecimal cobrosVentas = null;

    BigDecimal flujoOperativo = null;

    BigDecimal valorInventario = null;

    BigDecimal cuentasPorPagar = null;

    BigDecimal cuentasVencidas = null;

    BigDecimal cuentasPorCobrar = null;

    BigDecimal totalVentas = null;

    BigDecimal ventasSinCosto = null;

    BigDecimal totalPedidos = null;

    BigDecimal pedidosEntregados = null;

    BigDecimal pedidosCancelados = null;

    BigDecimal ingredientesStockBajo = null;

    BigDecimal ingredientesAgotados = null;

    BigDecimal ingredientesSinCosto = null;

    List<Map<String, Object>> productosVendidos =
        new ArrayList<>();

    List<Map<String, Object>> ventasDiarias =
        new ArrayList<>();

    List<Map<String, Object>> ventasCanal =
        new ArrayList<>();

    List<Map<String, Object>> ventasMetodoPago =
        new ArrayList<>();

    List<Map<String, Object>> gastosCategoria =
        new ArrayList<>();

    List<Map<String, Object>> gastosTipo =
        new ArrayList<>();

    List<Map<String, Object>> rentabilidadProductos =
        new ArrayList<>();

    List<Map<String, Object>> proveedoresPendientes =
        new ArrayList<>();

    List<Map<String, Object>> inventarioCritico =
        new ArrayList<>();

    List<Map<String, Object>> pedidosEstado =
        new ArrayList<>();

    try (Connection cn = Conexion.getConexion()) {

        ventasTotales = consultarImporte(
            cn,
            "SELECT COALESCE(SUM(total), 0) " +
            "FROM ventas " +
            "WHERE estado IN ('Pagado', 'Pendiente') " +
            "AND fecha_venta >= ? AND fecha_venta < ?",
            inicioSQL,
            finSQL
        );

        ingresosNetos = consultarImporte(
            cn,
            "SELECT COALESCE(SUM(total - impuestos), 0) " +
            "FROM ventas " +
            "WHERE estado IN ('Pagado', 'Pendiente') " +
            "AND fecha_venta >= ? AND fecha_venta < ?",
            inicioSQL,
            finSQL
        );

        totalVentas = consultarImporte(
            cn,
            "SELECT COUNT(*) FROM ventas " +
            "WHERE estado IN ('Pagado', 'Pendiente') " +
            "AND fecha_venta >= ? AND fecha_venta < ?",
            inicioSQL,
            finSQL
        );

        ventasSinCosto = consultarImporte(
            cn,
            "SELECT COUNT(*) FROM ventas " +
            "WHERE estado IN ('Pagado', 'Pendiente') " +
            "AND costo_venta IS NULL " +
            "AND fecha_venta >= ? AND fecha_venta < ?",
            inicioSQL,
            finSQL
        );

        if (
            ventasSinCosto != null &&
            ventasSinCosto.signum() == 0
        ) {

            costoVentas = consultarImporte(
                cn,
                "SELECT COALESCE(SUM(costo_venta), 0) " +
                "FROM ventas " +
                "WHERE estado IN ('Pagado', 'Pendiente') " +
                "AND fecha_venta >= ? AND fecha_venta < ?",
                inicioSQL,
                finSQL
            );

        }

        if (
            ingresosNetos != null &&
            costoVentas != null
        ) {

            utilidadBruta =
                ingresosNetos.subtract(costoVentas);

        }

        if (
            ventasTotales != null &&
            totalVentas != null &&
            totalVentas.signum() > 0
        ) {

            ticketPromedio = ventasTotales.divide(
                totalVentas,
                2,
                RoundingMode.HALF_UP
            );

        }

        margenBruto = calcularPorcentaje(
            utilidadBruta,
            ingresosNetos
        );

        cuentasPorCobrar = consultarImporte(
            cn,
            "SELECT COALESCE(SUM(total), 0) " +
            "FROM ventas WHERE estado = 'Pendiente'"
        );

    } catch (Exception e) {

        application.log(
            "Error consultando indicadores de ventas",
            e
        );

        errores.add(
            "No fue posible consultar todos los indicadores de ventas."
        );

    }

    try (Connection cn = Conexion.getConexion()) {

        gastosTotales = consultarImporte(
            cn,
            "SELECT COALESCE(SUM(importe), 0) " +
            "FROM gastos WHERE estado <> 'Cancelado' " +
            "AND fecha_gasto >= ? AND fecha_gasto < ?",
            inicioSQL,
            finSQL
        );

        String sqlClasificacion =
            "SELECT COALESCE(SUM(importe), 0) " +
            "FROM gastos " +
            "WHERE estado <> 'Cancelado' " +
            "AND clasificacion = ? " +
            "AND fecha_gasto >= ? AND fecha_gasto < ?";

        gastosAdministrativos = consultarImporte(
            cn,
            sqlClasificacion,
            "Administrativo",
            inicioSQL,
            finSQL
        );

        gastosVenta = consultarImporte(
            cn,
            sqlClasificacion,
            "Venta",
            inicioSQL,
            finSQL
        );

        gastosOperativos = consultarImporte(
            cn,
            sqlClasificacion,
            "Operativo",
            inicioSQL,
            finSQL
        );

        gastosFinancieros = consultarImporte(
            cn,
            sqlClasificacion,
            "Financiero",
            inicioSQL,
            finSQL
        );

        if (
            utilidadBruta != null &&
            gastosAdministrativos != null &&
            gastosVenta != null &&
            gastosOperativos != null
        ) {

            resultadoOperativo = utilidadBruta
                .subtract(gastosAdministrativos)
                .subtract(gastosVenta)
                .subtract(gastosOperativos);

        }

        if (
            resultadoOperativo != null &&
            gastosFinancieros != null
        ) {

            resultadoAntesImpuestos =
                resultadoOperativo.subtract(
                    gastosFinancieros
                );

        }

        margenResultado = calcularPorcentaje(
            resultadoAntesImpuestos,
            ingresosNetos
        );

        gastosCategoria = consultarTabla(
            cn,
            "SELECT categoria AS nombre, " +
            "SUM(importe) AS total, " +
            "COUNT(*) AS cantidad " +
            "FROM gastos WHERE estado <> 'Cancelado' " +
            "AND fecha_gasto >= ? AND fecha_gasto < ? " +
            "GROUP BY categoria ORDER BY total DESC",
            inicioSQL,
            finSQL
        );

        gastosTipo = consultarTabla(
            cn,
            "SELECT tipo AS nombre, " +
            "SUM(importe) AS total " +
            "FROM gastos WHERE estado <> 'Cancelado' " +
            "AND fecha_gasto >= ? AND fecha_gasto < ? " +
            "GROUP BY tipo ORDER BY total DESC",
            inicioSQL,
            finSQL
        );

    } catch (Exception e) {

        application.log(
            "Error consultando indicadores de gastos",
            e
        );

        errores.add(
            "No fue posible consultar todos los indicadores de gastos."
        );

    }

    try (Connection cn = Conexion.getConexion()) {

        comprasPeriodo = consultarImporte(
            cn,
            "SELECT COALESCE(SUM(total), 0) " +
            "FROM compras WHERE estado <> 'Cancelada' " +
            "AND fecha_compra >= ? AND fecha_compra < ?",
            inicioSQL,
            finSQL
        );

        cobrosVentas = consultarImporte(
            cn,
            "SELECT COALESCE(SUM(total), 0) " +
            "FROM ventas WHERE estado = 'Pagado' " +
            "AND fecha_pago >= ? AND fecha_pago < ?",
            inicioSQL,
            finSQL
        );

        comprasPagadas = consultarImporte(
            cn,
            "SELECT COALESCE(SUM(total), 0) " +
            "FROM compras WHERE estado_pago = 'Pagado' " +
            "AND estado <> 'Cancelada' " +
            "AND fecha_pago >= ? AND fecha_pago < ?",
            inicioSQL,
            finSQL
        );

        gastosPagados = consultarImporte(
            cn,
            "SELECT COALESCE(SUM(importe), 0) " +
            "FROM gastos WHERE estado = 'Pagado' " +
            "AND fecha_pago >= ? AND fecha_pago < ?",
            inicioSQL,
            finSQL
        );

        if (
            cobrosVentas != null &&
            comprasPagadas != null &&
            gastosPagados != null
        ) {

            flujoOperativo = cobrosVentas
                .subtract(comprasPagadas)
                .subtract(gastosPagados);

        }

        cuentasPorPagar = consultarImporte(
            cn,
            "SELECT COALESCE(SUM(total), 0) " +
            "FROM compras WHERE estado <> 'Cancelada' " +
            "AND estado_pago = 'Pendiente'"
        );

        cuentasVencidas = consultarImporte(
            cn,
            "SELECT COALESCE(SUM(total), 0) " +
            "FROM compras WHERE estado <> 'Cancelada' " +
            "AND estado_pago = 'Pendiente' " +
            "AND fecha_vencimiento < ?",
            java.sql.Date.valueOf(hoy)
        );

        proveedoresPendientes = consultarTabla(
            cn,
            "SELECT p.nombre AS proveedor, " +
            "COUNT(*) AS compras, " +
            "SUM(c.total) AS saldo, " +
            "SUM(CASE WHEN c.fecha_vencimiento < ? " +
            "THEN c.total ELSE 0 END) AS vencido " +
            "FROM compras c INNER JOIN proveedores p " +
            "ON p.id_proveedor = c.id_proveedor " +
            "WHERE c.estado <> 'Cancelada' " +
            "AND c.estado_pago = 'Pendiente' " +
            "GROUP BY p.id_proveedor, p.nombre " +
            "ORDER BY saldo DESC",
            java.sql.Date.valueOf(hoy)
        );

    } catch (Exception e) {

        application.log(
            "Error consultando flujo y compras",
            e
        );

        errores.add(
            "No fue posible consultar todos los indicadores de efectivo y compras."
        );

    }

    try (Connection cn = Conexion.getConexion()) {

        ingredientesSinCosto = consultarImporte(
            cn,
            "SELECT COUNT(*) FROM ingredientes " +
            "WHERE existencia > 0 " +
            "AND costo_unitario IS NULL"
        );

        if (
            ingredientesSinCosto != null &&
            ingredientesSinCosto.signum() == 0
        ) {

            valorInventario = consultarImporte(
                cn,
                "SELECT COALESCE(" +
                "SUM(existencia * costo_unitario), 0) " +
                "FROM ingredientes"
            );

        }

        ingredientesStockBajo = consultarImporte(
            cn,
            "SELECT COUNT(*) FROM ingredientes " +
            "WHERE activo = 1 AND existencia > 0 " +
            "AND existencia <= stock_minimo"
        );

        ingredientesAgotados = consultarImporte(
            cn,
            "SELECT COUNT(*) FROM ingredientes " +
            "WHERE activo = 1 AND existencia <= 0"
        );

        inventarioCritico = consultarTabla(
            cn,
            "SELECT codigo, nombre, unidad, existencia, " +
            "stock_minimo AS stockMinimo, " +
            "CASE WHEN existencia <= 0 THEN 'Agotado' " +
            "ELSE 'Stock bajo' END AS estado " +
            "FROM ingredientes WHERE activo = 1 " +
            "AND existencia <= stock_minimo " +
            "ORDER BY existencia ASC, nombre ASC"
        );

    } catch (Exception e) {

        application.log(
            "Error consultando inventario",
            e
        );

        errores.add(
            "No fue posible consultar los indicadores de inventario."
        );

    }

    try (Connection cn = Conexion.getConexion()) {

        productosVendidos = consultarTabla(
            cn,
            "SELECT p.nombre AS producto, " +
            "SUM(d.cantidad) AS cantidad, " +
            "SUM(d.importe) AS importe " +
            "FROM detalle_ventas d " +
            "INNER JOIN ventas v " +
            "ON v.id_venta = d.id_venta " +
            "INNER JOIN productos p " +
            "ON p.id_producto = d.id_producto " +
            "WHERE v.estado IN ('Pagado', 'Pendiente') " +
            "AND v.fecha_venta >= ? AND v.fecha_venta < ? " +
            "GROUP BY p.id_producto, p.nombre " +
            "ORDER BY cantidad DESC LIMIT 10",
            inicioSQL,
            finSQL
        );

        ventasDiarias = consultarTabla(
            cn,
            "SELECT DATE(fecha_venta) AS fecha, " +
            "COUNT(*) AS cantidad, " +
            "SUM(total) AS total " +
            "FROM ventas " +
            "WHERE estado IN ('Pagado', 'Pendiente') " +
            "AND fecha_venta >= ? AND fecha_venta < ? " +
            "GROUP BY DATE(fecha_venta) " +
            "ORDER BY fecha DESC LIMIT 31",
            inicioSQL,
            finSQL
        );

        ventasCanal = consultarTabla(
            cn,
            "SELECT canal AS nombre, " +
            "COUNT(*) AS cantidad, SUM(total) AS total " +
            "FROM ventas " +
            "WHERE estado IN ('Pagado', 'Pendiente') " +
            "AND fecha_venta >= ? AND fecha_venta < ? " +
            "GROUP BY canal ORDER BY total DESC",
            inicioSQL,
            finSQL
        );

        ventasMetodoPago = consultarTabla(
            cn,
            "SELECT metodo_pago AS nombre, " +
            "COUNT(*) AS cantidad, SUM(total) AS total " +
            "FROM ventas WHERE estado = 'Pagado' " +
            "AND fecha_pago >= ? AND fecha_pago < ? " +
            "GROUP BY metodo_pago ORDER BY total DESC",
            inicioSQL,
            finSQL
        );

        rentabilidadProductos = consultarTabla(
            cn,
            "SELECT p.codigo, p.nombre AS producto, " +
            "p.precio, p.costo, " +
            "CASE WHEN p.costo IS NOT NULL " +
            "THEN p.precio - p.costo " +
            "ELSE NULL END AS utilidad, " +
            "CASE WHEN p.costo IS NOT NULL AND p.precio > 0 " +
            "THEN ROUND(((p.precio - p.costo) / p.precio) * 100, 2) " +
            "ELSE NULL END AS margen, p.estado " +
            "FROM productos p " +
            "WHERE p.estado <> 'Inactivo' " +
            "ORDER BY margen DESC, producto ASC"
        );

    } catch (Exception e) {

        application.log(
            "Error consultando análisis comerciales",
            e
        );

        errores.add(
            "No fue posible consultar todos los análisis comerciales."
        );

    }

    try (Connection cn = Conexion.getConexion()) {

        totalPedidos = consultarImporte(
            cn,
            "SELECT COUNT(*) FROM pedidos " +
            "WHERE fecha_pedido >= ? AND fecha_pedido < ?",
            inicioSQL,
            finSQL
        );

        pedidosEntregados = consultarImporte(
            cn,
            "SELECT COUNT(*) FROM pedidos " +
            "WHERE estado = 'Entregado' " +
            "AND fecha_pedido >= ? AND fecha_pedido < ?",
            inicioSQL,
            finSQL
        );

        pedidosCancelados = consultarImporte(
            cn,
            "SELECT COUNT(*) FROM pedidos " +
            "WHERE estado = 'Cancelado' " +
            "AND fecha_pedido >= ? AND fecha_pedido < ?",
            inicioSQL,
            finSQL
        );

        pedidosEstado = consultarTabla(
            cn,
            "SELECT estado AS nombre, " +
            "COUNT(*) AS cantidad " +
            "FROM pedidos " +
            "WHERE fecha_pedido >= ? AND fecha_pedido < ? " +
            "GROUP BY estado ORDER BY cantidad DESC",
            inicioSQL,
            finSQL
        );

    } catch (Exception e) {

        application.log(
            "Error consultando indicadores de pedidos",
            e
        );

        errores.add(
            "No fue posible consultar los indicadores de pedidos."
        );

    }

    Map<String, Object> indicadores =
        new LinkedHashMap<>();

    indicadores.put("ventasTotales", ventasTotales);

    indicadores.put("ingresosNetos", ingresosNetos);

    indicadores.put("costoVentas", costoVentas);

    indicadores.put("utilidadBruta", utilidadBruta);

    indicadores.put("gastosTotales", gastosTotales);

    indicadores.put(
        "gastosAdministrativos",
        gastosAdministrativos
    );

    indicadores.put("gastosVenta", gastosVenta);

    indicadores.put("gastosOperativos", gastosOperativos);

    indicadores.put("gastosFinancieros", gastosFinancieros);

    indicadores.put("resultadoOperativo", resultadoOperativo);

    indicadores.put(
        "resultadoAntesImpuestos",
        resultadoAntesImpuestos
    );

    indicadores.put("margenBruto", margenBruto);

    indicadores.put("margenResultado", margenResultado);

    indicadores.put("ticketPromedio", ticketPromedio);

    indicadores.put("comprasPeriodo", comprasPeriodo);

    indicadores.put("comprasPagadas", comprasPagadas);

    indicadores.put("gastosPagados", gastosPagados);

    indicadores.put("cobrosVentas", cobrosVentas);

    indicadores.put("flujoOperativo", flujoOperativo);

    indicadores.put("valorInventario", valorInventario);

    indicadores.put("cuentasPorPagar", cuentasPorPagar);

    indicadores.put("cuentasVencidas", cuentasVencidas);

    indicadores.put("cuentasPorCobrar", cuentasPorCobrar);

    indicadores.put("totalVentas", totalVentas);

    indicadores.put("ventasSinCosto", ventasSinCosto);

    indicadores.put("totalPedidos", totalPedidos);

    indicadores.put("pedidosEntregados", pedidosEntregados);

    indicadores.put("pedidosCancelados", pedidosCancelados);

    indicadores.put(
        "ingredientesStockBajo",
        ingredientesStockBajo
    );

    indicadores.put(
        "ingredientesAgotados",
        ingredientesAgotados
    );

    indicadores.put(
        "ingredientesSinCosto",
        ingredientesSinCosto
    );

    request.setAttribute("indicadores", indicadores);

    request.setAttribute("productosVendidos", productosVendidos);

    request.setAttribute("ventasDiarias", ventasDiarias);

    request.setAttribute("ventasCanal", ventasCanal);

    request.setAttribute("ventasMetodoPago", ventasMetodoPago);

    request.setAttribute("gastosCategoria", gastosCategoria);

    request.setAttribute("gastosTipo", gastosTipo);

    request.setAttribute(
        "rentabilidadProductos",
        rentabilidadProductos
    );

    request.setAttribute(
        "proveedoresPendientes",
        proveedoresPendientes
    );

    request.setAttribute(
        "inventarioCritico",
        inventarioCritico
    );

    request.setAttribute("pedidosEstado", pedidosEstado);

    request.setAttribute("erroresReportes", errores);

    request.setAttribute("periodoSeleccionado", periodo);

    request.setAttribute("fechaInicio", fechaInicio.toString());

    request.setAttribute("fechaFin", fechaFin.toString());

    request.setAttribute("fechaActual", hoy.toString());
%>

<!DOCTYPE html>
<html lang="es">

<head>

    <meta charset="UTF-8">

    <meta name="viewport"
          content="width=device-width, initial-scale=1.0">

    <meta name="robots"
          content="noindex, nofollow">

    <title>Reportes financieros | Dulce Placer</title>

    <link rel="stylesheet"
          href="${pageContext.request.contextPath}/estilos.css?v=5">

</head>

<body class="admin-page reportes-page">

    <fmt:setLocale value="es_MX"/>

    <div class="admin-layout">

        <aside class="admin-sidebar">

            <div class="sidebar-brand">

                <div class="sidebar-brand-icon">
                    🧁
                </div>

                <h1>Dulce Placer</h1>

                <p>Sistema de gestión empresarial</p>

            </div>

            <nav class="sidebar-menu">

                <div class="menu-label">General</div>

                <a href="${pageContext.request.contextPath}/administrador.jsp">
                    🏠 Panel principal
                </a>

                <div class="menu-label">Operaciones</div>

                <a href="${pageContext.request.contextPath}/pedidos?accion=administrar">
                    📋 Pedidos
                </a>

                <a href="${pageContext.request.contextPath}/pedidos?accion=activos">
                    👨‍🍳 Preparación
                </a>

                <a href="${pageContext.request.contextPath}/productos?accion=administrar">
                    🧁 Productos
                </a>

                <a href="${pageContext.request.contextPath}/inventario?accion=administrar">
                    📦 Inventario
                </a>

                <a href="${pageContext.request.contextPath}/ventas?accion=administrar">
                    💵 Ventas
                </a>

                <div class="menu-label">Administración</div>

                <a href="${pageContext.request.contextPath}/gastos?accion=administrar">
                    💳 Gastos
                </a>

                <a href="${pageContext.request.contextPath}/compras?accion=administrar">
                    🛒 Compras
                </a>

                <a href="${pageContext.request.contextPath}/proveedores?accion=administrar">
                    🚚 Proveedores
                </a>

                <a class="activo"
                   href="${pageContext.request.contextPath}/reportes?accion=administrar">
                    📊 Reportes
                </a>

                <a href="${pageContext.request.contextPath}/usuarios?accion=administrar">
                    👥 Usuarios
                </a>

                <div class="menu-label">Sistema</div>

                <a href="${pageContext.request.contextPath}/index.html">
                    🌐 Ver tienda
                </a>

            </nav>

            <div class="sidebar-bottom">

                <div class="sidebar-user">

                    <strong>

                        <c:out value="${nombrePersonal}"/>

                    </strong>

                    <span>Administrador</span>

                </div>

                <form method="POST"
                      action="${pageContext.request.contextPath}/cerrar-sesion">

                    <input type="hidden"
                           name="_csrf"
                           value="${fn:escapeXml(tokenFormulario)}">

                    <button type="submit"
                            class="logout-button">

                        Cerrar sesión

                    </button>

                </form>

            </div>

        </aside>

        <main class="admin-main">

            <header class="admin-header">

                <div>

                    <h2>Reportes y análisis financiero</h2>

                    <p>

                        Información para la toma de decisiones

                    </p>

                </div>

                <span class="admin-role">

                    Administrador

                </span>

            </header>

            <div class="admin-content">

                <section class="welcome-panel">

                    <div>

                        <h2>Inteligencia empresarial</h2>

                        <p>

                            Analiza el desempeño económico de Dulce Placer,
                            identifica oportunidades de mejora y consulta
                            los resultados de las operaciones registradas.

                        </p>

                    </div>

                    <div class="welcome-icon">📊</div>

                </section>

                <c:if test="${not empty erroresReportes}">

                    <div class="dashboard-alert" role="alert">

                        <strong>

                            Información parcialmente disponible

                        </strong>

                        <ul>

                            <c:forEach var="error"
                                       items="${erroresReportes}">

                                <li>

                                    <c:out value="${error}"/>

                                </li>

                            </c:forEach>

                        </ul>

                    </div>

                </c:if>

                <section class="dashboard-panel">

                    <div class="panel-heading">

                        <h3>Periodo de análisis</h3>

                    </div>

                    <form method="GET"
                          action="${pageContext.request.contextPath}/reportes">

                        <input type="hidden"
                               name="accion"
                               value="administrar">

                        <div class="form-grid">

                            <div class="campo-formulario">

                                <label for="periodo">Periodo</label>

                                <select name="periodo"
                                        id="periodo">

                                    <option value="hoy"
                                        ${periodoSeleccionado eq 'hoy' ? 'selected' : ''}>
                                        Hoy
                                    </option>

                                    <option value="semana"
                                        ${periodoSeleccionado eq 'semana' ? 'selected' : ''}>
                                        Últimos 7 días
                                    </option>

                                    <option value="mes"
                                        ${periodoSeleccionado eq 'mes' ? 'selected' : ''}>
                                        Mes actual
                                    </option>

                                    <option value="mesAnterior"
                                        ${periodoSeleccionado eq 'mesAnterior' ? 'selected' : ''}>
                                        Mes anterior
                                    </option>

                                    <option value="anio"
                                        ${periodoSeleccionado eq 'anio' ? 'selected' : ''}>
                                        Año actual
                                    </option>

                                    <option value="anioAnterior"
                                        ${periodoSeleccionado eq 'anioAnterior' ? 'selected' : ''}>
                                        Año anterior
                                    </option>

                                    <option value="personalizado"
                                        ${periodoSeleccionado eq 'personalizado' ? 'selected' : ''}>
                                        Personalizado
                                    </option>

                                </select>

                            </div>

                            <div class="campo-formulario">

                                <label for="fechaInicio">

                                    Fecha inicial

                                </label>

                                <input type="date"
                                       name="fechaInicio"
                                       id="fechaInicio"
                                       value="${fechaInicio}"
                                       max="${fechaActual}">

                            </div>

                            <div class="campo-formulario">

                                <label for="fechaFin">

                                    Fecha final

                                </label>

                                <input type="date"
                                       name="fechaFin"
                                       id="fechaFin"
                                       value="${fechaFin}"
                                       max="${fechaActual}">

                            </div>

                        </div>

                        <div class="acciones-filtros">

                            <button type="submit"
                                    class="btn btn-primario">

                                Generar análisis

                            </button>

                            <a class="btn btn-secundario"
                               href="${pageContext.request.contextPath}/reportes?accion=administrar">

                                Restablecer

                            </a>

                        </div>

                    </form>

                    <p>

                        Periodo consultado:

                        <strong>

                            <c:out value="${fechaInicio}"/>

                            al

                            <c:out value="${fechaFin}"/>

                        </strong>

                    </p>

                </section>

                <div class="section-heading">

                    <h3>Indicadores financieros principales</h3>

                </div>

                <section class="metrics-grid">

                    <c:forEach var="clave"
                               items="${fn:split('ventasTotales,ingresosNetos,costoVentas,utilidadBruta,gastosTotales,resultadoAntesImpuestos,flujoOperativo,ticketPromedio', ',')}">

                        <article class="metric-card">

                            <div class="metric-icon">

                                <c:choose>

                                    <c:when test="${clave eq 'ventasTotales'}">💵</c:when>

                                    <c:when test="${clave eq 'ingresosNetos'}">📈</c:when>

                                    <c:when test="${clave eq 'costoVentas'}">📦</c:when>

                                    <c:when test="${clave eq 'utilidadBruta'}">💰</c:when>

                                    <c:when test="${clave eq 'gastosTotales'}">💳</c:when>

                                    <c:when test="${clave eq 'resultadoAntesImpuestos'}">📊</c:when>

                                    <c:when test="${clave eq 'flujoOperativo'}">💸</c:when>

                                    <c:otherwise>🧾</c:otherwise>

                                </c:choose>

                            </div>

                            <div class="metric-label">

                                <c:choose>

                                    <c:when test="${clave eq 'ventasTotales'}">

                                        Ventas totales

                                    </c:when>

                                    <c:when test="${clave eq 'ingresosNetos'}">

                                        Ingresos sin impuestos

                                    </c:when>

                                    <c:when test="${clave eq 'costoVentas'}">

                                        Costo de ventas

                                    </c:when>

                                    <c:when test="${clave eq 'utilidadBruta'}">

                                        Utilidad bruta

                                    </c:when>

                                    <c:when test="${clave eq 'gastosTotales'}">

                                        Gastos del periodo

                                    </c:when>

                                    <c:when test="${clave eq 'resultadoAntesImpuestos'}">

                                        Resultado antes de impuestos

                                    </c:when>

                                    <c:when test="${clave eq 'flujoOperativo'}">

                                        Flujo operativo estimado

                                    </c:when>

                                    <c:otherwise>

                                        Ticket promedio

                                    </c:otherwise>

                                </c:choose>

                            </div>

                            <strong class="metric-value
                                ${indicadores[clave] lt 0 ? 'valor-negativo' : ''}">

                                <c:choose>

                                    <c:when test="${indicadores[clave] ne null}">

                                        <fmt:formatNumber
                                            value="${indicadores[clave]}"
                                            type="currency"
                                            currencyCode="MXN"/>

                                    </c:when>

                                    <c:otherwise>

                                        No disponible

                                    </c:otherwise>

                                </c:choose>

                            </strong>

                        </article>

                    </c:forEach>

                </section>

                <section class="metrics-grid">

                    <article class="metric-card">

                        <div class="metric-icon green">%</div>

                        <div class="metric-label">

                            Margen bruto

                        </div>

                        <strong class="metric-value">

                            <c:choose>

                                <c:when test="${indicadores.margenBruto ne null}">

                                    <fmt:formatNumber
                                        value="${indicadores.margenBruto}"
                                        maxFractionDigits="2"/>%

                                </c:when>

                                <c:otherwise>—</c:otherwise>

                            </c:choose>

                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">%</div>

                        <div class="metric-label">

                            Margen antes de impuestos

                        </div>

                        <strong class="metric-value">

                            <c:choose>

                                <c:when test="${indicadores.margenResultado ne null}">

                                    <fmt:formatNumber
                                        value="${indicadores.margenResultado}"
                                        maxFractionDigits="2"/>%

                                </c:when>

                                <c:otherwise>—</c:otherwise>

                            </c:choose>

                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">🧾</div>

                        <div class="metric-label">

                            Ventas registradas

                        </div>

                        <strong class="metric-value">

                            <c:out value="${indicadores.totalVentas}"
                                   default="—"/>

                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">📋</div>

                        <div class="metric-label">

                            Pedidos registrados

                        </div>

                        <strong class="metric-value">

                            <c:out value="${indicadores.totalPedidos}"
                                   default="—"/>

                        </strong>

                    </article>

                </section>

                <c:if test="${indicadores.ventasSinCosto gt 0}">

                    <div class="dashboard-alert">

                        <strong>

                            Información de costos incompleta

                        </strong>

                        <p>

                            Existen

                            <c:out value="${indicadores.ventasSinCosto}"/>

                            ventas sin costo registrado.

                            No se calculará la utilidad del periodo
                            hasta contar con información suficiente.

                        </p>

                    </div>

                </c:if>

                <nav class="reportes-navegacion">

                    <a class="btn btn-secundario"
                       href="#estado-resultados">

                        Estado de resultados

                    </a>

                    <a class="btn btn-secundario"
                       href="#flujo-efectivo">

                        Flujo de efectivo

                    </a>

                    <a class="btn btn-secundario"
                       href="#analisis-ventas">

                        Ventas

                    </a>

                    <a class="btn btn-secundario"
                       href="#analisis-gastos">

                        Gastos

                    </a>

                    <a class="btn btn-secundario"
                       href="#rentabilidad">

                        Rentabilidad

                    </a>

                    <a class="btn btn-secundario"
                       href="#reporte-inventario">

                        Inventario

                    </a>

                    <a class="btn btn-secundario"
                       href="#cuentas-pagar">

                        Cuentas por pagar

                    </a>

                    <a class="btn btn-secundario"
                       href="#exportar-reportes">

                        Exportar

                    </a>

                </nav>

                <section class="dashboard-panel"
                         id="estado-resultados">

                    <div class="panel-heading">

                        <h3>Estado de resultados administrativo</h3>

                        <span>MXN</span>

                    </div>

                    <div class="estado-financiero-encabezado">

                        <h2>Dulce Placer</h2>

                        <h3>Estado de resultados</h3>

                        <p>

                            Del ${fechaInicio} al ${fechaFin}

                        </p>

                        <small>

                            Cifras expresadas en pesos mexicanos

                        </small>

                    </div>

                    <div class="table-container">

                        <table class="dashboard-table estado-resultados">

                            <thead>

                                <tr>

                                    <th>Concepto</th>

                                    <th>Importe</th>

                                    <th>Análisis vertical</th>

                                </tr>

                            </thead>

                            <tbody>

                                <c:forEach var="clave"
                                    items="${fn:split('ingresosNetos,costoVentas,utilidadBruta,gastosAdministrativos,gastosVenta,gastosOperativos,resultadoOperativo,gastosFinancieros,resultadoAntesImpuestos', ',')}">

                                    <tr class="${clave eq 'utilidadBruta'
                                        or clave eq 'resultadoOperativo'
                                        or clave eq 'resultadoAntesImpuestos'
                                        ? 'fila-resultado' : ''}">

                                        <td>

                                            <c:choose>

                                                <c:when test="${clave eq 'ingresosNetos'}">

                                                    Ingresos netos de impuestos

                                                </c:when>

                                                <c:when test="${clave eq 'costoVentas'}">

                                                    (-) Costo de ventas

                                                </c:when>

                                                <c:when test="${clave eq 'utilidadBruta'}">

                                                    (=) Utilidad bruta

                                                </c:when>

                                                <c:when test="${clave eq 'gastosAdministrativos'}">

                                                    (-) Gastos administrativos

                                                </c:when>

                                                <c:when test="${clave eq 'gastosVenta'}">

                                                    (-) Gastos de venta

                                                </c:when>

                                                <c:when test="${clave eq 'gastosOperativos'}">

                                                    (-) Otros gastos operativos

                                                </c:when>

                                                <c:when test="${clave eq 'resultadoOperativo'}">

                                                    (=) Resultado operativo

                                                </c:when>

                                                <c:when test="${clave eq 'gastosFinancieros'}">

                                                    (-) Gastos financieros

                                                </c:when>

                                                <c:otherwise>

                                                    (=) Resultado antes de impuestos

                                                </c:otherwise>

                                            </c:choose>

                                        </td>

                                        <td class="${indicadores[clave] lt 0
                                            ? 'valor-negativo' : ''}">

                                            <c:choose>

                                                <c:when test="${indicadores[clave] ne null}">

                                                    <fmt:formatNumber
                                                        value="${indicadores[clave]}"
                                                        type="currency"
                                                        currencyCode="MXN"/>

                                                </c:when>

                                                <c:otherwise>—</c:otherwise>

                                            </c:choose>

                                        </td>

                                        <td>

                                            <c:choose>

                                                <c:when test="${indicadores[clave] ne null
                                                    and indicadores.ingresosNetos ne null
                                                    and indicadores.ingresosNetos ne 0}">

                                                    <fmt:formatNumber
                                                        value="${indicadores[clave] * 100 / indicadores.ingresosNetos}"
                                                        maxFractionDigits="2"/>%

                                                </c:when>

                                                <c:otherwise>—</c:otherwise>

                                            </c:choose>

                                        </td>

                                    </tr>

                                </c:forEach>

                            </tbody>

                        </table>

                    </div>

                    <div class="pedido-aviso">

                        Este reporte es de carácter administrativo.
                        No incluye una determinación completa del ISR,
                        PTU, depreciaciones ni ajustes contables de cierre.

                        Los ingresos y gastos se reconocen según
                        las operaciones disponibles en el sistema.

                    </div>

                </section>

                <section class="dashboard-panel"
                         id="flujo-efectivo">

                    <div class="panel-heading">

                        <h3>Flujo de efectivo operativo estimado</h3>

                    </div>

                    <div class="table-container">

                        <table class="dashboard-table">

                            <thead>

                                <tr>

                                    <th>Concepto</th>

                                    <th>Importe</th>

                                </tr>

                            </thead>

                            <tbody>

                                <c:forEach var="clave"
                                    items="${fn:split('cobrosVentas,comprasPagadas,gastosPagados,flujoOperativo', ',')}">

                                    <tr class="${clave eq 'flujoOperativo'
                                        ? 'fila-resultado' : ''}">

                                        <td>

                                            <c:choose>

                                                <c:when test="${clave eq 'cobrosVentas'}">

                                                    (+) Cobros por ventas

                                                </c:when>

                                                <c:when test="${clave eq 'comprasPagadas'}">

                                                    (-) Pagos de compras

                                                </c:when>

                                                <c:when test="${clave eq 'gastosPagados'}">

                                                    (-) Gastos pagados

                                                </c:when>

                                                <c:otherwise>

                                                    (=) Flujo operativo estimado

                                                </c:otherwise>

                                            </c:choose>

                                        </td>

                                        <td class="${indicadores[clave] lt 0
                                            ? 'valor-negativo' : ''}">

                                            <c:choose>

                                                <c:when test="${indicadores[clave] ne null}">

                                                    <fmt:formatNumber
                                                        value="${indicadores[clave]}"
                                                        type="currency"
                                                        currencyCode="MXN"/>

                                                </c:when>

                                                <c:otherwise>—</c:otherwise>

                                            </c:choose>

                                        </td>

                                    </tr>

                                </c:forEach>

                            </tbody>

                        </table>

                    </div>

                    <div class="pedido-aviso">

                        El flujo se calcula mediante las fechas de pago.

                        No representa el saldo bancario ni incluye
                        todos los movimientos de financiamiento,
                        inversión, aportaciones, retiros o reembolsos.

                    </div>

                </section>

                <section class="dashboard-panel"
                         id="analisis-ventas">

                    <div class="panel-heading">

                        <h3>Análisis de ventas</h3>

                        <a class="btn btn-secundario"
                           href="${pageContext.request.contextPath}/ventas?accion=administrar">

                            Ver ventas

                        </a>

                    </div>

                    <h4>Productos más vendidos</h4>

                    <c:choose>

                        <c:when test="${empty productosVendidos}">

                            <div class="empty-state">

                                No hay ventas disponibles para el periodo.

                            </div>

                        </c:when>

                        <c:otherwise>

                            <div class="table-container">

                                <table class="dashboard-table">

                                    <thead>

                                        <tr>

                                            <th>Posición</th>

                                            <th>Producto</th>

                                            <th>Unidades vendidas</th>

                                            <th>Importe de partidas</th>

                                        </tr>

                                    </thead>

                                    <tbody>

                                        <c:forEach var="producto"
                                                   items="${productosVendidos}"
                                                   varStatus="posicion">

                                            <tr>

                                                <td>${posicion.count}</td>

                                                <td>

                                                    <c:out value="${producto.producto}"/>

                                                </td>

                                                <td>

                                                    <fmt:formatNumber
                                                        value="${producto.cantidad}"/>

                                                </td>

                                                <td>

                                                    <fmt:formatNumber
                                                        value="${producto.importe}"
                                                        type="currency"
                                                        currencyCode="MXN"/>

                                                </td>

                                            </tr>

                                        </c:forEach>

                                    </tbody>

                                </table>

                            </div>

                        </c:otherwise>

                    </c:choose>

                    <div class="reportes-grid">

                        <article class="reporte-card">

                            <h4>Ventas por canal</h4>

                            <c:forEach var="canal"
                                       items="${ventasCanal}">

                                <div class="reporte-fila">

                                    <span>

                                        <c:out value="${canal.nombre}"/>

                                    </span>

                                    <strong>

                                        <fmt:formatNumber
                                            value="${canal.total}"
                                            type="currency"
                                            currencyCode="MXN"/>

                                    </strong>

                                </div>

                                <c:if test="${indicadores.ventasTotales gt 0}">

                                    <progress
                                        class="barra-reporte"
                                        max="100"
                                        value="${canal.total * 100 / indicadores.ventasTotales}">

                                    </progress>

                                    <small>

                                        <fmt:formatNumber
                                            value="${canal.total * 100 / indicadores.ventasTotales}"
                                            maxFractionDigits="2"/>%

                                    </small>

                                </c:if>

                            </c:forEach>

                            <c:if test="${empty ventasCanal}">

                                <p>Sin información disponible.</p>

                            </c:if>

                        </article>

                        <article class="reporte-card">

                            <h4>Cobros por método de pago</h4>

                            <c:forEach var="metodo"
                                       items="${ventasMetodoPago}">

                                <div class="reporte-fila">

                                    <span>

                                        <c:out value="${metodo.nombre}"
                                               default="Sin especificar"/>

                                    </span>

                                    <strong>

                                        <fmt:formatNumber
                                            value="${metodo.total}"
                                            type="currency"
                                            currencyCode="MXN"/>

                                    </strong>

                                </div>

                                <c:if test="${indicadores.cobrosVentas gt 0}">

                                    <progress
                                        class="barra-reporte"
                                        max="100"
                                        value="${metodo.total * 100 / indicadores.cobrosVentas}">

                                    </progress>

                                </c:if>

                            </c:forEach>

                            <c:if test="${empty ventasMetodoPago}">

                                <p>Sin información disponible.</p>

                            </c:if>

                        </article>

                    </div>

                    <h4>Comportamiento diario de ventas</h4>

                    <div class="table-container">

                        <table class="dashboard-table">

                            <thead>

                                <tr>

                                    <th>Fecha</th>

                                    <th>Operaciones</th>

                                    <th>Ventas</th>

                                    <th>Participación del periodo</th>

                                </tr>

                            </thead>

                            <tbody>

                                <c:forEach var="dia"
                                           items="${ventasDiarias}">

                                    <tr>

                                        <td>

                                            <c:out value="${dia.fecha}"/>

                                        </td>

                                        <td>

                                            <c:out value="${dia.cantidad}"/>

                                        </td>

                                        <td>

                                            <fmt:formatNumber
                                                value="${dia.total}"
                                                type="currency"
                                                currencyCode="MXN"/>

                                        </td>

                                        <td>

                                            <c:if test="${indicadores.ventasTotales gt 0}">

                                                <progress
                                                    class="barra-reporte"
                                                    max="100"
                                                    value="${dia.total * 100 / indicadores.ventasTotales}">

                                                </progress>

                                                <fmt:formatNumber
                                                    value="${dia.total * 100 / indicadores.ventasTotales}"
                                                    maxFractionDigits="2"/>%

                                            </c:if>

                                        </td>

                                    </tr>

                                </c:forEach>

                                <c:if test="${empty ventasDiarias}">

                                    <tr>

                                        <td colspan="4">

                                            No hay operaciones disponibles.

                                        </td>

                                    </tr>

                                </c:if>

                            </tbody>

                        </table>

                    </div>

                    <small>

                        Se muestran hasta los 31 días más recientes
                        con operaciones dentro del periodo seleccionado.

                    </small>

                </section>

                <section class="dashboard-panel"
                         id="analisis-gastos">

                    <div class="panel-heading">

                        <h3>Análisis de gastos</h3>

                        <a class="btn btn-secundario"
                           href="${pageContext.request.contextPath}/gastos?accion=administrar">

                            Ver gastos

                        </a>

                    </div>

                    <div class="reportes-grid">

                        <article class="reporte-card">

                            <h4>Gastos por categoría</h4>

                            <c:forEach var="gasto"
                                       items="${gastosCategoria}">

                                <div class="reporte-fila">

                                    <span>

                                        <c:out value="${gasto.nombre}"/>

                                    </span>

                                    <strong>

                                        <fmt:formatNumber
                                            value="${gasto.total}"
                                            type="currency"
                                            currencyCode="MXN"/>

                                    </strong>

                                </div>

                                <c:if test="${indicadores.gastosTotales gt 0}">

                                    <progress
                                        class="barra-reporte"
                                        max="100"
                                        value="${gasto.total * 100 / indicadores.gastosTotales}">

                                    </progress>

                                </c:if>

                            </c:forEach>

                            <c:if test="${empty gastosCategoria}">

                                <p>No hay gastos registrados.</p>

                            </c:if>

                        </article>

                        <article class="reporte-card">

                            <h4>Gastos fijos y variables</h4>

                            <c:forEach var="gasto"
                                       items="${gastosTipo}">

                                <div class="reporte-fila">

                                    <span>

                                        <c:out value="${gasto.nombre}"/>

                                    </span>

                                    <strong>

                                        <fmt:formatNumber
                                            value="${gasto.total}"
                                            type="currency"
                                            currencyCode="MXN"/>

                                    </strong>

                                </div>

                                <c:if test="${indicadores.gastosTotales gt 0}">

                                    <progress
                                        class="barra-reporte"
                                        max="100"
                                        value="${gasto.total * 100 / indicadores.gastosTotales}">

                                    </progress>

                                </c:if>

                            </c:forEach>

                            <c:if test="${empty gastosTipo}">

                                <p>No hay información disponible.</p>

                            </c:if>

                        </article>

                    </div>

                </section>

                <section class="dashboard-panel"
                         id="rentabilidad">

                    <div class="panel-heading">

                        <h3>Rentabilidad estimada por producto</h3>

                    </div>

                    <div class="table-container">

                        <table class="dashboard-table">

                            <thead>

                                <tr>

                                    <th>Código</th>

                                    <th>Producto</th>

                                    <th>Precio</th>

                                    <th>Costo registrado</th>

                                    <th>Diferencia unitaria</th>

                                    <th>Margen estimado</th>

                                    <th>Evaluación</th>

                                </tr>

                            </thead>

                            <tbody>

                                <c:forEach var="producto"
                                           items="${rentabilidadProductos}">

                                    <tr>

                                        <td>

                                            <c:out value="${producto.codigo}"/>

                                        </td>

                                        <td>

                                            <c:out value="${producto.producto}"/>

                                        </td>

                                        <td>

                                            <fmt:formatNumber
                                                value="${producto.precio}"
                                                type="currency"
                                                currencyCode="MXN"/>

                                        </td>

                                        <td>

                                            <c:choose>

                                                <c:when test="${producto.costo ne null}">

                                                    <fmt:formatNumber
                                                        value="${producto.costo}"
                                                        type="currency"
                                                        currencyCode="MXN"/>

                                                </c:when>

                                                <c:otherwise>

                                                    Sin costo

                                                </c:otherwise>

                                            </c:choose>

                                        </td>

                                        <td>

                                            <c:choose>

                                                <c:when test="${producto.utilidad ne null}">

                                                    <fmt:formatNumber
                                                        value="${producto.utilidad}"
                                                        type="currency"
                                                        currencyCode="MXN"/>

                                                </c:when>

                                                <c:otherwise>—</c:otherwise>

                                            </c:choose>

                                        </td>

                                        <td>

                                            <c:choose>

                                                <c:when test="${producto.margen ne null}">

                                                    <fmt:formatNumber
                                                        value="${producto.margen}"
                                                        maxFractionDigits="2"/>%

                                                </c:when>

                                                <c:otherwise>—</c:otherwise>

                                            </c:choose>

                                        </td>

                                        <td>

                                            <c:choose>

                                                <c:when test="${producto.margen eq null}">

                                                    <span class="status-label status-pendiente">

                                                        Sin información

                                                    </span>

                                                </c:when>

                                                <c:when test="${producto.margen lt 0}">

                                                    <span class="status-label status-agotado">

                                                        Pérdida unitaria

                                                    </span>

                                                </c:when>

                                                <c:when test="${producto.margen eq 0}">

                                                    <span class="status-label status-pendiente">

                                                        Sin margen

                                                    </span>

                                                </c:when>

                                                <c:otherwise>

                                                    <span class="status-label status-listo">

                                                        Margen positivo

                                                    </span>

                                                </c:otherwise>

                                            </c:choose>

                                        </td>

                                    </tr>

                                </c:forEach>

                                <c:if test="${empty rentabilidadProductos}">

                                    <tr>

                                        <td colspan="7">

                                            No hay productos disponibles.

                                        </td>

                                    </tr>

                                </c:if>

                            </tbody>

                        </table>

                    </div>

                    <div class="pedido-aviso">

                        El margen se calcula con el precio y costo
                        actualmente registrados en el catálogo.

                        No representa la utilidad neta real del producto.

                        Debe verificarse que ambos importes tengan
                        un tratamiento fiscal comparable y que
                        los costos de las recetas estén actualizados.

                    </div>

                </section>

                <section class="dashboard-panel"
                         id="reporte-inventario">

                    <div class="panel-heading">

                        <h3>Situación actual del inventario</h3>

                        <a class="btn btn-secundario"
                           href="${pageContext.request.contextPath}/inventario?accion=administrar">

                            Ver inventario

                        </a>

                    </div>

                    <div class="metrics-grid">

                        <article class="metric-card">

                            <div class="metric-label">

                                Valor del inventario

                            </div>

                            <strong class="metric-value">

                                <c:choose>

                                    <c:when test="${indicadores.valorInventario ne null}">

                                        <fmt:formatNumber
                                            value="${indicadores.valorInventario}"
                                            type="currency"
                                            currencyCode="MXN"/>

                                    </c:when>

                                    <c:otherwise>

                                        No disponible

                                    </c:otherwise>

                                </c:choose>

                            </strong>

                        </article>

                        <article class="metric-card">

                            <div class="metric-label">

                                Ingredientes con stock bajo

                            </div>

                            <strong class="metric-value">

                                <c:out value="${indicadores.ingredientesStockBajo}"
                                       default="—"/>

                            </strong>

                        </article>

                        <article class="metric-card">

                            <div class="metric-label">

                                Ingredientes agotados

                            </div>

                            <strong class="metric-value">

                                <c:out value="${indicadores.ingredientesAgotados}"
                                       default="—"/>

                            </strong>

                        </article>

                    </div>

                    <c:if test="${indicadores.ingredientesSinCosto gt 0}">

                        <div class="dashboard-alert">

                            Existen ingredientes con existencias
                            pero sin costo unitario registrado.

                            No es posible determinar el valor
                            completo del inventario.

                        </div>

                    </c:if>

                    <div class="table-container">

                        <table class="dashboard-table">

                            <thead>

                                <tr>

                                    <th>Código</th>

                                    <th>Ingrediente</th>

                                    <th>Unidad</th>

                                    <th>Existencia</th>

                                    <th>Stock mínimo</th>

                                    <th>Estado</th>

                                </tr>

                            </thead>

                            <tbody>

                                <c:forEach var="ingrediente"
                                           items="${inventarioCritico}">

                                    <tr>

                                        <td>

                                            <c:out value="${ingrediente.codigo}"/>

                                        </td>

                                        <td>

                                            <c:out value="${ingrediente.nombre}"/>

                                        </td>

                                        <td>

                                            <c:out value="${ingrediente.unidad}"/>

                                        </td>

                                        <td>

                                            <fmt:formatNumber
                                                value="${ingrediente.existencia}"
                                                maxFractionDigits="3"/>

                                        </td>

                                        <td>

                                            <fmt:formatNumber
                                                value="${ingrediente.stockMinimo}"
                                                maxFractionDigits="3"/>

                                        </td>

                                        <td>

                                            <span class="status-label
                                                ${ingrediente.estado eq 'Agotado'
                                                ? 'status-agotado'
                                                : 'status-pendiente'}">

                                                <c:out value="${ingrediente.estado}"/>

                                            </span>

                                        </td>

                                    </tr>

                                </c:forEach>

                                <c:if test="${empty inventarioCritico}">

                                    <tr>

                                        <td colspan="6">

                                            No hay alertas de inventario
                                            disponibles para mostrar.

                                        </td>

                                    </tr>

                                </c:if>

                            </tbody>

                        </table>

                    </div>

                </section>

                <section class="dashboard-panel"
                         id="cuentas-pagar">

                    <div class="panel-heading">

                        <h3>Compras y obligaciones pendientes</h3>

                    </div>

                    <div class="metrics-grid">

                        <c:forEach var="clave"
                            items="${fn:split('comprasPeriodo,cuentasPorPagar,cuentasVencidas,cuentasPorCobrar', ',')}">

                            <article class="metric-card">

                                <div class="metric-label">

                                    <c:choose>

                                        <c:when test="${clave eq 'comprasPeriodo'}">

                                            Compras del periodo

                                        </c:when>

                                        <c:when test="${clave eq 'cuentasPorPagar'}">

                                            Compras pendientes de pago

                                        </c:when>

                                        <c:when test="${clave eq 'cuentasVencidas'}">

                                            Compras vencidas

                                        </c:when>

                                        <c:otherwise>

                                            Ventas pendientes de cobro

                                        </c:otherwise>

                                    </c:choose>

                                </div>

                                <strong class="metric-value">

                                    <c:choose>

                                        <c:when test="${indicadores[clave] ne null}">

                                            <fmt:formatNumber
                                                value="${indicadores[clave]}"
                                                type="currency"
                                                currencyCode="MXN"/>

                                        </c:when>

                                        <c:otherwise>—</c:otherwise>

                                    </c:choose>

                                </strong>

                            </article>

                        </c:forEach>

                    </div>

                    <div class="table-container">

                        <table class="dashboard-table">

                            <thead>

                                <tr>

                                    <th>Proveedor</th>

                                    <th>Compras pendientes</th>

                                    <th>Saldo pendiente</th>

                                    <th>Saldo vencido</th>

                                </tr>

                            </thead>

                            <tbody>

                                <c:forEach var="proveedor"
                                           items="${proveedoresPendientes}">

                                    <tr>

                                        <td>

                                            <c:out value="${proveedor.proveedor}"/>

                                        </td>

                                        <td>

                                            <c:out value="${proveedor.compras}"/>

                                        </td>

                                        <td>

                                            <fmt:formatNumber
                                                value="${proveedor.saldo}"
                                                type="currency"
                                                currencyCode="MXN"/>

                                        </td>

                                        <td class="${proveedor.vencido gt 0
                                            ? 'valor-negativo' : ''}">

                                            <fmt:formatNumber
                                                value="${proveedor.vencido}"
                                                type="currency"
                                                currencyCode="MXN"/>

                                        </td>

                                    </tr>

                                </c:forEach>

                                <c:if test="${empty proveedoresPendientes}">

                                    <tr>

                                        <td colspan="4">

                                            No hay obligaciones disponibles
                                            para mostrar.

                                        </td>

                                    </tr>

                                </c:if>

                            </tbody>

                        </table>

                    </div>

                    <small>

                        Los saldos corresponden a la situación actual
                        de compras y ventas, independientemente
                        del periodo seleccionado.

                        No constituyen un balance general completo.

                    </small>

                </section>

                <section class="dashboard-panel"
                         id="reporte-pedidos">

                    <div class="panel-heading">

                        <h3>Desempeño de pedidos</h3>

                    </div>

                    <div class="metrics-grid">

                        <article class="metric-card">

                            <div class="metric-label">

                                Pedidos registrados

                            </div>

                            <strong class="metric-value">

                                <c:out value="${indicadores.totalPedidos}"
                                       default="—"/>

                            </strong>

                        </article>

                        <article class="metric-card">

                            <div class="metric-label">

                                Pedidos entregados

                            </div>

                            <strong class="metric-value">

                                <c:out value="${indicadores.pedidosEntregados}"
                                       default="—"/>

                            </strong>

                        </article>

                        <article class="metric-card">

                            <div class="metric-label">

                                Pedidos cancelados

                            </div>

                            <strong class="metric-value">

                                <c:out value="${indicadores.pedidosCancelados}"
                                       default="—"/>

                            </strong>

                        </article>

                    </div>

                    <c:forEach var="pedido"
                               items="${pedidosEstado}">

                        <div class="reporte-fila">

                            <span>

                                <c:out value="${pedido.nombre}"/>

                            </span>

                            <strong>

                                <c:out value="${pedido.cantidad}"/>

                            </strong>

                        </div>

                        <c:if test="${indicadores.totalPedidos gt 0}">

                            <progress
                                class="barra-reporte"
                                max="100"
                                value="${pedido.cantidad * 100 / indicadores.totalPedidos}">

                            </progress>

                        </c:if>

                    </c:forEach>

                </section>

                <section class="dashboard-panel"
                         id="exportar-reportes">

                    <div class="panel-heading">

                        <h3>Exportación de reportes</h3>

                    </div>

                    <p>

                        Genera documentos financieros y operativos
                        correspondientes al periodo seleccionado.

                    </p>

                    <div class="reportes-grid">

                        <c:forEach var="tipo"
                            items="${fn:split('general,ventas,gastos,compras,inventario,rentabilidad,recetas,proveedores,cuentasPorPagar,estadoResultados,flujoEfectivo,productosVendidos,pedidos', ',')}">

                            <article class="reporte-card">

                                <div class="reporte-icono">📄</div>

                                <h4>

                                    <c:choose>

                                        <c:when test="${tipo eq 'general'}">

                                            Reporte general

                                        </c:when>

                                        <c:when test="${tipo eq 'ventas'}">

                                            Reporte de ventas

                                        </c:when>

                                        <c:when test="${tipo eq 'gastos'}">

                                            Reporte de gastos

                                        </c:when>

                                        <c:when test="${tipo eq 'compras'}">

                                            Reporte de compras

                                        </c:when>

                                        <c:when test="${tipo eq 'inventario'}">

                                            Reporte de inventario

                                        </c:when>

                                        <c:when test="${tipo eq 'rentabilidad'}">

                                            Rentabilidad de productos

                                        </c:when>

                                        <c:when test="${tipo eq 'recetas'}">

                                            Costos de recetas

                                        </c:when>

                                        <c:when test="${tipo eq 'proveedores'}">

                                            Reporte de proveedores

                                        </c:when>

                                        <c:when test="${tipo eq 'cuentasPorPagar'}">

                                            Cuentas por pagar

                                        </c:when>

                                        <c:when test="${tipo eq 'estadoResultados'}">

                                            Estado de resultados

                                        </c:when>

                                        <c:when test="${tipo eq 'flujoEfectivo'}">

                                            Flujo de efectivo

                                        </c:when>

                                        <c:when test="${tipo eq 'productosVendidos'}">

                                            Productos más vendidos

                                        </c:when>

                                        <c:otherwise>

                                            Reporte de pedidos

                                        </c:otherwise>

                                    </c:choose>

                                </h4>

                                <c:url var="urlPDF"
                                       value="/reportes">

                                    <c:param name="accion"
                                             value="exportarPDF"/>

                                    <c:param name="tipo"
                                             value="${tipo}"/>

                                    <c:param name="fechaInicio"
                                             value="${fechaInicio}"/>

                                    <c:param name="fechaFin"
                                             value="${fechaFin}"/>

                                </c:url>

                                <c:url var="urlExcel"
                                       value="/reportes">

                                    <c:param name="accion"
                                             value="exportarExcel"/>

                                    <c:param name="tipo"
                                             value="${tipo}"/>

                                    <c:param name="fechaInicio"
                                             value="${fechaInicio}"/>

                                    <c:param name="fechaFin"
                                             value="${fechaFin}"/>

                                </c:url>

                                <div class="acciones-superiores">

                                    <a class="btn btn-peligro"
                                       href="${fn:escapeXml(urlPDF)}">

                                        Descargar PDF

                                    </a>

                                    <a class="btn btn-verde"
                                       href="${fn:escapeXml(urlExcel)}">

                                        Descargar Excel

                                    </a>

                                </div>

                            </article>

                        </c:forEach>

                    </div>

                </section>

                <footer class="admin-footer">

                    Dulce Placer |
                    Sistema de Gestión de Pedidos y Ventas en Línea

                </footer>

            </div>

        </main>

    </div>

</body>

</html>