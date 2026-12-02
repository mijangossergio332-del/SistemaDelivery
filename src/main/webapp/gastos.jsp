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

    String buscar =
        request.getParameter("buscar");

    String estado =
        request.getParameter("estado");

    String clasificacion =
        request.getParameter("clasificacion");

    String tipo =
        request.getParameter("tipo");

    String categoria =
        request.getParameter("categoria");

    String periodo =
        request.getParameter("periodo");

    buscar = buscar == null ? "" : buscar.trim();

    estado = estado == null ? "" : estado.trim();

    clasificacion = clasificacion == null
        ? "" : clasificacion.trim();

    tipo = tipo == null ? "" : tipo.trim();

    categoria = categoria == null
        ? "" : categoria.trim();

    periodo = periodo == null
        ? "mes" : periodo.trim();

    if (buscar.length() > 150) {
        buscar = buscar.substring(0, 150);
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

    List<Map<String, Object>> gastos =
        new ArrayList<>();

    List<Map<String, Object>> proveedores =
        new ArrayList<>();

    List<Map<String, Object>> resumenClasificacion =
        new ArrayList<>();

    List<String> categorias =
        new ArrayList<>();

    BigDecimal gastosPeriodo = null;
    BigDecimal gastosPagados = null;
    BigDecimal gastosPendientes = null;
    BigDecimal gastosVencidos = null;
    BigDecimal gastosFijos = null;
    BigDecimal gastosVariables = null;
    BigDecimal pagosPeriodo = null;

    Integer cantidadGastos = null;
    Integer cantidadPendientes = null;
    Integer cantidadVencidos = null;

    try (Connection cn = Conexion.getConexion()) {

        String sqlResumen =
            "SELECT " +
            "COALESCE(SUM(CASE WHEN estado <> 'Cancelado' " +
            "THEN importe ELSE 0 END), 0) AS total, " +
            "COALESCE(SUM(CASE WHEN estado = 'Pagado' " +
            "THEN importe ELSE 0 END), 0) AS pagados, " +
            "COALESCE(SUM(CASE WHEN tipo = 'Fijo' " +
            "AND estado <> 'Cancelado' " +
            "THEN importe ELSE 0 END), 0) AS fijos, " +
            "COALESCE(SUM(CASE WHEN tipo = 'Variable' " +
            "AND estado <> 'Cancelado' " +
            "THEN importe ELSE 0 END), 0) AS variables, " +
            "COUNT(CASE WHEN estado <> 'Cancelado' " +
            "THEN 1 END) AS cantidad " +
            "FROM gastos " +
            "WHERE fecha_gasto >= ? " +
            "AND fecha_gasto < ?";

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

                    gastosPeriodo =
                        rs.getBigDecimal("total");

                    gastosPagados =
                        rs.getBigDecimal("pagados");

                    gastosFijos =
                        rs.getBigDecimal("fijos");

                    gastosVariables =
                        rs.getBigDecimal("variables");

                    cantidadGastos =
                        rs.getInt("cantidad");

                }

            }

        }

        String sqlPendientes =
            "SELECT " +
            "COALESCE(SUM(importe), 0) AS pendientes, " +
            "COALESCE(SUM(CASE WHEN fecha_vencimiento < ? " +
            "THEN importe ELSE 0 END), 0) AS vencidos, " +
            "COUNT(*) AS cantidad_pendientes, " +
            "COUNT(CASE WHEN fecha_vencimiento < ? " +
            "THEN 1 END) AS cantidad_vencidos " +
            "FROM gastos WHERE estado = 'Pendiente'";

        try (
            PreparedStatement ps =
                cn.prepareStatement(sqlPendientes)
        ) {

            ps.setDate(1, java.sql.Date.valueOf(hoy));
            ps.setDate(2, java.sql.Date.valueOf(hoy));

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    gastosPendientes =
                        rs.getBigDecimal("pendientes");

                    gastosVencidos =
                        rs.getBigDecimal("vencidos");

                    cantidadPendientes =
                        rs.getInt("cantidad_pendientes");

                    cantidadVencidos =
                        rs.getInt("cantidad_vencidos");

                }

            }

        }

        String sqlPagos =
            "SELECT COALESCE(SUM(importe), 0) AS total " +
            "FROM gastos WHERE estado = 'Pagado' " +
            "AND fecha_pago >= ? AND fecha_pago < ?";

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

        String sqlClasificacion =
            "SELECT clasificacion, SUM(importe) AS total " +
            "FROM gastos WHERE estado <> 'Cancelado' " +
            "AND fecha_gasto >= ? AND fecha_gasto < ? " +
            "GROUP BY clasificacion ORDER BY total DESC";

        try (
            PreparedStatement ps =
                cn.prepareStatement(sqlClasificacion)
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

                while (rs.next()) {

                    Map<String, Object> fila =
                        new LinkedHashMap<>();

                    fila.put(
                        "clasificacion",
                        rs.getString("clasificacion")
                    );

                    fila.put(
                        "total",
                        rs.getBigDecimal("total")
                    );

                    resumenClasificacion.add(fila);

                }

            }

        }

    } catch (Exception e) {

        application.log(
            "Error consultando indicadores de gastos",
            e
        );

        errores.add(
            "No fue posible consultar todos los indicadores."
        );

    }

    try (Connection cn = Conexion.getConexion()) {

        String sql =
            "SELECT DISTINCT categoria FROM gastos " +
            "WHERE categoria IS NOT NULL " +
            "ORDER BY categoria";

        try (
            PreparedStatement ps =
                cn.prepareStatement(sql);

            ResultSet rs = ps.executeQuery()
        ) {

            while (rs.next()) {

                categorias.add(
                    rs.getString("categoria")
                );

            }

        }

        String sqlProveedores =
            "SELECT id_proveedor, nombre " +
            "FROM proveedores WHERE activo = 1 " +
            "ORDER BY nombre";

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
                    "nombre",
                    rs.getString("nombre")
                );

                proveedores.add(proveedor);

            }

        }

    } catch (Exception e) {

        application.log(
            "Error consultando catálogos de gastos",
            e
        );

        errores.add(
            "No fue posible consultar todos los catálogos."
        );

    }

    int pagina = 1;
    int registrosPorPagina = 15;
    int totalResultados = 0;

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

    int totalPaginas = 1;

    try (Connection cn = Conexion.getConexion()) {

        StringBuilder condiciones =
            new StringBuilder(
                " FROM gastos g " +
                "LEFT JOIN proveedores p " +
                "ON p.id_proveedor = g.id_proveedor " +
                "WHERE g.fecha_gasto >= ? " +
                "AND g.fecha_gasto < ? "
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
                "AND (g.folio LIKE ? " +
                "OR g.concepto LIKE ? " +
                "OR g.beneficiario LIKE ? " +
                "OR p.nombre LIKE ?) "
            );

            String patron = "%" + buscar + "%";

            parametros.add(patron);
            parametros.add(patron);
            parametros.add(patron);
            parametros.add(patron);

        }

        if (!estado.isEmpty()) {

            condiciones.append("AND g.estado = ? ");

            parametros.add(estado);

        }

        if (!clasificacion.isEmpty()) {

            condiciones.append(
                "AND g.clasificacion = ? "
            );

            parametros.add(clasificacion);

        }

        if (!tipo.isEmpty()) {

            condiciones.append("AND g.tipo = ? ");

            parametros.add(tipo);

        }

        if (!categoria.isEmpty()) {

            condiciones.append(
                "AND g.categoria = ? "
            );

            parametros.add(categoria);

        }

        try (
            PreparedStatement ps =
                cn.prepareStatement(
                    "SELECT COUNT(*) " +
                    condiciones.toString()
                )
        ) {

            for (int i = 0; i < parametros.size(); i++) {

                ps.setObject(i + 1, parametros.get(i));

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

        pagina = Math.min(pagina, totalPaginas);

        String sqlGastos =
            "SELECT g.*, p.nombre AS nombre_proveedor " +
            condiciones.toString() +
            "ORDER BY g.fecha_gasto DESC, " +
            "g.id_gasto DESC LIMIT ? OFFSET ?";

        try (
            PreparedStatement ps =
                cn.prepareStatement(sqlGastos)
        ) {

            int posicion = 1;

            for (Object parametro : parametros) {

                ps.setObject(posicion++, parametro);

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

                    Map<String, Object> gasto =
                        new LinkedHashMap<>();

                    gasto.put("idGasto",
                        rs.getInt("id_gasto"));

                    gasto.put("folio",
                        rs.getString("folio"));

                    gasto.put("idProveedor",
                        rs.getObject("id_proveedor"));

                    gasto.put("proveedor",
                        rs.getString("nombre_proveedor"));

                    gasto.put("concepto",
                        rs.getString("concepto"));

                    gasto.put("categoria",
                        rs.getString("categoria"));

                    gasto.put("clasificacion",
                        rs.getString("clasificacion"));

                    gasto.put("tipo",
                        rs.getString("tipo"));

                    gasto.put("beneficiario",
                        rs.getString("beneficiario"));

                    gasto.put("importe",
                        rs.getBigDecimal("importe"));

                    gasto.put("fechaGasto",
                        rs.getString("fecha_gasto"));

                    gasto.put("fechaVencimiento",
                        rs.getString("fecha_vencimiento"));

                    gasto.put("fechaPago",
                        rs.getString("fecha_pago"));

                    gasto.put("metodoPago",
                        rs.getString("metodo_pago"));

                    gasto.put("estado",
                        rs.getString("estado"));

                    gasto.put("comprobante",
                        rs.getString("comprobante"));

                    gasto.put("referencia",
                        rs.getString("referencia"));

                    gasto.put("referenciaPago",
                        rs.getString("referencia_pago"));

                    gasto.put("observaciones",
                        rs.getString("observaciones"));

                    java.sql.Date vencimiento =
                        rs.getDate("fecha_vencimiento");

                    boolean vencido =
                        "Pendiente".equals(
                            rs.getString("estado")
                        ) &&
                        vencimiento != null &&
                        vencimiento.toLocalDate().isBefore(hoy);

                    gasto.put("vencido", vencido);

                    gastos.add(gasto);

                }

            }

        }

    } catch (Exception e) {

        application.log(
            "Error consultando historial de gastos",
            e
        );

        errores.add(
            "No fue posible consultar el historial de gastos."
        );

    }

    request.setAttribute("gastos", gastos);

    request.setAttribute("proveedores", proveedores);

    request.setAttribute("categorias", categorias);

    request.setAttribute(
        "resumenClasificacion",
        resumenClasificacion
    );

    request.setAttribute(
        "gastosPeriodo",
        gastosPeriodo
    );

    request.setAttribute(
        "gastosPagados",
        gastosPagados
    );

    request.setAttribute(
        "gastosPendientes",
        gastosPendientes
    );

    request.setAttribute(
        "gastosVencidos",
        gastosVencidos
    );

    request.setAttribute(
        "gastosFijos",
        gastosFijos
    );

    request.setAttribute(
        "gastosVariables",
        gastosVariables
    );

    request.setAttribute(
        "pagosPeriodo",
        pagosPeriodo
    );

    request.setAttribute(
        "cantidadGastos",
        cantidadGastos
    );

    request.setAttribute(
        "cantidadPendientes",
        cantidadPendientes
    );

    request.setAttribute(
        "cantidadVencidos",
        cantidadVencidos
    );

    request.setAttribute("buscar", buscar);

    request.setAttribute(
        "estadoSeleccionado",
        estado
    );

    request.setAttribute(
        "clasificacionSeleccionada",
        clasificacion
    );

    request.setAttribute(
        "tipoSeleccionado",
        tipo
    );

    request.setAttribute(
        "categoriaSeleccionada",
        categoria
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

    request.setAttribute("paginaActual", pagina);

    request.setAttribute("totalPaginas", totalPaginas);

    request.setAttribute(
        "totalResultados",
        totalResultados
    );

    request.setAttribute("erroresGastos", errores);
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

    <title>Gastos | Dulce Placer</title>

    <link rel="stylesheet"
          href="${pageContext.request.contextPath}/estilos.css?v=5">

</head>

<body class="admin-page gastos-page">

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

                <a class="activo"
                   href="${pageContext.request.contextPath}/gastos?accion=administrar">
                    💳 Gastos
                </a>

                <a href="${pageContext.request.contextPath}/compras?accion=administrar">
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

                    <h2>Control de gastos</h2>

                    <p>
                        Administración de obligaciones y egresos
                    </p>

                </div>

                <span class="admin-role">
                    Administrador
                </span>

            </header>

            <div class="admin-content">

                <section class="welcome-panel">

                    <div>

                        <h2>Gastos de Dulce Placer</h2>

                        <p>

                            Registra y controla los gastos
                            necesarios para el funcionamiento
                            del negocio, identifica obligaciones
                            pendientes y analiza su impacto
                            financiero.

                        </p>

                    </div>

                    <div class="welcome-icon">
                        💳
                    </div>

                </section>

                <c:if test="${not empty erroresGastos}">

                    <div class="dashboard-alert"
                         role="alert">

                        <strong>
                            Información parcialmente disponible
                        </strong>

                        <ul>

                            <c:forEach var="error"
                                       items="${erroresGastos}">

                                <li>
                                    <c:out value="${error}"/>
                                </li>

                            </c:forEach>

                        </ul>

                    </div>

                </c:if>

                <section class="metrics-grid">

                    <article class="metric-card">

                        <div class="metric-icon red">
                            💳
                        </div>

                        <div class="metric-label">
                            Gastos del periodo
                        </div>

                        <strong class="metric-value">

                            <c:choose>

                                <c:when test="${gastosPeriodo ne null}">

                                    <fmt:formatNumber
                                        value="${gastosPeriodo}"
                                        type="currency"
                                        currencyCode="MXN"/>

                                </c:when>

                                <c:otherwise>—</c:otherwise>

                            </c:choose>

                        </strong>

                        <div class="metric-description">

                            <c:out value="${cantidadGastos}"
                                   default="—"/>

                            gastos registrados

                        </div>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon green">
                            ✓
                        </div>

                        <div class="metric-label">
                            Pagos realizados en el periodo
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
                            ⏳
                        </div>

                        <div class="metric-label">
                            Total pendiente de pago
                        </div>

                        <strong class="metric-value">

                            <c:choose>

                                <c:when test="${gastosPendientes ne null}">

                                    <fmt:formatNumber
                                        value="${gastosPendientes}"
                                        type="currency"
                                        currencyCode="MXN"/>

                                </c:when>

                                <c:otherwise>—</c:otherwise>

                            </c:choose>

                        </strong>

                        <div class="metric-description">

                            <c:out value="${cantidadPendientes}"
                                   default="—"/>

                            obligaciones pendientes

                        </div>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon red">
                            ⚠
                        </div>

                        <div class="metric-label">
                            Gastos vencidos
                        </div>

                        <strong class="metric-value">

                            <c:choose>

                                <c:when test="${gastosVencidos ne null}">

                                    <fmt:formatNumber
                                        value="${gastosVencidos}"
                                        type="currency"
                                        currencyCode="MXN"/>

                                </c:when>

                                <c:otherwise>—</c:otherwise>

                            </c:choose>

                        </strong>

                        <div class="metric-description">

                            <c:out value="${cantidadVencidos}"
                                   default="—"/>

                            pagos atrasados

                        </div>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon blue">
                            🏢
                        </div>

                        <div class="metric-label">
                            Gastos fijos del periodo
                        </div>

                        <strong class="metric-value">

                            <c:choose>

                                <c:when test="${gastosFijos ne null}">

                                    <fmt:formatNumber
                                        value="${gastosFijos}"
                                        type="currency"
                                        currencyCode="MXN"/>

                                </c:when>

                                <c:otherwise>—</c:otherwise>

                            </c:choose>

                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">
                            📊
                        </div>

                        <div class="metric-label">
                            Gastos variables del periodo
                        </div>

                        <strong class="metric-value">

                            <c:choose>

                                <c:when test="${gastosVariables ne null}">

                                    <fmt:formatNumber
                                        value="${gastosVariables}"
                                        type="currency"
                                        currencyCode="MXN"/>

                                </c:when>

                                <c:otherwise>—</c:otherwise>

                            </c:choose>

                        </strong>

                    </article>

                </section>

                <c:if test="${cantidadVencidos gt 0}">

                    <div class="dashboard-alert">

                        <strong>
                            Atención: existen obligaciones vencidas
                        </strong>

                        <p>

                            Actualmente hay

                            <c:out value="${cantidadVencidos}"/>

                            gastos cuya fecha de vencimiento
                            ya transcurrió.

                        </p>

                    </div>

                </c:if>

                <div class="section-heading">

                    <h3>Administración de gastos</h3>

                    <div class="acciones-superiores">

                        <a class="btn btn-secundario"
                           href="${pageContext.request.contextPath}/gastos?accion=administrar">

                            ↻ Actualizar

                        </a>

                        <a class="btn btn-primario"
                           href="#nuevo-gasto">

                            + Nuevo gasto

                        </a>

                        <a class="btn btn-secundario"
                           href="${pageContext.request.contextPath}/reportes?accion=administrar">

                            Ver reportes

                        </a>

                    </div>

                </div>

                <section class="dashboard-panel">

                    <div class="panel-heading">

                        <h3>Filtros de consulta</h3>

                    </div>

                    <form method="GET"
                          action="${pageContext.request.contextPath}/gastos">

                        <input type="hidden"
                               name="accion"
                               value="administrar">

                        <div class="form-grid">

                            <div class="campo-formulario">

                                <label for="buscar">
                                    Buscar gasto
                                </label>

                                <input type="search"
                                       id="buscar"
                                       name="buscar"
                                       maxlength="150"
                                       value="${fn:escapeXml(buscar)}"
                                       placeholder="Folio, concepto o beneficiario">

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
                                    Estado
                                </label>

                                <select id="estado"
                                        name="estado">

                                    <option value="">
                                        Todos los estados
                                    </option>

                                    <c:forEach var="opcion"
                                               items="${fn:split('Pendiente,Pagado,Cancelado', ',')}">

                                        <option value="${opcion}"
                                            ${estadoSeleccionado eq opcion ? 'selected' : ''}>

                                            <c:out value="${opcion}"/>

                                        </option>

                                    </c:forEach>

                                </select>

                            </div>

                            <div class="campo-formulario">

                                <label for="clasificacion">
                                    Clasificación
                                </label>

                                <select id="clasificacion"
                                        name="clasificacion">

                                    <option value="">
                                        Todas las clasificaciones
                                    </option>

                                    <c:forEach var="opcion"
                                               items="${fn:split('Administrativo,Operativo,Venta,Financiero', ',')}">

                                        <option value="${opcion}"
                                            ${clasificacionSeleccionada eq opcion ? 'selected' : ''}>

                                            <c:out value="${opcion}"/>

                                        </option>

                                    </c:forEach>

                                </select>

                            </div>

                            <div class="campo-formulario">

                                <label for="tipo">
                                    Tipo de gasto
                                </label>

                                <select id="tipo"
                                        name="tipo">

                                    <option value="">
                                        Todos los tipos
                                    </option>

                                    <option value="Fijo"
                                        ${tipoSeleccionado eq 'Fijo' ? 'selected' : ''}>
                                        Fijo
                                    </option>

                                    <option value="Variable"
                                        ${tipoSeleccionado eq 'Variable' ? 'selected' : ''}>
                                        Variable
                                    </option>

                                </select>

                            </div>

                            <div class="campo-formulario">

                                <label for="categoria">
                                    Categoría
                                </label>

                                <select id="categoria"
                                        name="categoria">

                                    <option value="">
                                        Todas las categorías
                                    </option>

                                    <c:forEach var="cat"
                                               items="${categorias}">

                                        <option value="${fn:escapeXml(cat)}"
                                            ${categoriaSeleccionada eq cat ? 'selected' : ''}>

                                            <c:out value="${cat}"/>

                                        </option>

                                    </c:forEach>

                                </select>

                            </div>

                        </div>

                        <small>

                            Selecciona el periodo personalizado
                            para utilizar las fechas inicial y final.

                        </small>

                        <div class="acciones-filtros">

                            <button type="submit"
                                    class="btn btn-primario">

                                Aplicar filtros

                            </button>

                            <a class="btn btn-secundario"
                               href="${pageContext.request.contextPath}/gastos?accion=administrar">

                                Limpiar filtros

                            </a>

                        </div>

                    </form>

                </section>

                <section class="dashboard-panel">

                    <div class="panel-heading">

                        <div>

                            <h3>Distribución de gastos</h3>

                            <p>

                                <c:out value="${fechaInicio}"/>

                                al

                                <c:out value="${fechaFin}"/>

                            </p>

                        </div>

                    </div>

                    <div class="resumen-financiero">

                        <c:forEach var="fila"
                                   items="${resumenClasificacion}">

                            <div class="resumen-financiero-fila">

                                <span>

                                    <c:out value="${fila.clasificacion}"/>

                                </span>

                                <strong>

                                    <fmt:formatNumber
                                        value="${fila.total}"
                                        type="currency"
                                        currencyCode="MXN"/>

                                </strong>

                            </div>

                        </c:forEach>

                        <div class="resumen-financiero-total">

                            <span>Total de gastos</span>

                            <strong>

                                <c:choose>

                                    <c:when test="${gastosPeriodo ne null}">

                                        <fmt:formatNumber
                                            value="${gastosPeriodo}"
                                            type="currency"
                                            currencyCode="MXN"/>

                                    </c:when>

                                    <c:otherwise>

                                        No disponible

                                    </c:otherwise>

                                </c:choose>

                            </strong>

                        </div>

                    </div>

                    <small>

                        El resumen considera el periodo completo
                        y excluye los gastos cancelados.

                        Los saldos pendientes y vencidos
                        consideran todas las obligaciones
                        registradas, independientemente del periodo.

                    </small>

                </section>

                <section class="dashboard-panel"
                         id="nuevo-gasto">

                    <div class="panel-heading">

                        <h3>Registrar nuevo gasto</h3>

                    </div>

                    <details class="gestion-ingrediente">

                        <summary>

                            Capturar información del gasto

                        </summary>

                        <form method="POST"
                              action="${pageContext.request.contextPath}/gastos?accion=registrar">

                            <input type="hidden"
                                   name="_csrf"
                                   value="${fn:escapeXml(tokenFormulario)}">

                            <input type="hidden"
                                   name="estado"
                                   value="Pendiente">

                            <div class="form-grid">

                                <div class="campo-formulario">

                                    <label for="nuevo-concepto">
                                        Concepto
                                    </label>

                                    <input type="text"
                                           id="nuevo-concepto"
                                           name="concepto"
                                           maxlength="200"
                                           placeholder="Ej. Pago de renta del local"
                                           required>

                                </div>

                                <div class="campo-formulario">

                                    <label for="nueva-categoria">
                                        Categoría
                                    </label>

                                    <input type="text"
                                           id="nueva-categoria"
                                           name="categoria"
                                           list="categorias-gastos"
                                           maxlength="100"
                                           required>

                                    <datalist id="categorias-gastos">

                                        <option value="Renta">
                                        <option value="Electricidad">
                                        <option value="Agua">
                                        <option value="Gas">
                                        <option value="Internet">
                                        <option value="Sueldos">
                                        <option value="Publicidad">
                                        <option value="Transporte">
                                        <option value="Mantenimiento">
                                        <option value="Comisiones">
                                        <option value="Servicios profesionales">
                                        <option value="Limpieza">
                                        <option value="Otros">

                                        <c:forEach var="cat"
                                                   items="${categorias}">

                                            <option value="${fn:escapeXml(cat)}">

                                        </c:forEach>

                                    </datalist>

                                </div>

                                <div class="campo-formulario">

                                    <label for="nueva-clasificacion">
                                        Clasificación
                                    </label>

                                    <select id="nueva-clasificacion"
                                            name="clasificacion"
                                            required>

                                        <option value="">
                                            Seleccionar
                                        </option>

                                        <option value="Administrativo">
                                            Administrativo
                                        </option>

                                        <option value="Operativo">
                                            Operativo
                                        </option>

                                        <option value="Venta">
                                            Venta
                                        </option>

                                        <option value="Financiero">
                                            Financiero
                                        </option>

                                    </select>

                                </div>

                                <div class="campo-formulario">

                                    <label for="nuevo-tipo">
                                        Tipo de gasto
                                    </label>

                                    <select id="nuevo-tipo"
                                            name="tipo"
                                            required>

                                        <option value="">
                                            Seleccionar
                                        </option>

                                        <option value="Fijo">
                                            Fijo
                                        </option>

                                        <option value="Variable">
                                            Variable
                                        </option>

                                    </select>

                                </div>

                                <div class="campo-formulario">

                                    <label for="nuevo-proveedor">
                                        Proveedor
                                    </label>

                                    <select id="nuevo-proveedor"
                                            name="idProveedor">

                                        <option value="">
                                            Sin proveedor asociado
                                        </option>

                                        <c:forEach var="proveedor"
                                                   items="${proveedores}">

                                            <option value="${proveedor.idProveedor}">

                                                <c:out value="${proveedor.nombre}"/>

                                            </option>

                                        </c:forEach>

                                    </select>

                                </div>

                                <div class="campo-formulario">

                                    <label for="nuevo-beneficiario">
                                        Beneficiario
                                    </label>

                                    <input type="text"
                                           id="nuevo-beneficiario"
                                           name="beneficiario"
                                           maxlength="150"
                                           required>

                                </div>

                                <div class="campo-formulario">

                                    <label for="nuevo-importe">
                                        Importe en MXN
                                    </label>

                                    <input type="number"
                                           id="nuevo-importe"
                                           name="importe"
                                           min="0.01"
                                           step="0.01"
                                           required>

                                </div>

                                <div class="campo-formulario">

                                    <label for="nueva-fecha">
                                        Fecha del gasto
                                    </label>

                                    <input type="date"
                                           id="nueva-fecha"
                                           name="fechaGasto"
                                           value="${fechaActual}"
                                           max="${fechaActual}"
                                           required>

                                </div>

                                <div class="campo-formulario">

                                    <label for="nuevo-vencimiento">
                                        Fecha de vencimiento
                                    </label>

                                    <input type="date"
                                           id="nuevo-vencimiento"
                                           name="fechaVencimiento">

                                </div>

                                <div class="campo-formulario">

                                    <label for="nuevo-comprobante">
                                        Comprobante
                                    </label>

                                    <input type="text"
                                           id="nuevo-comprobante"
                                           name="comprobante"
                                           maxlength="200"
                                           placeholder="Número de factura o recibo">

                                </div>

                                <div class="campo-formulario">

                                    <label for="nueva-referencia">
                                        Referencia
                                    </label>

                                    <input type="text"
                                           id="nueva-referencia"
                                           name="referencia"
                                           maxlength="100">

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

                                El gasto se registrará inicialmente
                                como pendiente.

                                Una vez realizado el pago, deberá
                                confirmarse mediante la opción
                                Registrar pago.

                                Las compras de ingredientes
                                deben registrarse en el módulo
                                de compras para evitar duplicidades.

                            </div>

                            <label>

                                <input type="checkbox"
                                       required>

                                Confirmo que la información
                                capturada es correcta.

                            </label>

                            <button type="submit"
                                    class="btn btn-primario">

                                Registrar gasto

                            </button>

                        </form>

                    </details>

                </section>

                <section class="dashboard-panel">

                    <div class="panel-heading">

                        <h3>Historial de gastos</h3>

                        <span>

                            <c:out value="${totalResultados}"/>

                            resultados

                        </span>

                    </div>

                    <c:choose>

                        <c:when test="${empty gastos}">

                            <div class="empty-state">

                                <div class="empty-state-icon">
                                    💳
                                </div>

                                <h3>No hay gastos para mostrar</h3>

                                <p>

                                    No se encontraron registros
                                    con los filtros seleccionados.

                                </p>

                            </div>

                        </c:when>

                        <c:otherwise>

                            <div class="table-container">

                                <table class="dashboard-table">

                                    <thead>

                                        <tr>

                                            <th>Folio</th>
                                            <th>Concepto</th>
                                            <th>Categoría</th>
                                            <th>Clasificación</th>
                                            <th>Tipo</th>
                                            <th>Beneficiario</th>
                                            <th>Fecha</th>
                                            <th>Vencimiento</th>
                                            <th>Importe</th>
                                            <th>Estado</th>
                                            <th>Acciones</th>

                                        </tr>

                                    </thead>

                                    <tbody>

                                        <c:forEach var="gasto"
                                                   items="${gastos}">

                                            <tr>

                                                <td>

                                                    <strong>

                                                        <c:out value="${gasto.folio}"/>

                                                    </strong>

                                                </td>

                                                <td>

                                                    <c:out value="${gasto.concepto}"/>

                                                </td>

                                                <td>

                                                    <c:out value="${gasto.categoria}"/>

                                                </td>

                                                <td>

                                                    <c:out value="${gasto.clasificacion}"/>

                                                </td>

                                                <td>

                                                    <c:out value="${gasto.tipo}"/>

                                                </td>

                                                <td>

                                                    <c:out value="${gasto.beneficiario}"/>

                                                </td>

                                                <td>

                                                    <c:out value="${gasto.fechaGasto}"/>

                                                </td>

                                                <td>

                                                    <c:out value="${gasto.fechaVencimiento}"
                                                           default="Sin vencimiento"/>

                                                </td>

                                                <td>

                                                    <strong>

                                                        <fmt:formatNumber
                                                            value="${gasto.importe}"
                                                            type="currency"
                                                            currencyCode="MXN"/>

                                                    </strong>

                                                </td>

                                                <td>

                                                    <c:choose>

                                                        <c:when test="${gasto.vencido}">

                                                            <span class="status-label status-agotado">
                                                                Vencido
                                                            </span>

                                                        </c:when>

                                                        <c:when test="${gasto.estado eq 'Pagado'}">

                                                            <span class="status-label status-listo">
                                                                Pagado
                                                            </span>

                                                        </c:when>

                                                        <c:when test="${gasto.estado eq 'Pendiente'}">

                                                            <span class="status-label status-pendiente">
                                                                Pendiente
                                                            </span>

                                                        </c:when>

                                                        <c:otherwise>

                                                            <span class="status-label status-inactivo">

                                                                <c:out value="${gasto.estado}"/>

                                                            </span>

                                                        </c:otherwise>

                                                    </c:choose>

                                                </td>

                                                <td>

                                                    <a class="btn btn-secundario"
                                                       href="#gasto-${gasto.idGasto}">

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
                                       value="/gastos">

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

                                    <c:param name="clasificacion"
                                             value="${clasificacionSeleccionada}"/>

                                    <c:param name="tipo"
                                             value="${tipoSeleccionado}"/>

                                    <c:param name="categoria"
                                             value="${categoriaSeleccionada}"/>

                                </c:url>

                                <a class="btn btn-secundario"
                                   href="${fn:escapeXml(urlAnterior)}">

                                    Anterior

                                </a>

                            </c:if>

                            <c:if test="${paginaActual lt totalPaginas}">

                                <c:url var="urlSiguiente"
                                       value="/gastos">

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

                                    <c:param name="clasificacion"
                                             value="${clasificacionSeleccionada}"/>

                                    <c:param name="tipo"
                                             value="${tipoSeleccionado}"/>

                                    <c:param name="categoria"
                                             value="${categoriaSeleccionada}"/>

                                </c:url>

                                <a class="btn btn-secundario"
                                   href="${fn:escapeXml(urlSiguiente)}">

                                    Siguiente

                                </a>

                            </c:if>

                        </div>

                    </div>

                </section>

                <c:if test="${not empty gastos}">

                    <div class="section-heading">

                        <h3>Gestión individual de gastos</h3>

                    </div>

                    <section class="gastos-grid">

                        <c:forEach var="gasto"
                                   items="${gastos}">

                            <article class="gasto-card"
                                     id="gasto-${gasto.idGasto}">

                                <div class="venta-card-header">

                                    <div>

                                        <small>

                                            <c:out value="${gasto.folio}"/>

                                        </small>

                                        <h4>

                                            <c:out value="${gasto.concepto}"/>

                                        </h4>

                                    </div>

                                    <span class="status-label
                                        ${gasto.vencido
                                            ? 'status-agotado'
                                            : gasto.estado eq 'Pagado'
                                            ? 'status-listo'
                                            : gasto.estado eq 'Pendiente'
                                            ? 'status-pendiente'
                                            : 'status-inactivo'}">

                                        <c:out value="${gasto.vencido ? 'Vencido' : gasto.estado}"/>

                                    </span>

                                </div>

                                <div class="venta-card-total">

                                    <small>Importe del gasto</small>

                                    <strong>

                                        <fmt:formatNumber
                                            value="${gasto.importe}"
                                            type="currency"
                                            currencyCode="MXN"/>

                                    </strong>

                                </div>

                                <div class="venta-card-datos">

                                    <div class="seguimiento-dato">

                                        <span>Clasificación</span>

                                        <strong>

                                            <c:out value="${gasto.clasificacion}"/>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Tipo</span>

                                        <strong>

                                            <c:out value="${gasto.tipo}"/>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Beneficiario</span>

                                        <strong>

                                            <c:out value="${gasto.beneficiario}"/>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Proveedor</span>

                                        <strong>

                                            <c:out value="${gasto.proveedor}"
                                                   default="Sin proveedor"/>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Fecha de vencimiento</span>

                                        <strong>

                                            <c:out value="${gasto.fechaVencimiento}"
                                                   default="No registrada"/>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Fecha de pago</span>

                                        <strong>

                                            <c:out value="${gasto.fechaPago}"
                                                   default="Sin pago registrado"/>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Método de pago</span>

                                        <strong>

                                            <c:out value="${gasto.metodoPago}"
                                                   default="No registrado"/>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Comprobante</span>

                                        <strong>

                                            <c:out value="${gasto.comprobante}"
                                                   default="Sin comprobante"/>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Referencia de pago</span>

                                        <strong>

                                            <c:out value="${gasto.referenciaPago}"
                                                   default="No registrada"/>

                                        </strong>

                                    </div>

                                </div>

                                <c:if test="${not empty gasto.observaciones}">

                                    <div class="venta-observaciones">

                                        <strong>Observaciones</strong>

                                        <p>

                                            <c:out value="${gasto.observaciones}"/>

                                        </p>

                                    </div>

                                </c:if>

                                <c:if test="${gasto.estado eq 'Pendiente'}">

                                    <details class="gestion-ingrediente">

                                        <summary>

                                            Registrar pago

                                        </summary>

                                        <form method="POST"
                                              action="${pageContext.request.contextPath}/gastos?accion=registrarPago">

                                            <input type="hidden"
                                                   name="_csrf"
                                                   value="${fn:escapeXml(tokenFormulario)}">

                                            <input type="hidden"
                                                   name="idGasto"
                                                   value="${gasto.idGasto}">

                                            <div class="campo-formulario">

                                                <label>

                                                    Método de pago

                                                </label>

                                                <select name="metodoPago"
                                                        required>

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

                                                <label>

                                                    Fecha de pago

                                                </label>

                                                <input type="date"
                                                       name="fechaPago"
                                                       value="${fechaActual}"
                                                       max="${fechaActual}"
                                                       required>

                                            </div>

                                            <div class="campo-formulario">

                                                <label>

                                                    Referencia de pago

                                                </label>

                                                <input type="text"
                                                       name="referenciaPago"
                                                       maxlength="100">

                                            </div>

                                            <div class="pedido-aviso">

                                                Esta operación confirma
                                                el pago total del gasto.

                                                No se contemplan abonos
                                                parciales en este módulo.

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

                                    <details class="gestion-ingrediente">

                                        <summary>

                                            Editar información

                                        </summary>

                                        <form method="POST"
                                              action="${pageContext.request.contextPath}/gastos?accion=actualizar">

                                            <input type="hidden"
                                                   name="_csrf"
                                                   value="${fn:escapeXml(tokenFormulario)}">

                                            <input type="hidden"
                                                   name="idGasto"
                                                   value="${gasto.idGasto}">

                                            <input type="hidden"
                                                   name="estado"
                                                   value="Pendiente">

                                            <div class="campo-formulario">

                                                <label>Concepto</label>

                                                <input type="text"
                                                       name="concepto"
                                                       maxlength="200"
                                                       value="${fn:escapeXml(gasto.concepto)}"
                                                       required>

                                            </div>

                                            <div class="campo-formulario">

                                                <label>Categoría</label>

                                                <input type="text"
                                                       name="categoria"
                                                       maxlength="100"
                                                       value="${fn:escapeXml(gasto.categoria)}"
                                                       required>

                                            </div>

                                            <div class="campo-formulario">

                                                <label>Clasificación</label>

                                                <select name="clasificacion"
                                                        required>

                                                    <c:forEach var="opcion"
                                                               items="${fn:split('Administrativo,Operativo,Venta,Financiero', ',')}">

                                                        <option value="${opcion}"
                                                            ${gasto.clasificacion eq opcion ? 'selected' : ''}>

                                                            <c:out value="${opcion}"/>

                                                        </option>

                                                    </c:forEach>

                                                </select>

                                            </div>

                                            <div class="campo-formulario">

                                                <label>Tipo</label>

                                                <select name="tipo"
                                                        required>

                                                    <option value="Fijo"
                                                        ${gasto.tipo eq 'Fijo' ? 'selected' : ''}>

                                                        Fijo

                                                    </option>

                                                    <option value="Variable"
                                                        ${gasto.tipo eq 'Variable' ? 'selected' : ''}>

                                                        Variable

                                                    </option>

                                                </select>

                                            </div>

                                            <div class="campo-formulario">

                                                <label>Proveedor</label>

                                                <select name="idProveedor">

                                                    <option value="">

                                                        Sin proveedor

                                                    </option>

                                                    <c:forEach var="proveedor"
                                                               items="${proveedores}">

                                                        <option value="${proveedor.idProveedor}"
                                                            ${gasto.idProveedor eq proveedor.idProveedor ? 'selected' : ''}>

                                                            <c:out value="${proveedor.nombre}"/>

                                                        </option>

                                                    </c:forEach>

                                                </select>

                                            </div>

                                            <div class="campo-formulario">

                                                <label>Beneficiario</label>

                                                <input type="text"
                                                       name="beneficiario"
                                                       maxlength="150"
                                                       value="${fn:escapeXml(gasto.beneficiario)}"
                                                       required>

                                            </div>

                                            <div class="campo-formulario">

                                                <label>Importe</label>

                                                <input type="number"
                                                       name="importe"
                                                       min="0.01"
                                                       step="0.01"
                                                       value="${gasto.importe}"
                                                       required>

                                            </div>

                                            <div class="campo-formulario">

                                                <label>Fecha del gasto</label>

                                                <input type="date"
                                                       name="fechaGasto"
                                                       value="${fn:escapeXml(gasto.fechaGasto)}"
                                                       max="${fechaActual}"
                                                       required>

                                            </div>

                                            <div class="campo-formulario">

                                                <label>Fecha de vencimiento</label>

                                                <input type="date"
                                                       name="fechaVencimiento"
                                                       value="${fn:escapeXml(gasto.fechaVencimiento)}">

                                            </div>

                                            <div class="campo-formulario">

                                                <label>Comprobante</label>

                                                <input type="text"
                                                       name="comprobante"
                                                       maxlength="200"
                                                       value="${fn:escapeXml(gasto.comprobante)}">

                                            </div>

                                            <div class="campo-formulario">

                                                <label>Referencia</label>

                                                <input type="text"
                                                       name="referencia"
                                                       maxlength="100"
                                                       value="${fn:escapeXml(gasto.referencia)}">

                                            </div>

                                            <div class="campo-formulario">

                                                <label>Observaciones</label>

                                                <textarea
                                                    name="observaciones"
                                                    maxlength="500"><c:out value="${gasto.observaciones}"/></textarea>

                                            </div>

                                            <button type="submit"
                                                    class="btn btn-primario">

                                                Guardar cambios

                                            </button>

                                        </form>

                                    </details>

                                    <details class="gestion-ingrediente">

                                        <summary>

                                            Cancelar gasto

                                        </summary>

                                        <form method="POST"
                                              action="${pageContext.request.contextPath}/gastos?accion=cancelar">

                                            <input type="hidden"
                                                   name="_csrf"
                                                   value="${fn:escapeXml(tokenFormulario)}">

                                            <input type="hidden"
                                                   name="idGasto"
                                                   value="${gasto.idGasto}">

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

                                                La cancelación no elimina
                                                el registro histórico.

                                                El gasto dejará de formar
                                                parte de las obligaciones
                                                pendientes y de los totales
                                                de gastos activos.

                                            </div>

                                            <label>

                                                <input type="checkbox"
                                                       required>

                                                Confirmo la cancelación.

                                            </label>

                                            <button type="submit"
                                                    class="btn btn-peligro">

                                                Cancelar gasto

                                            </button>

                                        </form>

                                    </details>

                                </c:if>

                                <c:if test="${gasto.estado eq 'Pagado'}">

                                    <div class="pedido-aviso">

                                        El gasto ya fue pagado.

                                        Su información se conserva
                                        para mantener la trazabilidad
                                        de la operación.

                                    </div>

                                </c:if>

                                <c:if test="${gasto.estado eq 'Cancelado'}">

                                    <div class="pedido-aviso">

                                        Este gasto fue cancelado
                                        y se conserva únicamente
                                        como registro histórico.

                                    </div>

                                </c:if>

                            </article>

                        </c:forEach>

                    </section>

                </c:if>

                <footer class="admin-footer">

                    Dulce Placer |
                    Sistema de Gestión de Pedidos y Ventas en Línea

                </footer>

            </div>

        </main>

    </div>

</body>

</html>