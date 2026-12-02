<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="seguridad.SesionUtil"%>
<%@page import="seguridad.CsrfFilter"%>
<%@page import="dao.PedidoDAO"%>
<%@page import="dao.UsuarioDAO"%>
<%@page import="modelo.Pedido"%>
<%@page import="modelo.Usuario"%>
<%@page import="java.util.List"%>
<%@page import="java.util.ArrayList"%>
<%@page import="java.util.HashMap"%>
<%@page import="java.util.Map"%>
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
    String estado = request.getParameter("estado");
    String entrega = request.getParameter("entrega");
    String pago = request.getParameter("pago");

    buscar = buscar == null ? "" : buscar.trim();
    estado = estado == null ? "" : estado.trim();
    entrega = entrega == null ? "" : entrega.trim();
    pago = pago == null ? "" : pago.trim();

    if (buscar.length() > 150) {
        buscar = buscar.substring(0, 150);
    }

    List<Pedido> pedidos = new ArrayList<>();
    List<Usuario> vendedores = new ArrayList<>();

    Map<Integer, String> nombresUsuarios =
        new HashMap<>();

    List<String> errores = new ArrayList<>();

    Integer totalPedidos = null;
    Integer pedidosHoy = null;
    Integer pendientes = null;
    Integer confirmados = null;
    Integer preparacion = null;
    Integer listos = null;
    Integer enCamino = null;
    Integer entregados = null;
    Integer cancelados = null;

    BigDecimal importeHoy = null;

    try {

        UsuarioDAO usuarioDAO = new UsuarioDAO();

        List<Usuario> usuarios =
            usuarioDAO.listar();

        for (Usuario usuario : usuarios) {

            nombresUsuarios.put(
                usuario.getIdUsuario(),
                usuario.getNombre()
            );

        }

        if (administrador) {

            List<Usuario> personal =
                usuarioDAO.listarPorRol("VENDEDOR");

            for (Usuario vendedor : personal) {

                if (vendedor.isActivo()) {
                    vendedores.add(vendedor);
                }

            }

        }

    } catch (Exception e) {

        application.log(
            "Error consultando usuarios de pedidos",
            e
        );

        errores.add(
            "No fue posible consultar todos los datos de clientes y vendedores."
        );

    }

    try {

        PedidoDAO pedidoDAO = new PedidoDAO();

        totalPedidos =
            pedidoDAO.contarPedidos();

        pedidosHoy =
            pedidoDAO.contarPedidosHoy();

        pendientes =
            pedidoDAO.contarPorEstado("Pendiente");

        confirmados =
            pedidoDAO.contarPorEstado("Confirmado");

        preparacion =
            pedidoDAO.contarPorEstado("En preparación");

        listos =
            pedidoDAO.contarPorEstado("Listo");

        enCamino =
            pedidoDAO.contarPorEstado("En camino");

        entregados =
            pedidoDAO.contarPorEstado("Entregado");

        cancelados =
            pedidoDAO.contarPorEstado("Cancelado");

        importeHoy =
            pedidoDAO.obtenerTotalPedidosHoy();

        List<Pedido> registros =
            pedidoDAO.listar();

        String textoBusqueda =
            buscar.toLowerCase(Locale.ROOT);

        for (Pedido pedido : registros) {

            String nombreCliente =
                nombresUsuarios.getOrDefault(
                    pedido.getIdCliente(),
                    ""
                );

            String textoPedido = (
                String.valueOf(pedido.getFolio()) + " " +
                String.valueOf(pedido.getTelefono()) + " " +
                nombreCliente
            ).toLowerCase(Locale.ROOT);

            boolean coincideBusqueda =
                textoBusqueda.isEmpty() ||
                textoPedido.contains(textoBusqueda);

            boolean coincideEstado =
                estado.isEmpty() ||
                estado.equalsIgnoreCase(
                    pedido.getEstado()
                );

            boolean coincideEntrega =
                entrega.isEmpty() ||
                entrega.equalsIgnoreCase(
                    pedido.getTipoEntrega()
                );

            boolean coincidePago =
                pago.isEmpty() ||
                pago.equalsIgnoreCase(
                    pedido.getEstadoPago()
                );

            if (
                coincideBusqueda &&
                coincideEstado &&
                coincideEntrega &&
                coincidePago
            ) {
                pedidos.add(pedido);
            }

        }

        pedidos.sort(
            (a, b) -> Integer.compare(
                b.getIdPedido(),
                a.getIdPedido()
            )
        );

    } catch (Exception e) {

        application.log(
            "Error consultando administración de pedidos",
            e
        );

        errores.add(
            "No fue posible consultar toda la información de los pedidos."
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

    int totalResultados = pedidos.size();

    int totalPaginas = Math.max(
        1,
        (int) Math.ceil(
            totalResultados /
            (double) registrosPorPagina
        )
    );

    pagina = Math.min(pagina, totalPaginas);

    int desde = Math.min(
        (pagina - 1) * registrosPorPagina,
        totalResultados
    );

    int hasta = Math.min(
        desde + registrosPorPagina,
        totalResultados
    );

    List<Pedido> pedidosPagina =
        new ArrayList<>(
            pedidos.subList(desde, hasta)
        );

    request.setAttribute("pedidos", pedidosPagina);
    request.setAttribute("vendedores", vendedores);
    request.setAttribute("nombresUsuarios", nombresUsuarios);
    request.setAttribute("erroresPedidos", errores);

    request.setAttribute("buscar", buscar);
    request.setAttribute("estadoSeleccionado", estado);
    request.setAttribute("entregaSeleccionada", entrega);
    request.setAttribute("pagoSeleccionado", pago);

    request.setAttribute("totalPedidos", totalPedidos);
    request.setAttribute("pedidosHoy", pedidosHoy);
    request.setAttribute("pendientes", pendientes);
    request.setAttribute("confirmados", confirmados);
    request.setAttribute("preparacion", preparacion);
    request.setAttribute("listos", listos);
    request.setAttribute("enCamino", enCamino);
    request.setAttribute("entregados", entregados);
    request.setAttribute("cancelados", cancelados);
    request.setAttribute("importeHoy", importeHoy);

    request.setAttribute("paginaActual", pagina);
    request.setAttribute("totalPaginas", totalPaginas);
    request.setAttribute("totalResultados", totalResultados);
    request.setAttribute("registroInicial",
        totalResultados == 0 ? 0 : desde + 1
    );
    request.setAttribute("registroFinal", hasta);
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

    <title>Administración de pedidos | Dulce Placer</title>

    <link rel="stylesheet"
          href="${pageContext.request.contextPath}/estilos.css?v=5">

</head>

<body class="admin-page pedidos-page"
      data-contexto="${pageContext.request.contextPath}">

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

                <a class="activo"
                   href="${pageContext.request.contextPath}/pedidos?accion=administrar">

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

                        <c:choose>

                            <c:when test="${esAdministrador}">

                                Administrador

                            </c:when>

                            <c:otherwise>

                                Vendedor / Preparador

                            </c:otherwise>

                        </c:choose>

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

                    <h2>Administración de pedidos</h2>

                    <p>

                        Registro, seguimiento y control de pedidos

                    </p>

                </div>

                <span class="admin-role">

                    <c:choose>

                        <c:when test="${esAdministrador}">
                            Administrador
                        </c:when>

                        <c:otherwise>
                            Vendedor
                        </c:otherwise>

                    </c:choose>

                </span>

            </header>

            <div class="admin-content">

                <section class="welcome-panel">

                    <div>

                        <h2>Control de pedidos</h2>

                        <p>

                            Administra los pedidos de Dulce Placer,
                            desde su registro hasta su preparación
                            y entrega.

                        </p>

                    </div>

                    <div class="welcome-icon"
                         aria-hidden="true">

                        📋

                    </div>

                </section>

                <c:if test="${not empty erroresPedidos}">

                    <div class="dashboard-alert"
                         role="alert">

                        <strong>

                            Algunos datos no están disponibles.

                        </strong>

                        <ul>

                            <c:forEach var="error"
                                       items="${erroresPedidos}">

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

                            📋

                        </div>

                        <div class="metric-label">

                            Total de pedidos

                        </div>

                        <strong class="metric-value">

                            <c:out value="${totalPedidos}"
                                   default="—"/>

                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon blue">

                            📅

                        </div>

                        <div class="metric-label">

                            Pedidos de hoy

                        </div>

                        <strong class="metric-value">

                            <c:out value="${pedidosHoy}"
                                   default="—"/>

                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon yellow">

                            ⏳

                        </div>

                        <div class="metric-label">

                            Pendientes

                        </div>

                        <strong class="metric-value">

                            <c:out value="${pendientes}"
                                   default="—"/>

                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon green">

                            💵

                        </div>

                        <div class="metric-label">

                            Importe de pedidos de hoy

                        </div>

                        <strong class="metric-value">

                            <c:choose>

                                <c:when test="${importeHoy ne null}">

                                    <fmt:formatNumber
                                        value="${importeHoy}"
                                        type="currency"
                                        currencyCode="MXN"/>

                                </c:when>

                                <c:otherwise>

                                    No disponible

                                </c:otherwise>

                            </c:choose>

                        </strong>

                        <div class="metric-description">

                            No equivale necesariamente a ventas cobradas.

                        </div>

                    </article>

                </section>

                <div class="section-heading">

                    <h3>Estados de los pedidos</h3>

                </div>

                <section class="metrics-grid">

                    <article class="metric-card">

                        <div class="metric-label">

                            Confirmados

                        </div>

                        <strong class="metric-value">

                            <c:out value="${confirmados}"
                                   default="—"/>

                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-label">

                            En preparación

                        </div>

                        <strong class="metric-value">

                            <c:out value="${preparacion}"
                                   default="—"/>

                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-label">

                            Listos

                        </div>

                        <strong class="metric-value">

                            <c:out value="${listos}"
                                   default="—"/>

                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-label">

                            En camino

                        </div>

                        <strong class="metric-value">

                            <c:out value="${enCamino}"
                                   default="—"/>

                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-label">

                            Entregados

                        </div>

                        <strong class="metric-value">

                            <c:out value="${entregados}"
                                   default="—"/>

                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-label">

                            Cancelados

                        </div>

                        <strong class="metric-value">

                            <c:out value="${cancelados}"
                                   default="—"/>

                        </strong>

                    </article>

                </section>

                <div class="section-heading">

                    <h3>Historial de pedidos</h3>

                    <div class="acciones-superiores">

                        <a class="btn btn-secundario"
                           href="${pageContext.request.contextPath}/pedidos?accion=administrar">

                            ↻ Actualizar

                        </a>

                        <a class="btn btn-primario"
                           href="${pageContext.request.contextPath}/index.html">

                            Abrir catálogo

                        </a>

                    </div>

                </div>

                <section class="dashboard-panel">

                    <form method="GET"
                          action="${pageContext.request.contextPath}/pedidos"
                          class="filtros-pedidos">

                        <input type="hidden"
                               name="accion"
                               value="administrar">

                        <div class="campo-formulario">

                            <label for="buscar">

                                Buscar pedido

                            </label>

                            <input type="search"
                                   id="buscar"
                                   name="buscar"
                                   maxlength="150"
                                   value="${fn:escapeXml(buscar)}"
                                   placeholder="Folio, cliente o teléfono">

                        </div>

                        <div class="campo-formulario">

                            <label for="estado">

                                Estado del pedido

                            </label>

                            <select id="estado"
                                    name="estado">

                                <option value="">

                                    Todos los estados

                                </option>

                                <c:forEach var="opcion"
                                           items="${fn:split('Pendiente,Confirmado,En preparación,Listo,En camino,Entregado,Cancelado', ',')}">

                                    <option
                                        value="${fn:escapeXml(opcion)}"
                                        ${estadoSeleccionado eq opcion ? 'selected' : ''}>

                                        <c:out value="${opcion}"/>

                                    </option>

                                </c:forEach>

                            </select>

                        </div>

                        <div class="campo-formulario">

                            <label for="entrega">

                                Tipo de entrega

                            </label>

                            <select id="entrega"
                                    name="entrega">

                                <option value="">

                                    Todas las entregas

                                </option>

                                <option value="Recoger"
                                    ${entregaSeleccionada eq 'Recoger' ? 'selected' : ''}>

                                    Recoger en tienda

                                </option>

                                <option value="Domicilio"
                                    ${entregaSeleccionada eq 'Domicilio' ? 'selected' : ''}>

                                    A domicilio

                                </option>

                            </select>

                        </div>

                        <div class="campo-formulario">

                            <label for="pago">

                                Estado del pago

                            </label>

                            <select id="pago"
                                    name="pago">

                                <option value="">

                                    Todos los pagos

                                </option>

                                <c:forEach var="opcion"
                                           items="${fn:split('Pendiente,Por verificar,Pagado', ',')}">

                                    <option
                                        value="${fn:escapeXml(opcion)}"
                                        ${pagoSeleccionado eq opcion ? 'selected' : ''}>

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
                               href="${pageContext.request.contextPath}/pedidos?accion=administrar">

                                Limpiar filtros

                            </a>

                        </div>

                    </form>

                </section>

                <section class="dashboard-panel">

                    <div class="panel-heading">

                        <h3>

                            Pedidos registrados

                        </h3>

                        <span>

                            <c:out value="${totalResultados}"/>

                            resultados

                        </span>

                    </div>

                    <c:choose>

                        <c:when test="${empty pedidos}">

                            <div class="empty-state">

                                <c:choose>

                                    <c:when test="${not empty erroresPedidos}">

                                        No se pudo obtener información completa.
                                        Verifica la conexión con la base de datos.

                                    </c:when>

                                    <c:otherwise>

                                        No se encontraron pedidos con
                                        los filtros seleccionados.

                                    </c:otherwise>

                                </c:choose>

                            </div>

                        </c:when>

                        <c:otherwise>

                            <div class="table-container">

                                <table class="dashboard-table">

                                    <thead>

                                        <tr>

                                            <th>Folio</th>

                                            <th>Fecha</th>

                                            <th>Cliente</th>

                                            <th>Vendedor</th>

                                            <th>Entrega</th>

                                            <th>Total</th>

                                            <th>Pago</th>

                                            <th>Estado</th>

                                            <th>Acciones</th>

                                        </tr>

                                    </thead>

                                    <tbody>

                                        <c:forEach var="pedido"
                                                   items="${pedidos}">

                                            <tr>

                                                <td>

                                                    <strong>

                                                        <c:out value="${pedido.folio}"/>

                                                    </strong>

                                                </td>

                                                <td>

                                                    <c:out value="${fn:replace(pedido.fechaPedido, 'T', ' ')}"/>

                                                </td>

                                                <td>

                                                    <strong>

                                                        <c:out value="${nombresUsuarios[pedido.idCliente]}"
                                                               default="Cliente no disponible"/>

                                                    </strong>

                                                    <div>

                                                        <small>

                                                            <c:out value="${pedido.telefono}"/>

                                                        </small>

                                                    </div>

                                                </td>

                                                <td>

                                                    <c:out value="${nombresUsuarios[pedido.idVendedor]}"
                                                           default="Sin asignar"/>

                                                </td>

                                                <td>

                                                    <c:out value="${pedido.tipoEntrega}"/>

                                                </td>

                                                <td>

                                                    <strong>

                                                        <fmt:formatNumber
                                                            value="${pedido.total}"
                                                            type="currency"
                                                            currencyCode="MXN"/>

                                                    </strong>

                                                </td>

                                                <td>

                                                    <c:choose>

                                                        <c:when test="${pedido.estadoPago eq 'Pagado'}">

                                                            <span class="status-label status-listo">

                                                                Pagado

                                                            </span>

                                                        </c:when>

                                                        <c:when test="${pedido.estadoPago eq 'Por verificar'}">

                                                            <span class="status-label status-confirmado">

                                                                Por verificar

                                                            </span>

                                                        </c:when>

                                                        <c:otherwise>

                                                            <span class="status-label status-pendiente">

                                                                <c:out value="${pedido.estadoPago}"/>

                                                            </span>

                                                        </c:otherwise>

                                                    </c:choose>

                                                    <div>

                                                        <small>

                                                            <c:out value="${pedido.metodoPago}"/>

                                                        </small>

                                                    </div>

                                                </td>

                                                <td>

                                                    <c:choose>

                                                        <c:when test="${pedido.estado eq 'Pendiente'}">

                                                            <span class="status-label status-pendiente">

                                                                Pendiente

                                                            </span>

                                                        </c:when>

                                                        <c:when test="${pedido.estado eq 'Confirmado'}">

                                                            <span class="status-label status-confirmado">

                                                                Confirmado

                                                            </span>

                                                        </c:when>

                                                        <c:when test="${pedido.estado eq 'En preparación'}">

                                                            <span class="status-label status-preparacion">

                                                                En preparación

                                                            </span>

                                                        </c:when>

                                                        <c:when test="${pedido.estado eq 'Listo'}">

                                                            <span class="status-label status-listo">

                                                                Listo

                                                            </span>

                                                        </c:when>

                                                        <c:when test="${pedido.estado eq 'En camino'}">

                                                            <span class="status-label status-camino">

                                                                En camino

                                                            </span>

                                                        </c:when>

                                                        <c:when test="${pedido.estado eq 'Entregado'}">

                                                            <span class="status-label status-listo">

                                                                Entregado

                                                            </span>

                                                        </c:when>

                                                        <c:when test="${pedido.estado eq 'Cancelado'}">

                                                            <span class="status-label status-agotado">

                                                                Cancelado

                                                            </span>

                                                        </c:when>

                                                        <c:otherwise>

                                                            <span class="status-label">

                                                                <c:out value="${pedido.estado}"/>

                                                            </span>

                                                        </c:otherwise>

                                                    </c:choose>

                                                </td>

                                                <td>

                                                    <c:url var="urlSeguimiento"
                                                           value="/pedidos">

                                                        <c:param name="accion"
                                                                 value="seguimiento"/>

                                                        <c:param name="folio"
                                                                 value="${pedido.folio}"/>

                                                    </c:url>

                                                    <a class="btn btn-secundario"
                                                       href="${fn:escapeXml(urlSeguimiento)}">

                                                        Ver seguimiento

                                                    </a>

                                                    <a class="btn btn-secundario"
                                                       href="#pedido-${pedido.idPedido}">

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

                            pedidos

                        </span>

                        <div class="paginacion-botones">

                            <c:if test="${paginaActual gt 1}">

                                <c:url var="urlAnterior"
                                       value="/pedidos">

                                    <c:param name="accion"
                                             value="administrar"/>

                                    <c:param name="pagina"
                                             value="${paginaActual - 1}"/>

                                    <c:param name="buscar"
                                             value="${buscar}"/>

                                    <c:param name="estado"
                                             value="${estadoSeleccionado}"/>

                                    <c:param name="entrega"
                                             value="${entregaSeleccionada}"/>

                                    <c:param name="pago"
                                             value="${pagoSeleccionado}"/>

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
                                       value="/pedidos">

                                    <c:param name="accion"
                                             value="administrar"/>

                                    <c:param name="pagina"
                                             value="${paginaActual + 1}"/>

                                    <c:param name="buscar"
                                             value="${buscar}"/>

                                    <c:param name="estado"
                                             value="${estadoSeleccionado}"/>

                                    <c:param name="entrega"
                                             value="${entregaSeleccionada}"/>

                                    <c:param name="pago"
                                             value="${pagoSeleccionado}"/>

                                </c:url>

                                <a class="btn btn-secundario"
                                   href="${fn:escapeXml(urlSiguiente)}">

                                    Siguiente

                                </a>

                            </c:if>

                        </div>

                    </div>

                </section>

                <div class="section-heading">

                    <h3>Gestión individual de pedidos</h3>

                </div>

                <section class="pedidos-grid">

                    <c:forEach var="pedido"
                               items="${pedidos}">

                        <article class="pedido-card"
                                 id="pedido-${pedido.idPedido}">

                            <div class="pedido-header">

                                <div>

                                    <h4>

                                        <c:out value="${pedido.folio}"/>

                                    </h4>

                                    <small>

                                        <c:out value="${nombresUsuarios[pedido.idCliente]}"
                                               default="Cliente no disponible"/>

                                    </small>

                                </div>

                                <span class="status-label">

                                    <c:out value="${pedido.estado}"/>

                                </span>

                            </div>

                            <div class="pedido-informacion">

                                <div class="dato-pedido">

                                    <small>Teléfono</small>

                                    <strong>

                                        <c:out value="${pedido.telefono}"/>

                                    </strong>

                                </div>

                                <div class="dato-pedido">

                                    <small>Tipo de entrega</small>

                                    <strong>

                                        <c:out value="${pedido.tipoEntrega}"/>

                                    </strong>

                                </div>

                                <div class="dato-pedido">

                                    <small>Método de pago</small>

                                    <strong>

                                        <c:out value="${pedido.metodoPago}"/>

                                    </strong>

                                </div>

                                <div class="dato-pedido">

                                    <small>Estado del pago</small>

                                    <strong>

                                        <c:out value="${pedido.estadoPago}"/>

                                    </strong>

                                </div>

                                <c:if test="${pedido.tipoEntrega eq 'Domicilio'}">

                                    <div class="dato-pedido">

                                        <small>Dirección de entrega</small>

                                        <strong>

                                            <c:out value="${pedido.direccionEntrega}"/>

                                        </strong>

                                    </div>

                                    <div class="dato-pedido">

                                        <small>Referencias</small>

                                        <strong>

                                            <c:out value="${pedido.referencias}"
                                                   default="Sin referencias"/>

                                        </strong>

                                    </div>

                                </c:if>

                            </div>

                            <c:if test="${not empty pedido.observaciones}">

                                <div class="pedido-aviso">

                                    <strong>Observaciones:</strong>

                                    <c:out value="${pedido.observaciones}"/>

                                </div>

                            </c:if>

                            <div class="pedido-total">

                                <span>Total del pedido</span>

                                <strong>

                                    <fmt:formatNumber
                                        value="${pedido.total}"
                                        type="currency"
                                        currencyCode="MXN"/>

                                </strong>

                            </div>

                            <c:choose>

                                <c:when test="${pedido.estado eq 'Entregado'
                                                or pedido.estado eq 'Cancelado'}">

                                    <div class="pedido-aviso">

                                        Este pedido se encuentra cerrado.

                                    </div>

                                </c:when>

                                <c:otherwise>

                                    <details class="gestion-pedido">

                                        <summary>

                                            Asignar vendedor

                                        </summary>

                                        <c:choose>

                                            <c:when test="${esAdministrador}">

                                                <form method="POST"
                                                      action="${pageContext.request.contextPath}/pedidos?accion=asignarVendedor">

                                                    <input type="hidden"
                                                           name="_csrf"
                                                           value="${fn:escapeXml(tokenFormulario)}">

                                                    <input type="hidden"
                                                           name="idPedido"
                                                           value="${pedido.idPedido}">

                                                    <div class="campo-formulario">

                                                        <label for="vendedor-${pedido.idPedido}">

                                                            Vendedor responsable

                                                        </label>

                                                        <select
                                                            id="vendedor-${pedido.idPedido}"
                                                            name="idVendedor"
                                                            required>

                                                            <option value="">

                                                                Selecciona un vendedor

                                                            </option>

                                                            <c:forEach var="vendedor"
                                                                       items="${vendedores}">

                                                                <option
                                                                    value="${vendedor.idUsuario}"
                                                                    ${pedido.idVendedor eq vendedor.idUsuario ? 'selected' : ''}>

                                                                    <c:out value="${vendedor.nombre}"/>

                                                                </option>

                                                            </c:forEach>

                                                        </select>

                                                    </div>

                                                    <button type="submit"
                                                            class="btn btn-primario">

                                                        Guardar asignación

                                                    </button>

                                                </form>

                                            </c:when>

                                            <c:otherwise>

                                                <form method="POST"
                                                      action="${pageContext.request.contextPath}/pedidos?accion=asignarVendedor">

                                                    <input type="hidden"
                                                           name="_csrf"
                                                           value="${fn:escapeXml(tokenFormulario)}">

                                                    <input type="hidden"
                                                           name="idPedido"
                                                           value="${pedido.idPedido}">

                                                    <button type="submit"
                                                            class="btn btn-primario">

                                                        Asignarme este pedido

                                                    </button>

                                                </form>

                                            </c:otherwise>

                                        </c:choose>

                                    </details>

                                    <details class="gestion-pedido">

                                        <summary>

                                            Actualizar estado del pedido

                                        </summary>

                                        <c:choose>

                                            <c:when test="${pedido.estado eq 'Pendiente'}">

                                                <form method="POST"
                                                      action="${pageContext.request.contextPath}/pedidos?accion=cambiarEstado">

                                                    <input type="hidden"
                                                           name="_csrf"
                                                           value="${fn:escapeXml(tokenFormulario)}">

                                                    <input type="hidden"
                                                           name="idPedido"
                                                           value="${pedido.idPedido}">

                                                    <input type="hidden"
                                                           name="estado"
                                                           value="Confirmado">

                                                    <button type="submit"
                                                            class="btn btn-azul">

                                                        Confirmar pedido

                                                    </button>

                                                </form>

                                            </c:when>

                                            <c:when test="${pedido.estado eq 'Confirmado'}">

                                                <form method="POST"
                                                      action="${pageContext.request.contextPath}/inventario?accion=iniciarPreparacion">

                                                    <input type="hidden"
                                                           name="_csrf"
                                                           value="${fn:escapeXml(tokenFormulario)}">

                                                    <input type="hidden"
                                                           name="idPedido"
                                                           value="${pedido.idPedido}">

                                                    <div class="pedido-aviso">

                                                        Esta operación descontará
                                                        los ingredientes necesarios
                                                        del inventario.

                                                    </div>

                                                    <label>

                                                        <input type="checkbox"
                                                               required>

                                                        Confirmo el inicio de la preparación.

                                                    </label>

                                                    <button type="submit"
                                                            class="btn btn-primario">

                                                        Iniciar preparación

                                                    </button>

                                                </form>

                                            </c:when>

                                            <c:when test="${pedido.estado eq 'En preparación'}">

                                                <form method="POST"
                                                      action="${pageContext.request.contextPath}/pedidos?accion=cambiarEstado">

                                                    <input type="hidden"
                                                           name="_csrf"
                                                           value="${fn:escapeXml(tokenFormulario)}">

                                                    <input type="hidden"
                                                           name="idPedido"
                                                           value="${pedido.idPedido}">

                                                    <input type="hidden"
                                                           name="estado"
                                                           value="Listo">

                                                    <button type="submit"
                                                            class="btn btn-verde">

                                                        Marcar como listo

                                                    </button>

                                                </form>

                                            </c:when>

                                            <c:when test="${pedido.estado eq 'Listo'
                                                            and pedido.tipoEntrega eq 'Domicilio'}">

                                                <form method="POST"
                                                      action="${pageContext.request.contextPath}/pedidos?accion=cambiarEstado">

                                                    <input type="hidden"
                                                           name="_csrf"
                                                           value="${fn:escapeXml(tokenFormulario)}">

                                                    <input type="hidden"
                                                           name="idPedido"
                                                           value="${pedido.idPedido}">

                                                    <input type="hidden"
                                                           name="estado"
                                                           value="En camino">

                                                    <button type="submit"
                                                            class="btn btn-azul">

                                                        Enviar a domicilio

                                                    </button>

                                                </form>

                                            </c:when>

                                            <c:otherwise>

                                                <div class="pedido-aviso">

                                                    La entrega definitiva está
                                                    pendiente de integración
                                                    con el registro de ventas.

                                                </div>

                                            </c:otherwise>

                                        </c:choose>

                                    </details>

                                    <c:if test="${pedido.estadoPago eq 'Pendiente'
                                                  or pedido.estadoPago eq 'Por verificar'}">

                                        <details class="gestion-pedido">

                                            <summary>

                                                Actualizar pago

                                            </summary>

                                            <form method="POST"
                                                  action="${pageContext.request.contextPath}/pedidos?accion=actualizarPago">

                                                <input type="hidden"
                                                       name="_csrf"
                                                       value="${fn:escapeXml(tokenFormulario)}">

                                                <input type="hidden"
                                                       name="idPedido"
                                                       value="${pedido.idPedido}">

                                                <div class="campo-formulario">

                                                    <label for="pago-${pedido.idPedido}">

                                                        Nuevo estado del pago

                                                    </label>

                                                    <select
                                                        id="pago-${pedido.idPedido}"
                                                        name="estadoPago"
                                                        required>

                                                        <option value="">

                                                            Selecciona un estado

                                                        </option>

                                                        <c:if test="${pedido.estadoPago eq 'Pendiente'}">

                                                            <option value="Por verificar">

                                                                Por verificar

                                                            </option>

                                                        </c:if>

                                                        <option value="Pagado">

                                                            Pagado

                                                        </option>

                                                    </select>

                                                </div>

                                                <label>

                                                    <input type="checkbox"
                                                           required>

                                                    Confirmo que el estado seleccionado
                                                    corresponde a la situación real del pago.

                                                </label>

                                                <button type="submit"
                                                        class="btn btn-verde">

                                                    Guardar estado del pago

                                                </button>

                                            </form>

                                        </details>

                                    </c:if>

                                    <c:if test="${(pedido.estado eq 'Pendiente'
                                                  or pedido.estado eq 'Confirmado')
                                                  and pedido.estadoPago eq 'Pendiente'}">

                                        <details class="gestion-pedido">

                                            <summary>

                                                Cancelar pedido

                                            </summary>

                                            <form method="POST"
                                                  action="${pageContext.request.contextPath}/pedidos?accion=cancelar">

                                                <input type="hidden"
                                                       name="_csrf"
                                                       value="${fn:escapeXml(tokenFormulario)}">

                                                <input type="hidden"
                                                       name="idPedido"
                                                       value="${pedido.idPedido}">

                                                <div class="campo-formulario">

                                                    <label for="motivo-${pedido.idPedido}">

                                                        Motivo de cancelación

                                                    </label>

                                                    <textarea
                                                        id="motivo-${pedido.idPedido}"
                                                        name="motivo"
                                                        maxlength="500"
                                                        required
                                                        placeholder="Describe el motivo de la cancelación"></textarea>

                                                </div>

                                                <label>

                                                    <input type="checkbox"
                                                           required>

                                                    Confirmo la cancelación del pedido.

                                                </label>

                                                <button type="submit"
                                                        class="btn btn-peligro">

                                                    Cancelar definitivamente

                                                </button>

                                            </form>

                                        </details>

                                    </c:if>

                                </c:otherwise>

                            </c:choose>

                            <c:url var="urlDetalle"
                                   value="/pedidos">

                                <c:param name="accion"
                                         value="seguimiento"/>

                                <c:param name="folio"
                                         value="${pedido.folio}"/>

                            </c:url>

                            <a class="btn btn-secundario"
                               href="${fn:escapeXml(urlDetalle)}">

                                Consultar seguimiento

                            </a>

                        </article>

                    </c:forEach>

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