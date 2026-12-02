<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="seguridad.SesionUtil"%>
<%@page import="seguridad.CsrfFilter"%>
<%@page import="conexion.Conexion"%>
<%@page import="java.sql.Connection"%>
<%@page import="java.sql.PreparedStatement"%>
<%@page import="java.sql.ResultSet"%>
<%@page import="java.time.LocalDate"%>
<%@page import="java.math.BigDecimal"%>
<%@page import="java.util.List"%>
<%@page import="java.util.ArrayList"%>
<%@page import="java.util.Map"%>
<%@page import="java.util.LinkedHashMap"%>
<%@taglib prefix="c" uri="jakarta.tags.core"%>
<%@taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@taglib prefix="fmt" uri="jakarta.tags.fmt"%>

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

    String buscar = request.getParameter("buscar");

    String estado = request.getParameter("estado");

    String estadoPago =
        request.getParameter("estadoPago");

    String periodo =
        request.getParameter("periodo");

    buscar = buscar == null ? "" : buscar.trim();

    estado = estado == null ? "" : estado.trim();

    estadoPago = estadoPago == null
        ? "" : estadoPago.trim();

    periodo = periodo == null
        ? "mes" : periodo.trim();

    if (buscar.length() > 150) {
        buscar = buscar.substring(0, 150);
    }

    int idProveedorFiltro = 0;

    try {

        idProveedorFiltro = Math.max(
            0,
            Integer.parseInt(
                request.getParameter("idProveedor")
            )
        );

    } catch (Exception e) {

        idProveedorFiltro = 0;

    }

    List<String> errores = new ArrayList<>();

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

            fechaInicio = hoy.withDayOfYear(1);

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

                fechaInicio = hoy.withDayOfMonth(1);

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

    List<Map<String, Object>> compras =
        new ArrayList<>();

    List<Map<String, Object>> proveedores =
        new ArrayList<>();

    List<Map<String, Object>> ingredientes =
        new ArrayList<>();

    BigDecimal comprasPeriodo = null;

    BigDecimal comprasRecibidas = null;

    BigDecimal pagosPeriodo = null;

    BigDecimal saldoPendiente = null;

    BigDecimal saldoVencido = null;

    Integer cantidadCompras = null;

    Integer pendientesRecepcion = null;

    Integer cantidadVencidas = null;

    try (Connection cn = Conexion.getConexion()) {

        String sqlResumen =
            "SELECT " +
            "COALESCE(SUM(CASE WHEN estado <> 'Cancelada' " +
            "THEN total ELSE 0 END), 0) AS total_compras, " +
            "COALESCE(SUM(CASE WHEN estado = 'Recibida' " +
            "THEN total ELSE 0 END), 0) AS recibidas, " +
            "COUNT(CASE WHEN estado <> 'Cancelada' " +
            "THEN 1 END) AS cantidad " +
            "FROM compras " +
            "WHERE fecha_compra >= ? " +
            "AND fecha_compra < ?";

        try (
            PreparedStatement ps =
                cn.prepareStatement(sqlResumen)
        ) {

            ps.setDate(
                1,
                java.sql.Date.valueOf(fechaInicio)
            );

            ps.setDate(
                2,
                java.sql.Date.valueOf(fechaFin.plusDays(1))
            );

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    comprasPeriodo =
                        rs.getBigDecimal("total_compras");

                    comprasRecibidas =
                        rs.getBigDecimal("recibidas");

                    cantidadCompras =
                        rs.getInt("cantidad");

                }

            }

        }

        String sqlPendientes =
            "SELECT " +
            "COALESCE(SUM(CASE " +
            "WHEN estado_pago = 'Pendiente' " +
            "AND estado <> 'Cancelada' " +
            "THEN total ELSE 0 END), 0) AS saldo, " +
            "COALESCE(SUM(CASE " +
            "WHEN estado_pago = 'Pendiente' " +
            "AND estado <> 'Cancelada' " +
            "AND fecha_vencimiento < ? " +
            "THEN total ELSE 0 END), 0) AS vencido, " +
            "COUNT(CASE WHEN estado = 'Pendiente' " +
            "THEN 1 END) AS pendientes_recepcion, " +
            "COUNT(CASE WHEN estado_pago = 'Pendiente' " +
            "AND estado <> 'Cancelada' " +
            "AND fecha_vencimiento < ? " +
            "THEN 1 END) AS cantidad_vencidas " +
            "FROM compras";

        try (
            PreparedStatement ps =
                cn.prepareStatement(sqlPendientes)
        ) {

            ps.setDate(
                1,
                java.sql.Date.valueOf(hoy)
            );

            ps.setDate(
                2,
                java.sql.Date.valueOf(hoy)
            );

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    saldoPendiente =
                        rs.getBigDecimal("saldo");

                    saldoVencido =
                        rs.getBigDecimal("vencido");

                    pendientesRecepcion =
                        rs.getInt("pendientes_recepcion");

                    cantidadVencidas =
                        rs.getInt("cantidad_vencidas");

                }

            }

        }

        String sqlPagos =
            "SELECT COALESCE(SUM(total), 0) AS total " +
            "FROM compras " +
            "WHERE estado_pago = 'Pagado' " +
            "AND estado <> 'Cancelada' " +
            "AND fecha_pago >= ? " +
            "AND fecha_pago < ?";

        try (
            PreparedStatement ps =
                cn.prepareStatement(sqlPagos)
        ) {

            ps.setDate(
                1,
                java.sql.Date.valueOf(fechaInicio)
            );

            ps.setDate(
                2,
                java.sql.Date.valueOf(fechaFin.plusDays(1))
            );

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    pagosPeriodo =
                        rs.getBigDecimal("total");

                }

            }

        }

    } catch (Exception e) {

        application.log(
            "Error consultando indicadores de compras",
            e
        );

        errores.add(
            "No fue posible consultar todos los indicadores."
        );

    }

    try (Connection cn = Conexion.getConexion()) {

        String sqlProveedores =
            "SELECT id_proveedor, codigo, nombre, " +
            "dias_credito, condiciones_pago, activo " +
            "FROM proveedores ORDER BY nombre";

        try (
            PreparedStatement ps =
                cn.prepareStatement(sqlProveedores);

            ResultSet rs = ps.executeQuery()
        ) {

            while (rs.next()) {

                Map<String, Object> proveedor =
                    new LinkedHashMap<>();

                proveedor.put(
                    "idProveedor",
                    rs.getInt("id_proveedor")
                );

                proveedor.put(
                    "codigo",
                    rs.getString("codigo")
                );

                proveedor.put(
                    "nombre",
                    rs.getString("nombre")
                );

                proveedor.put(
                    "diasCredito",
                    rs.getInt("dias_credito")
                );

                proveedor.put(
                    "condicionesPago",
                    rs.getString("condiciones_pago")
                );

                proveedor.put(
                    "activo",
                    rs.getBoolean("activo")
                );

                proveedores.add(proveedor);

            }

        }

        String sqlIngredientes =
            "SELECT id_ingrediente, codigo, nombre, " +
            "unidad, existencia, costo_unitario " +
            "FROM ingredientes WHERE activo = 1 " +
            "ORDER BY nombre";

        try (
            PreparedStatement ps =
                cn.prepareStatement(sqlIngredientes);

            ResultSet rs = ps.executeQuery()
        ) {

            while (rs.next()) {

                Map<String, Object> ingrediente =
                    new LinkedHashMap<>();

                ingrediente.put(
                    "idIngrediente",
                    rs.getInt("id_ingrediente")
                );

                ingrediente.put(
                    "codigo",
                    rs.getString("codigo")
                );

                ingrediente.put(
                    "nombre",
                    rs.getString("nombre")
                );

                ingrediente.put(
                    "unidad",
                    rs.getString("unidad")
                );

                ingrediente.put(
                    "existencia",
                    rs.getBigDecimal("existencia")
                );

                ingrediente.put(
                    "costoUnitario",
                    rs.getBigDecimal("costo_unitario")
                );

                ingredientes.add(ingrediente);

            }

        }

    } catch (Exception e) {

        application.log(
            "Error consultando catálogos de compras",
            e
        );

        errores.add(
            "No fue posible consultar los catálogos."
        );

    }

    int pagina = 1;

    int registrosPorPagina = 12;

    int totalResultados = 0;

    int totalPaginas = 1;

    try {

        pagina = Math.max(
            1,
            Integer.parseInt(
                request.getParameter("pagina")
            )
        );

    } catch (Exception e) {

        pagina = 1;

    }

    try (Connection cn = Conexion.getConexion()) {

        StringBuilder condiciones =
            new StringBuilder(
                " FROM compras c " +
                "INNER JOIN proveedores p " +
                "ON p.id_proveedor = c.id_proveedor " +
                "LEFT JOIN usuarios u " +
                "ON u.id_usuario = c.id_usuario " +
                "WHERE c.fecha_compra >= ? " +
                "AND c.fecha_compra < ? "
            );

        List<Object> parametros =
            new ArrayList<>();

        parametros.add(
            java.sql.Date.valueOf(fechaInicio)
        );

        parametros.add(
            java.sql.Date.valueOf(fechaFin.plusDays(1))
        );

        if (!buscar.isEmpty()) {

            condiciones.append(
                "AND (c.folio LIKE ? " +
                "OR p.nombre LIKE ? " +
                "OR c.comprobante LIKE ?) "
            );

            String patron = "%" + buscar + "%";

            parametros.add(patron);

            parametros.add(patron);

            parametros.add(patron);

        }

        if (!estado.isEmpty()) {

            condiciones.append(
                "AND c.estado = ? "
            );

            parametros.add(estado);

        }

        if (!estadoPago.isEmpty()) {

            condiciones.append(
                "AND c.estado_pago = ? "
            );

            parametros.add(estadoPago);

        }

        if (idProveedorFiltro > 0) {

            condiciones.append(
                "AND c.id_proveedor = ? "
            );

            parametros.add(idProveedorFiltro);

        }

        try (
            PreparedStatement ps =
                cn.prepareStatement(
                    "SELECT COUNT(*) " +
                    condiciones.toString()
                )
        ) {

            for (int i = 0; i < parametros.size(); i++) {

                ps.setObject(
                    i + 1,
                    parametros.get(i)
                );

            }

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    totalResultados = rs.getInt(1);

                }

            }

        }

        totalPaginas = Math.max(
            1,
            (int) Math.ceil(
                totalResultados /
                (double) registrosPorPagina
            )
        );

        pagina = Math.min(
            pagina,
            totalPaginas
        );

        String sqlCompras =
            "SELECT c.*, p.nombre AS proveedor, " +
            "u.nombre AS responsable " +
            condiciones.toString() +
            "ORDER BY c.fecha_compra DESC, " +
            "c.id_compra DESC LIMIT ? OFFSET ?";

        try (
            PreparedStatement ps =
                cn.prepareStatement(sqlCompras)
        ) {

            int posicion = 1;

            for (Object parametro : parametros) {

                ps.setObject(
                    posicion++,
                    parametro
                );

            }

            ps.setInt(
                posicion++,
                registrosPorPagina
            );

            ps.setInt(
                posicion,
                (pagina - 1) * registrosPorPagina
            );

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    Map<String, Object> compra =
                        new LinkedHashMap<>();

                    compra.put(
                        "idCompra",
                        rs.getInt("id_compra")
                    );

                    compra.put(
                        "folio",
                        rs.getString("folio")
                    );

                    compra.put(
                        "idProveedor",
                        rs.getInt("id_proveedor")
                    );

                    compra.put(
                        "proveedor",
                        rs.getString("proveedor")
                    );

                    compra.put(
                        "responsable",
                        rs.getString("responsable")
                    );

                    compra.put(
                        "fechaCompra",
                        rs.getString("fecha_compra")
                    );

                    compra.put(
                        "fechaRecepcion",
                        rs.getString("fecha_recepcion")
                    );

                    compra.put(
                        "fechaVencimiento",
                        rs.getString("fecha_vencimiento")
                    );

                    compra.put(
                        "fechaPago",
                        rs.getString("fecha_pago")
                    );

                    compra.put(
                        "subtotal",
                        rs.getBigDecimal("subtotal")
                    );

                    compra.put(
                        "descuento",
                        rs.getBigDecimal("descuento")
                    );

                    compra.put(
                        "impuestos",
                        rs.getBigDecimal("impuestos")
                    );

                    compra.put(
                        "total",
                        rs.getBigDecimal("total")
                    );

                    compra.put(
                        "metodoPago",
                        rs.getString("metodo_pago")
                    );

                    compra.put(
                        "estado",
                        rs.getString("estado")
                    );

                    compra.put(
                        "estadoPago",
                        rs.getString("estado_pago")
                    );

                    compra.put(
                        "comprobante",
                        rs.getString("comprobante")
                    );

                    compra.put(
                        "observaciones",
                        rs.getString("observaciones")
                    );

                    java.sql.Date vencimiento =
                        rs.getDate("fecha_vencimiento");

                    boolean vencida =
                        "Pendiente".equals(
                            rs.getString("estado_pago")
                        ) &&
                        !"Cancelada".equals(
                            rs.getString("estado")
                        ) &&
                        vencimiento != null &&
                        vencimiento.toLocalDate().isBefore(hoy);

                    compra.put(
                        "vencida",
                        vencida
                    );

                    compras.add(compra);

                }

            }

        }

        String sqlDetalles =
            "SELECT d.id_detalle_compra, " +
            "d.id_ingrediente, i.nombre, i.unidad, " +
            "d.cantidad, d.costo_unitario, d.importe " +
            "FROM detalle_compras d " +
            "INNER JOIN ingredientes i " +
            "ON i.id_ingrediente = d.id_ingrediente " +
            "WHERE d.id_compra = ? " +
            "ORDER BY i.nombre";

        for (Map<String, Object> compra : compras) {

            List<Map<String, Object>> detalles =
                new ArrayList<>();

            int idCompra =
                ((Number) compra.get(
                    "idCompra"
                )).intValue();

            try (
                PreparedStatement ps =
                    cn.prepareStatement(sqlDetalles)
            ) {

                ps.setInt(1, idCompra);

                try (ResultSet rs = ps.executeQuery()) {

                    while (rs.next()) {

                        Map<String, Object> detalle =
                            new LinkedHashMap<>();

                        detalle.put(
                            "idIngrediente",
                            rs.getInt("id_ingrediente")
                        );

                        detalle.put(
                            "nombre",
                            rs.getString("nombre")
                        );

                        detalle.put(
                            "unidad",
                            rs.getString("unidad")
                        );

                        detalle.put(
                            "cantidad",
                            rs.getBigDecimal("cantidad")
                        );

                        detalle.put(
                            "costoUnitario",
                            rs.getBigDecimal("costo_unitario")
                        );

                        detalle.put(
                            "importe",
                            rs.getBigDecimal("importe")
                        );

                        detalles.add(detalle);

                    }

                }

            }

            compra.put(
                "detalles",
                detalles
            );

        }

    } catch (Exception e) {

        application.log(
            "Error consultando historial de compras",
            e
        );

        errores.add(
            "No fue posible consultar toda la información."
        );

    }

    request.setAttribute("compras", compras);

    request.setAttribute("proveedores", proveedores);

    request.setAttribute("ingredientes", ingredientes);

    request.setAttribute(
        "comprasPeriodo",
        comprasPeriodo
    );

    request.setAttribute(
        "comprasRecibidas",
        comprasRecibidas
    );

    request.setAttribute(
        "pagosPeriodo",
        pagosPeriodo
    );

    request.setAttribute(
        "saldoPendiente",
        saldoPendiente
    );

    request.setAttribute(
        "saldoVencido",
        saldoVencido
    );

    request.setAttribute(
        "cantidadCompras",
        cantidadCompras
    );

    request.setAttribute(
        "pendientesRecepcion",
        pendientesRecepcion
    );

    request.setAttribute(
        "cantidadVencidas",
        cantidadVencidas
    );

    request.setAttribute("buscar", buscar);

    request.setAttribute(
        "estadoSeleccionado",
        estado
    );

    request.setAttribute(
        "pagoSeleccionado",
        estadoPago
    );

    request.setAttribute(
        "proveedorSeleccionado",
        idProveedorFiltro
    );

    request.setAttribute(
        "periodoSeleccionado",
        periodo
    );

    request.setAttribute(
        "fechaInicio",
        fechaInicio.toString()
    );

    request.setAttribute(
        "fechaFin",
        fechaFin.toString()
    );

    request.setAttribute(
        "fechaActual",
        hoy.toString()
    );

    request.setAttribute(
        "paginaActual",
        pagina
    );

    request.setAttribute(
        "totalPaginas",
        totalPaginas
    );

    request.setAttribute(
        "totalResultados",
        totalResultados
    );

    request.setAttribute(
        "erroresCompras",
        errores
    );
%>

<!DOCTYPE html>
<html lang="es">

<head>

    <meta charset="UTF-8">

    <meta name="viewport"
          content="width=device-width, initial-scale=1.0">

    <meta name="robots"
          content="noindex, nofollow">

    <meta name="csrf-token"
          content="${fn:escapeXml(tokenFormulario)}">

    <title>Compras | Dulce Placer</title>

    <link rel="stylesheet"
          href="${pageContext.request.contextPath}/estilos.css?v=5">

</head>

<body class="admin-page compras-page">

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

                <div class="menu-label">
                    General
                </div>

                <a href="${pageContext.request.contextPath}/administrador.jsp">
                    🏠 Panel principal
                </a>

                <div class="menu-label">
                    Operaciones
                </div>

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

                <div class="menu-label">
                    Administración
                </div>

                <a href="${pageContext.request.contextPath}/gastos?accion=administrar">
                    💳 Gastos
                </a>

                <a class="activo"
                   href="${pageContext.request.contextPath}/compras?accion=administrar">
                    🛒 Compras
                </a>

                <a href="${pageContext.request.contextPath}/proveedores?accion=administrar">
                    🚚 Proveedores
                </a>

                <a href="${pageContext.request.contextPath}/reportes?accion=administrar">
                    📊 Reportes
                </a>

                <a href="${pageContext.request.contextPath}/usuarios?accion=administrar">
                    👥 Usuarios
                </a>

                <div class="menu-label">
                    Sistema
                </div>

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

                    <h2>Control de compras</h2>

                    <p>
                        Administración de adquisiciones y abastecimiento
                    </p>

                </div>

                <span class="admin-role">
                    Administrador
                </span>

            </header>

            <div class="admin-content">

                <section class="welcome-panel">

                    <div>

                        <h2>Compras de Dulce Placer</h2>

                        <p>

                            Registra las adquisiciones de ingredientes,
                            controla la recepción de mercancías,
                            administra los pagos a proveedores
                            y consulta los costos de abastecimiento.

                        </p>

                    </div>

                    <div class="welcome-icon">
                        🛒
                    </div>

                </section>

                <c:if test="${not empty erroresCompras}">

                    <div class="dashboard-alert"
                         role="alert">

                        <strong>
                            Información parcialmente disponible
                        </strong>

                        <ul>

                            <c:forEach var="error"
                                       items="${erroresCompras}">

                                <li>

                                    <c:out value="${error}"/>

                                </li>

                            </c:forEach>

                        </ul>

                    </div>

                </c:if>

                <section class="metrics-grid">

                    <article class="metric-card">

                        <div class="metric-icon">
                            🛒
                        </div>

                        <div class="metric-label">
                            Compras del periodo
                        </div>

                        <strong class="metric-value">

                            <c:choose>

                                <c:when test="${comprasPeriodo ne null}">

                                    <fmt:formatNumber
                                        value="${comprasPeriodo}"
                                        type="currency"
                                        currencyCode="MXN"/>

                                </c:when>

                                <c:otherwise>—</c:otherwise>

                            </c:choose>

                        </strong>

                        <div class="metric-description">

                            <c:out value="${cantidadCompras}"
                                   default="—"/>

                            compras registradas

                        </div>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon green">
                            📦
                        </div>

                        <div class="metric-label">
                            Compras recibidas del periodo
                        </div>

                        <strong class="metric-value">

                            <c:choose>

                                <c:when test="${comprasRecibidas ne null}">

                                    <fmt:formatNumber
                                        value="${comprasRecibidas}"
                                        type="currency"
                                        currencyCode="MXN"/>

                                </c:when>

                                <c:otherwise>—</c:otherwise>

                            </c:choose>

                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon yellow">
                            ⏳
                        </div>

                        <div class="metric-label">
                            Pendientes de recepción
                        </div>

                        <strong class="metric-value">

                            <c:out value="${pendientesRecepcion}"
                                   default="—"/>

                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon green">
                            💵
                        </div>

                        <div class="metric-label">
                            Compras pagadas en el periodo
                        </div>

                        <strong class="metric-value">

                            <c:choose>

                                <c:when test="${pagosPeriodo ne null}">

                                    <fmt:formatNumber
                                        value="${pagosPeriodo}"
                                        type="currency"
                                        currencyCode="MXN"/>

                                </c:when>

                                <c:otherwise>—</c:otherwise>

                            </c:choose>

                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon yellow">
                            💳
                        </div>

                        <div class="metric-label">
                            Compras pendientes de pago
                        </div>

                        <strong class="metric-value">

                            <c:choose>

                                <c:when test="${saldoPendiente ne null}">

                                    <fmt:formatNumber
                                        value="${saldoPendiente}"
                                        type="currency"
                                        currencyCode="MXN"/>

                                </c:when>

                                <c:otherwise>—</c:otherwise>

                            </c:choose>

                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon red">
                            ⚠
                        </div>

                        <div class="metric-label">
                            Compras con pago vencido
                        </div>

                        <strong class="metric-value">

                            <c:choose>

                                <c:when test="${saldoVencido ne null}">

                                    <fmt:formatNumber
                                        value="${saldoVencido}"
                                        type="currency"
                                        currencyCode="MXN"/>

                                </c:when>

                                <c:otherwise>—</c:otherwise>

                            </c:choose>

                        </strong>

                        <div class="metric-description">

                            <c:out value="${cantidadVencidas}"
                                   default="—"/>

                            compras vencidas

                        </div>

                    </article>

                </section>

                <c:if test="${cantidadVencidas gt 0}">

                    <div class="dashboard-alert">

                        <strong>

                            Existen compras con pagos vencidos

                        </strong>

                        <p>

                            Revisa las fechas de vencimiento
                            y liquida las obligaciones pendientes.

                        </p>

                    </div>

                </c:if>

                <div class="section-heading">

                    <h3>Administración de compras</h3>

                    <div class="acciones-superiores">

                        <a class="btn btn-secundario"
                           href="${pageContext.request.contextPath}/compras?accion=administrar">

                            ↻ Actualizar

                        </a>

                        <a class="btn btn-primario"
                           href="#nueva-compra">

                            + Nueva compra

                        </a>

                        <a class="btn btn-secundario"
                           href="${pageContext.request.contextPath}/proveedores?accion=administrar">

                            Ver proveedores

                        </a>

                    </div>

                </div>

                <section class="dashboard-panel">

                    <div class="panel-heading">

                        <h3>Filtros de consulta</h3>

                    </div>

                    <form method="GET"
                          action="${pageContext.request.contextPath}/compras">

                        <input type="hidden"
                               name="accion"
                               value="administrar">

                        <div class="form-grid">

                            <div class="campo-formulario">

                                <label for="buscar">
                                    Buscar compra
                                </label>

                                <input type="search"
                                       id="buscar"
                                       name="buscar"
                                       maxlength="150"
                                       value="${fn:escapeXml(buscar)}"
                                       placeholder="Folio, proveedor o comprobante">

                            </div>

                            <div class="campo-formulario">

                                <label for="periodo">
                                    Periodo
                                </label>

                                <select id="periodo"
                                        name="periodo">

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
                                       id="fechaInicio"
                                       name="fechaInicio"
                                       value="${fechaInicio}"
                                       max="${fechaActual}">

                            </div>

                            <div class="campo-formulario">

                                <label for="fechaFin">
                                    Fecha final
                                </label>

                                <input type="date"
                                       id="fechaFin"
                                       name="fechaFin"
                                       value="${fechaFin}"
                                       max="${fechaActual}">

                            </div>

                            <div class="campo-formulario">

                                <label for="estado">
                                    Estado de compra
                                </label>

                                <select id="estado"
                                        name="estado">

                                    <option value="">
                                        Todos
                                    </option>

                                    <c:forEach var="opcion"
                                               items="${fn:split('Pendiente,Recibida,Cancelada', ',')}">

                                        <option value="${opcion}"
                                            ${estadoSeleccionado eq opcion ? 'selected' : ''}>

                                            <c:out value="${opcion}"/>

                                        </option>

                                    </c:forEach>

                                </select>

                            </div>

                            <div class="campo-formulario">

                                <label for="estadoPago">
                                    Estado de pago
                                </label>

                                <select id="estadoPago"
                                        name="estadoPago">

                                    <option value="">
                                        Todos
                                    </option>

                                    <c:forEach var="opcion"
                                               items="${fn:split('Pendiente,Pagado,Reembolsado', ',')}">

                                        <option value="${opcion}"
                                            ${pagoSeleccionado eq opcion ? 'selected' : ''}>

                                            <c:out value="${opcion}"/>

                                        </option>

                                    </c:forEach>

                                </select>

                            </div>

                            <div class="campo-formulario">

                                <label for="idProveedor">
                                    Proveedor
                                </label>

                                <select id="idProveedor"
                                        name="idProveedor">

                                    <option value="0">
                                        Todos los proveedores
                                    </option>

                                    <c:forEach var="proveedor"
                                               items="${proveedores}">

                                        <option value="${proveedor.idProveedor}"
                                            ${proveedorSeleccionado eq proveedor.idProveedor ? 'selected' : ''}>

                                            <c:out value="${proveedor.nombre}"/>

                                        </option>

                                    </c:forEach>

                                </select>

                            </div>

                        </div>

                        <small>

                            Selecciona el periodo personalizado
                            para utilizar las fechas capturadas.

                        </small>

                        <div class="acciones-filtros">

                            <button type="submit"
                                    class="btn btn-primario">

                                Aplicar filtros

                            </button>

                            <a class="btn btn-secundario"
                               href="${pageContext.request.contextPath}/compras?accion=administrar">

                                Limpiar filtros

                            </a>

                        </div>

                    </form>

                </section>

                <section class="dashboard-panel"
                         id="nueva-compra">

                    <div class="panel-heading">

                        <h3>Registrar nueva compra</h3>

                    </div>

                    <details class="gestion-ingrediente">

                        <summary>

                            Capturar información de la compra

                        </summary>

                        <form method="POST"
                              action="${pageContext.request.contextPath}/compras?accion=registrar"
                              id="formulario-compra">

                            <input type="hidden"
                                   name="_csrf"
                                   value="${fn:escapeXml(tokenFormulario)}">

                            <h4>Información general</h4>

                            <div class="form-grid">

                                <div class="campo-formulario">

                                    <label for="nuevo-proveedor">
                                        Proveedor
                                    </label>

                                    <select id="nuevo-proveedor"
                                            name="idProveedor"
                                            required>

                                        <option value="">
                                            Seleccionar proveedor
                                        </option>

                                        <c:forEach var="proveedor"
                                                   items="${proveedores}">

                                            <c:if test="${proveedor.activo}">

                                                <option value="${proveedor.idProveedor}">

                                                    <c:out value="${proveedor.nombre}"/>

                                                    -

                                                    <c:out value="${proveedor.diasCredito}"/>

                                                    días de crédito

                                                </option>

                                            </c:if>

                                        </c:forEach>

                                    </select>

                                </div>

                                <div class="campo-formulario">

                                    <label for="nuevo-estado-pago">
                                        Estado de pago
                                    </label>

                                    <select id="nuevo-estado-pago"
                                            name="estadoPago"
                                            required>

                                        <option value="Pendiente">
                                            Pendiente
                                        </option>

                                        <option value="Pagado">
                                            Pagado
                                        </option>

                                    </select>

                                </div>

                                <div class="campo-formulario">

                                    <label for="nuevo-metodo">
                                        Método de pago
                                    </label>

                                    <select id="nuevo-metodo"
                                            name="metodoPago">

                                        <option value="">
                                            Sin pago registrado
                                        </option>

                                        <option value="Efectivo">
                                            Efectivo
                                        </option>

                                        <option value="Transferencia">
                                            Transferencia
                                        </option>

                                        <option value="Tarjeta">
                                            Tarjeta
                                        </option>

                                    </select>

                                </div>

                                <div class="campo-formulario">

                                    <label for="nuevo-vencimiento">
                                        Fecha de vencimiento
                                    </label>

                                    <input type="date"
                                           id="nuevo-vencimiento"
                                           name="fechaVencimiento"
                                           min="${fechaActual}">

                                </div>

                                <div class="campo-formulario">

                                    <label for="nuevo-pago">
                                        Fecha de pago
                                    </label>

                                    <input type="date"
                                           id="nuevo-pago"
                                           name="fechaPago"
                                           max="${fechaActual}">

                                </div>

                                <div class="campo-formulario">

                                    <label for="nuevo-comprobante">
                                        Comprobante
                                    </label>

                                    <input type="text"
                                           id="nuevo-comprobante"
                                           name="comprobante"
                                           maxlength="200"
                                           placeholder="Factura o nota de compra">

                                </div>

                            </div>

                            <h4>Catálogo de ingredientes disponibles</h4>

                            <div class="table-container">

                                <table class="dashboard-table">

                                    <thead>

                                        <tr>

                                            <th>ID</th>
                                            <th>Ingrediente</th>
                                            <th>Unidad</th>
                                            <th>Existencia</th>
                                            <th>Costo actual</th>

                                        </tr>

                                    </thead>

                                    <tbody>

                                        <c:forEach var="ingrediente"
                                                   items="${ingredientes}">

                                            <tr>

                                                <td>

                                                    <c:out value="${ingrediente.idIngrediente}"/>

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

                                                    <c:choose>

                                                        <c:when test="${ingrediente.costoUnitario ne null}">

                                                            <fmt:formatNumber
                                                                value="${ingrediente.costoUnitario}"
                                                                type="currency"
                                                                currencyCode="MXN"
                                                                maxFractionDigits="4"/>

                                                        </c:when>

                                                        <c:otherwise>

                                                            Sin costo

                                                        </c:otherwise>

                                                    </c:choose>

                                                </td>

                                            </tr>

                                        </c:forEach>

                                    </tbody>

                                </table>

                            </div>

                            <div class="campo-formulario">

                                <label for="detalles-compra">

                                    Ingredientes de la compra

                                </label>

                                <textarea
                                    id="detalles-compra"
                                    name="detalles"
                                    rows="8"
                                    required
                                    placeholder='[{"idIngrediente":1,"cantidad":5,"costoUnitario":30.00}]'></textarea>

                                <small>

                                    Captura los ingredientes utilizando
                                    sus identificadores, cantidades
                                    y costos por unidad de inventario.

                                </small>

                            </div>

                            <h4>Información financiera</h4>

                            <div class="form-grid">

                                <div class="campo-formulario">

                                    <label for="nuevo-descuento">
                                        Descuento en MXN
                                    </label>

                                    <input type="number"
                                           id="nuevo-descuento"
                                           name="descuento"
                                           min="0"
                                           step="0.01"
                                           value="0.00"
                                           required>

                                </div>

                                <div class="campo-formulario">

                                    <label for="nuevos-impuestos">
                                        Impuestos en MXN
                                    </label>

                                    <input type="number"
                                           id="nuevos-impuestos"
                                           name="impuestos"
                                           min="0"
                                           step="0.01"
                                           value="0.00"
                                           required>

                                </div>

                                <div class="campo-formulario">

                                    <label for="nuevas-observaciones">
                                        Observaciones
                                    </label>

                                    <textarea
                                        id="nuevas-observaciones"
                                        name="observaciones"
                                        maxlength="500"></textarea>

                                </div>

                            </div>

                            <div class="pedido-aviso">

                                El subtotal y el total serán calculados
                                por el servidor.

                                La compra se registrará inicialmente
                                como pendiente de recepción.

                                Las existencias únicamente deberán
                                incrementarse cuando se confirme
                                la recepción de mercancía.

                            </div>

                            <label>

                                <input type="checkbox"
                                       required>

                                Confirmo que las cantidades,
                                costos y condiciones de compra
                                son correctos.

                            </label>

                            <button type="submit"
                                    class="btn btn-primario">

                                Registrar compra

                            </button>

                        </form>

                    </details>

                </section>

                <section class="dashboard-panel">

                    <div class="panel-heading">

                        <h3>Historial de compras</h3>

                        <span>

                            <c:out value="${totalResultados}"/>

                            resultados

                        </span>

                    </div>

                    <c:choose>

                        <c:when test="${empty compras}">

                            <div class="empty-state">

                                <div class="empty-state-icon">
                                    🛒
                                </div>

                                <h3>No hay compras para mostrar</h3>

                                <p>

                                    Registra una nueva compra
                                    o modifica los filtros.

                                </p>

                            </div>

                        </c:when>

                        <c:otherwise>

                            <div class="table-container">

                                <table class="dashboard-table">

                                    <thead>

                                        <tr>

                                            <th>Folio</th>
                                            <th>Proveedor</th>
                                            <th>Fecha</th>
                                            <th>Vencimiento</th>
                                            <th>Total</th>
                                            <th>Recepción</th>
                                            <th>Pago</th>
                                            <th>Acciones</th>

                                        </tr>

                                    </thead>

                                    <tbody>

                                        <c:forEach var="compra"
                                                   items="${compras}">

                                            <tr>

                                                <td>

                                                    <strong>

                                                        <c:out value="${compra.folio}"/>

                                                    </strong>

                                                </td>

                                                <td>

                                                    <c:out value="${compra.proveedor}"/>

                                                </td>

                                                <td>

                                                    <c:out value="${compra.fechaCompra}"/>

                                                </td>

                                                <td>

                                                    <c:out value="${compra.fechaVencimiento}"
                                                           default="—"/>

                                                </td>

                                                <td>

                                                    <strong>

                                                        <fmt:formatNumber
                                                            value="${compra.total}"
                                                            type="currency"
                                                            currencyCode="MXN"/>

                                                    </strong>

                                                </td>

                                                <td>

                                                    <span class="status-label
                                                        ${compra.estado eq 'Recibida'
                                                            ? 'status-listo'
                                                            : compra.estado eq 'Cancelada'
                                                            ? 'status-inactivo'
                                                            : 'status-pendiente'}">

                                                        <c:out value="${compra.estado}"/>

                                                    </span>

                                                </td>

                                                <td>

                                                    <span class="status-label
                                                        ${compra.vencida
                                                            ? 'status-agotado'
                                                            : compra.estadoPago eq 'Pagado'
                                                            ? 'status-listo'
                                                            : compra.estadoPago eq 'Reembolsado'
                                                            ? 'status-inactivo'
                                                            : 'status-pendiente'}">

                                                        <c:out value="${compra.vencida
                                                            ? 'Vencido'
                                                            : compra.estadoPago}"/>

                                                    </span>

                                                </td>

                                                <td>

                                                    <a class="btn btn-secundario"
                                                       href="#compra-${compra.idCompra}">

                                                        Gestionar

                                                    </a>

                                                </td>

                                            </tr>

                                        </c:forEach>

                                    </tbody>

                                </table>

                            </div>

                        </c:otherwise>

                    </c:choose>

                    <div class="paginacion">

                        <span>

                            Página

                            <c:out value="${paginaActual}"/>

                            de

                            <c:out value="${totalPaginas}"/>

                        </span>

                        <div class="paginacion-botones">

                            <c:if test="${paginaActual gt 1}">

                                <c:url var="urlAnterior"
                                       value="/compras">

                                    <c:param name="accion"
                                             value="administrar"/>

                                    <c:param name="pagina"
                                             value="${paginaActual - 1}"/>

                                    <c:param name="buscar"
                                             value="${buscar}"/>

                                    <c:param name="periodo"
                                             value="${periodoSeleccionado}"/>

                                    <c:param name="fechaInicio"
                                             value="${fechaInicio}"/>

                                    <c:param name="fechaFin"
                                             value="${fechaFin}"/>

                                    <c:param name="estado"
                                             value="${estadoSeleccionado}"/>

                                    <c:param name="estadoPago"
                                             value="${pagoSeleccionado}"/>

                                    <c:param name="idProveedor"
                                             value="${proveedorSeleccionado}"/>

                                </c:url>

                                <a class="btn btn-secundario"
                                   href="${fn:escapeXml(urlAnterior)}">

                                    Anterior

                                </a>

                            </c:if>

                            <c:if test="${paginaActual lt totalPaginas}">

                                <c:url var="urlSiguiente"
                                       value="/compras">

                                    <c:param name="accion"
                                             value="administrar"/>

                                    <c:param name="pagina"
                                             value="${paginaActual + 1}"/>

                                    <c:param name="buscar"
                                             value="${buscar}"/>

                                    <c:param name="periodo"
                                             value="${periodoSeleccionado}"/>

                                    <c:param name="fechaInicio"
                                             value="${fechaInicio}"/>

                                    <c:param name="fechaFin"
                                             value="${fechaFin}"/>

                                    <c:param name="estado"
                                             value="${estadoSeleccionado}"/>

                                    <c:param name="estadoPago"
                                             value="${pagoSeleccionado}"/>

                                    <c:param name="idProveedor"
                                             value="${proveedorSeleccionado}"/>

                                </c:url>

                                <a class="btn btn-secundario"
                                   href="${fn:escapeXml(urlSiguiente)}">

                                    Siguiente

                                </a>

                            </c:if>

                        </div>

                    </div>

                </section>

                <c:if test="${not empty compras}">

                    <div class="section-heading">

                        <h3>Gestión individual de compras</h3>

                    </div>

                    <section class="compras-grid">

                        <c:forEach var="compra"
                                   items="${compras}">

                            <article class="compra-card"
                                     id="compra-${compra.idCompra}">

                                <div class="venta-card-header">

                                    <div>

                                        <small>

                                            <c:out value="${compra.folio}"/>

                                        </small>

                                        <h4>

                                            <c:out value="${compra.proveedor}"/>

                                        </h4>

                                    </div>

                                    <span class="status-label
                                        ${compra.estado eq 'Recibida'
                                            ? 'status-listo'
                                            : compra.estado eq 'Cancelada'
                                            ? 'status-inactivo'
                                            : 'status-pendiente'}">

                                        <c:out value="${compra.estado}"/>

                                    </span>

                                </div>

                                <div class="venta-card-total">

                                    <small>Total de la compra</small>

                                    <strong>

                                        <fmt:formatNumber
                                            value="${compra.total}"
                                            type="currency"
                                            currencyCode="MXN"/>

                                    </strong>

                                </div>

                                <div class="venta-card-datos">

                                    <div class="seguimiento-dato">

                                        <span>Responsable</span>

                                        <strong>

                                            <c:out value="${compra.responsable}"
                                                   default="—"/>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Fecha de compra</span>

                                        <strong>

                                            <c:out value="${compra.fechaCompra}"/>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Fecha de recepción</span>

                                        <strong>

                                            <c:out value="${compra.fechaRecepcion}"
                                                   default="Pendiente"/>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Fecha de vencimiento</span>

                                        <strong>

                                            <c:out value="${compra.fechaVencimiento}"
                                                   default="No registrada"/>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Estado de pago</span>

                                        <strong>

                                            <c:out value="${compra.estadoPago}"/>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Fecha de pago</span>

                                        <strong>

                                            <c:out value="${compra.fechaPago}"
                                                   default="Sin pago"/>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Método de pago</span>

                                        <strong>

                                            <c:out value="${compra.metodoPago}"
                                                   default="No registrado"/>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Comprobante</span>

                                        <strong>

                                            <c:out value="${compra.comprobante}"
                                                   default="Sin comprobante"/>

                                        </strong>

                                    </div>

                                </div>

                                <details class="gestion-ingrediente">

                                    <summary>

                                        Detalle de ingredientes

                                    </summary>

                                    <c:choose>

                                        <c:when test="${empty compra.detalles}">

                                            <p>

                                                No hay detalles disponibles.

                                            </p>

                                        </c:when>

                                        <c:otherwise>

                                            <div class="table-container">

                                                <table class="dashboard-table">

                                                    <thead>

                                                        <tr>

                                                            <th>Ingrediente</th>
                                                            <th>Unidad</th>
                                                            <th>Cantidad</th>
                                                            <th>Costo unitario</th>
                                                            <th>Importe</th>

                                                        </tr>

                                                    </thead>

                                                    <tbody>

                                                        <c:forEach var="detalle"
                                                                   items="${compra.detalles}">

                                                            <tr>

                                                                <td>

                                                                    <c:out value="${detalle.nombre}"/>

                                                                </td>

                                                                <td>

                                                                    <c:out value="${detalle.unidad}"/>

                                                                </td>

                                                                <td>

                                                                    <fmt:formatNumber
                                                                        value="${detalle.cantidad}"
                                                                        maxFractionDigits="3"/>

                                                                </td>

                                                                <td>

                                                                    <fmt:formatNumber
                                                                        value="${detalle.costoUnitario}"
                                                                        type="currency"
                                                                        currencyCode="MXN"
                                                                        maxFractionDigits="4"/>

                                                                </td>

                                                                <td>

                                                                    <fmt:formatNumber
                                                                        value="${detalle.importe}"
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

                                    <div class="resumen-financiero">

                                        <div class="resumen-financiero-fila">

                                            <span>Subtotal</span>

                                            <strong>

                                                <fmt:formatNumber
                                                    value="${compra.subtotal}"
                                                    type="currency"
                                                    currencyCode="MXN"/>

                                            </strong>

                                        </div>

                                        <div class="resumen-financiero-fila">

                                            <span>Descuento</span>

                                            <strong>

                                                <fmt:formatNumber
                                                    value="${compra.descuento}"
                                                    type="currency"
                                                    currencyCode="MXN"/>

                                            </strong>

                                        </div>

                                        <div class="resumen-financiero-fila">

                                            <span>Impuestos</span>

                                            <strong>

                                                <fmt:formatNumber
                                                    value="${compra.impuestos}"
                                                    type="currency"
                                                    currencyCode="MXN"/>

                                            </strong>

                                        </div>

                                        <div class="resumen-financiero-total">

                                            <span>Total</span>

                                            <strong>

                                                <fmt:formatNumber
                                                    value="${compra.total}"
                                                    type="currency"
                                                    currencyCode="MXN"/>

                                            </strong>

                                        </div>

                                    </div>

                                </details>

                                <c:if test="${not empty compra.observaciones}">

                                    <div class="venta-observaciones">

                                        <strong>Observaciones</strong>

                                        <p>

                                            <c:out value="${compra.observaciones}"/>

                                        </p>

                                    </div>

                                </c:if>

                                <c:if test="${compra.estado eq 'Pendiente'
                                              and compra.estadoPago eq 'Pendiente'}">

                                    <details class="gestion-ingrediente">

                                        <summary>

                                            Editar información de compra

                                        </summary>

                                        <form method="POST"
                                              action="${pageContext.request.contextPath}/compras?accion=actualizar">

                                            <input type="hidden"
                                                   name="_csrf"
                                                   value="${fn:escapeXml(tokenFormulario)}">

                                            <input type="hidden"
                                                   name="idCompra"
                                                   value="${compra.idCompra}">

                                            <input type="hidden"
                                                   name="idProveedor"
                                                   value="${compra.idProveedor}">

                                            <div class="campo-formulario">

                                                <label>

                                                    Fecha de vencimiento

                                                </label>

                                                <input type="date"
                                                       name="fechaVencimiento"
                                                       value="${fn:escapeXml(compra.fechaVencimiento)}">

                                            </div>

                                            <div class="campo-formulario">

                                                <label>Comprobante</label>

                                                <input type="text"
                                                       name="comprobante"
                                                       maxlength="200"
                                                       value="${fn:escapeXml(compra.comprobante)}">

                                            </div>

                                            <div class="campo-formulario">

                                                <label>Observaciones</label>

                                                <textarea
                                                    name="observaciones"
                                                    maxlength="500"><c:out value="${compra.observaciones}"/></textarea>

                                            </div>

                                            <button type="submit"
                                                    class="btn btn-primario">

                                                Guardar cambios

                                            </button>

                                        </form>

                                    </details>

                                </c:if>

                                <c:if test="${compra.estado eq 'Pendiente'
                                              and compra.estadoPago ne 'Reembolsado'}">

                                    <details class="gestion-ingrediente">

                                        <summary>

                                            Confirmar recepción

                                        </summary>

                                        <form method="POST"
                                              action="${pageContext.request.contextPath}/compras?accion=recibir">

                                            <input type="hidden"
                                                   name="_csrf"
                                                   value="${fn:escapeXml(tokenFormulario)}">

                                            <input type="hidden"
                                                   name="idCompra"
                                                   value="${compra.idCompra}">

                                            <div class="pedido-aviso">

                                                La recepción deberá generar
                                                los movimientos de entrada
                                                correspondientes y actualizar
                                                las existencias y los costos
                                                del inventario mediante
                                                una transacción del servidor.

                                            </div>

                                            <label>

                                                <input type="checkbox"
                                                       required>

                                                Confirmo que la mercancía
                                                fue recibida completamente
                                                y que sus cantidades
                                                son correctas.

                                            </label>

                                            <button type="submit"
                                                    class="btn btn-verde">

                                                Recibir mercancía

                                            </button>

                                        </form>

                                    </details>

                                </c:if>

                                <c:if test="${compra.estado ne 'Cancelada'
                                              and compra.estadoPago eq 'Pendiente'}">

                                    <details class="gestion-ingrediente">

                                        <summary>

                                            Registrar pago

                                        </summary>

                                        <form method="POST"
                                              action="${pageContext.request.contextPath}/compras?accion=registrarPago">

                                            <input type="hidden"
                                                   name="_csrf"
                                                   value="${fn:escapeXml(tokenFormulario)}">

                                            <input type="hidden"
                                                   name="idCompra"
                                                   value="${compra.idCompra}">

                                            <div class="campo-formulario">

                                                <label>Método de pago</label>

                                                <select name="metodoPago"
                                                        required>

                                                    <option value="">
                                                        Seleccionar
                                                    </option>

                                                    <option value="Efectivo">
                                                        Efectivo
                                                    </option>

                                                    <option value="Transferencia">
                                                        Transferencia
                                                    </option>

                                                    <option value="Tarjeta">
                                                        Tarjeta
                                                    </option>

                                                </select>

                                            </div>

                                            <div class="campo-formulario">

                                                <label>Fecha de pago</label>

                                                <input type="date"
                                                       name="fechaPago"
                                                       value="${fechaActual}"
                                                       max="${fechaActual}"
                                                       required>

                                            </div>

                                            <div class="pedido-aviso">

                                                Esta operación representa
                                                la liquidación total
                                                de la compra.

                                            </div>

                                            <label>

                                                <input type="checkbox"
                                                       required>

                                                Confirmo que el pago
                                                fue realizado.

                                            </label>

                                            <button type="submit"
                                                    class="btn btn-verde">

                                                Confirmar pago

                                            </button>

                                        </form>

                                    </details>

                                </c:if>

                                <c:if test="${compra.estado eq 'Pendiente'
                                              and compra.estadoPago eq 'Pagado'}">

                                    <details class="gestion-ingrediente">

                                        <summary>

                                            Registrar reembolso

                                        </summary>

                                        <form method="POST"
                                              action="${pageContext.request.contextPath}/compras?accion=registrarReembolso">

                                            <input type="hidden"
                                                   name="_csrf"
                                                   value="${fn:escapeXml(tokenFormulario)}">

                                            <input type="hidden"
                                                   name="idCompra"
                                                   value="${compra.idCompra}">

                                            <div class="campo-formulario">

                                                <label>

                                                    Motivo del reembolso

                                                </label>

                                                <textarea
                                                    name="motivo"
                                                    maxlength="300"
                                                    required></textarea>

                                            </div>

                                            <div class="pedido-aviso">

                                                Registra esta operación
                                                únicamente cuando el proveedor
                                                haya devuelto efectivamente
                                                el importe correspondiente.

                                            </div>

                                            <label>

                                                <input type="checkbox"
                                                       required>

                                                Confirmo que el reembolso
                                                fue recibido.

                                            </label>

                                            <button type="submit"
                                                    class="btn btn-secundario">

                                                Registrar reembolso

                                            </button>

                                        </form>

                                    </details>

                                </c:if>

                                <c:if test="${compra.estado eq 'Pendiente'
                                              and compra.estadoPago ne 'Pagado'}">

                                    <details class="gestion-ingrediente">

                                        <summary>

                                            Cancelar compra

                                        </summary>

                                        <form method="POST"
                                              action="${pageContext.request.contextPath}/compras?accion=cancelar">

                                            <input type="hidden"
                                                   name="_csrf"
                                                   value="${fn:escapeXml(tokenFormulario)}">

                                            <input type="hidden"
                                                   name="idCompra"
                                                   value="${compra.idCompra}">

                                            <div class="campo-formulario">

                                                <label>

                                                    Motivo de cancelación

                                                </label>

                                                <textarea
                                                    name="motivo"
                                                    maxlength="300"
                                                    required></textarea>

                                            </div>

                                            <div class="pedido-aviso">

                                                La cancelación conserva
                                                el historial de la compra.

                                                Las compras recibidas
                                                requieren un procedimiento
                                                diferente de devolución.

                                            </div>

                                            <label>

                                                <input type="checkbox"
                                                       required>

                                                Confirmo la cancelación.

                                            </label>

                                            <button type="submit"
                                                    class="btn btn-peligro">

                                                Cancelar compra

                                            </button>

                                        </form>

                                    </details>

                                </c:if>

                                <c:if test="${compra.estado eq 'Recibida'}">

                                    <div class="pedido-aviso">

                                        La compra fue recibida.

                                        Consulta el módulo de inventario
                                        para revisar sus movimientos
                                        de entrada.

                                    </div>

                                    <a class="btn btn-secundario"
                                       href="${pageContext.request.contextPath}/inventario?accion=administrar">

                                        Consultar inventario

                                    </a>

                                </c:if>

                                <c:if test="${compra.estado eq 'Cancelada'}">

                                    <div class="pedido-aviso">

                                        Esta compra fue cancelada
                                        y se conserva como parte
                                        del historial de operaciones.

                                    </div>

                                </c:if>

                            </article>

                        </c:forEach>

                    </section>

                </c:if>

                <section class="dashboard-panel">

                    <div class="panel-heading">

                        <h3>Resumen financiero de compras</h3>

                    </div>

                    <div class="resumen-financiero">

                        <div class="resumen-financiero-fila">

                            <span>Compras del periodo</span>

                            <strong>

                                <c:choose>

                                    <c:when test="${comprasPeriodo ne null}">

                                        <fmt:formatNumber
                                            value="${comprasPeriodo}"
                                            type="currency"
                                            currencyCode="MXN"/>

                                    </c:when>

                                    <c:otherwise>—</c:otherwise>

                                </c:choose>

                            </strong>

                        </div>

                        <div class="resumen-financiero-fila">

                            <span>Compras recibidas del periodo</span>

                            <strong>

                                <c:choose>

                                    <c:when test="${comprasRecibidas ne null}">

                                        <fmt:formatNumber
                                            value="${comprasRecibidas}"
                                            type="currency"
                                            currencyCode="MXN"/>

                                    </c:when>

                                    <c:otherwise>—</c:otherwise>

                                </c:choose>

                            </strong>

                        </div>

                        <div class="resumen-financiero-fila">

                            <span>Compras pagadas en el periodo</span>

                            <strong>

                                <c:choose>

                                    <c:when test="${pagosPeriodo ne null}">

                                        <fmt:formatNumber
                                            value="${pagosPeriodo}"
                                            type="currency"
                                            currencyCode="MXN"/>

                                    </c:when>

                                    <c:otherwise>—</c:otherwise>

                                </c:choose>

                            </strong>

                        </div>

                        <div class="resumen-financiero-fila">

                            <span>Compras pendientes de pago</span>

                            <strong>

                                <c:choose>

                                    <c:when test="${saldoPendiente ne null}">

                                        <fmt:formatNumber
                                            value="${saldoPendiente}"
                                            type="currency"
                                            currencyCode="MXN"/>

                                    </c:when>

                                    <c:otherwise>—</c:otherwise>

                                </c:choose>

                            </strong>

                        </div>

                        <div class="resumen-financiero-fila">

                            <span>Compras vencidas</span>

                            <strong>

                                <c:choose>

                                    <c:when test="${saldoVencido ne null}">

                                        <fmt:formatNumber
                                            value="${saldoVencido}"
                                            type="currency"
                                            currencyCode="MXN"/>

                                    </c:when>

                                    <c:otherwise>—</c:otherwise>

                                </c:choose>

                            </strong>

                        </div>

                    </div>

                    <small>

                        Los indicadores de compras consideran
                        el periodo seleccionado.

                        Los saldos pendientes y vencidos
                        consideran todas las compras no canceladas.

                        El saldo vencido forma parte
                        del saldo pendiente.

                    </small>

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