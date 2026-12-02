<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="seguridad.SesionUtil"%>
<%@page import="seguridad.CsrfFilter"%>
<%@page import="dao.VentaDAO"%>
<%@page import="dao.ProductoDAO"%>
<%@page import="modelo.Venta"%>
<%@page import="java.util.List"%>
<%@page import="java.util.ArrayList"%>
<%@page import="java.time.LocalDate"%>
<%@page import="java.math.BigDecimal"%>
<%@page import="java.util.Locale"%>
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

    if (!SesionUtil.esPersonal(request)) {

        response.sendError(403);

        return;

    }

    response.setHeader(
        "Cache-Control",
        "no-store, no-cache, must-revalidate"
    );

    boolean administrador =
        SesionUtil.esAdministrador(request);

    request.setAttribute(
        "esAdministrador",
        administrador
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

    String canal =
        request.getParameter("canal");

    String metodoPago =
        request.getParameter("metodoPago");

    String periodo =
        request.getParameter("periodo");

    buscar = buscar == null ? "" : buscar.trim();

    estado = estado == null ? "" : estado.trim();

    canal = canal == null ? "" : canal.trim();

    metodoPago = metodoPago == null
        ? "" : metodoPago.trim();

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
                    fechaInicio.isBefore(
                        hoy.minusYears(5)
                    )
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

    VentaDAO ventaDAO = new VentaDAO();

    BigDecimal ventasHoy = null;

    BigDecimal cobrosHoy = null;

    BigDecimal ventasMes = null;

    BigDecimal utilidadHoy = null;

    BigDecimal utilidadMes = null;

    BigDecimal saldoPendiente = null;

    BigDecimal ingresosNetos = null;

    BigDecimal costoVentas = null;

    BigDecimal utilidadBruta = null;

    BigDecimal margenBruto = null;

    BigDecimal ticketPromedio = null;

    Integer totalVentas = null;

    Integer cantidadVentasHoy = null;

    Integer ventasPendientes = null;

    Integer ventasCanceladas = null;

    Integer ventasSinCosto = null;

    List<Venta> ventas =
        new ArrayList<>();

    try {

        ventasHoy =
            ventaDAO.obtenerVentasHoy();

        cobrosHoy =
            ventaDAO.obtenerCobrosHoy();

        ventasMes =
            ventaDAO.obtenerVentasMes();

        utilidadHoy =
            ventaDAO.obtenerUtilidadHoy();

        utilidadMes =
            ventaDAO.obtenerUtilidadMes();

        saldoPendiente =
            ventaDAO.obtenerSaldoPendiente();

        totalVentas =
            ventaDAO.contarVentas();

        cantidadVentasHoy =
            ventaDAO.contarVentasHoy();

        ventasPendientes =
            ventaDAO.contarPendientes();

        ventasCanceladas =
            ventaDAO.contarCanceladas();

        ventasSinCosto =
            ventaDAO.contarVentasSinCosto();

    } catch (Exception e) {

        application.log(
            "Error consultando indicadores de ventas",
            e
        );

        errores.add(
            "No fue posible consultar todos los indicadores."
        );

    }

    try {

        ingresosNetos =
            ventaDAO.obtenerIngresosNetos(
                fechaInicio,
                fechaFin
            );

        costoVentas =
            ventaDAO.obtenerCostoVentas(
                fechaInicio,
                fechaFin
            );

        utilidadBruta =
            ventaDAO.obtenerUtilidadBruta(
                fechaInicio,
                fechaFin
            );

        margenBruto =
            ventaDAO.obtenerMargenBruto(
                fechaInicio,
                fechaFin
            );

        ticketPromedio =
            ventaDAO.obtenerTicketPromedio(
                fechaInicio,
                fechaFin
            );

    } catch (Exception e) {

        application.log(
            "Error consultando resumen financiero",
            e
        );

        errores.add(
            "No fue posible obtener el resumen financiero."
        );

    }

    try {

        List<Venta> registros =
            ventaDAO.listarPorPeriodo(
                fechaInicio,
                fechaFin
            );

        String textoBusqueda =
            buscar.toLowerCase(Locale.ROOT);

        for (Venta venta : registros) {

            String textoVenta = (
                String.valueOf(venta.getFolio()) + " " +
                String.valueOf(venta.getIdVenta()) + " " +
                String.valueOf(venta.getIdPedido()) + " " +
                String.valueOf(venta.getIdCliente())
            ).toLowerCase(Locale.ROOT);

            boolean coincideBusqueda =
                textoBusqueda.isEmpty() ||
                textoVenta.contains(textoBusqueda);

            boolean coincideEstado =
                estado.isEmpty() ||
                estado.equalsIgnoreCase(
                    venta.getEstado()
                );

            boolean coincideCanal =
                canal.isEmpty() ||
                canal.equalsIgnoreCase(
                    venta.getCanal()
                );

            boolean coincidePago =
                metodoPago.isEmpty() ||
                metodoPago.equalsIgnoreCase(
                    venta.getMetodoPago()
                );

            if (
                coincideBusqueda &&
                coincideEstado &&
                coincideCanal &&
                coincidePago
            ) {

                ventas.add(venta);

            }

        }

        ventas.sort(
            (a, b) -> Integer.compare(
                b.getIdVenta(),
                a.getIdVenta()
            )
        );

    } catch (Exception e) {

        application.log(
            "Error consultando historial de ventas",
            e
        );

        errores.add(
            "No fue posible consultar el historial de ventas."
        );

    }

    int pagina = 1;

    int registrosPorPagina = 15;

    try {

        String parametroPagina =
            request.getParameter("pagina");

        if (parametroPagina != null) {

            pagina = Math.max(
                1,
                Integer.parseInt(parametroPagina)
            );

        }

    } catch (NumberFormatException e) {

        pagina = 1;

    }

    int totalResultados = ventas.size();

    int totalPaginas = Math.max(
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

    int desde = Math.min(
        (pagina - 1) * registrosPorPagina,
        totalResultados
    );

    int hasta = Math.min(
        desde + registrosPorPagina,
        totalResultados
    );

    request.setAttribute(
        "ventas",
        new ArrayList<>(
            ventas.subList(desde, hasta)
        )
    );

    request.setAttribute("ventasHoy", ventasHoy);

    request.setAttribute("cobrosHoy", cobrosHoy);

    request.setAttribute("ventasMes", ventasMes);

    request.setAttribute("utilidadHoy", utilidadHoy);

    request.setAttribute("utilidadMes", utilidadMes);

    request.setAttribute(
        "saldoPendiente",
        saldoPendiente
    );

    request.setAttribute(
        "ingresosNetos",
        ingresosNetos
    );

    request.setAttribute("costoVentas", costoVentas);

    request.setAttribute(
        "utilidadBruta",
        utilidadBruta
    );

    request.setAttribute("margenBruto", margenBruto);

    request.setAttribute(
        "ticketPromedio",
        ticketPromedio
    );

    request.setAttribute("totalVentas", totalVentas);

    request.setAttribute(
        "cantidadVentasHoy",
        cantidadVentasHoy
    );

    request.setAttribute(
        "ventasPendientes",
        ventasPendientes
    );

    request.setAttribute(
        "ventasCanceladas",
        ventasCanceladas
    );

    request.setAttribute(
        "ventasSinCosto",
        ventasSinCosto
    );

    request.setAttribute("buscar", buscar);

    request.setAttribute(
        "estadoSeleccionado",
        estado
    );

    request.setAttribute(
        "canalSeleccionado",
        canal
    );

    request.setAttribute(
        "metodoSeleccionado",
        metodoPago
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

    request.setAttribute(
        "totalPaginas",
        totalPaginas
    );

    request.setAttribute(
        "totalResultados",
        totalResultados
    );

    request.setAttribute(
        "registroInicial",
        totalResultados == 0 ? 0 : desde + 1
    );

    request.setAttribute("registroFinal", hasta);

    request.setAttribute("erroresVentas", errores);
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

    <title>Ventas | Dulce Placer</title>

    <link rel="stylesheet"
          href="${pageContext.request.contextPath}/estilos.css?v=5">

</head>

<body class="admin-page ventas-page">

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

                <c:choose>

                    <c:when test="${esAdministrador}">

                        <a href="${pageContext.request.contextPath}/administrador.jsp">

                            🏠 Panel principal

                        </a>

                    </c:when>

                    <c:otherwise>

                        <a href="${pageContext.request.contextPath}/vendedor.jsp">

                            🏠 Panel principal

                        </a>

                    </c:otherwise>

                </c:choose>

                <div class="menu-label">

                    Operaciones

                </div>

                <a href="${pageContext.request.contextPath}/pedidos?accion=administrar">

                    📋 Pedidos

                </a>

                <a href="${pageContext.request.contextPath}/pedidos?accion=activos">

                    👨‍🍳 Preparación

                </a>

                <c:if test="${esAdministrador}">

                    <a href="${pageContext.request.contextPath}/productos?accion=administrar">

                        🧁 Productos

                    </a>

                </c:if>

                <a href="${pageContext.request.contextPath}/inventario?accion=administrar">

                    📦 Inventario

                </a>

                <a class="activo"
                   href="${pageContext.request.contextPath}/ventas?accion=administrar">

                    💵 Ventas

                </a>

                <c:if test="${esAdministrador}">

                    <div class="menu-label">

                        Administración

                    </div>

                    <a href="${pageContext.request.contextPath}/gastos?accion=administrar">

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

                </c:if>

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

                    <span>

                        ${esAdministrador
                            ? 'Administrador'
                            : 'Vendedor / Preparador'}

                    </span>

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

                    <h2>Control de ventas</h2>

                    <p>

                        Administración de ingresos y operaciones comerciales

                    </p>

                </div>

                <span class="admin-role">

                    ${esAdministrador
                        ? 'Administrador'
                        : 'Vendedor'}

                </span>

            </header>

            <div class="admin-content">

                <section class="welcome-panel">

                    <div>

                        <h2>Ventas de Dulce Placer</h2>

                        <p>

                            Consulta los ingresos,
                            registra cobros y analiza
                            el comportamiento comercial
                            del establecimiento.

                        </p>

                    </div>

                    <div class="welcome-icon">

                        💵

                    </div>

                </section>

                <c:if test="${not empty erroresVentas}">

                    <div class="dashboard-alert"
                         role="alert">

                        <strong>

                            Información parcialmente disponible

                        </strong>

                        <ul>

                            <c:forEach var="error"
                                       items="${erroresVentas}">

                                <li>

                                    <c:out value="${error}"/>

                                </li>

                            </c:forEach>

                        </ul>

                    </div>

                </c:if>

                <section class="metrics-grid">

                    <article class="metric-card">

                        <div class="metric-icon green">

                            💵

                        </div>

                        <div class="metric-label">

                            Ventas de hoy

                        </div>

                        <strong class="metric-value">

                            <c:choose>

                                <c:when test="${ventasHoy ne null}">

                                    <fmt:formatNumber
                                        value="${ventasHoy}"
                                        type="currency"
                                        currencyCode="MXN"/>

                                </c:when>

                                <c:otherwise>

                                    —

                                </c:otherwise>

                            </c:choose>

                        </strong>

                        <div class="metric-description">

                            <c:out value="${cantidadVentasHoy}"
                                   default="—"/>

                            operaciones registradas

                        </div>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon blue">

                            💳

                        </div>

                        <div class="metric-label">

                            Cobros de hoy

                        </div>

                        <strong class="metric-value">

                            <c:choose>

                                <c:when test="${cobrosHoy ne null}">

                                    <fmt:formatNumber
                                        value="${cobrosHoy}"
                                        type="currency"
                                        currencyCode="MXN"/>

                                </c:when>

                                <c:otherwise>

                                    —

                                </c:otherwise>

                            </c:choose>

                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">

                            📈

                        </div>

                        <div class="metric-label">

                            Ventas del mes

                        </div>

                        <strong class="metric-value">

                            <c:choose>

                                <c:when test="${ventasMes ne null}">

                                    <fmt:formatNumber
                                        value="${ventasMes}"
                                        type="currency"
                                        currencyCode="MXN"/>

                                </c:when>

                                <c:otherwise>

                                    —

                                </c:otherwise>

                            </c:choose>

                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon yellow">

                            ⏳

                        </div>

                        <div class="metric-label">

                            Saldo pendiente de cobro

                        </div>

                        <strong class="metric-value">

                            <c:choose>

                                <c:when test="${saldoPendiente ne null}">

                                    <fmt:formatNumber
                                        value="${saldoPendiente}"
                                        type="currency"
                                        currencyCode="MXN"/>

                                </c:when>

                                <c:otherwise>

                                    —

                                </c:otherwise>

                            </c:choose>

                        </strong>

                        <div class="metric-description">

                            <c:out value="${ventasPendientes}"
                                   default="—"/>

                            ventas pendientes

                        </div>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon green">

                            📊

                        </div>

                        <div class="metric-label">

                            Utilidad bruta de hoy

                        </div>

                        <strong class="metric-value">

                            <c:choose>

                                <c:when test="${utilidadHoy ne null}">

                                    <fmt:formatNumber
                                        value="${utilidadHoy}"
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

                        <div class="metric-icon green">

                            💰

                        </div>

                        <div class="metric-label">

                            Utilidad bruta mensual

                        </div>

                        <strong class="metric-value">

                            <c:choose>

                                <c:when test="${utilidadMes ne null}">

                                    <fmt:formatNumber
                                        value="${utilidadMes}"
                                        type="currency"
                                        currencyCode="MXN"/>

                                </c:when>

                                <c:otherwise>

                                    No disponible

                                </c:otherwise>

                            </c:choose>

                        </strong>

                    </article>

                </section>

                <c:if test="${ventasSinCosto gt 0}">

                    <div class="dashboard-alert">

                        <strong>

                            Atención: ventas sin costo determinado

                        </strong>

                        <p>

                            Existen

                            <c:out value="${ventasSinCosto}"/>

                            ventas sin costo completo registrado.

                            La utilidad bruta puede encontrarse
                            incompleta o no estar disponible.

                        </p>

                    </div>

                </c:if>

                <div class="section-heading">

                    <h3>Administración de ventas</h3>

                    <div class="acciones-superiores">

                        <a class="btn btn-secundario"
                           href="${pageContext.request.contextPath}/ventas?accion=administrar">

                            ↻ Actualizar

                        </a>

                        <a class="btn btn-primario"
                           href="#nueva-venta">

                            + Nueva venta

                        </a>

                        <c:if test="${esAdministrador}">

                            <a class="btn btn-secundario"
                               href="${pageContext.request.contextPath}/reportes?accion=administrar">

                                Ver reportes

                            </a>

                        </c:if>

                    </div>

                </div>

                <section class="dashboard-panel">

                    <div class="panel-heading">

                        <h3>Filtros de consulta</h3>

                    </div>

                    <form method="GET"
                          action="${pageContext.request.contextPath}/ventas"
                          class="filtros-ventas">

                        <input type="hidden"
                               name="accion"
                               value="administrar">

                        <div class="form-grid">

                            <div class="campo-formulario">

                                <label for="buscar">

                                    Buscar venta

                                </label>

                                <input type="search"
                                       id="buscar"
                                       name="buscar"
                                       maxlength="150"
                                       value="${fn:escapeXml(buscar)}"
                                       placeholder="Folio o identificador">

                            </div>

                            <div class="campo-formulario">

                                <label for="periodo">

                                    Periodo

                                </label>

                                <select id="periodo"
                                        name="periodo">

                                    <option value="hoy"
                                        ${periodoSeleccionado eq 'hoy'
                                            ? 'selected' : ''}>

                                        Hoy

                                    </option>

                                    <option value="semana"
                                        ${periodoSeleccionado eq 'semana'
                                            ? 'selected' : ''}>

                                        Últimos 7 días

                                    </option>

                                    <option value="mes"
                                        ${periodoSeleccionado eq 'mes'
                                            ? 'selected' : ''}>

                                        Mes actual

                                    </option>

                                    <option value="mesAnterior"
                                        ${periodoSeleccionado eq 'mesAnterior'
                                            ? 'selected' : ''}>

                                        Mes anterior

                                    </option>

                                    <option value="anio"
                                        ${periodoSeleccionado eq 'anio'
                                            ? 'selected' : ''}>

                                        Año actual

                                    </option>

                                    <option value="personalizado"
                                        ${periodoSeleccionado eq 'personalizado'
                                            ? 'selected' : ''}>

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

                                    Estado de venta

                                </label>

                                <select id="estado"
                                        name="estado">

                                    <option value="">

                                        Todos los estados

                                    </option>

                                    <c:forEach var="opcion"
                                               items="${fn:split('Pendiente,Pagado,Cancelado,Reembolsado', ',')}">

                                        <option
                                            value="${opcion}"
                                            ${estadoSeleccionado eq opcion
                                                ? 'selected' : ''}>

                                            <c:out value="${opcion}"/>

                                        </option>

                                    </c:forEach>

                                </select>

                            </div>

                            <div class="campo-formulario">

                                <label for="canal">

                                    Canal de venta

                                </label>

                                <select id="canal"
                                        name="canal">

                                    <option value="">

                                        Todos los canales

                                    </option>

                                    <option value="Establecimiento"
                                        ${canalSeleccionado eq 'Establecimiento'
                                            ? 'selected' : ''}>

                                        Establecimiento

                                    </option>

                                    <option value="En línea"
                                        ${canalSeleccionado eq 'En línea'
                                            ? 'selected' : ''}>

                                        En línea

                                    </option>

                                </select>

                            </div>

                            <div class="campo-formulario">

                                <label for="metodoPago">

                                    Método de pago

                                </label>

                                <select id="metodoPago"
                                        name="metodoPago">

                                    <option value="">

                                        Todos los métodos

                                    </option>

                                    <c:forEach var="metodo"
                                               items="${fn:split('Efectivo,Transferencia,Tarjeta', ',')}">

                                        <option
                                            value="${metodo}"
                                            ${metodoSeleccionado eq metodo
                                                ? 'selected' : ''}>

                                            <c:out value="${metodo}"/>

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
                               href="${pageContext.request.contextPath}/ventas?accion=administrar">

                                Limpiar filtros

                            </a>

                        </div>

                    </form>

                </section>

                <section class="dashboard-panel">

                    <div class="panel-heading">

                        <div>

                            <h3>Resumen financiero del periodo</h3>

                            <p>

                                <c:out value="${fechaInicio}"/>

                                al

                                <c:out value="${fechaFin}"/>

                            </p>

                        </div>

                    </div>

                    <div class="resumen-financiero">

                        <div class="resumen-financiero-fila">

                            <span>Ingresos netos</span>

                            <strong>

                                <c:choose>

                                    <c:when test="${ingresosNetos ne null}">

                                        <fmt:formatNumber
                                            value="${ingresosNetos}"
                                            type="currency"
                                            currencyCode="MXN"/>

                                    </c:when>

                                    <c:otherwise>

                                        No disponible

                                    </c:otherwise>

                                </c:choose>

                            </strong>

                        </div>

                        <div class="resumen-financiero-fila">

                            <span>Menos: costo de ventas</span>

                            <strong>

                                <c:choose>

                                    <c:when test="${costoVentas ne null}">

                                        <fmt:formatNumber
                                            value="${costoVentas}"
                                            type="currency"
                                            currencyCode="MXN"/>

                                    </c:when>

                                    <c:otherwise>

                                        No disponible

                                    </c:otherwise>

                                </c:choose>

                            </strong>

                        </div>

                        <div class="resumen-financiero-total">

                            <span>Utilidad bruta</span>

                            <strong>

                                <c:choose>

                                    <c:when test="${utilidadBruta ne null}">

                                        <fmt:formatNumber
                                            value="${utilidadBruta}"
                                            type="currency"
                                            currencyCode="MXN"/>

                                    </c:when>

                                    <c:otherwise>

                                        No disponible

                                    </c:otherwise>

                                </c:choose>

                            </strong>

                        </div>

                        <div class="resumen-financiero-fila">

                            <span>Margen bruto</span>

                            <strong>

                                <c:choose>

                                    <c:when test="${margenBruto ne null}">

                                        <fmt:formatNumber
                                            value="${margenBruto}"
                                            minFractionDigits="2"
                                            maxFractionDigits="2"/>

                                        %

                                    </c:when>

                                    <c:otherwise>

                                        No disponible

                                    </c:otherwise>

                                </c:choose>

                            </strong>

                        </div>

                        <div class="resumen-financiero-fila">

                            <span>Ticket promedio</span>

                            <strong>

                                <c:choose>

                                    <c:when test="${ticketPromedio ne null}">

                                        <fmt:formatNumber
                                            value="${ticketPromedio}"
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

                        El resumen financiero corresponde al periodo
                        completo seleccionado, independientemente
                        de los filtros de búsqueda, canal y pago.

                        La utilidad bruta no representa la utilidad neta,
                        debido a que todavía no se descuentan
                        los gastos de operación.

                    </small>

                </section>

                <section class="dashboard-panel"
                         id="nueva-venta">

                    <div class="panel-heading">

                        <h3>Registro de ventas</h3>

                    </div>

                    <div class="ventas-registro-grid">

                        <article class="venta-tipo-card">

                            <div class="venta-tipo-icon">

                                🏪

                            </div>

                            <h3>Venta en establecimiento</h3>

                            <p>

                                Registra las compras realizadas
                                directamente en el negocio.

                            </p>

                            <div class="pedido-aviso">

                                El registro directo estará disponible
                                cuando se complete la integración
                                automática del consumo de ingredientes.

                            </div>

                            <button type="button"
                                    class="btn btn-primario"
                                    disabled>

                                Registrar venta directa

                            </button>

                        </article>

                        <article class="venta-tipo-card">

                            <div class="venta-tipo-icon">

                                📦

                            </div>

                            <h3>Venta procedente de pedido</h3>

                            <p>

                                Registra una venta relacionada
                                con un pedido entregado y pagado.

                            </p>

                            <form method="POST"
                                  action="${pageContext.request.contextPath}/ventas?accion=registrarDesdePedido">

                                <input type="hidden"
                                       name="_csrf"
                                       value="${fn:escapeXml(tokenFormulario)}">

                                <div class="campo-formulario">

                                    <label for="idPedido">

                                        Identificador del pedido

                                    </label>

                                    <input type="number"
                                           id="idPedido"
                                           name="idPedido"
                                           min="1"
                                           step="1"
                                           required>

                                </div>

                                <label>

                                    <input type="checkbox"
                                           required>

                                    Confirmo que el pedido fue
                                    entregado y pagado.

                                </label>

                                <button type="submit"
                                        class="btn btn-primario">

                                    Registrar venta del pedido

                                </button>

                            </form>

                            <a class="btn btn-secundario"
                               href="${pageContext.request.contextPath}/pedidos?accion=administrar">

                                Consultar pedidos

                            </a>

                        </article>

                    </div>

                </section>

                <section class="dashboard-panel">

                    <div class="panel-heading">

                        <h3>Historial de ventas</h3>

                        <span>

                            <c:out value="${totalResultados}"/>

                            resultados

                        </span>

                    </div>

                    <c:choose>

                        <c:when test="${empty ventas}">

                            <div class="empty-state">

                                <div class="empty-state-icon">

                                    💵

                                </div>

                                <h3>No hay ventas disponibles</h3>

                                <p>

                                    No se encontraron operaciones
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

                                            <th>Fecha</th>

                                            <th>Canal</th>

                                            <th>Método de pago</th>

                                            <th>Subtotal</th>

                                            <th>Descuento</th>

                                            <th>Envío</th>

                                            <th>Impuestos</th>

                                            <th>Total</th>

                                            <th>Costo</th>

                                            <th>Estado</th>

                                            <th>Acciones</th>

                                        </tr>

                                    </thead>

                                    <tbody>

                                        <c:forEach var="venta"
                                                   items="${ventas}">

                                            <tr>

                                                <td>

                                                    <strong>

                                                        <c:out value="${venta.folio}"/>

                                                    </strong>

                                                    <c:if test="${venta.idPedido gt 0}">

                                                        <div>

                                                            <small>

                                                                Pedido:

                                                                <c:out value="${venta.idPedido}"/>

                                                            </small>

                                                        </div>

                                                    </c:if>

                                                </td>

                                                <td>

                                                    <c:out value="${fn:replace(venta.fechaVenta, 'T', ' ')}"/>

                                                </td>

                                                <td>

                                                    <c:out value="${venta.canal}"/>

                                                </td>

                                                <td>

                                                    <c:out value="${venta.metodoPago}"/>

                                                </td>

                                                <td>

                                                    <fmt:formatNumber
                                                        value="${venta.subtotal}"
                                                        type="currency"
                                                        currencyCode="MXN"/>

                                                </td>

                                                <td>

                                                    <fmt:formatNumber
                                                        value="${venta.descuento}"
                                                        type="currency"
                                                        currencyCode="MXN"/>

                                                </td>

                                                <td>

                                                    <fmt:formatNumber
                                                        value="${venta.costoEnvio}"
                                                        type="currency"
                                                        currencyCode="MXN"/>

                                                </td>

                                                <td>

                                                    <fmt:formatNumber
                                                        value="${venta.impuestos}"
                                                        type="currency"
                                                        currencyCode="MXN"/>

                                                </td>

                                                <td>

                                                    <strong>

                                                        <fmt:formatNumber
                                                            value="${venta.total}"
                                                            type="currency"
                                                            currencyCode="MXN"/>

                                                    </strong>

                                                </td>

                                                <td>

                                                    <c:choose>

                                                        <c:when test="${venta.costoVenta ne null}">

                                                            <fmt:formatNumber
                                                                value="${venta.costoVenta}"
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

                                                        <c:when test="${venta.estado eq 'Pagado'}">

                                                            <span class="status-label status-listo">

                                                                Pagado

                                                            </span>

                                                        </c:when>

                                                        <c:when test="${venta.estado eq 'Pendiente'}">

                                                            <span class="status-label status-pendiente">

                                                                Pendiente

                                                            </span>

                                                        </c:when>

                                                        <c:when test="${venta.estado eq 'Cancelado'}">

                                                            <span class="status-label status-agotado">

                                                                Cancelado

                                                            </span>

                                                        </c:when>

                                                        <c:otherwise>

                                                            <span class="status-label status-inactivo">

                                                                <c:out value="${venta.estado}"/>

                                                            </span>

                                                        </c:otherwise>

                                                    </c:choose>

                                                </td>

                                                <td>

                                                    <a class="btn btn-secundario"
                                                       href="#venta-${venta.idVenta}">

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

                            Mostrando

                            <c:out value="${registroInicial}"/>

                            a

                            <c:out value="${registroFinal}"/>

                            de

                            <c:out value="${totalResultados}"/>

                            ventas

                        </span>

                        <div class="paginacion-botones">

                            <c:if test="${paginaActual gt 1}">

                                <c:url var="urlAnterior"
                                       value="/ventas">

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

                                    <c:param name="canal"
                                             value="${canalSeleccionado}"/>

                                    <c:param name="metodoPago"
                                             value="${metodoSeleccionado}"/>

                                </c:url>

                                <a class="btn btn-secundario"
                                   href="${fn:escapeXml(urlAnterior)}">

                                    Anterior

                                </a>

                            </c:if>

                            <span>

                                Página

                                <c:out value="${paginaActual}"/>

                                de

                                <c:out value="${totalPaginas}"/>

                            </span>

                            <c:if test="${paginaActual lt totalPaginas}">

                                <c:url var="urlSiguiente"
                                       value="/ventas">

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

                                    <c:param name="canal"
                                             value="${canalSeleccionado}"/>

                                    <c:param name="metodoPago"
                                             value="${metodoSeleccionado}"/>

                                </c:url>

                                <a class="btn btn-secundario"
                                   href="${fn:escapeXml(urlSiguiente)}">

                                    Siguiente

                                </a>

                            </c:if>

                        </div>

                    </div>

                </section>

                <c:if test="${not empty ventas}">

                    <div class="section-heading">

                        <h3>Gestión individual de ventas</h3>

                    </div>

                    <section class="ventas-grid">

                        <c:forEach var="venta"
                                   items="${ventas}">

                            <article class="venta-card"
                                     id="venta-${venta.idVenta}">

                                <div class="venta-card-header">

                                    <div>

                                        <small>

                                            Folio de venta

                                        </small>

                                        <h4>

                                            <c:out value="${venta.folio}"/>

                                        </h4>

                                    </div>

                                    <span class="status-label
                                        ${venta.estado eq 'Pagado'
                                            ? 'status-listo'
                                            : venta.estado eq 'Pendiente'
                                            ? 'status-pendiente'
                                            : 'status-inactivo'}">

                                        <c:out value="${venta.estado}"/>

                                    </span>

                                </div>

                                <div class="venta-card-total">

                                    <small>

                                        Total de la operación

                                    </small>

                                    <strong>

                                        <fmt:formatNumber
                                            value="${venta.total}"
                                            type="currency"
                                            currencyCode="MXN"/>

                                    </strong>

                                </div>

                                <div class="venta-card-datos">

                                    <div class="seguimiento-dato">

                                        <span>Canal</span>

                                        <strong>

                                            <c:out value="${venta.canal}"/>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Método de pago</span>

                                        <strong>

                                            <c:out value="${venta.metodoPago}"/>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Cliente</span>

                                        <strong>

                                            <c:choose>

                                                <c:when test="${venta.idCliente gt 0}">

                                                    Cliente

                                                    <c:out value="${venta.idCliente}"/>

                                                </c:when>

                                                <c:otherwise>

                                                    Público general

                                                </c:otherwise>

                                            </c:choose>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Fecha de pago</span>

                                        <strong>

                                            <c:choose>

                                                <c:when test="${not empty venta.fechaPago}">

                                                    <c:out value="${fn:replace(venta.fechaPago, 'T', ' ')}"/>

                                                </c:when>

                                                <c:otherwise>

                                                    Sin fecha de pago

                                                </c:otherwise>

                                            </c:choose>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Costo de venta</span>

                                        <strong>

                                            <c:choose>

                                                <c:when test="${venta.costoVenta ne null}">

                                                    <fmt:formatNumber
                                                        value="${venta.costoVenta}"
                                                        type="currency"
                                                        currencyCode="MXN"/>

                                                </c:when>

                                                <c:otherwise>

                                                    No disponible

                                                </c:otherwise>

                                            </c:choose>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Utilidad bruta registrada</span>

                                        <strong>

                                            <c:choose>

                                                <c:when test="${venta.costoVenta ne null
                                                                and venta.estado ne 'Cancelado'
                                                                and venta.estado ne 'Reembolsado'}">

                                                    <fmt:formatNumber
                                                        value="${venta.total - venta.impuestos - venta.costoVenta}"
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

                                <c:if test="${not empty venta.observaciones}">

                                    <div class="venta-observaciones">

                                        <strong>

                                            Observaciones

                                        </strong>

                                        <p>

                                            <c:out value="${venta.observaciones}"/>

                                        </p>

                                    </div>

                                </c:if>

                                <c:if test="${venta.estado eq 'Pendiente'
                                              and venta.canal eq 'Establecimiento'
                                              and not (venta.idPedido gt 0)}">

                                    <details class="gestion-ingrediente">

                                        <summary>

                                            Registrar pago

                                        </summary>

                                        <form method="POST"
                                              action="${pageContext.request.contextPath}/ventas?accion=registrarPago">

                                            <input type="hidden"
                                                   name="_csrf"
                                                   value="${fn:escapeXml(tokenFormulario)}">

                                            <input type="hidden"
                                                   name="idVenta"
                                                   value="${venta.idVenta}">

                                            <div class="campo-formulario">

                                                <label>

                                                    Método de pago recibido

                                                </label>

                                                <select name="metodoPago"
                                                        required>

                                                    <option value="Efectivo"
                                                        ${venta.metodoPago eq 'Efectivo'
                                                            ? 'selected' : ''}>

                                                        Efectivo

                                                    </option>

                                                    <option value="Transferencia"
                                                        ${venta.metodoPago eq 'Transferencia'
                                                            ? 'selected' : ''}>

                                                        Transferencia

                                                    </option>

                                                    <option value="Tarjeta"
                                                        ${venta.metodoPago eq 'Tarjeta'
                                                            ? 'selected' : ''}>

                                                        Tarjeta

                                                    </option>

                                                </select>

                                            </div>

                                            <div class="pedido-aviso">

                                                Registra el pago únicamente
                                                cuando hayas comprobado
                                                la recepción del importe total.

                                            </div>

                                            <label>

                                                <input type="checkbox"
                                                       required>

                                                Confirmo que recibí el pago.

                                            </label>

                                            <button type="submit"
                                                    class="btn btn-verde">

                                                Confirmar pago

                                            </button>

                                        </form>

                                    </details>

                                    <c:if test="${esAdministrador}">

                                        <details class="gestion-ingrediente">

                                            <summary>

                                                Cancelar venta

                                            </summary>

                                            <form method="POST"
                                                  action="${pageContext.request.contextPath}/ventas?accion=cancelar">

                                                <input type="hidden"
                                                       name="_csrf"
                                                       value="${fn:escapeXml(tokenFormulario)}">

                                                <input type="hidden"
                                                       name="idVenta"
                                                       value="${venta.idVenta}">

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

                                                    La cancelación conservará
                                                    el registro histórico
                                                    de la operación.

                                                </div>

                                                <label>

                                                    <input type="checkbox"
                                                           required>

                                                    Confirmo la cancelación.

                                                </label>

                                                <button type="submit"
                                                        class="btn btn-peligro">

                                                    Cancelar venta

                                                </button>

                                            </form>

                                        </details>

                                    </c:if>

                                </c:if>

                                <c:if test="${venta.idPedido gt 0}">

                                    <div class="pedido-aviso">

                                        Esta venta se encuentra
                                        vinculada con un pedido.

                                        Su información de pago
                                        debe gestionarse de acuerdo
                                        con el flujo de pedidos.

                                    </div>

                                </c:if>

                                <c:url var="urlDetalle"
                                       value="/ventas">

                                    <c:param name="accion"
                                             value="detalle"/>

                                    <c:param name="idVenta"
                                             value="${venta.idVenta}"/>

                                </c:url>

                                <a class="btn btn-secundario"
                                   href="${fn:escapeXml(urlDetalle)}">

                                    Consultar detalle de la operación

                                </a>

                            </article>

                        </c:forEach>

                    </section>

                </c:if>

                <section class="dashboard-panel">

                    <div class="panel-heading">

                        <h3>Resumen general de operaciones</h3>

                    </div>

                    <div class="resumen-financiero">

                        <div class="resumen-financiero-fila">

                            <span>Ventas registradas</span>

                            <strong>

                                <c:out value="${totalVentas}"
                                       default="—"/>

                            </strong>

                        </div>

                        <div class="resumen-financiero-fila">

                            <span>Ventas pendientes de pago</span>

                            <strong>

                                <c:out value="${ventasPendientes}"
                                       default="—"/>

                            </strong>

                        </div>

                        <div class="resumen-financiero-fila">

                            <span>Ventas canceladas</span>

                            <strong>

                                <c:out value="${ventasCanceladas}"
                                       default="—"/>

                            </strong>

                        </div>

                        <div class="resumen-financiero-fila">

                            <span>Ventas sin costo determinado</span>

                            <strong>

                                <c:out value="${ventasSinCosto}"
                                       default="—"/>

                            </strong>

                        </div>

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