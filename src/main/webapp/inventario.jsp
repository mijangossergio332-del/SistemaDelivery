<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="seguridad.SesionUtil"%>
<%@page import="seguridad.CsrfFilter"%>
<%@page import="dao.InventarioDAO"%>
<%@page import="modelo.Ingrediente"%>
<%@page import="modelo.MovimientoInventario"%>
<%@page import="java.util.List"%>
<%@page import="java.util.ArrayList"%>
<%@page import="java.util.Map"%>
<%@page import="java.util.HashMap"%>
<%@page import="java.util.Locale"%>
<%@page import="java.math.BigDecimal"%>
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

    String buscar = request.getParameter("buscar");
    String categoria = request.getParameter("categoria");
    String estado = request.getParameter("estado");

    buscar = buscar == null ? "" : buscar.trim();
    categoria = categoria == null ? "" : categoria.trim();
    estado = estado == null ? "" : estado.trim();

    if (buscar.length() > 150) {
        buscar = buscar.substring(0, 150);
    }

    List<Ingrediente> ingredientes =
        new ArrayList<>();

    List<String> categorias =
        new ArrayList<>();

    List<MovimientoInventario> movimientos =
        new ArrayList<>();

    Map<Integer, String> nombresIngredientes =
        new HashMap<>();

    List<String> errores =
        new ArrayList<>();

    Integer totalIngredientes = null;
    Integer ingredientesActivos = null;
    Integer ingredientesAgotados = null;
    Integer ingredientesStockBajo = null;
    Integer ingredientesDisponibles = null;
    Integer ingredientesSinCosto = null;

    BigDecimal valorInventario = null;
    BigDecimal costoMermasHoy = null;

    InventarioDAO inventarioDAO =
        new InventarioDAO();

    try {

        totalIngredientes =
            inventarioDAO.contarIngredientes();

        ingredientesActivos =
            inventarioDAO.contarActivos();

        ingredientesAgotados =
            inventarioDAO.contarAgotados();

        ingredientesStockBajo =
            inventarioDAO.contarStockBajo();

        ingredientesDisponibles =
            inventarioDAO.contarDisponibles();

        ingredientesSinCosto =
            inventarioDAO.contarIngredientesSinCosto();

        valorInventario =
            inventarioDAO.obtenerValorInventario();

        costoMermasHoy =
            inventarioDAO.obtenerCostoMermasHoy();

    } catch (Exception e) {

        application.log(
            "Error consultando indicadores de inventario",
            e
        );

        errores.add(
            "No fue posible consultar todos los indicadores."
        );

    }

    try {

        categorias =
            inventarioDAO.listarCategorias();

        List<Ingrediente> registros =
            inventarioDAO.listar();

        String textoBusqueda =
            buscar.toLowerCase(Locale.ROOT);

        for (Ingrediente ingrediente : registros) {

            nombresIngredientes.put(
                ingrediente.getIdIngrediente(),
                ingrediente.getNombre()
            );

            String textoIngrediente = (
                String.valueOf(ingrediente.getCodigo()) + " " +
                String.valueOf(ingrediente.getNombre()) + " " +
                String.valueOf(ingrediente.getCategoria())
            ).toLowerCase(Locale.ROOT);

            String estadoIngrediente;

            if (!ingrediente.isActivo()) {

                estadoIngrediente = "Inactivo";

            } else if (
                ingrediente.getExistencia()
                    .compareTo(BigDecimal.ZERO) <= 0
            ) {

                estadoIngrediente = "Agotado";

            } else if (
                ingrediente.getExistencia()
                    .compareTo(
                        ingrediente.getStockMinimo()
                    ) <= 0
            ) {

                estadoIngrediente = "Stock bajo";

            } else {

                estadoIngrediente = "Disponible";

            }

            boolean coincideBusqueda =
                textoBusqueda.isEmpty() ||
                textoIngrediente.contains(textoBusqueda);

            boolean coincideCategoria =
                categoria.isEmpty() ||
                categoria.equalsIgnoreCase(
                    ingrediente.getCategoria()
                );

            boolean coincideEstado =
                estado.isEmpty() ||
                estado.equalsIgnoreCase(
                    estadoIngrediente
                );

            if (
                coincideBusqueda &&
                coincideCategoria &&
                coincideEstado
            ) {

                ingredientes.add(ingrediente);

            }

        }

        ingredientes.sort(
            (a, b) -> a.getNombre()
                .compareToIgnoreCase(b.getNombre())
        );

    } catch (Exception e) {

        application.log(
            "Error consultando ingredientes",
            e
        );

        errores.add(
            "No fue posible consultar todos los ingredientes."
        );

    }

    try {

        movimientos =
            inventarioDAO.listarMovimientos();

        movimientos.sort(
            (a, b) -> Integer.compare(
                b.getIdMovimiento(),
                a.getIdMovimiento()
            )
        );

        if (movimientos.size() > 30) {

            movimientos = new ArrayList<>(
                movimientos.subList(0, 30)
            );

        }

    } catch (Exception e) {

        application.log(
            "Error consultando movimientos",
            e
        );

        errores.add(
            "No fue posible consultar los movimientos de almacén."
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

    int totalResultados =
        ingredientes.size();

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

    List<Ingrediente> ingredientesPagina =
        new ArrayList<>(
            ingredientes.subList(desde, hasta)
        );

    request.setAttribute(
        "ingredientes",
        ingredientesPagina
    );

    request.setAttribute(
        "categorias",
        categorias
    );

    request.setAttribute(
        "movimientos",
        movimientos
    );

    request.setAttribute(
        "nombresIngredientes",
        nombresIngredientes
    );

    request.setAttribute(
        "erroresInventario",
        errores
    );

    request.setAttribute(
        "totalIngredientes",
        totalIngredientes
    );

    request.setAttribute(
        "ingredientesActivos",
        ingredientesActivos
    );

    request.setAttribute(
        "ingredientesAgotados",
        ingredientesAgotados
    );

    request.setAttribute(
        "ingredientesStockBajo",
        ingredientesStockBajo
    );

    request.setAttribute(
        "ingredientesDisponibles",
        ingredientesDisponibles
    );

    request.setAttribute(
        "ingredientesSinCosto",
        ingredientesSinCosto
    );

    request.setAttribute(
        "valorInventario",
        valorInventario
    );

    request.setAttribute(
        "costoMermasHoy",
        costoMermasHoy
    );

    request.setAttribute("buscar", buscar);

    request.setAttribute(
        "categoriaSeleccionada",
        categoria
    );

    request.setAttribute(
        "estadoSeleccionado",
        estado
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
        "registroInicial",
        totalResultados == 0 ? 0 : desde + 1
    );

    request.setAttribute(
        "registroFinal",
        hasta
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

    <title>Inventario | Dulce Placer</title>

    <link rel="stylesheet"
          href="${pageContext.request.contextPath}/estilos.css?v=5">

</head>

<body class="admin-page inventario-page">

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

                <a class="activo"
                   href="${pageContext.request.contextPath}/inventario?accion=administrar">

                    📦 Inventario

                </a>

                <a href="${pageContext.request.contextPath}/ventas?accion=administrar">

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

                    <h2>Control de inventario</h2>

                    <p>

                        Administración de ingredientes y almacén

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

                        <h2>Inventario de Dulce Placer</h2>

                        <p>

                            Controla las existencias, costos,
                            entradas, salidas y mermas
                            de los ingredientes utilizados
                            en la elaboración de productos.

                        </p>

                    </div>

                    <div class="welcome-icon">

                        📦

                    </div>

                </section>

                <c:if test="${not empty erroresInventario}">

                    <div class="dashboard-alert"
                         role="alert">

                        <strong>

                            Información parcialmente disponible

                        </strong>

                        <ul>

                            <c:forEach var="error"
                                       items="${erroresInventario}">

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

                            📦

                        </div>

                        <div class="metric-label">

                            Ingredientes registrados

                        </div>

                        <strong class="metric-value">

                            <c:out value="${totalIngredientes}"
                                   default="—"/>

                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon green">

                            ✓

                        </div>

                        <div class="metric-label">

                            Ingredientes disponibles

                        </div>

                        <strong class="metric-value">

                            <c:out value="${ingredientesDisponibles}"
                                   default="—"/>

                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon yellow">

                            ⚠

                        </div>

                        <div class="metric-label">

                            Existencias bajas

                        </div>

                        <strong class="metric-value">

                            <c:out value="${ingredientesStockBajo}"
                                   default="—"/>

                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon red">

                            ✕

                        </div>

                        <div class="metric-label">

                            Ingredientes agotados

                        </div>

                        <strong class="metric-value">

                            <c:out value="${ingredientesAgotados}"
                                   default="—"/>

                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon blue">

                            💵

                        </div>

                        <div class="metric-label">

                            Valor del inventario

                        </div>

                        <strong class="metric-value">

                            <c:choose>

                                <c:when test="${valorInventario ne null}">

                                    <fmt:formatNumber
                                        value="${valorInventario}"
                                        type="currency"
                                        currencyCode="MXN"/>

                                </c:when>

                                <c:otherwise>

                                    No disponible

                                </c:otherwise>

                            </c:choose>

                        </strong>

                        <div class="metric-description">

                            Existencias valoradas a su costo registrado.

                        </div>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon red">

                            🗑

                        </div>

                        <div class="metric-label">

                            Costo de mermas de hoy

                        </div>

                        <strong class="metric-value">

                            <c:choose>

                                <c:when test="${costoMermasHoy ne null}">

                                    <fmt:formatNumber
                                        value="${costoMermasHoy}"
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

                <c:if test="${ingredientesSinCosto gt 0}">

                    <div class="dashboard-alert">

                        <strong>

                            Atención: ingredientes sin costo registrado

                        </strong>

                        <p>

                            Existen

                            <c:out value="${ingredientesSinCosto}"/>

                            ingredientes sin costo unitario.

                            La valoración del inventario puede
                            encontrarse incompleta.

                        </p>

                    </div>

                </c:if>

                <c:if test="${ingredientesStockBajo gt 0
                              or ingredientesAgotados gt 0}">

                    <section class="dashboard-panel">

                        <div class="panel-heading">

                            <h3>Alertas de almacén</h3>

                        </div>

                        <div class="inventario-alertas">

                            <c:if test="${ingredientesStockBajo gt 0}">

                                <div class="inventario-alerta alerta-stock">

                                    <strong>

                                        Existencias por debajo
                                        del nivel requerido

                                    </strong>

                                    <p>

                                        Revisa los ingredientes
                                        que necesitan reposición.

                                    </p>

                                    <a class="btn btn-secundario"
                                       href="${pageContext.request.contextPath}/inventario?accion=administrar&amp;estado=Stock+bajo">

                                        Ver existencias bajas

                                    </a>

                                </div>

                            </c:if>

                            <c:if test="${ingredientesAgotados gt 0}">

                                <div class="inventario-alerta alerta-agotado">

                                    <strong>

                                        Ingredientes agotados

                                    </strong>

                                    <p>

                                        Algunos ingredientes no
                                        tienen existencias disponibles.

                                    </p>

                                    <a class="btn btn-secundario"
                                       href="${pageContext.request.contextPath}/inventario?accion=administrar&amp;estado=Agotado">

                                        Ver agotados

                                    </a>

                                </div>

                            </c:if>

                        </div>

                    </section>

                </c:if>

                <div class="section-heading">

                    <h3>Catálogo de ingredientes</h3>

                    <div class="acciones-superiores">

                        <a class="btn btn-secundario"
                           href="${pageContext.request.contextPath}/inventario?accion=administrar">

                            ↻ Actualizar

                        </a>

                        <c:if test="${esAdministrador}">

                            <a class="btn btn-primario"
                               href="#nuevo-ingrediente">

                                + Nuevo ingrediente

                            </a>

                        </c:if>

                        <a class="btn btn-secundario"
                           href="#historial-movimientos">

                            Ver movimientos

                        </a>

                    </div>

                </div>

                <section class="dashboard-panel">

                    <form method="GET"
                          action="${pageContext.request.contextPath}/inventario"
                          class="filtros-inventario">

                        <input type="hidden"
                               name="accion"
                               value="administrar">

                        <div class="campo-formulario">

                            <label for="buscar">

                                Buscar ingrediente

                            </label>

                            <input type="search"
                                   id="buscar"
                                   name="buscar"
                                   maxlength="150"
                                   value="${fn:escapeXml(buscar)}"
                                   placeholder="Nombre o código">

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

                                    <option
                                        value="${fn:escapeXml(cat)}"
                                        ${categoriaSeleccionada eq cat
                                            ? 'selected' : ''}>

                                        <c:out value="${cat}"/>

                                    </option>

                                </c:forEach>

                            </select>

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
                                           items="${fn:split('Disponible,Stock bajo,Agotado,Inactivo', ',')}">

                                    <option
                                        value="${fn:escapeXml(opcion)}"
                                        ${estadoSeleccionado eq opcion
                                            ? 'selected' : ''}>

                                        <c:out value="${opcion}"/>

                                    </option>

                                </c:forEach>

                            </select>

                        </div>

                        <div class="acciones-filtros">

                            <button type="submit"
                                    class="btn btn-primario">

                                Buscar

                            </button>

                            <a class="btn btn-secundario"
                               href="${pageContext.request.contextPath}/inventario?accion=administrar">

                                Limpiar filtros

                            </a>

                        </div>

                    </form>

                </section>

                <section class="dashboard-panel">

                    <div class="panel-heading">

                        <h3>Existencias de ingredientes</h3>

                        <span>

                            <c:out value="${totalResultados}"/>

                            resultados

                        </span>

                    </div>

                    <c:choose>

                        <c:when test="${empty ingredientes}">

                            <div class="empty-state">

                                No se encontraron ingredientes
                                con los filtros seleccionados.

                            </div>

                        </c:when>

                        <c:otherwise>

                            <div class="table-container">

                                <table class="dashboard-table">

                                    <thead>

                                        <tr>

                                            <th>Código</th>

                                            <th>Ingrediente</th>

                                            <th>Categoría</th>

                                            <th>Unidad</th>

                                            <th>Existencia</th>

                                            <th>Stock mínimo</th>

                                            <th>Costo unitario</th>

                                            <th>Valor total</th>

                                            <th>Estado</th>

                                            <th>Acciones</th>

                                        </tr>

                                    </thead>

                                    <tbody>

                                        <c:forEach var="ingrediente"
                                                   items="${ingredientes}">

                                            <tr>

                                                <td>

                                                    <c:out value="${ingrediente.codigo}"/>

                                                </td>

                                                <td>

                                                    <strong>

                                                        <c:out value="${ingrediente.nombre}"/>

                                                    </strong>

                                                    <div>

                                                        <small>

                                                            <c:out value="${ingrediente.ubicacion}"/>

                                                        </small>

                                                    </div>

                                                </td>

                                                <td>

                                                    <c:out value="${ingrediente.categoria}"/>

                                                </td>

                                                <td>

                                                    <c:out value="${ingrediente.unidad}"/>

                                                </td>

                                                <td>

                                                    <strong>

                                                        <fmt:formatNumber
                                                            value="${ingrediente.existencia}"
                                                            maxFractionDigits="3"/>

                                                    </strong>

                                                </td>

                                                <td>

                                                    <fmt:formatNumber
                                                        value="${ingrediente.stockMinimo}"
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

                                                <td>

                                                    <c:choose>

                                                        <c:when test="${ingrediente.costoUnitario ne null}">

                                                            <fmt:formatNumber
                                                                value="${ingrediente.existencia * ingrediente.costoUnitario}"
                                                                type="currency"
                                                                currencyCode="MXN"/>

                                                        </c:when>

                                                        <c:otherwise>

                                                            No disponible

                                                        </c:otherwise>

                                                    </c:choose>

                                                </td>

                                                <td>

                                                    <c:choose>

                                                        <c:when test="${not ingrediente.activo}">

                                                            <span class="status-label status-inactivo">

                                                                Inactivo

                                                            </span>

                                                        </c:when>

                                                        <c:when test="${ingrediente.existencia le 0}">

                                                            <span class="status-label status-agotado">

                                                                Agotado

                                                            </span>

                                                        </c:when>

                                                        <c:when test="${ingrediente.existencia le ingrediente.stockMinimo}">

                                                            <span class="status-label status-pendiente">

                                                                Stock bajo

                                                            </span>

                                                        </c:when>

                                                        <c:otherwise>

                                                            <span class="status-label status-listo">

                                                                Disponible

                                                            </span>

                                                        </c:otherwise>

                                                    </c:choose>

                                                </td>

                                                <td>

                                                    <a class="btn btn-secundario"
                                                       href="#ingrediente-${ingrediente.idIngrediente}">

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

                            ingredientes

                        </span>

                        <div class="paginacion-botones">

                            <c:if test="${paginaActual gt 1}">

                                <c:url var="urlAnterior"
                                       value="/inventario">

                                    <c:param name="accion"
                                             value="administrar"/>

                                    <c:param name="pagina"
                                             value="${paginaActual - 1}"/>

                                    <c:param name="buscar"
                                             value="${buscar}"/>

                                    <c:param name="categoria"
                                             value="${categoriaSeleccionada}"/>

                                    <c:param name="estado"
                                             value="${estadoSeleccionado}"/>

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
                                       value="/inventario">

                                    <c:param name="accion"
                                             value="administrar"/>

                                    <c:param name="pagina"
                                             value="${paginaActual + 1}"/>

                                    <c:param name="buscar"
                                             value="${buscar}"/>

                                    <c:param name="categoria"
                                             value="${categoriaSeleccionada}"/>

                                    <c:param name="estado"
                                             value="${estadoSeleccionado}"/>

                                </c:url>

                                <a class="btn btn-secundario"
                                   href="${fn:escapeXml(urlSiguiente)}">

                                    Siguiente

                                </a>

                            </c:if>

                        </div>

                    </div>

                </section>

                <c:if test="${esAdministrador}">

                    <section class="dashboard-panel"
                             id="nuevo-ingrediente">

                        <details class="gestion-ingrediente">

                            <summary>

                                Registrar nuevo ingrediente

                            </summary>

                            <form method="POST"
                                  action="${pageContext.request.contextPath}/inventario?accion=registrar"
                                  class="formulario-inventario">

                                <input type="hidden"
                                       name="_csrf"
                                       value="${fn:escapeXml(tokenFormulario)}">

                                <input type="hidden"
                                       name="existencia"
                                       value="0">

                                <div class="form-grid">

                                    <div class="campo-formulario">

                                        <label for="nuevo-codigo">

                                            Código

                                        </label>

                                        <input type="text"
                                               id="nuevo-codigo"
                                               name="codigo"
                                               maxlength="30"
                                               required>

                                    </div>

                                    <div class="campo-formulario">

                                        <label for="nuevo-nombre">

                                            Nombre del ingrediente

                                        </label>

                                        <input type="text"
                                               id="nuevo-nombre"
                                               name="nombre"
                                               maxlength="120"
                                               required>

                                    </div>

                                    <div class="campo-formulario">

                                        <label for="nueva-categoria">

                                            Categoría

                                        </label>

                                        <input type="text"
                                               id="nueva-categoria"
                                               name="categoria"
                                               list="categorias-ingredientes"
                                               maxlength="100"
                                               required>

                                        <datalist id="categorias-ingredientes">

                                            <c:forEach var="cat"
                                                       items="${categorias}">

                                                <option value="${fn:escapeXml(cat)}">

                                            </c:forEach>

                                        </datalist>

                                    </div>

                                    <div class="campo-formulario">

                                        <label for="nueva-unidad">

                                            Unidad de medida

                                        </label>

                                        <select id="nueva-unidad"
                                                name="unidad"
                                                required>

                                            <option value="">

                                                Selecciona una unidad

                                            </option>

                                            <c:forEach var="unidad"
                                                       items="${fn:split('Kilogramo,Gramo,Litro,Mililitro,Pieza,Paquete,Caja,Botella,Porción', ',')}">

                                                <option value="${fn:escapeXml(unidad)}">

                                                    <c:out value="${unidad}"/>

                                                </option>

                                            </c:forEach>

                                        </select>

                                    </div>

                                    <div class="campo-formulario">

                                        <label for="nuevo-stock">

                                            Stock mínimo

                                        </label>

                                        <input type="number"
                                               id="nuevo-stock"
                                               name="stockMinimo"
                                               min="0"
                                               step="0.001"
                                               required>

                                    </div>

                                    <div class="campo-formulario">

                                        <label for="nuevo-costo">

                                            Costo unitario inicial

                                        </label>

                                        <input type="number"
                                               id="nuevo-costo"
                                               name="costoUnitario"
                                               min="0"
                                               step="0.0001">

                                        <small>

                                            Déjalo vacío si todavía
                                            no se conoce el costo.

                                        </small>

                                    </div>

                                    <div class="campo-formulario">

                                        <label for="nueva-ubicacion">

                                            Ubicación en almacén

                                        </label>

                                        <input type="text"
                                               id="nueva-ubicacion"
                                               name="ubicacion"
                                               maxlength="150">

                                    </div>

                                    <div class="campo-formulario">

                                        <label for="nuevas-observaciones">

                                            Observaciones

                                        </label>

                                        <textarea
                                            id="nuevas-observaciones"
                                            name="observaciones"
                                            maxlength="300"></textarea>

                                    </div>

                                </div>

                                <div class="pedido-aviso">

                                    El ingrediente se registrará
                                    con existencia inicial de cero.

                                    Las existencias deberán incorporarse
                                    mediante una entrada de almacén
                                    o la recepción de una compra.

                                </div>

                                <button type="submit"
                                        class="btn btn-primario">

                                    Registrar ingrediente

                                </button>

                            </form>

                        </details>

                    </section>

                </c:if>

                <div class="section-heading">

                    <h3>Gestión de ingredientes</h3>

                </div>

                <section class="ingredientes-grid">

                    <c:forEach var="ingrediente"
                               items="${ingredientes}">

                        <article class="ingrediente-card"
                                 id="ingrediente-${ingrediente.idIngrediente}">

                            <div class="ingrediente-header">

                                <div>

                                    <h4>

                                        <c:out value="${ingrediente.nombre}"/>

                                    </h4>

                                    <small>

                                        <c:out value="${ingrediente.codigo}"/>

                                        |

                                        <c:out value="${ingrediente.categoria}"/>

                                    </small>

                                </div>

                                <c:choose>

                                    <c:when test="${not ingrediente.activo}">

                                        <span class="status-label status-inactivo">

                                            Inactivo

                                        </span>

                                    </c:when>

                                    <c:when test="${ingrediente.existencia le 0}">

                                        <span class="status-label status-agotado">

                                            Agotado

                                        </span>

                                    </c:when>

                                    <c:when test="${ingrediente.existencia le ingrediente.stockMinimo}">

                                        <span class="status-label status-pendiente">

                                            Stock bajo

                                        </span>

                                    </c:when>

                                    <c:otherwise>

                                        <span class="status-label status-listo">

                                            Disponible

                                        </span>

                                    </c:otherwise>

                                </c:choose>

                            </div>

                            <div class="ingrediente-existencia">

                                <small>

                                    Existencia actual

                                </small>

                                <strong>

                                    <fmt:formatNumber
                                        value="${ingrediente.existencia}"
                                        maxFractionDigits="3"/>

                                    <c:out value="${ingrediente.unidad}"/>

                                </strong>

                            </div>

                            <div class="ingrediente-datos">

                                <div>

                                    <small>Stock mínimo</small>

                                    <strong>

                                        <fmt:formatNumber
                                            value="${ingrediente.stockMinimo}"
                                            maxFractionDigits="3"/>

                                    </strong>

                                </div>

                                <div>

                                    <small>Costo unitario</small>

                                    <strong>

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

                                    </strong>

                                </div>

                            </div>

                            <c:set var="unidadEntera"
                                   value="${ingrediente.unidad eq 'Pieza'
                                            or ingrediente.unidad eq 'Paquete'
                                            or ingrediente.unidad eq 'Caja'
                                            or ingrediente.unidad eq 'Botella'
                                            or ingrediente.unidad eq 'Porción'}"/>

                            <c:if test="${ingrediente.activo}">

                                <c:if test="${esAdministrador}">

                                    <details class="gestion-ingrediente">

                                        <summary>

                                            Registrar entrada

                                        </summary>

                                        <form method="POST"
                                              action="${pageContext.request.contextPath}/inventario?accion=entrada">

                                            <input type="hidden"
                                                   name="_csrf"
                                                   value="${fn:escapeXml(tokenFormulario)}">

                                            <input type="hidden"
                                                   name="idIngrediente"
                                                   value="${ingrediente.idIngrediente}">

                                            <div class="campo-formulario">

                                                <label>

                                                    Cantidad de entrada

                                                </label>

                                                <input type="number"
                                                       name="cantidad"
                                                       min="${unidadEntera ? '1' : '0.001'}"
                                                       step="${unidadEntera ? '1' : '0.001'}"
                                                       required>

                                                <small>

                                                    Unidad:

                                                    <c:out value="${ingrediente.unidad}"/>

                                                </small>

                                            </div>

                                            <div class="campo-formulario">

                                                <label>

                                                    Costo unitario de entrada

                                                </label>

                                                <input type="number"
                                                       name="costoUnitario"
                                                       min="0"
                                                       step="0.0001"
                                                       required>

                                            </div>

                                            <div class="campo-formulario">

                                                <label>

                                                    Motivo de la entrada

                                                </label>

                                                <textarea
                                                    name="motivo"
                                                    maxlength="300"
                                                    required></textarea>

                                            </div>

                                            <div class="pedido-aviso">

                                                No registres aquí compras
                                                que ya fueron recibidas
                                                mediante el módulo de compras.

                                            </div>

                                            <label>

                                                <input type="checkbox"
                                                       required>

                                                Confirmo la entrada al almacén.

                                            </label>

                                            <button type="submit"
                                                    class="btn btn-verde">

                                                Registrar entrada

                                            </button>

                                        </form>

                                    </details>

                                </c:if>

                                <details class="gestion-ingrediente">

                                    <summary>

                                        Registrar salida

                                    </summary>

                                    <form method="POST"
                                          action="${pageContext.request.contextPath}/inventario?accion=salida">

                                        <input type="hidden"
                                               name="_csrf"
                                               value="${fn:escapeXml(tokenFormulario)}">

                                        <input type="hidden"
                                               name="idIngrediente"
                                               value="${ingrediente.idIngrediente}">

                                        <div class="campo-formulario">

                                            <label>

                                                Cantidad de salida

                                            </label>

                                            <input type="number"
                                                   name="cantidad"
                                                   min="${unidadEntera ? '1' : '0.001'}"
                                                   step="${unidadEntera ? '1' : '0.001'}"
                                                   max="${ingrediente.existencia}"
                                                   required>

                                        </div>

                                        <div class="campo-formulario">

                                            <label>

                                                Motivo de la salida

                                            </label>

                                            <textarea
                                                name="motivo"
                                                maxlength="300"
                                                required></textarea>

                                        </div>

                                        <div class="pedido-aviso">

                                            Las salidas de ingredientes
                                            asociadas a la preparación
                                            de pedidos se registran
                                            automáticamente.

                                        </div>

                                        <label>

                                            <input type="checkbox"
                                                   required>

                                            Confirmo la salida del almacén.

                                        </label>

                                        <button type="submit"
                                                class="btn btn-azul"
                                                ${ingrediente.existencia le 0
                                                    ? 'disabled' : ''}>

                                            Registrar salida

                                        </button>

                                    </form>

                                </details>

                                <details class="gestion-ingrediente">

                                    <summary>

                                        Registrar merma

                                    </summary>

                                    <form method="POST"
                                          action="${pageContext.request.contextPath}/inventario?accion=merma">

                                        <input type="hidden"
                                               name="_csrf"
                                               value="${fn:escapeXml(tokenFormulario)}">

                                        <input type="hidden"
                                               name="idIngrediente"
                                               value="${ingrediente.idIngrediente}">

                                        <div class="campo-formulario">

                                            <label>

                                                Cantidad perdida

                                            </label>

                                            <input type="number"
                                                   name="cantidad"
                                                   min="${unidadEntera ? '1' : '0.001'}"
                                                   step="${unidadEntera ? '1' : '0.001'}"
                                                   max="${ingrediente.existencia}"
                                                   required>

                                        </div>

                                        <div class="campo-formulario">

                                            <label>

                                                Motivo de la merma

                                            </label>

                                            <textarea
                                                name="motivo"
                                                maxlength="300"
                                                placeholder="Caducidad, deterioro, derrame u otra causa"
                                                required></textarea>

                                        </div>

                                        <label>

                                            <input type="checkbox"
                                                   required>

                                            Confirmo la pérdida del ingrediente.

                                        </label>

                                        <button type="submit"
                                                class="btn btn-peligro"
                                                ${ingrediente.existencia le 0
                                                    ? 'disabled' : ''}>

                                            Registrar merma

                                        </button>

                                    </form>

                                </details>

                                <c:if test="${esAdministrador}">

                                    <details class="gestion-ingrediente">

                                        <summary>

                                            Ajustar existencias

                                        </summary>

                                        <form method="POST"
                                              action="${pageContext.request.contextPath}/inventario?accion=ajuste">

                                            <input type="hidden"
                                                   name="_csrf"
                                                   value="${fn:escapeXml(tokenFormulario)}">

                                            <input type="hidden"
                                                   name="idIngrediente"
                                                   value="${ingrediente.idIngrediente}">

                                            <div class="campo-formulario">

                                                <label>

                                                    Nueva existencia física

                                                </label>

                                                <input type="number"
                                                       name="nuevaExistencia"
                                                       min="0"
                                                       step="${unidadEntera ? '1' : '0.001'}"
                                                       value="${ingrediente.existencia}"
                                                       required>

                                            </div>

                                            <div class="campo-formulario">

                                                <label>

                                                    Justificación del ajuste

                                                </label>

                                                <textarea
                                                    name="motivo"
                                                    maxlength="300"
                                                    required></textarea>

                                            </div>

                                            <div class="pedido-aviso">

                                                Introduce la existencia
                                                total encontrada durante
                                                el conteo físico, no
                                                la diferencia.

                                            </div>

                                            <label>

                                                <input type="checkbox"
                                                       required>

                                                Confirmo el conteo físico.

                                            </label>

                                            <button type="submit"
                                                    class="btn btn-primario">

                                                Aplicar ajuste

                                            </button>

                                        </form>

                                    </details>

                                </c:if>

                            </c:if>

                            <c:if test="${esAdministrador}">

                                <details class="gestion-ingrediente">

                                    <summary>

                                        Editar información

                                    </summary>

                                    <form method="POST"
                                          action="${pageContext.request.contextPath}/inventario?accion=actualizar">

                                        <input type="hidden"
                                               name="_csrf"
                                               value="${fn:escapeXml(tokenFormulario)}">

                                        <input type="hidden"
                                               name="idIngrediente"
                                               value="${ingrediente.idIngrediente}">

                                        <div class="campo-formulario">

                                            <label>Código</label>

                                            <input type="text"
                                                   name="codigo"
                                                   maxlength="30"
                                                   value="${fn:escapeXml(ingrediente.codigo)}"
                                                   required>

                                        </div>

                                        <div class="campo-formulario">

                                            <label>Nombre</label>

                                            <input type="text"
                                                   name="nombre"
                                                   maxlength="120"
                                                   value="${fn:escapeXml(ingrediente.nombre)}"
                                                   required>

                                        </div>

                                        <div class="campo-formulario">

                                            <label>Categoría</label>

                                            <input type="text"
                                                   name="categoria"
                                                   maxlength="100"
                                                   value="${fn:escapeXml(ingrediente.categoria)}"
                                                   required>

                                        </div>

                                        <div class="campo-formulario">

                                            <label>Unidad de medida</label>

                                            <input type="text"
                                                   name="unidad"
                                                   value="${fn:escapeXml(ingrediente.unidad)}"
                                                   readonly>

                                        </div>

                                        <div class="campo-formulario">

                                            <label>Stock mínimo</label>

                                            <input type="number"
                                                   name="stockMinimo"
                                                   min="0"
                                                   step="${unidadEntera ? '1' : '0.001'}"
                                                   value="${ingrediente.stockMinimo}"
                                                   required>

                                        </div>

                                        <div class="campo-formulario">

                                            <label>Ubicación</label>

                                            <input type="text"
                                                   name="ubicacion"
                                                   maxlength="150"
                                                   value="${fn:escapeXml(ingrediente.ubicacion)}">

                                        </div>

                                        <div class="campo-formulario">

                                            <label>Observaciones</label>

                                            <textarea
                                                name="observaciones"
                                                maxlength="300"><c:out value="${ingrediente.observaciones}"/></textarea>

                                        </div>

                                        <button type="submit"
                                                class="btn btn-primario">

                                            Guardar cambios

                                        </button>

                                    </form>

                                </details>

                                <details class="gestion-ingrediente">

                                    <summary>

                                        Cambiar disponibilidad administrativa

                                    </summary>

                                    <form method="POST"
                                          action="${pageContext.request.contextPath}/inventario?accion=${ingrediente.activo ? 'desactivar' : 'activar'}">

                                        <input type="hidden"
                                               name="_csrf"
                                               value="${fn:escapeXml(tokenFormulario)}">

                                        <input type="hidden"
                                               name="idIngrediente"
                                               value="${ingrediente.idIngrediente}">

                                        <p>

                                            ${ingrediente.activo
                                                ? 'Desactivar el ingrediente no elimina su historial.'
                                                : 'Activar el ingrediente permitirá utilizarlo nuevamente.'}

                                        </p>

                                        <label>

                                            <input type="checkbox"
                                                   required>

                                            Confirmo el cambio de estado.

                                        </label>

                                        <button type="submit"
                                                class="btn ${ingrediente.activo ? 'btn-peligro' : 'btn-verde'}">

                                            ${ingrediente.activo
                                                ? 'Desactivar ingrediente'
                                                : 'Activar ingrediente'}

                                        </button>

                                    </form>

                                </details>

                            </c:if>

                        </article>

                    </c:forEach>

                </section>

                <section class="dashboard-panel"
                         id="historial-movimientos">

                    <div class="panel-heading">

                        <div>

                            <h3>Historial de movimientos</h3>

                            <p>

                                Últimos 30 movimientos de almacén

                            </p>

                        </div>

                    </div>

                    <c:choose>

                        <c:when test="${empty movimientos}">

                            <div class="empty-state">

                                No hay movimientos disponibles
                                para mostrar.

                            </div>

                        </c:when>

                        <c:otherwise>

                            <div class="table-container">

                                <table class="dashboard-table">

                                    <thead>

                                        <tr>

                                            <th>ID</th>

                                            <th>Fecha</th>

                                            <th>Ingrediente</th>

                                            <th>Movimiento</th>

                                            <th>Cantidad</th>

                                            <th>Existencia anterior</th>

                                            <th>Existencia nueva</th>

                                            <th>Costo unitario</th>

                                            <th>Motivo</th>

                                            <th>Usuario</th>

                                        </tr>

                                    </thead>

                                    <tbody>

                                        <c:forEach var="movimiento"
                                                   items="${movimientos}">

                                            <tr>

                                                <td>

                                                    <c:out value="${movimiento.idMovimiento}"/>

                                                </td>

                                                <td>

                                                    <c:out value="${fn:replace(movimiento.fechaMovimiento, 'T', ' ')}"/>

                                                </td>

                                                <td>

                                                    <c:out
                                                        value="${nombresIngredientes[movimiento.idIngrediente]}"
                                                        default="Ingrediente no disponible"/>

                                                </td>

                                                <td>

                                                    <c:choose>

                                                        <c:when test="${movimiento.tipo eq 'Entrada'}">

                                                            <span class="status-label status-listo">

                                                                Entrada

                                                            </span>

                                                        </c:when>

                                                        <c:when test="${movimiento.tipo eq 'Salida'}">

                                                            <span class="status-label status-confirmado">

                                                                Salida

                                                            </span>

                                                        </c:when>

                                                        <c:when test="${movimiento.tipo eq 'Merma'}">

                                                            <span class="status-label status-agotado">

                                                                Merma

                                                            </span>

                                                        </c:when>

                                                        <c:otherwise>

                                                            <span class="status-label status-pendiente">

                                                                <c:out value="${movimiento.tipo}"/>

                                                            </span>

                                                        </c:otherwise>

                                                    </c:choose>

                                                </td>

                                                <td>

                                                    <fmt:formatNumber
                                                        value="${movimiento.cantidad}"
                                                        maxFractionDigits="3"/>

                                                </td>

                                                <td>

                                                    <fmt:formatNumber
                                                        value="${movimiento.existenciaAnterior}"
                                                        maxFractionDigits="3"/>

                                                </td>

                                                <td>

                                                    <fmt:formatNumber
                                                        value="${movimiento.existenciaNueva}"
                                                        maxFractionDigits="3"/>

                                                </td>

                                                <td>

                                                    <c:choose>

                                                        <c:when test="${movimiento.costoUnitario ne null}">

                                                            <fmt:formatNumber
                                                                value="${movimiento.costoUnitario}"
                                                                type="currency"
                                                                currencyCode="MXN"
                                                                maxFractionDigits="4"/>

                                                        </c:when>

                                                        <c:otherwise>

                                                            Sin costo

                                                        </c:otherwise>

                                                    </c:choose>

                                                </td>

                                                <td>

                                                    <c:out value="${movimiento.motivo}"/>

                                                    <c:if test="${movimiento.idPedido gt 0}">

                                                        <div>

                                                            <small>

                                                                Pedido:

                                                                <c:out value="${movimiento.idPedido}"/>

                                                            </small>

                                                        </div>

                                                    </c:if>

                                                    <c:if test="${movimiento.idCompra gt 0}">

                                                        <div>

                                                            <small>

                                                                Compra:

                                                                <c:out value="${movimiento.idCompra}"/>

                                                            </small>

                                                        </div>

                                                    </c:if>

                                                </td>

                                                <td>

                                                    Usuario

                                                    <c:out value="${movimiento.idUsuario}"/>

                                                </td>

                                            </tr>

                                        </c:forEach>

                                    </tbody>

                                </table>

                            </div>

                        </c:otherwise>

                    </c:choose>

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