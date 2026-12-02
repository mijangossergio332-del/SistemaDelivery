<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="seguridad.SesionUtil"%>
<%@page import="seguridad.CsrfFilter"%>
<%@page import="dao.PedidoDAO"%>
<%@page import="dao.ProductoDAO"%>
<%@page import="dao.InventarioDAO"%>
<%@page import="dao.VentaDAO"%>
<%@page import="dao.UsuarioDAO"%>
<%@page import="dao.ProveedorDAO"%>
<%@page import="conexion.Conexion"%>
<%@page import="modelo.Ingrediente"%>
<%@page import="modelo.Pedido"%>
<%@page import="java.math.BigDecimal"%>
<%@page import="java.time.LocalDate"%>
<%@page import="java.time.format.DateTimeFormatter"%>
<%@page import="java.sql.Connection"%>
<%@page import="java.sql.PreparedStatement"%>
<%@page import="java.sql.ResultSet"%>
<%@page import="java.sql.Date"%>
<%@page import="java.util.List"%>
<%@page import="java.util.ArrayList"%>

<%@taglib prefix="c" uri="jakarta.tags.core"%>
<%@taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<%@taglib prefix="fn" uri="jakarta.tags.functions"%>

<%
    response.setHeader(
        "Cache-Control",
        "no-cache, no-store, must-revalidate"
    );

    response.setHeader("Pragma", "no-cache");
    response.setDateHeader("Expires", 0);

    if (!SesionUtil.estaAutenticado(request)) {
        response.sendRedirect(
            request.getContextPath() + "/login"
        );
        return;
    }

    if (!SesionUtil.esAdministrador(request)) {
        response.sendError(
            403,
            "No tienes permisos para acceder al panel administrativo."
        );
        return;
    }

    String contexto = request.getContextPath();

    String nombreUsuario =
        SesionUtil.obtenerNombreUsuario(request);

    String tokenCsrf =
        CsrfFilter.obtenerOCrearToken(request);

    LocalDate hoy = LocalDate.now();
    LocalDate inicioMes = hoy.withDayOfMonth(1);

    String fechaActual = hoy.format(
        DateTimeFormatter.ofPattern("dd/MM/yyyy")
    );

    int totalPedidos = 0;
    int pedidosHoy = 0;
    int pedidosPendientes = 0;
    int pedidosConfirmados = 0;
    int pedidosPreparacion = 0;
    int pedidosListos = 0;
    int pedidosEnCamino = 0;
    int pedidosEntregados = 0;
    int pedidosCancelados = 0;

    int totalProductos = 0;
    int productosDisponibles = 0;
    int productosAgotados = 0;

    int totalIngredientes = 0;
    int ingredientesStockBajo = 0;
    int ingredientesAgotados = 0;

    int totalUsuarios = 0;
    int usuariosActivos = 0;
    int totalProveedores = 0;

    BigDecimal ventasHoy = BigDecimal.ZERO;
    BigDecimal ventasMes = BigDecimal.ZERO;
    BigDecimal cobrosHoy = BigDecimal.ZERO;
    BigDecimal gastosMes = BigDecimal.ZERO;
    BigDecimal utilidadBrutaMes = null;
    BigDecimal resultadoEstimado = null;
    BigDecimal valorInventario = BigDecimal.ZERO;
    BigDecimal saldoPendiente = BigDecimal.ZERO;
    BigDecimal cuentasPorPagar = BigDecimal.ZERO;

    List<Pedido> pedidosRecientes =
        new ArrayList<Pedido>();

    List<Ingrediente> ingredientesReposicion =
        new ArrayList<Ingrediente>();

    List<String> errores =
        new ArrayList<String>();

    PedidoDAO pedidoDAO = new PedidoDAO();
    ProductoDAO productoDAO = new ProductoDAO();
    InventarioDAO inventarioDAO = new InventarioDAO();
    VentaDAO ventaDAO = new VentaDAO();
    UsuarioDAO usuarioDAO = new UsuarioDAO();
    ProveedorDAO proveedorDAO = new ProveedorDAO();

    try {
        totalPedidos = pedidoDAO.contarPedidos();

        pedidosHoy = pedidoDAO.contarPedidosHoy();

        pedidosPendientes =
            pedidoDAO.contarPorEstado("Pendiente");

        pedidosConfirmados =
            pedidoDAO.contarPorEstado("Confirmado");

        pedidosPreparacion =
            pedidoDAO.contarPorEstado("En preparación");

        pedidosListos =
            pedidoDAO.contarPorEstado("Listo");

        pedidosEnCamino =
            pedidoDAO.contarPorEstado("En camino");

        pedidosEntregados =
            pedidoDAO.contarPorEstado("Entregado");

        pedidosCancelados =
            pedidoDAO.contarPorEstado("Cancelado");

        List<Pedido> pedidos = pedidoDAO.listar();

        pedidos.sort(
            (a, b) -> Integer.compare(
                b.getIdPedido(),
                a.getIdPedido()
            )
        );

        pedidosRecientes.addAll(
            pedidos.subList(
                0,
                Math.min(8, pedidos.size())
            )
        );

    } catch (Exception e) {
        application.log("Error al consultar pedidos", e);
        errores.add(
            "No fue posible consultar toda la información de pedidos."
        );
    }

    try {
        totalIngredientes =
            inventarioDAO.contarIngredientes();

        valorInventario =
            inventarioDAO.obtenerValorInventario();

        ingredientesStockBajo =
            inventarioDAO.contarStockBajo();

        ingredientesAgotados =
            inventarioDAO.contarAgotados();

        List<Ingrediente> ingredientes =
            inventarioDAO.listarParaReposicion();

        ingredientesReposicion.addAll(
            ingredientes.subList(
                0,
                Math.min(8, ingredientes.size())
            )
        );

    } catch (Exception e) {
        application.log("Error al consultar inventario", e);
        errores.add(
            "No fue posible consultar toda la información del inventario."
        );
    }

    try {
        ventasHoy =
            ventaDAO.obtenerVentasHoy();

        ventasMes =
            ventaDAO.obtenerVentasMes();

        cobrosHoy =
            ventaDAO.obtenerCobrosHoy();

        utilidadBrutaMes =
            ventaDAO.obtenerUtilidadMes();

        saldoPendiente =
            ventaDAO.obtenerSaldoPendiente();

    } catch (Exception e) {
        application.log("Error al consultar ventas", e);
        errores.add(
            "No fue posible consultar toda la información de ventas."
        );
    }

    try {
        totalUsuarios =
            usuarioDAO.contarUsuarios();

        usuariosActivos =
            usuarioDAO.contarUsuariosActivos();

    } catch (Exception e) {
        application.log("Error al consultar usuarios", e);
        errores.add(
            "No fue posible consultar la información de usuarios."
        );
    }

    try {
        totalProveedores =
            proveedorDAO.contarProveedores();

        cuentasPorPagar =
            proveedorDAO.obtenerSaldoTotalPendiente();

    } catch (Exception e) {
        application.log("Error al consultar proveedores", e);
        errores.add(
            "No fue posible consultar la información de proveedores."
        );
    }

    try (Connection con = Conexion.getConexion()) {

        String sqlProductos =
            "SELECT COUNT(*) AS total, " +
            "COALESCE(SUM(CASE WHEN estado = 'Disponible' " +
            "THEN 1 ELSE 0 END), 0) AS disponibles, " +
            "COALESCE(SUM(CASE WHEN estado = 'Agotado' " +
            "THEN 1 ELSE 0 END), 0) AS agotados " +
            "FROM productos";

        try (
            PreparedStatement ps =
                con.prepareStatement(sqlProductos);

            ResultSet rs = ps.executeQuery()
        ) {
            if (rs.next()) {
                totalProductos = rs.getInt("total");

                productosDisponibles =
                    rs.getInt("disponibles");

                productosAgotados =
                    rs.getInt("agotados");
            }
        }

        String sqlGastos =
            "SELECT COALESCE(SUM(importe), 0) AS total " +
            "FROM gastos " +
            "WHERE estado <> 'Cancelado' " +
            "AND fecha_gasto >= ? " +
            "AND fecha_gasto <= ?";

        try (
            PreparedStatement ps =
                con.prepareStatement(sqlGastos)
        ) {
            ps.setDate(1, Date.valueOf(inicioMes));
            ps.setDate(2, Date.valueOf(hoy));

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    gastosMes = rs.getBigDecimal("total");
                }
            }
        }

        if (utilidadBrutaMes != null) {
            resultadoEstimado =
                utilidadBrutaMes.subtract(gastosMes);
        }

    } catch (Exception e) {
        application.log("Error en indicadores administrativos", e);
        errores.add(
            "No fue posible consultar todos los indicadores administrativos."
        );
    }

    request.setAttribute("contexto", contexto);
    request.setAttribute("nombreUsuario", nombreUsuario);
    request.setAttribute("tokenFormulario", tokenCsrf);
    request.setAttribute("fechaActual", fechaActual);

    request.setAttribute("totalPedidos", totalPedidos);
    request.setAttribute("pedidosHoy", pedidosHoy);
    request.setAttribute("pedidosPendientes", pedidosPendientes);
    request.setAttribute("pedidosConfirmados", pedidosConfirmados);
    request.setAttribute("pedidosPreparacion", pedidosPreparacion);
    request.setAttribute("pedidosListos", pedidosListos);
    request.setAttribute("pedidosEnCamino", pedidosEnCamino);
    request.setAttribute("pedidosEntregados", pedidosEntregados);
    request.setAttribute("pedidosCancelados", pedidosCancelados);

    request.setAttribute("totalProductos", totalProductos);
    request.setAttribute("productosDisponibles", productosDisponibles);
    request.setAttribute("productosAgotados", productosAgotados);

    request.setAttribute("totalIngredientes", totalIngredientes);
    request.setAttribute("ingredientesStockBajo", ingredientesStockBajo);
    request.setAttribute("ingredientesAgotados", ingredientesAgotados);

    request.setAttribute("totalUsuarios", totalUsuarios);
    request.setAttribute("usuariosActivos", usuariosActivos);
    request.setAttribute("totalProveedores", totalProveedores);

    request.setAttribute("ventasHoy", ventasHoy);
    request.setAttribute("ventasMes", ventasMes);
    request.setAttribute("cobrosHoy", cobrosHoy);
    request.setAttribute("gastosMes", gastosMes);
    request.setAttribute("utilidadBrutaMes", utilidadBrutaMes);
    request.setAttribute("resultadoEstimado", resultadoEstimado);
    request.setAttribute("valorInventario", valorInventario);
    request.setAttribute("saldoPendiente", saldoPendiente);
    request.setAttribute("cuentasPorPagar", cuentasPorPagar);

    request.setAttribute("pedidosRecientes", pedidosRecientes);
    request.setAttribute("ingredientesReposicion", ingredientesReposicion);
    request.setAttribute("erroresDashboard", errores);
%>

<!DOCTYPE html>
<html lang="es">
<head>

    <meta charset="UTF-8">

    <meta name="viewport"
          content="width=device-width, initial-scale=1.0">

    <title>Panel administrativo | Dulce Placer</title>

    <link rel="stylesheet"
          href="${contexto}/estilos.css?v=12">

</head>

<body class="admin-page">

    <fmt:setLocale value="es_MX"/>

    <div class="admin-layout">

        <aside class="admin-sidebar">

            <a class="sidebar-brand"
               href="${contexto}/administrador.jsp">

                <span class="sidebar-brand-icon">🧁</span>

                <div>
                    <strong>Dulce Placer</strong>
                    <small>Administración</small>
                </div>

            </a>

            <nav class="sidebar-menu">

                <span class="menu-label">PRINCIPAL</span>

                <a class="active"
                   href="${contexto}/administrador.jsp">
                    🏠 Panel principal
                </a>

                <span class="menu-label">OPERACIONES</span>

                <a href="${contexto}/pedidos.jsp">
                    📋 Pedidos
                </a>

                <a href="${contexto}/productos.jsp">
                    🧁 Productos
                </a>

                <a href="${contexto}/inventario.jsp">
                    📦 Inventario
                </a>

                <a href="${contexto}/ventas.jsp">
                    💰 Ventas
                </a>

                <span class="menu-label">ADMINISTRACIÓN</span>

                <a href="${contexto}/gastos.jsp">
                    💳 Gastos
                </a>

                <a href="${contexto}/compras.jsp">
                    🛒 Compras
                </a>

                <a href="${contexto}/proveedores.jsp">
                    🚚 Proveedores
                </a>

                <a href="${contexto}/usuarios.jsp">
                    👥 Usuarios
                </a>

                <a href="${contexto}/reportes.jsp">
                    📊 Reportes
                </a>

                <span class="menu-label">ACCESOS</span>

                <a href="${contexto}/vendedor.jsp">
                    🏪 Panel del vendedor
                </a>

                <a href="${contexto}/index.html">
                    🌐 Ver tienda
                </a>

            </nav>

            <div class="sidebar-bottom">

                <div class="sidebar-user">

                    <span>👤</span>

                    <div>
                        <strong>
                            <c:out value="${nombreUsuario}"/>
                        </strong>

                        <small>Administrador</small>
                    </div>

                </div>

                <form action="${contexto}/cerrar-sesion"
                      method="POST">

                    <input type="hidden"
                           name="<%= CsrfFilter.TOKEN_SOLICITUD %>"
                           value="${fn:escapeXml(tokenFormulario)}">

                    <button type="submit"
                            class="logout-button">
                        🚪 Cerrar sesión
                    </button>

                </form>

            </div>

        </aside>

        <main class="admin-main">

            <header class="admin-header">

                <div>

                    <h1>Panel administrativo</h1>

                    <p>
                        Sistema de Gestión de Pedidos
                        y Ventas en Línea
                    </p>

                </div>

                <div>

                    <span class="admin-role">
                        Administrador
                    </span>

                    <p>
                        📅 <c:out value="${fechaActual}"/>
                    </p>

                </div>

            </header>

            <div class="admin-content">

                <section class="welcome-panel">

                    <div>

                        <h2>
                            ¡Bienvenido,
                            <c:out value="${nombreUsuario}"/>!
                        </h2>

                        <p>
                            Consulta y administra las operaciones,
                            pedidos, inventario y resultados
                            financieros de Dulce Placer.
                        </p>

                    </div>

                    <div class="welcome-icon">
                        🧁
                    </div>

                </section>

                <c:if test="${not empty erroresDashboard}">

                    <c:forEach var="error"
                               items="${erroresDashboard}">

                        <div class="dashboard-alert">

                            ⚠️ <c:out value="${error}"/>

                        </div>

                    </c:forEach>

                </c:if>

                <div class="section-heading">

                    <div>

                        <h2>Resumen financiero</h2>

                        <p>
                            Indicadores generales del negocio.
                        </p>

                    </div>

                    <a class="btn btn-secundario"
                       href="${contexto}/reportes.jsp">
                        Ver reportes
                    </a>

                </div>

                <section class="metrics-grid">

                    <article class="metric-card">

                        <div class="metric-icon">💰</div>

                        <span class="metric-label">
                            Ventas de hoy
                        </span>

                        <strong class="metric-value">

                            <fmt:formatNumber
                                value="${ventasHoy}"
                                type="currency"
                                currencySymbol="$"/>

                        </strong>

                        <small class="metric-description">
                            Ventas registradas durante el día
                        </small>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">📈</div>

                        <span class="metric-label">
                            Ventas del mes
                        </span>

                        <strong class="metric-value">

                            <fmt:formatNumber
                                value="${ventasMes}"
                                type="currency"
                                currencySymbol="$"/>

                        </strong>

                        <small class="metric-description">
                            Acumulado mensual
                        </small>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">💵</div>

                        <span class="metric-label">
                            Cobros de hoy
                        </span>

                        <strong class="metric-value">

                            <fmt:formatNumber
                                value="${cobrosHoy}"
                                type="currency"
                                currencySymbol="$"/>

                        </strong>

                        <small class="metric-description">
                            Pagos recibidos
                        </small>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">💳</div>

                        <span class="metric-label">
                            Gastos del mes
                        </span>

                        <strong class="metric-value">

                            <fmt:formatNumber
                                value="${gastosMes}"
                                type="currency"
                                currencySymbol="$"/>

                        </strong>

                        <small class="metric-description">
                            Gastos registrados no cancelados
                        </small>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">📊</div>

                        <span class="metric-label">
                            Utilidad bruta mensual
                        </span>

                        <strong class="metric-value">

                            <c:choose>

                                <c:when test="${utilidadBrutaMes ne null}">

                                    <fmt:formatNumber
                                        value="${utilidadBrutaMes}"
                                        type="currency"
                                        currencySymbol="$"/>

                                </c:when>

                                <c:otherwise>
                                    N/D
                                </c:otherwise>

                            </c:choose>

                        </strong>

                        <small class="metric-description">
                            Ingresos menos costo de ventas
                        </small>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">🧮</div>

                        <span class="metric-label">
                            Resultado estimado del mes
                        </span>

                        <strong class="metric-value">

                            <c:choose>

                                <c:when test="${resultadoEstimado ne null}">

                                    <fmt:formatNumber
                                        value="${resultadoEstimado}"
                                        type="currency"
                                        currencySymbol="$"/>

                                </c:when>

                                <c:otherwise>
                                    N/D
                                </c:otherwise>

                            </c:choose>

                        </strong>

                        <small class="metric-description">
                            Utilidad bruta menos gastos registrados
                        </small>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">⏳</div>

                        <span class="metric-label">
                            Ventas pendientes de cobro
                        </span>

                        <strong class="metric-value">

                            <fmt:formatNumber
                                value="${saldoPendiente}"
                                type="currency"
                                currencySymbol="$"/>

                        </strong>

                        <small class="metric-description">
                            Saldo pendiente de clientes
                        </small>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">🧾</div>

                        <span class="metric-label">
                            Cuentas por pagar
                        </span>

                        <strong class="metric-value">

                            <fmt:formatNumber
                                value="${cuentasPorPagar}"
                                type="currency"
                                currencySymbol="$"/>

                        </strong>

                        <small class="metric-description">
                            Adeudos con proveedores
                        </small>

                    </article>

                </section>

                <div class="section-heading">

                    <div>

                        <h2>Control de pedidos</h2>

                        <p>
                            Estado de las solicitudes de clientes.
                        </p>

                    </div>

                    <a class="btn btn-primario"
                       href="${contexto}/pedidos.jsp">
                        Gestionar pedidos
                    </a>

                </div>

                <section class="metrics-grid">

                    <article class="metric-card">

                        <div class="metric-icon">📋</div>

                        <span class="metric-label">
                            Total de pedidos
                        </span>

                        <strong class="metric-value">
                            ${totalPedidos}
                        </strong>

                        <small class="metric-description">
                            Historial general
                        </small>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">📅</div>

                        <span class="metric-label">
                            Pedidos de hoy
                        </span>

                        <strong class="metric-value">
                            ${pedidosHoy}
                        </strong>

                        <small class="metric-description">
                            Solicitudes del día
                        </small>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">⏳</div>

                        <span class="metric-label">
                            Pendientes
                        </span>

                        <strong class="metric-value">
                            ${pedidosPendientes}
                        </strong>

                        <small class="metric-description">
                            Esperando confirmación
                        </small>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">📝</div>

                        <span class="metric-label">
                            Confirmados
                        </span>

                        <strong class="metric-value">
                            ${pedidosConfirmados}
                        </strong>

                        <small class="metric-description">
                            Pedidos aceptados
                        </small>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">👩‍🍳</div>

                        <span class="metric-label">
                            En preparación
                        </span>

                        <strong class="metric-value">
                            ${pedidosPreparacion}
                        </strong>

                        <small class="metric-description">
                            Elaboración de productos
                        </small>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">✔️</div>

                        <span class="metric-label">
                            Listos
                        </span>

                        <strong class="metric-value">
                            ${pedidosListos}
                        </strong>

                        <small class="metric-description">
                            Disponibles para entrega
                        </small>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">🚚</div>

                        <span class="metric-label">
                            En camino
                        </span>

                        <strong class="metric-value">
                            ${pedidosEnCamino}
                        </strong>

                        <small class="metric-description">
                            Entregas a domicilio
                        </small>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">🎉</div>

                        <span class="metric-label">
                            Entregados
                        </span>

                        <strong class="metric-value">
                            ${pedidosEntregados}
                        </strong>

                        <small class="metric-description">
                            Pedidos finalizados
                        </small>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">❌</div>

                        <span class="metric-label">
                            Cancelados
                        </span>

                        <strong class="metric-value">
                            ${pedidosCancelados}
                        </strong>

                        <small class="metric-description">
                            Pedidos cancelados
                        </small>

                    </article>

                </section>

                <section class="dashboard-panel">

                    <div class="panel-heading">

                        <div>

                            <h2>Pedidos recientes</h2>

                            <p>
                                Últimos pedidos registrados.
                            </p>

                        </div>

                        <a class="btn btn-secundario"
                           href="${contexto}/pedidos.jsp">
                            Ver todos
                        </a>

                    </div>

                    <c:choose>

                        <c:when test="${empty pedidosRecientes}">

                            <div class="empty-state">

                                <span>📋</span>

                                <h3>No hay pedidos para mostrar</h3>

                            </div>

                        </c:when>

                        <c:otherwise>

                            <div class="table-container">

                                <table class="dashboard-table">

                                    <thead>

                                        <tr>
                                            <th>Folio</th>
                                            <th>Fecha</th>
                                            <th>Entrega</th>
                                            <th>Pago</th>
                                            <th>Estado</th>
                                            <th>Total</th>
                                            <th>Acción</th>
                                        </tr>

                                    </thead>

                                    <tbody>

                                        <c:forEach var="pedido"
                                                   items="${pedidosRecientes}">

                                            <tr>

                                                <td>
                                                    <strong>
                                                        <c:out value="${pedido.folio}"/>
                                                    </strong>
                                                </td>

                                                <td>
                                                    <c:out value="${pedido.fechaPedido}"/>
                                                </td>

                                                <td>
                                                    <c:out value="${pedido.tipoEntrega}"/>
                                                </td>

                                                <td>
                                                    <c:out value="${pedido.estadoPago}"/>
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

                                                        <c:otherwise>

                                                            <span class="status-label status-agotado">
                                                                <c:out value="${pedido.estado}"/>
                                                            </span>

                                                        </c:otherwise>

                                                    </c:choose>

                                                </td>

                                                <td>

                                                    <fmt:formatNumber
                                                        value="${pedido.total}"
                                                        type="currency"
                                                        currencySymbol="$"/>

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
                                                        Ver pedido
                                                    </a>

                                                </td>

                                            </tr>

                                        </c:forEach>

                                    </tbody>

                                </table>

                            </div>

                        </c:otherwise>

                    </c:choose>

                </section>

                <div class="section-heading">

                    <div>

                        <h2>Inventario y productos</h2>

                        <p>
                            Control de existencias y abastecimiento.
                        </p>

                    </div>

                    <a class="btn btn-primario"
                       href="${contexto}/inventario.jsp">
                        Ver inventario
                    </a>

                </div>

                <section class="metrics-grid">

                    <article class="metric-card">

                        <div class="metric-icon">🧁</div>

                        <span class="metric-label">
                            Total de productos
                        </span>

                        <strong class="metric-value">
                            ${totalProductos}
                        </strong>

                        <small class="metric-description">
                            Catálogo registrado
                        </small>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">✔️</div>

                        <span class="metric-label">
                            Productos disponibles
                        </span>

                        <strong class="metric-value">
                            ${productosDisponibles}
                        </strong>

                        <small class="metric-description">
                            Activos para su venta
                        </small>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">🚫</div>

                        <span class="metric-label">
                            Productos agotados
                        </span>

                        <strong class="metric-value">
                            ${productosAgotados}
                        </strong>

                        <small class="metric-description">
                            Sin disponibilidad
                        </small>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">📦</div>

                        <span class="metric-label">
                            Ingredientes registrados
                        </span>

                        <strong class="metric-value">
                            ${totalIngredientes}
                        </strong>

                        <small class="metric-description">
                            Insumos del inventario
                        </small>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">⚠️</div>

                        <span class="metric-label">
                            Stock bajo
                        </span>

                        <strong class="metric-value">
                            ${ingredientesStockBajo}
                        </strong>

                        <small class="metric-description">
                            Ingredientes para reposición
                        </small>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">❌</div>

                        <span class="metric-label">
                            Ingredientes agotados
                        </span>

                        <strong class="metric-value">
                            ${ingredientesAgotados}
                        </strong>

                        <small class="metric-description">
                            Sin existencias
                        </small>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">💰</div>

                        <span class="metric-label">
                            Valor del inventario
                        </span>

                        <strong class="metric-value">

                            <fmt:formatNumber
                                value="${valorInventario}"
                                type="currency"
                                currencySymbol="$"/>

                        </strong>

                        <small class="metric-description">
                            Valor de las existencias registradas
                        </small>

                    </article>

                </section>

                <section class="dashboard-panel">

                    <div class="panel-heading">

                        <div>

                            <h2>Alertas de inventario</h2>

                            <p>
                                Ingredientes que requieren reposición.
                            </p>

                        </div>

                        <a class="btn btn-secundario"
                           href="${contexto}/inventario.jsp">
                            Gestionar inventario
                        </a>

                    </div>

                    <c:choose>

                        <c:when test="${empty ingredientesReposicion}">

                            <div class="empty-state">

                                <span>📦</span>

                                <h3>
                                    No hay ingredientes para mostrar
                                </h3>

                                <p>
                                    Consulta el inventario para
                                    verificar las existencias.
                                </p>

                            </div>

                        </c:when>

                        <c:otherwise>

                            <div class="table-container">

                                <table class="dashboard-table">

                                    <thead>

                                        <tr>
                                            <th>Código</th>
                                            <th>Ingrediente</th>
                                            <th>Existencia</th>
                                            <th>Stock mínimo</th>
                                            <th>Unidad</th>
                                            <th>Estado</th>
                                        </tr>

                                    </thead>

                                    <tbody>

                                        <c:forEach var="ingrediente"
                                                   items="${ingredientesReposicion}">

                                            <tr>

                                                <td>
                                                    <c:out value="${ingrediente.codigo}"/>
                                                </td>

                                                <td>
                                                    <strong>
                                                        <c:out value="${ingrediente.nombre}"/>
                                                    </strong>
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
                                                    <c:out value="${ingrediente.unidad}"/>
                                                </td>

                                                <td>

                                                    <c:choose>

                                                        <c:when test="${ingrediente.existencia le 0}">

                                                            <span class="status-label status-agotado">
                                                                Agotado
                                                            </span>

                                                        </c:when>

                                                        <c:otherwise>

                                                            <span class="status-label status-pendiente">
                                                                Stock bajo
                                                            </span>

                                                        </c:otherwise>

                                                    </c:choose>

                                                </td>

                                            </tr>

                                        </c:forEach>

                                    </tbody>

                                </table>

                            </div>

                        </c:otherwise>

                    </c:choose>

                </section>

                <div class="section-heading">

                    <div>

                        <h2>Administración general</h2>

                        <p>
                            Usuarios y proveedores del negocio.
                        </p>

                    </div>

                </div>

                <section class="metrics-grid">

                    <article class="metric-card">

                        <div class="metric-icon">👥</div>

                        <span class="metric-label">
                            Usuarios registrados
                        </span>

                        <strong class="metric-value">
                            ${totalUsuarios}
                        </strong>

                        <small class="metric-description">
                            Todas las cuentas
                        </small>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">👤</div>

                        <span class="metric-label">
                            Usuarios activos
                        </span>

                        <strong class="metric-value">
                            ${usuariosActivos}
                        </strong>

                        <small class="metric-description">
                            Cuentas habilitadas
                        </small>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">🚚</div>

                        <span class="metric-label">
                            Proveedores registrados
                        </span>

                        <strong class="metric-value">
                            ${totalProveedores}
                        </strong>

                        <small class="metric-description">
                            Catálogo de proveedores
                        </small>

                    </article>

                </section>

                <div class="section-heading">

                    <div>

                        <h2>Accesos rápidos</h2>

                        <p>
                            Selecciona un módulo para administrarlo.
                        </p>

                    </div>

                </div>

                <section class="metrics-grid">

                    <a class="metric-card"
                       href="${contexto}/pedidos.jsp">

                        <div class="metric-icon">📋</div>

                        <h3>Pedidos</h3>

                        <p>
                            Confirmación, preparación y seguimiento.
                        </p>

                    </a>

                    <a class="metric-card"
                       href="${contexto}/productos.jsp">

                        <div class="metric-icon">🧁</div>

                        <h3>Productos</h3>

                        <p>
                            Administración del catálogo y precios.
                        </p>

                    </a>

                    <a class="metric-card"
                       href="${contexto}/inventario.jsp">

                        <div class="metric-icon">📦</div>

                        <h3>Inventario</h3>

                        <p>
                            Existencias, entradas, salidas y mermas.
                        </p>

                    </a>

                    <a class="metric-card"
                       href="${contexto}/ventas.jsp">

                        <div class="metric-icon">💰</div>

                        <h3>Ventas</h3>

                        <p>
                            Consulta de ingresos, costos y utilidades.
                        </p>

                    </a>

                    <a class="metric-card"
                       href="${contexto}/gastos.jsp">

                        <div class="metric-icon">💳</div>

                        <h3>Gastos</h3>

                        <p>
                            Control de los gastos del establecimiento.
                        </p>

                    </a>

                    <a class="metric-card"
                       href="${contexto}/compras.jsp">

                        <div class="metric-icon">🛒</div>

                        <h3>Compras</h3>

                        <p>
                            Adquisición y recepción de insumos.
                        </p>

                    </a>

                    <a class="metric-card"
                       href="${contexto}/proveedores.jsp">

                        <div class="metric-icon">🚚</div>

                        <h3>Proveedores</h3>

                        <p>
                            Contactos, precios y abastecimiento.
                        </p>

                    </a>

                    <a class="metric-card"
                       href="${contexto}/usuarios.jsp">

                        <div class="metric-icon">👥</div>

                        <h3>Usuarios</h3>

                        <p>
                            Administración de cuentas y roles.
                        </p>

                    </a>

                    <a class="metric-card"
                       href="${contexto}/reportes.jsp">

                        <div class="metric-icon">📊</div>

                        <h3>Reportes</h3>

                        <p>
                            Información financiera y exportaciones.
                        </p>

                    </a>

                </section>

            </div>

            <footer class="admin-footer">

                <p>
                    © 2026 Dulce Placer.
                    Sistema de Gestión de Pedidos y Ventas en Línea.
                </p>

            </footer>

        </main>

    </div>

</body>

</html>