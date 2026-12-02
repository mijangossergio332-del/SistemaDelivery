<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="seguridad.SesionUtil"%>
<%@page import="seguridad.CsrfFilter"%>
<%@page import="conexion.Conexion"%>
<%@page import="java.sql.Connection"%>
<%@page import="java.sql.PreparedStatement"%>
<%@page import="java.sql.ResultSet"%>
<%@page import="java.util.List"%>
<%@page import="java.util.ArrayList"%>
<%@page import="java.util.Map"%>
<%@page import="java.util.LinkedHashMap"%>
<%@page import="java.math.BigDecimal"%>
<%@page import="java.math.RoundingMode"%>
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

    String token =
        CsrfFilter.obtenerOCrearToken(request);

    request.setAttribute("tokenFormulario", token);

    request.setAttribute(
        "nombrePersonal",
        SesionUtil.obtenerNombreUsuario(request)
    );

    request.setAttribute(
        "rolPersonal",
        SesionUtil.obtenerRol(request)
    );

    String buscar = request.getParameter("buscar");

    buscar = buscar == null ? "" : buscar.trim();

    if (buscar.length() > 150) {
        buscar = buscar.substring(0, 150);
    }

    String estado = request.getParameter("estado");

    estado = estado == null ? "" : estado.trim();

    if (
        !estado.equals("Disponible") &&
        !estado.equals("Agotado") &&
        !estado.equals("Inactivo")
    ) {
        estado = "";
    }

    int idCategoria = 0;

    try {
        idCategoria = Math.max(
            0,
            Integer.parseInt(
                request.getParameter("idCategoria")
            )
        );
    } catch (Exception e) {
        idCategoria = 0;
    }

    int pagina = 1;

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

    List<Map<String, Object>> productos =
        new ArrayList<>();

    List<Map<String, Object>> categorias =
        new ArrayList<>();

    List<Map<String, Object>> opciones =
        new ArrayList<>();

    Map<Integer, List<Integer>> opcionesAsignadas =
        new LinkedHashMap<>();

    List<String> errores = new ArrayList<>();

    Integer totalProductos = null;

    Integer productosDisponibles = null;

    Integer productosAgotados = null;

    Integer productosInactivos = null;

    Integer productosSinCosto = null;

    Integer totalCategorias = null;

    int totalResultados = 0;

    int registrosPorPagina = 15;

    int totalPaginas = 1;

    try (Connection conexion = Conexion.getConexion()) {

        String sqlCategorias =
            "SELECT id_categoria, nombre, descripcion, activo " +
            "FROM categorias ORDER BY nombre";

        try (
            PreparedStatement ps =
                conexion.prepareStatement(sqlCategorias);
            ResultSet rs = ps.executeQuery()
        ) {

            while (rs.next()) {

                Map<String, Object> categoria =
                    new LinkedHashMap<>();

                categoria.put(
                    "idCategoria",
                    rs.getInt("id_categoria")
                );

                categoria.put(
                    "nombre",
                    rs.getString("nombre")
                );

                categoria.put(
                    "descripcion",
                    rs.getString("descripcion")
                );

                categoria.put(
                    "activo",
                    rs.getBoolean("activo")
                );

                categorias.add(categoria);
            }
        }

        totalCategorias = categorias.size();

        String sqlOpciones =
            "SELECT id_opcion, nombre, tipo, precio_extra, activo " +
            "FROM opciones ORDER BY tipo, nombre";

        try (
            PreparedStatement ps =
                conexion.prepareStatement(sqlOpciones);
            ResultSet rs = ps.executeQuery()
        ) {

            while (rs.next()) {

                Map<String, Object> opcion =
                    new LinkedHashMap<>();

                opcion.put(
                    "idOpcion",
                    rs.getInt("id_opcion")
                );

                opcion.put(
                    "nombre",
                    rs.getString("nombre")
                );

                opcion.put(
                    "tipo",
                    rs.getString("tipo")
                );

                opcion.put(
                    "precioExtra",
                    rs.getBigDecimal("precio_extra")
                );

                opcion.put(
                    "activo",
                    rs.getBoolean("activo")
                );

                opciones.add(opcion);
            }
        }

        String sqlResumen =
            "SELECT COUNT(*) AS total, " +
            "COALESCE(SUM(estado = 'Disponible'), 0) AS disponibles, " +
            "COALESCE(SUM(estado = 'Agotado'), 0) AS agotados, " +
            "COALESCE(SUM(estado = 'Inactivo'), 0) AS inactivos, " +
            "COALESCE(SUM(costo IS NULL), 0) AS sin_costo " +
            "FROM productos";

        try (
            PreparedStatement ps =
                conexion.prepareStatement(sqlResumen);
            ResultSet rs = ps.executeQuery()
        ) {

            if (rs.next()) {

                totalProductos =
                    rs.getInt("total");

                productosDisponibles =
                    rs.getInt("disponibles");

                productosAgotados =
                    rs.getInt("agotados");

                productosInactivos =
                    rs.getInt("inactivos");

                productosSinCosto =
                    rs.getInt("sin_costo");
            }
        }

        StringBuilder condiciones =
            new StringBuilder(" WHERE 1 = 1 ");

        List<Object> parametros =
            new ArrayList<>();

        if (!buscar.isEmpty()) {

            condiciones.append(
                " AND (p.nombre LIKE ? " +
                "OR p.codigo LIKE ? " +
                "OR p.descripcion LIKE ?) "
            );

            parametros.add("%" + buscar + "%");
            parametros.add("%" + buscar + "%");
            parametros.add("%" + buscar + "%");
        }

        if (!estado.isEmpty()) {

            condiciones.append(" AND p.estado = ? ");

            parametros.add(estado);
        }

        if (idCategoria > 0) {

            condiciones.append(" AND p.id_categoria = ? ");

            parametros.add(idCategoria);
        }

        String sqlContar =
            "SELECT COUNT(*) FROM productos p " +
            condiciones;

        try (
            PreparedStatement ps =
                conexion.prepareStatement(sqlContar)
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
                (double) totalResultados /
                registrosPorPagina
            )
        );

        pagina = Math.min(pagina, totalPaginas);

        int desplazamiento =
            (pagina - 1) * registrosPorPagina;

        String sqlProductos =
            "SELECT p.id_producto, p.id_categoria, " +
            "p.codigo, p.nombre, p.descripcion, " +
            "p.presentacion, p.precio, p.costo, " +
            "p.imagen, p.max_toppings, p.estado, " +
            "p.fecha_registro, p.fecha_actualizacion, " +
            "c.nombre AS categoria " +
            "FROM productos p " +
            "INNER JOIN categorias c " +
            "ON p.id_categoria = c.id_categoria " +
            condiciones +
            " ORDER BY p.id_producto DESC LIMIT ? OFFSET ?";

        try (
            PreparedStatement ps =
                conexion.prepareStatement(sqlProductos)
        ) {

            for (int i = 0; i < parametros.size(); i++) {
                ps.setObject(i + 1, parametros.get(i));
            }

            ps.setInt(
                parametros.size() + 1,
                registrosPorPagina
            );

            ps.setInt(
                parametros.size() + 2,
                desplazamiento
            );

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    Map<String, Object> producto =
                        new LinkedHashMap<>();

                    BigDecimal precio =
                        rs.getBigDecimal("precio");

                    BigDecimal costo =
                        rs.getBigDecimal("costo");

                    BigDecimal utilidad = null;

                    BigDecimal margen = null;

                    if (precio != null && costo != null) {

                        utilidad = precio.subtract(costo);

                        if (precio.signum() > 0) {

                            margen = utilidad
                                .multiply(
                                    BigDecimal.valueOf(100)
                                )
                                .divide(
                                    precio,
                                    2,
                                    RoundingMode.HALF_UP
                                );
                        }
                    }

                    producto.put(
                        "idProducto",
                        rs.getInt("id_producto")
                    );

                    producto.put(
                        "idCategoria",
                        rs.getInt("id_categoria")
                    );

                    producto.put(
                        "codigo",
                        rs.getString("codigo")
                    );

                    producto.put(
                        "nombre",
                        rs.getString("nombre")
                    );

                    producto.put(
                        "descripcion",
                        rs.getString("descripcion")
                    );

                    producto.put(
                        "presentacion",
                        rs.getString("presentacion")
                    );

                    producto.put(
                        "precio",
                        precio
                    );

                    producto.put(
                        "costo",
                        costo
                    );

                    producto.put(
                        "utilidad",
                        utilidad
                    );

                    producto.put(
                        "margen",
                        margen
                    );

                    producto.put(
                        "imagen",
                        rs.getString("imagen")
                    );

                    producto.put(
                        "maxToppings",
                        rs.getInt("max_toppings")
                    );

                    producto.put(
                        "estado",
                        rs.getString("estado")
                    );

                    producto.put(
                        "categoria",
                        rs.getString("categoria")
                    );

                    producto.put(
                        "fechaRegistro",
                        rs.getTimestamp("fecha_registro")
                    );

                    producto.put(
                        "fechaActualizacion",
                        rs.getTimestamp("fecha_actualizacion")
                    );

                    productos.add(producto);
                }
            }
        }

        String sqlAsignaciones =
            "SELECT id_producto, id_opcion " +
            "FROM producto_opciones " +
            "WHERE id_producto = ?";

        try (
            PreparedStatement ps =
                conexion.prepareStatement(sqlAsignaciones)
        ) {

            for (Map<String, Object> producto : productos) {

                int idProducto =
                    (Integer) producto.get("idProducto");

                List<Integer> asignaciones =
                    new ArrayList<>();

                ps.setInt(1, idProducto);

                try (ResultSet rs = ps.executeQuery()) {

                    while (rs.next()) {

                        asignaciones.add(
                            rs.getInt("id_opcion")
                        );
                    }
                }

                opcionesAsignadas.put(
                    idProducto,
                    asignaciones
                );
            }
        }

    } catch (Exception e) {

        application.log(
            "Error consultando el catálogo de productos",
            e
        );

        errores.add(
            "No fue posible consultar toda la información del catálogo."
        );
    }

    request.setAttribute("catalogoProductos", productos);
    request.setAttribute("catalogoCategorias", categorias);
    request.setAttribute("catalogoOpciones", opciones);
    request.setAttribute("opcionesAsignadas", opcionesAsignadas);
    request.setAttribute("erroresProductos", errores);
    request.setAttribute("totalProductos", totalProductos);
    request.setAttribute("productosDisponibles", productosDisponibles);
    request.setAttribute("productosAgotados", productosAgotados);
    request.setAttribute("productosInactivos", productosInactivos);
    request.setAttribute("productosSinCosto", productosSinCosto);
    request.setAttribute("totalCategorias", totalCategorias);
    request.setAttribute("buscar", buscar);
    request.setAttribute("estadoSeleccionado", estado);
    request.setAttribute("categoriaSeleccionada", idCategoria);
    request.setAttribute("paginaActual", pagina);
    request.setAttribute("totalPaginas", totalPaginas);
    request.setAttribute("totalResultados", totalResultados);
%>

<!DOCTYPE html>
<html lang="es">

<head>

    <meta charset="UTF-8">

    <meta name="viewport"
          content="width=device-width, initial-scale=1.0">

    <meta name="robots"
          content="noindex, nofollow">

    <title>Productos | Dulce Placer</title>

    <link rel="stylesheet"
          href="${pageContext.request.contextPath}/estilos.css?v=5">

</head>

<body class="admin-page productos-page">

    <fmt:setLocale value="es_MX"/>

    <div class="admin-layout">

        <aside class="admin-sidebar">

            <div class="sidebar-brand">

                <div class="sidebar-brand-icon">🧁</div>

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

                <a class="activo"
                   href="${pageContext.request.contextPath}/productos?accion=administrar">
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

                <a href="${pageContext.request.contextPath}/reportes?accion=administrar">
                    📊 Reportes
                </a>

                <a href="${pageContext.request.contextPath}/usuarios?accion=administrar">
                    👥 Usuarios
                </a>

                <div class="menu-label">Cuenta</div>

                <a href="${pageContext.request.contextPath}/usuarios?accion=perfil">
                    👤 Mi perfil
                </a>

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
                        <c:out value="${rolPersonal}"/>
                    </span>

                </div>

                <form method="POST"
                      action="${pageContext.request.contextPath}/cerrar-sesion">

                    <input type="hidden"
                           name="<%= CsrfFilter.TOKEN_SOLICITUD %>"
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

                    <h2>Administración de productos</h2>

                    <p>Catálogo, precios y disponibilidad</p>

                </div>

                <span class="admin-role">
                    Administrador
                </span>

            </header>

            <div class="admin-content">

                <c:if test="${not empty requestScope.error}">

                    <div class="dashboard-alert" role="alert">
                        <c:out value="${requestScope.error}"/>
                    </div>

                </c:if>

                <c:if test="${not empty requestScope.mensaje}">

                    <div class="dashboard-alert" role="status">
                        <c:out value="${requestScope.mensaje}"/>
                    </div>

                </c:if>

                <c:forEach var="error"
                           items="${erroresProductos}">

                    <div class="dashboard-alert" role="alert">
                        <c:out value="${error}"/>
                    </div>

                </c:forEach>

                <section class="welcome-panel">

                    <div>

                        <h2>Catálogo de Dulce Placer</h2>

                        <p>
                            Administra los productos que se ofrecen
                            en el establecimiento y la tienda en línea.
                        </p>

                    </div>

                    <div class="welcome-icon">🧁</div>

                </section>

                <section class="metrics-grid">

                    <article class="metric-card">

                        <div class="metric-icon">🧁</div>

                        <div class="metric-label">
                            Total de productos
                        </div>

                        <strong class="metric-value">
                            <c:out value="${totalProductos}"
                                   default="—"/>
                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon green">✓</div>

                        <div class="metric-label">
                            Disponibles
                        </div>

                        <strong class="metric-value">
                            <c:out value="${productosDisponibles}"
                                   default="—"/>
                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon red">!</div>

                        <div class="metric-label">
                            Agotados
                        </div>

                        <strong class="metric-value">
                            <c:out value="${productosAgotados}"
                                   default="—"/>
                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">🔒</div>

                        <div class="metric-label">
                            Inactivos
                        </div>

                        <strong class="metric-value">
                            <c:out value="${productosInactivos}"
                                   default="—"/>
                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon">📂</div>

                        <div class="metric-label">
                            Categorías
                        </div>

                        <strong class="metric-value">
                            <c:out value="${totalCategorias}"
                                   default="—"/>
                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon orange">💰</div>

                        <div class="metric-label">
                            Productos sin costo
                        </div>

                        <strong class="metric-value">
                            <c:out value="${productosSinCosto}"
                                   default="—"/>
                        </strong>

                    </article>

                </section>

                <c:if test="${productosSinCosto gt 0}">

                    <div class="dashboard-alert">

                        Existen ${productosSinCosto} productos
                        sin costo registrado. Su rentabilidad
                        no puede determinarse correctamente.

                    </div>

                </c:if>

                <div class="section-heading">

                    <h3>Gestión del catálogo</h3>

                    <div class="acciones-superiores">

                        <a class="btn btn-primario"
                           href="#nuevo-producto">

                            + Nuevo producto

                        </a>

                        <a class="btn btn-secundario"
                           href="#categorias-productos">

                            Categorías

                        </a>

                        <a class="btn btn-secundario"
                           href="#opciones-productos">

                            Complementos

                        </a>

                    </div>

                </div>

                <section class="dashboard-panel">

                    <div class="panel-heading">

                        <h3>Buscar productos</h3>

                    </div>

                    <form method="GET"
                          action="${pageContext.request.contextPath}/productos">

                        <input type="hidden"
                               name="accion"
                               value="administrar">

                        <div class="form-grid">

                            <div class="campo-formulario">

                                <label for="buscar">
                                    Nombre o código
                                </label>

                                <input type="search"
                                       id="buscar"
                                       name="buscar"
                                       maxlength="150"
                                       value="${fn:escapeXml(buscar)}"
                                       placeholder="Buscar producto">

                            </div>

                            <div class="campo-formulario">

                                <label for="idCategoria">
                                    Categoría
                                </label>

                                <select id="idCategoria"
                                        name="idCategoria">

                                    <option value="0">
                                        Todas las categorías
                                    </option>

                                    <c:forEach var="categoria"
                                               items="${catalogoCategorias}">

                                        <option value="${categoria.idCategoria}"
                                            ${categoriaSeleccionada eq categoria.idCategoria ? 'selected' : ''}>

                                            <c:out value="${categoria.nombre}"/>

                                        </option>

                                    </c:forEach>

                                </select>

                            </div>

                            <div class="campo-formulario">

                                <label for="estado">
                                    Disponibilidad
                                </label>

                                <select id="estado"
                                        name="estado">

                                    <option value="">
                                        Todos los estados
                                    </option>

                                    <option value="Disponible"
                                        ${estadoSeleccionado eq 'Disponible' ? 'selected' : ''}>

                                        Disponible

                                    </option>

                                    <option value="Agotado"
                                        ${estadoSeleccionado eq 'Agotado' ? 'selected' : ''}>

                                        Agotado

                                    </option>

                                    <option value="Inactivo"
                                        ${estadoSeleccionado eq 'Inactivo' ? 'selected' : ''}>

                                        Inactivo

                                    </option>

                                </select>

                            </div>

                        </div>

                        <div class="acciones-filtros">

                            <button type="submit"
                                    class="btn btn-primario">

                                Buscar

                            </button>

                            <a class="btn btn-secundario"
                               href="${pageContext.request.contextPath}/productos?accion=administrar">

                                Limpiar filtros

                            </a>

                        </div>

                    </form>

                </section>

                <section class="dashboard-panel">

                    <div class="panel-heading">

                        <h3>Productos registrados</h3>

                        <span>${totalResultados} resultados</span>

                    </div>

                    <div class="table-container">

                        <table class="dashboard-table">

                            <thead>

                                <tr>

                                    <th>Código</th>
                                    <th>Producto</th>
                                    <th>Categoría</th>
                                    <th>Precio</th>
                                    <th>Costo</th>
                                    <th>Utilidad estimada</th>
                                    <th>Margen</th>
                                    <th>Estado</th>
                                    <th>Acciones</th>

                                </tr>

                            </thead>

                            <tbody>

                                <c:forEach var="producto"
                                           items="${catalogoProductos}">

                                    <tr>

                                        <td>
                                            <c:out value="${producto.codigo}"/>
                                        </td>

                                        <td>

                                            <strong>
                                                <c:out value="${producto.nombre}"/>
                                            </strong>

                                            <small>
                                                <c:out value="${producto.presentacion}"/>
                                            </small>

                                        </td>

                                        <td>
                                            <c:out value="${producto.categoria}"/>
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

                                                    <span class="${producto.utilidad lt 0 ? 'texto-negativo' : 'texto-positivo'}">

                                                        <fmt:formatNumber
                                                            value="${producto.utilidad}"
                                                            type="currency"
                                                            currencyCode="MXN"/>

                                                    </span>

                                                </c:when>

                                                <c:otherwise>—</c:otherwise>

                                            </c:choose>

                                        </td>

                                        <td>

                                            <c:choose>

                                                <c:when test="${producto.margen ne null}">

                                                    <fmt:formatNumber
                                                        value="${producto.margen}"
                                                        minFractionDigits="2"
                                                        maxFractionDigits="2"/>%

                                                </c:when>

                                                <c:otherwise>—</c:otherwise>

                                            </c:choose>

                                        </td>

                                        <td>

                                            <span class="status-label
                                                ${producto.estado eq 'Disponible'
                                                ? 'status-listo'
                                                : producto.estado eq 'Agotado'
                                                ? 'status-agotado'
                                                : 'status-pendiente'}">

                                                <c:out value="${producto.estado}"/>

                                            </span>

                                        </td>

                                        <td>

                                            <a class="btn btn-secundario"
                                               href="#producto-${producto.idProducto}">

                                                Gestionar

                                            </a>

                                        </td>

                                    </tr>

                                </c:forEach>

                                <c:if test="${empty catalogoProductos}">

                                    <tr>

                                        <td colspan="9">

                                            <div class="empty-state">

                                                No se encontraron productos.

                                            </div>

                                        </td>

                                    </tr>

                                </c:if>

                            </tbody>

                        </table>

                    </div>

                    <div class="paginacion">

                        <span>
                            Página ${paginaActual} de ${totalPaginas}
                        </span>

                        <div class="paginacion-botones">

                            <c:if test="${paginaActual gt 1}">

                                <c:url var="anterior"
                                       value="/productos">

                                    <c:param name="accion"
                                             value="administrar"/>

                                    <c:param name="buscar"
                                             value="${buscar}"/>

                                    <c:param name="estado"
                                             value="${estadoSeleccionado}"/>

                                    <c:param name="idCategoria"
                                             value="${categoriaSeleccionada}"/>

                                    <c:param name="pagina"
                                             value="${paginaActual - 1}"/>

                                </c:url>

                                <a class="btn btn-secundario"
                                   href="${fn:escapeXml(anterior)}">

                                    Anterior

                                </a>

                            </c:if>

                            <c:if test="${paginaActual lt totalPaginas}">

                                <c:url var="siguiente"
                                       value="/productos">

                                    <c:param name="accion"
                                             value="administrar"/>

                                    <c:param name="buscar"
                                             value="${buscar}"/>

                                    <c:param name="estado"
                                             value="${estadoSeleccionado}"/>

                                    <c:param name="idCategoria"
                                             value="${categoriaSeleccionada}"/>

                                    <c:param name="pagina"
                                             value="${paginaActual + 1}"/>

                                </c:url>

                                <a class="btn btn-secundario"
                                   href="${fn:escapeXml(siguiente)}">

                                    Siguiente

                                </a>

                            </c:if>

                        </div>

                    </div>

                </section>

                <section class="dashboard-panel"
                         id="nuevo-producto">

                    <div class="panel-heading">

                        <h3>Registrar nuevo producto</h3>

                    </div>

                    <details>

                        <summary class="btn btn-primario">

                            Abrir formulario de registro

                        </summary>

                        <form method="POST"
                              action="${pageContext.request.contextPath}/productos?accion=registrar">

                            <input type="hidden"
                                   name="<%= CsrfFilter.TOKEN_SOLICITUD %>"
                                   value="${fn:escapeXml(tokenFormulario)}">

                            <div class="form-grid">

                                <div class="campo-formulario">

                                    <label for="nuevoCodigo">
                                        Código del producto
                                    </label>

                                    <input type="text"
                                           id="nuevoCodigo"
                                           name="codigo"
                                           maxlength="30"
                                           placeholder="DP-001"
                                           required>

                                </div>

                                <div class="campo-formulario">

                                    <label for="nuevoNombre">
                                        Nombre del producto
                                    </label>

                                    <input type="text"
                                           id="nuevoNombre"
                                           name="nombre"
                                           maxlength="120"
                                           required>

                                </div>

                                <div class="campo-formulario">

                                    <label for="nuevaCategoria">
                                        Categoría
                                    </label>

                                    <select id="nuevaCategoria"
                                            name="idCategoria"
                                            required>

                                        <option value="">
                                            Seleccionar categoría
                                        </option>

                                        <c:forEach var="categoria"
                                                   items="${catalogoCategorias}">

                                            <c:if test="${categoria.activo}">

                                                <option value="${categoria.idCategoria}">

                                                    <c:out value="${categoria.nombre}"/>

                                                </option>

                                            </c:if>

                                        </c:forEach>

                                    </select>

                                </div>

                                <div class="campo-formulario">

                                    <label for="nuevaPresentacion">
                                        Presentación
                                    </label>

                                    <input type="text"
                                           id="nuevaPresentacion"
                                           name="presentacion"
                                           maxlength="100"
                                           placeholder="Individual, 500 ml, 6 piezas">

                                </div>

                                <div class="campo-formulario">

                                    <label for="nuevoPrecio">
                                        Precio de venta (MXN)
                                    </label>

                                    <input type="number"
                                           id="nuevoPrecio"
                                           name="precio"
                                           min="0.01"
                                           step="0.01"
                                           required>

                                </div>

                                <div class="campo-formulario">

                                    <label for="nuevoCosto">
                                        Costo unitario estimado
                                    </label>

                                    <input type="number"
                                           id="nuevoCosto"
                                           name="costo"
                                           min="0"
                                           step="0.01"
                                           placeholder="Dejar vacío si se desconoce">

                                </div>

                                <div class="campo-formulario">

                                    <label for="nuevaImagen">
                                        Ruta de la imagen
                                    </label>

                                    <input type="text"
                                           id="nuevaImagen"
                                           name="imagen"
                                           maxlength="255"
                                           placeholder="img/productos/producto.jpg">

                                </div>

                                <div class="campo-formulario">

                                    <label for="nuevoMaxToppings">
                                        Máximo de toppings
                                    </label>

                                    <input type="number"
                                           id="nuevoMaxToppings"
                                           name="maxToppings"
                                           min="0"
                                           step="1"
                                           value="0"
                                           required>

                                </div>

                                <div class="campo-formulario">

                                    <label for="nuevoEstado">
                                        Estado inicial
                                    </label>

                                    <select id="nuevoEstado"
                                            name="estado">

                                        <option value="Inactivo">
                                            Inactivo
                                        </option>

                                        <option value="Disponible">
                                            Disponible
                                        </option>

                                        <option value="Agotado">
                                            Agotado
                                        </option>

                                    </select>

                                </div>

                                <div class="campo-formulario">

                                    <label for="nuevaDescripcion">
                                        Descripción
                                    </label>

                                    <textarea id="nuevaDescripcion"
                                              name="descripcion"
                                              rows="4"
                                              maxlength="500"></textarea>

                                </div>

                            </div>

                            <fieldset class="opciones-producto">

                                <legend>
                                    Opciones de personalización
                                </legend>

                                <div class="opciones-grid">

                                    <c:forEach var="opcion"
                                               items="${catalogoOpciones}">

                                        <c:if test="${opcion.activo}">

                                            <label class="opcion-checkbox">

                                                <input type="checkbox"
                                                       name="opciones"
                                                       value="${opcion.idOpcion}">

                                                <span>

                                                    <strong>
                                                        <c:out value="${opcion.nombre}"/>
                                                    </strong>

                                                    <small>
                                                        <c:out value="${opcion.tipo}"/>
                                                    </small>

                                                    <small>

                                                        +

                                                        <fmt:formatNumber
                                                            value="${opcion.precioExtra}"
                                                            type="currency"
                                                            currencyCode="MXN"/>

                                                    </small>

                                                </span>

                                            </label>

                                        </c:if>

                                    </c:forEach>

                                </div>

                            </fieldset>

                            <div class="pedido-aviso">

                                Se recomienda registrar los productos
                                como inactivos hasta comprobar sus
                                recetas, costos y disponibilidad
                                de ingredientes.

                            </div>

                            <button type="submit"
                                    class="btn btn-primario">

                                Registrar producto

                            </button>

                        </form>

                    </details>

                </section>

                <div class="section-heading">

                    <h3>Administración individual</h3>

                </div>

                <section class="productos-admin-grid">

                    <c:forEach var="producto"
                               items="${catalogoProductos}">

                        <article class="dashboard-panel producto-admin-card"
                                 id="producto-${producto.idProducto}">

                            <div class="producto-admin-header">

                                <div class="producto-admin-icon">

                                    🧁

                                </div>

                                <div>

                                    <h3>
                                        <c:out value="${producto.nombre}"/>
                                    </h3>

                                    <small>
                                        <c:out value="${producto.codigo}"/>
                                    </small>

                                </div>

                                <span class="status-label
                                    ${producto.estado eq 'Disponible'
                                    ? 'status-listo'
                                    : producto.estado eq 'Agotado'
                                    ? 'status-agotado'
                                    : 'status-pendiente'}">

                                    <c:out value="${producto.estado}"/>

                                </span>

                            </div>

                            <div class="producto-admin-descripcion">

                                <c:out value="${producto.descripcion}"
                                       default="Sin descripción"/>

                            </div>

                            <div class="form-grid">

                                <div class="dato-pedido">

                                    <span>Categoría</span>

                                    <strong>
                                        <c:out value="${producto.categoria}"/>
                                    </strong>

                                </div>

                                <div class="dato-pedido">

                                    <span>Presentación</span>

                                    <strong>
                                        <c:out value="${producto.presentacion}"
                                               default="Sin especificar"/>
                                    </strong>

                                </div>

                                <div class="dato-pedido">

                                    <span>Precio de venta</span>

                                    <strong>

                                        <fmt:formatNumber
                                            value="${producto.precio}"
                                            type="currency"
                                            currencyCode="MXN"/>

                                    </strong>

                                </div>

                                <div class="dato-pedido">

                                    <span>Costo estimado</span>

                                    <strong>

                                        <c:choose>

                                            <c:when test="${producto.costo ne null}">

                                                <fmt:formatNumber
                                                    value="${producto.costo}"
                                                    type="currency"
                                                    currencyCode="MXN"/>

                                            </c:when>

                                            <c:otherwise>
                                                Sin determinar
                                            </c:otherwise>

                                        </c:choose>

                                    </strong>

                                </div>

                                <div class="dato-pedido">

                                    <span>Máximo de toppings</span>

                                    <strong>
                                        ${producto.maxToppings}
                                    </strong>

                                </div>

                                <div class="dato-pedido">

                                    <span>Complementos asignados</span>

                                    <strong>

                                        ${fn:length(opcionesAsignadas[producto.idProducto])}

                                    </strong>

                                </div>

                            </div>

                            <details>

                                <summary>

                                    Editar información del producto

                                </summary>

                                <form method="POST"
                                      action="${pageContext.request.contextPath}/productos?accion=actualizar">

                                    <input type="hidden"
                                           name="<%= CsrfFilter.TOKEN_SOLICITUD %>"
                                           value="${fn:escapeXml(tokenFormulario)}">

                                    <input type="hidden"
                                           name="idProducto"
                                           value="${producto.idProducto}">

                                    <input type="hidden"
                                           name="estado"
                                           value="${fn:escapeXml(producto.estado)}">

                                    <div class="form-grid">

                                        <div class="campo-formulario">

                                            <label>Código</label>

                                            <input type="text"
                                                   name="codigo"
                                                   maxlength="30"
                                                   value="${fn:escapeXml(producto.codigo)}"
                                                   required>

                                        </div>

                                        <div class="campo-formulario">

                                            <label>Nombre</label>

                                            <input type="text"
                                                   name="nombre"
                                                   maxlength="120"
                                                   value="${fn:escapeXml(producto.nombre)}"
                                                   required>

                                        </div>

                                        <div class="campo-formulario">

                                            <label>Categoría</label>

                                            <select name="idCategoria"
                                                    required>

                                                <c:forEach var="categoria"
                                                           items="${catalogoCategorias}">

                                                    <c:if test="${categoria.activo or categoria.idCategoria eq producto.idCategoria}">

                                                        <option value="${categoria.idCategoria}"
                                                            ${categoria.idCategoria eq producto.idCategoria ? 'selected' : ''}>

                                                            <c:out value="${categoria.nombre}"/>

                                                            ${categoria.activo ? '' : '(Inactiva)'}

                                                        </option>

                                                    </c:if>

                                                </c:forEach>

                                            </select>

                                        </div>

                                        <div class="campo-formulario">

                                            <label>Presentación</label>

                                            <input type="text"
                                                   name="presentacion"
                                                   maxlength="100"
                                                   value="${fn:escapeXml(producto.presentacion)}">

                                        </div>

                                        <div class="campo-formulario">

                                            <label>Precio de venta</label>

                                            <input type="number"
                                                   name="precio"
                                                   min="0.01"
                                                   step="0.01"
                                                   value="${producto.precio}"
                                                   required>

                                        </div>

                                        <div class="campo-formulario">

                                            <label>Costo unitario estimado</label>

                                            <input type="number"
                                                   name="costo"
                                                   min="0"
                                                   step="0.01"
                                                   value="${producto.costo}">

                                        </div>

                                        <div class="campo-formulario">

                                            <label>Ruta de imagen</label>

                                            <input type="text"
                                                   name="imagen"
                                                   maxlength="255"
                                                   value="${fn:escapeXml(producto.imagen)}">

                                        </div>

                                        <div class="campo-formulario">

                                            <label>Máximo de toppings</label>

                                            <input type="number"
                                                   name="maxToppings"
                                                   min="0"
                                                   step="1"
                                                   value="${producto.maxToppings}"
                                                   required>

                                        </div>

                                        <div class="campo-formulario">

                                            <label>Descripción</label>

                                            <textarea name="descripcion"
                                                      maxlength="500"
                                                      rows="4"><c:out value="${producto.descripcion}"/></textarea>

                                        </div>

                                    </div>

                                    <fieldset class="opciones-producto">

                                        <legend>
                                            Complementos permitidos
                                        </legend>

                                        <div class="opciones-grid">

                                            <c:forEach var="opcion"
                                                       items="${catalogoOpciones}">

                                                <c:set var="asignada"
                                                       value="false"/>

                                                <c:forEach var="idAsignado"
                                                           items="${opcionesAsignadas[producto.idProducto]}">

                                                    <c:if test="${idAsignado eq opcion.idOpcion}">

                                                        <c:set var="asignada"
                                                               value="true"/>

                                                    </c:if>

                                                </c:forEach>

                                                <c:if test="${opcion.activo or asignada}">

                                                    <label class="opcion-checkbox">

                                                        <input type="checkbox"
                                                               name="opciones"
                                                               value="${opcion.idOpcion}"
                                                               ${asignada ? 'checked' : ''}>

                                                        <span>

                                                            <strong>
                                                                <c:out value="${opcion.nombre}"/>
                                                            </strong>

                                                            <small>

                                                                <c:out value="${opcion.tipo}"/>

                                                                ${opcion.activo ? '' : '(Inactiva)'}

                                                            </small>

                                                            <small>

                                                                +

                                                                <fmt:formatNumber
                                                                    value="${opcion.precioExtra}"
                                                                    type="currency"
                                                                    currencyCode="MXN"/>

                                                            </small>

                                                        </span>

                                                    </label>

                                                </c:if>

                                            </c:forEach>

                                        </div>

                                    </fieldset>

                                    <button type="submit"
                                            class="btn btn-primario">

                                        Guardar cambios

                                    </button>

                                </form>

                            </details>

                            <details>

                                <summary>

                                    Cambiar disponibilidad

                                </summary>

                                <form method="POST"
                                      action="${pageContext.request.contextPath}/productos?accion=cambiarEstado">

                                    <input type="hidden"
                                           name="<%= CsrfFilter.TOKEN_SOLICITUD %>"
                                           value="${fn:escapeXml(tokenFormulario)}">

                                    <input type="hidden"
                                           name="idProducto"
                                           value="${producto.idProducto}">

                                    <div class="campo-formulario">

                                        <label>Nuevo estado</label>

                                        <select name="estado"
                                                required>

                                            <option value="Disponible"
                                                ${producto.estado eq 'Disponible' ? 'selected' : ''}>

                                                Disponible

                                            </option>

                                            <option value="Agotado"
                                                ${producto.estado eq 'Agotado' ? 'selected' : ''}>

                                                Agotado

                                            </option>

                                            <option value="Inactivo"
                                                ${producto.estado eq 'Inactivo' ? 'selected' : ''}>

                                                Inactivo

                                            </option>

                                        </select>

                                    </div>

                                    <div class="pedido-aviso">

                                        Los productos agotados e inactivos
                                        no deben estar disponibles para
                                        nuevos pedidos.

                                    </div>

                                    <label>

                                        <input type="checkbox"
                                               required>

                                        Confirmo el cambio de disponibilidad.

                                    </label>

                                    <button type="submit"
                                            class="btn btn-azul">

                                        Actualizar estado

                                    </button>

                                </form>

                            </details>

                            <details>

                                <summary>

                                    Consultar rentabilidad

                                </summary>

                                <div class="form-grid">

                                    <div class="dato-pedido">

                                        <span>Precio unitario</span>

                                        <strong>

                                            <fmt:formatNumber
                                                value="${producto.precio}"
                                                type="currency"
                                                currencyCode="MXN"/>

                                        </strong>

                                    </div>

                                    <div class="dato-pedido">

                                        <span>Costo unitario estimado</span>

                                        <strong>

                                            <c:choose>

                                                <c:when test="${producto.costo ne null}">

                                                    <fmt:formatNumber
                                                        value="${producto.costo}"
                                                        type="currency"
                                                        currencyCode="MXN"/>

                                                </c:when>

                                                <c:otherwise>—</c:otherwise>

                                            </c:choose>

                                        </strong>

                                    </div>

                                    <div class="dato-pedido">

                                        <span>Utilidad unitaria estimada</span>

                                        <strong>

                                            <c:choose>

                                                <c:when test="${producto.utilidad ne null}">

                                                    <fmt:formatNumber
                                                        value="${producto.utilidad}"
                                                        type="currency"
                                                        currencyCode="MXN"/>

                                                </c:when>

                                                <c:otherwise>—</c:otherwise>

                                            </c:choose>

                                        </strong>

                                    </div>

                                    <div class="dato-pedido">

                                        <span>Margen estimado</span>

                                        <strong>

                                            <c:choose>

                                                <c:when test="${producto.margen ne null}">

                                                    <fmt:formatNumber
                                                        value="${producto.margen}"
                                                        minFractionDigits="2"
                                                        maxFractionDigits="2"/>%

                                                </c:when>

                                                <c:otherwise>—</c:otherwise>

                                            </c:choose>

                                        </strong>

                                    </div>

                                </div>

                                <div class="pedido-aviso">

                                    El margen mostrado se calcula
                                    utilizando el costo unitario
                                    registrado en el catálogo.

                                    No representa necesariamente
                                    la utilidad neta del negocio.

                                </div>

                            </details>

                        </article>

                    </c:forEach>

                </section>

                <section class="dashboard-panel"
                         id="categorias-productos">

                    <div class="panel-heading">

                        <h3>Categorías del catálogo</h3>

                        <span>
                            ${fn:length(catalogoCategorias)} categorías
                        </span>

                    </div>

                    <div class="categorias-admin-grid">

                        <c:forEach var="categoria"
                                   items="${catalogoCategorias}">

                            <article class="categoria-admin-card">

                                <div class="categoria-admin-icon">

                                    📂

                                </div>

                                <h4>
                                    <c:out value="${categoria.nombre}"/>
                                </h4>

                                <p>
                                    <c:out value="${categoria.descripcion}"
                                           default="Sin descripción"/>
                                </p>

                                <span class="status-label
                                    ${categoria.activo
                                    ? 'status-listo'
                                    : 'status-agotado'}">

                                    ${categoria.activo
                                        ? 'Activa'
                                        : 'Inactiva'}

                                </span>

                                <c:url var="urlCategoria"
                                       value="/productos">

                                    <c:param name="accion"
                                             value="administrar"/>

                                    <c:param name="idCategoria"
                                             value="${categoria.idCategoria}"/>

                                </c:url>

                                <a class="btn btn-secundario"
                                   href="${fn:escapeXml(urlCategoria)}">

                                    Ver productos

                                </a>

                            </article>

                        </c:forEach>

                    </div>

                </section>

                <section class="dashboard-panel"
                         id="opciones-productos">

                    <div class="panel-heading">

                        <h3>Complementos y personalizaciones</h3>

                        <span>
                            ${fn:length(catalogoOpciones)} opciones
                        </span>

                    </div>

                    <div class="table-container">

                        <table class="dashboard-table">

                            <thead>

                                <tr>

                                    <th>ID</th>
                                    <th>Complemento</th>
                                    <th>Tipo</th>
                                    <th>Precio adicional</th>
                                    <th>Estado</th>

                                </tr>

                            </thead>

                            <tbody>

                                <c:forEach var="opcion"
                                           items="${catalogoOpciones}">

                                    <tr>

                                        <td>
                                            ${opcion.idOpcion}
                                        </td>

                                        <td>

                                            <strong>
                                                <c:out value="${opcion.nombre}"/>
                                            </strong>

                                        </td>

                                        <td>
                                            <c:out value="${opcion.tipo}"/>
                                        </td>

                                        <td>

                                            <fmt:formatNumber
                                                value="${opcion.precioExtra}"
                                                type="currency"
                                                currencyCode="MXN"/>

                                        </td>

                                        <td>

                                            <span class="status-label
                                                ${opcion.activo
                                                ? 'status-listo'
                                                : 'status-agotado'}">

                                                ${opcion.activo
                                                    ? 'Activo'
                                                    : 'Inactivo'}

                                            </span>

                                        </td>

                                    </tr>

                                </c:forEach>

                                <c:if test="${empty catalogoOpciones}">

                                    <tr>

                                        <td colspan="5">

                                            <div class="empty-state">

                                                No hay complementos registrados.

                                            </div>

                                        </td>

                                    </tr>

                                </c:if>

                            </tbody>

                        </table>

                    </div>

                </section>

                <section class="dashboard-panel">

                    <div class="panel-heading">

                        <h3>Control de disponibilidad</h3>

                    </div>

                    <div class="reportes-grid">

                        <article class="reporte-card">

                            <div class="reporte-icono">✓</div>

                            <h4>Disponible</h4>

                            <p>

                                Producto habilitado para aparecer
                                en el catálogo y recibir pedidos,
                                sujeto a las validaciones del sistema.

                            </p>

                        </article>

                        <article class="reporte-card">

                            <div class="reporte-icono">📦</div>

                            <h4>Agotado</h4>

                            <p>

                                Producto temporalmente no disponible
                                para nuevas compras o pedidos.

                            </p>

                        </article>

                        <article class="reporte-card">

                            <div class="reporte-icono">🔒</div>

                            <h4>Inactivo</h4>

                            <p>

                                Producto retirado del catálogo
                                sin eliminar su historial
                                de operaciones.

                            </p>

                        </article>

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