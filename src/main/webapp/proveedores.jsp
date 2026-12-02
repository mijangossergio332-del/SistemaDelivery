<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="seguridad.SesionUtil"%>
<%@page import="seguridad.CsrfFilter"%>
<%@page import="conexion.Conexion"%>
<%@page import="dao.ProveedorDAO"%>
<%@page import="java.sql.Connection"%>
<%@page import="java.sql.PreparedStatement"%>
<%@page import="java.sql.ResultSet"%>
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

    String buscar = request.getParameter("buscar");

    String estado = request.getParameter("estado");

    String ciudad = request.getParameter("ciudad");

    String condicion = request.getParameter("condicion");

    buscar = buscar == null ? "" : buscar.trim();

    estado = estado == null ? "" : estado.trim();

    ciudad = ciudad == null ? "" : ciudad.trim();

    condicion = condicion == null
        ? "" : condicion.trim();

    if (buscar.length() > 150) {
        buscar = buscar.substring(0, 150);
    }

    List<String> errores = new ArrayList<>();

    List<Map<String, Object>> proveedores =
        new ArrayList<>();

    List<Map<String, Object>> ingredientes =
        new ArrayList<>();

    List<String> ciudades =
        new ArrayList<>();

    Integer totalProveedores = null;

    Integer proveedoresActivos = null;

    Integer proveedoresInactivos = null;

    Integer proveedoresCredito = null;

    Integer proveedoresAdeudos = null;

    Integer proveedoresVencidos = null;

    BigDecimal saldoPendiente = null;

    BigDecimal saldoVencido = null;

    BigDecimal totalPagado = null;

    ProveedorDAO proveedorDAO =
        new ProveedorDAO();

    try {

        totalProveedores =
            proveedorDAO.contarProveedores();

        proveedoresActivos =
            proveedorDAO.contarActivos();

        proveedoresInactivos =
            proveedorDAO.contarInactivos();

        proveedoresCredito =
            proveedorDAO.contarConCredito();

        proveedoresAdeudos =
            proveedorDAO.contarConAdeudos();

        proveedoresVencidos =
            proveedorDAO.contarConAdeudosVencidos();

        saldoPendiente =
            proveedorDAO.obtenerSaldoTotalPendiente();

        saldoVencido =
            proveedorDAO.obtenerSaldoTotalVencido();

        totalPagado =
            proveedorDAO.obtenerTotalPagadoProveedores();

    } catch (Exception e) {

        application.log(
            "Error consultando indicadores de proveedores",
            e
        );

        errores.add(
            "No fue posible consultar todos los indicadores."
        );

    }

    try (Connection cn = Conexion.getConexion()) {

        String sqlCiudades =
            "SELECT DISTINCT ciudad FROM proveedores " +
            "WHERE ciudad IS NOT NULL " +
            "AND ciudad <> '' ORDER BY ciudad";

        try (
            PreparedStatement ps =
                cn.prepareStatement(sqlCiudades);

            ResultSet rs = ps.executeQuery()
        ) {

            while (rs.next()) {

                ciudades.add(
                    rs.getString("ciudad")
                );

            }

        }

        String sqlIngredientes =
            "SELECT id_ingrediente, codigo, nombre, unidad " +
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

                ingredientes.add(ingrediente);

            }

        }

    } catch (Exception e) {

        application.log(
            "Error consultando catálogos",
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
                " FROM proveedores p WHERE 1 = 1 "
            );

        List<Object> parametros =
            new ArrayList<>();

        if (!buscar.isEmpty()) {

            condiciones.append(
                "AND (p.codigo LIKE ? " +
                "OR p.nombre LIKE ? " +
                "OR p.razon_social LIKE ? " +
                "OR p.rfc LIKE ? " +
                "OR p.contacto LIKE ?) "
            );

            String patron = "%" + buscar + "%";

            for (int i = 0; i < 5; i++) {

                parametros.add(patron);

            }

        }

        if ("Activo".equals(estado)) {

            condiciones.append("AND p.activo = 1 ");

        } else if ("Inactivo".equals(estado)) {

            condiciones.append("AND p.activo = 0 ");

        }

        if (!ciudad.isEmpty()) {

            condiciones.append("AND p.ciudad = ? ");

            parametros.add(ciudad);

        }

        if ("Credito".equals(condicion)) {

            condiciones.append(
                "AND p.dias_credito > 0 "
            );

        } else if ("Contado".equals(condicion)) {

            condiciones.append(
                "AND COALESCE(p.dias_credito, 0) = 0 "
            );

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

        String sql =
            "SELECT p.*, " +
            "(SELECT COUNT(*) FROM proveedor_ingredientes pi " +
            "WHERE pi.id_proveedor = p.id_proveedor) " +
            "AS cantidad_ingredientes " +
            condiciones.toString() +
            "ORDER BY p.activo DESC, p.nombre " +
            "LIMIT ? OFFSET ?";

        try (
            PreparedStatement ps =
                cn.prepareStatement(sql)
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

                    Map<String, Object> proveedor =
                        new LinkedHashMap<>();

                    int idProveedor =
                        rs.getInt("id_proveedor");

                    proveedor.put(
                        "idProveedor",
                        idProveedor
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
                        "razonSocial",
                        rs.getString("razon_social")
                    );

                    proveedor.put(
                        "rfc",
                        rs.getString("rfc")
                    );

                    proveedor.put(
                        "contacto",
                        rs.getString("contacto")
                    );

                    proveedor.put(
                        "telefono",
                        rs.getString("telefono")
                    );

                    proveedor.put(
                        "correo",
                        rs.getString("correo")
                    );

                    proveedor.put(
                        "direccion",
                        rs.getString("direccion")
                    );

                    proveedor.put(
                        "ciudad",
                        rs.getString("ciudad")
                    );

                    proveedor.put(
                        "condicionesPago",
                        rs.getString("condiciones_pago")
                    );

                    proveedor.put(
                        "diasCredito",
                        rs.getInt("dias_credito")
                    );

                    proveedor.put(
                        "tiempoEntrega",
                        rs.getObject("tiempo_entrega")
                    );

                    proveedor.put(
                        "observaciones",
                        rs.getString("observaciones")
                    );

                    proveedor.put(
                        "activo",
                        rs.getBoolean("activo")
                    );

                    proveedor.put(
                        "fechaRegistro",
                        rs.getString("fecha_registro")
                    );

                    proveedor.put(
                        "cantidadIngredientes",
                        rs.getInt("cantidad_ingredientes")
                    );

                    proveedores.add(proveedor);

                }

            }

        }

        for (Map<String, Object> proveedor : proveedores) {

            int idProveedor =
                ((Number) proveedor.get(
                    "idProveedor"
                )).intValue();

            List<Map<String, Object>> catalogo =
                new ArrayList<>();

            List<Map<String, Object>> compras =
                new ArrayList<>();

            String sqlCatalogo =
                "SELECT i.id_ingrediente, i.codigo, " +
                "i.nombre, i.unidad, i.activo, " +
                "pi.ultimo_precio " +
                "FROM proveedor_ingredientes pi " +
                "INNER JOIN ingredientes i " +
                "ON i.id_ingrediente = pi.id_ingrediente " +
                "WHERE pi.id_proveedor = ? " +
                "ORDER BY i.nombre";

            try (
                PreparedStatement ps =
                    cn.prepareStatement(sqlCatalogo)
            ) {

                ps.setInt(1, idProveedor);

                try (ResultSet rs = ps.executeQuery()) {

                    while (rs.next()) {

                        Map<String, Object> fila =
                            new LinkedHashMap<>();

                        fila.put(
                            "idIngrediente",
                            rs.getInt("id_ingrediente")
                        );

                        fila.put(
                            "codigo",
                            rs.getString("codigo")
                        );

                        fila.put(
                            "nombre",
                            rs.getString("nombre")
                        );

                        fila.put(
                            "unidad",
                            rs.getString("unidad")
                        );

                        fila.put(
                            "activo",
                            rs.getBoolean("activo")
                        );

                        fila.put(
                            "ultimoPrecio",
                            rs.getBigDecimal("ultimo_precio")
                        );

                        catalogo.add(fila);

                    }

                }

            }

            String sqlCompras =
                "SELECT id_compra, folio, fecha_compra, " +
                "fecha_vencimiento, total, estado, " +
                "estado_pago FROM compras " +
                "WHERE id_proveedor = ? " +
                "ORDER BY fecha_compra DESC, " +
                "id_compra DESC LIMIT 10";

            try (
                PreparedStatement ps =
                    cn.prepareStatement(sqlCompras)
            ) {

                ps.setInt(1, idProveedor);

                try (ResultSet rs = ps.executeQuery()) {

                    while (rs.next()) {

                        Map<String, Object> fila =
                            new LinkedHashMap<>();

                        fila.put(
                            "idCompra",
                            rs.getInt("id_compra")
                        );

                        fila.put(
                            "folio",
                            rs.getString("folio")
                        );

                        fila.put(
                            "fechaCompra",
                            rs.getString("fecha_compra")
                        );

                        fila.put(
                            "fechaVencimiento",
                            rs.getString("fecha_vencimiento")
                        );

                        fila.put(
                            "total",
                            rs.getBigDecimal("total")
                        );

                        fila.put(
                            "estado",
                            rs.getString("estado")
                        );

                        fila.put(
                            "estadoPago",
                            rs.getString("estado_pago")
                        );

                        compras.add(fila);

                    }

                }

            }

            proveedor.put(
                "catalogo",
                catalogo
            );

            proveedor.put(
                "compras",
                compras
            );

            try {

                proveedor.put(
                    "totalCompras",
                    proveedorDAO.obtenerTotalCompras(
                        idProveedor
                    )
                );

                proveedor.put(
                    "totalPagado",
                    proveedorDAO.obtenerTotalPagado(
                        idProveedor
                    )
                );

                proveedor.put(
                    "saldoPendiente",
                    proveedorDAO.obtenerSaldoPendiente(
                        idProveedor
                    )
                );

                proveedor.put(
                    "saldoVencido",
                    proveedorDAO.obtenerSaldoVencido(
                        idProveedor
                    )
                );

            } catch (Exception e) {

                application.log(
                    "Error consultando saldo del proveedor",
                    e
                );

                proveedor.put(
                    "errorFinanciero",
                    true
                );

            }

        }

    } catch (Exception e) {

        application.log(
            "Error consultando proveedores",
            e
        );

        errores.add(
            "No fue posible consultar toda la información."
        );

    }

    request.setAttribute("proveedores", proveedores);

    request.setAttribute("ingredientes", ingredientes);

    request.setAttribute("ciudades", ciudades);

    request.setAttribute(
        "totalProveedores",
        totalProveedores
    );

    request.setAttribute(
        "proveedoresActivos",
        proveedoresActivos
    );

    request.setAttribute(
        "proveedoresInactivos",
        proveedoresInactivos
    );

    request.setAttribute(
        "proveedoresCredito",
        proveedoresCredito
    );

    request.setAttribute(
        "proveedoresAdeudos",
        proveedoresAdeudos
    );

    request.setAttribute(
        "proveedoresVencidos",
        proveedoresVencidos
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
        "totalPagado",
        totalPagado
    );

    request.setAttribute("buscar", buscar);

    request.setAttribute(
        "estadoSeleccionado",
        estado
    );

    request.setAttribute(
        "ciudadSeleccionada",
        ciudad
    );

    request.setAttribute(
        "condicionSeleccionada",
        condicion
    );

    request.setAttribute("paginaActual", pagina);

    request.setAttribute("totalPaginas", totalPaginas);

    request.setAttribute(
        "totalResultados",
        totalResultados
    );

    request.setAttribute(
        "erroresProveedores",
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

    <title>Proveedores | Dulce Placer</title>

    <link rel="stylesheet"
          href="${pageContext.request.contextPath}/estilos.css?v=5">

</head>

<body class="admin-page proveedores-page">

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

                <a href="${pageContext.request.contextPath}/compras?accion=administrar">
                    🛒 Compras
                </a>

                <a class="activo"
                   href="${pageContext.request.contextPath}/proveedores?accion=administrar">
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

                    <h2>Control de proveedores</h2>

                    <p>
                        Administración de abastecimiento y relaciones comerciales
                    </p>

                </div>

                <span class="admin-role">
                    Administrador
                </span>

            </header>

            <div class="admin-content">

                <section class="welcome-panel">

                    <div>

                        <h2>Proveedores de Dulce Placer</h2>

                        <p>

                            Administra los proveedores de ingredientes,
                            insumos y materiales, consulta sus precios
                            y controla las obligaciones comerciales
                            del establecimiento.

                        </p>

                    </div>

                    <div class="welcome-icon">
                        🚚
                    </div>

                </section>

                <c:if test="${not empty erroresProveedores}">

                    <div class="dashboard-alert"
                         role="alert">

                        <strong>
                            Información parcialmente disponible
                        </strong>

                        <ul>

                            <c:forEach var="error"
                                       items="${erroresProveedores}">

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
                            🚚
                        </div>

                        <div class="metric-label">
                            Total de proveedores
                        </div>

                        <strong class="metric-value">

                            <c:out value="${totalProveedores}"
                                   default="—"/>

                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon green">
                            ✓
                        </div>

                        <div class="metric-label">
                            Proveedores activos
                        </div>

                        <strong class="metric-value">

                            <c:out value="${proveedoresActivos}"
                                   default="—"/>

                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon red">
                            ✕
                        </div>

                        <div class="metric-label">
                            Proveedores inactivos
                        </div>

                        <strong class="metric-value">

                            <c:out value="${proveedoresInactivos}"
                                   default="—"/>

                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon blue">
                            💳
                        </div>

                        <div class="metric-label">
                            Proveedores con crédito
                        </div>

                        <strong class="metric-value">

                            <c:out value="${proveedoresCredito}"
                                   default="—"/>

                        </strong>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon yellow">
                            ⏳
                        </div>

                        <div class="metric-label">
                            Cuentas por pagar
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

                        <div class="metric-description">

                            <c:out value="${proveedoresAdeudos}"
                                   default="—"/>

                            proveedores con adeudos

                        </div>

                    </article>

                    <article class="metric-card">

                        <div class="metric-icon red">
                            ⚠
                        </div>

                        <div class="metric-label">
                            Adeudos vencidos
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

                            <c:out value="${proveedoresVencidos}"
                                   default="—"/>

                            proveedores con pagos vencidos

                        </div>

                    </article>

                </section>

                <c:if test="${proveedoresVencidos gt 0}">

                    <div class="dashboard-alert">

                        <strong>

                            Atención: existen adeudos vencidos

                        </strong>

                        <p>

                            Consulta las compras pendientes de pago
                            para identificar las obligaciones
                            que requieren atención.

                        </p>

                        <a class="btn btn-secundario"
                           href="${pageContext.request.contextPath}/compras?accion=administrar">

                            Consultar compras

                        </a>

                    </div>

                </c:if>

                <div class="section-heading">

                    <h3>Administración de proveedores</h3>

                    <div class="acciones-superiores">

                        <a class="btn btn-secundario"
                           href="${pageContext.request.contextPath}/proveedores?accion=administrar">

                            ↻ Actualizar

                        </a>

                        <a class="btn btn-primario"
                           href="#nuevo-proveedor">

                            + Nuevo proveedor

                        </a>

                        <a class="btn btn-secundario"
                           href="${pageContext.request.contextPath}/compras?accion=administrar">

                            Ver compras

                        </a>

                    </div>

                </div>

                <section class="dashboard-panel">

                    <div class="panel-heading">

                        <h3>Filtros de consulta</h3>

                    </div>

                    <form method="GET"
                          action="${pageContext.request.contextPath}/proveedores">

                        <input type="hidden"
                               name="accion"
                               value="administrar">

                        <div class="form-grid">

                            <div class="campo-formulario">

                                <label for="buscar">
                                    Buscar proveedor
                                </label>

                                <input type="search"
                                       id="buscar"
                                       name="buscar"
                                       maxlength="150"
                                       value="${fn:escapeXml(buscar)}"
                                       placeholder="Nombre, código o RFC">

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

                                    <option value="Activo"
                                        ${estadoSeleccionado eq 'Activo' ? 'selected' : ''}>

                                        Activo

                                    </option>

                                    <option value="Inactivo"
                                        ${estadoSeleccionado eq 'Inactivo' ? 'selected' : ''}>

                                        Inactivo

                                    </option>

                                </select>

                            </div>

                            <div class="campo-formulario">

                                <label for="ciudad">
                                    Ciudad
                                </label>

                                <select id="ciudad"
                                        name="ciudad">

                                    <option value="">
                                        Todas las ciudades
                                    </option>

                                    <c:forEach var="opcion"
                                               items="${ciudades}">

                                        <option value="${fn:escapeXml(opcion)}"
                                            ${ciudadSeleccionada eq opcion ? 'selected' : ''}>

                                            <c:out value="${opcion}"/>

                                        </option>

                                    </c:forEach>

                                </select>

                            </div>

                            <div class="campo-formulario">

                                <label for="condicion">
                                    Condiciones comerciales
                                </label>

                                <select id="condicion"
                                        name="condicion">

                                    <option value="">
                                        Todas las condiciones
                                    </option>

                                    <option value="Contado"
                                        ${condicionSeleccionada eq 'Contado' ? 'selected' : ''}>

                                        Contado

                                    </option>

                                    <option value="Credito"
                                        ${condicionSeleccionada eq 'Credito' ? 'selected' : ''}>

                                        Crédito

                                    </option>

                                </select>

                            </div>

                        </div>

                        <div class="acciones-filtros">

                            <button type="submit"
                                    class="btn btn-primario">

                                Aplicar filtros

                            </button>

                            <a class="btn btn-secundario"
                               href="${pageContext.request.contextPath}/proveedores?accion=administrar">

                                Limpiar filtros

                            </a>

                        </div>

                    </form>

                </section>

                <section class="dashboard-panel"
                         id="nuevo-proveedor">

                    <div class="panel-heading">

                        <h3>Registrar nuevo proveedor</h3>

                    </div>

                    <details class="gestion-ingrediente">

                        <summary>

                            Capturar información del proveedor

                        </summary>

                        <form method="POST"
                              action="${pageContext.request.contextPath}/proveedores?accion=registrar">

                            <input type="hidden"
                                   name="_csrf"
                                   value="${fn:escapeXml(tokenFormulario)}">

                            <h4>Información comercial</h4>

                            <div class="form-grid">

                                <div class="campo-formulario">

                                    <label for="nuevo-codigo">
                                        Código
                                    </label>

                                    <input type="text"
                                           id="nuevo-codigo"
                                           name="codigo"
                                           maxlength="30"
                                           placeholder="PROV-001"
                                           required>

                                </div>

                                <div class="campo-formulario">

                                    <label for="nuevo-nombre">
                                        Nombre comercial
                                    </label>

                                    <input type="text"
                                           id="nuevo-nombre"
                                           name="nombre"
                                           maxlength="150"
                                           required>

                                </div>

                                <div class="campo-formulario">

                                    <label for="nueva-razon">
                                        Razón social
                                    </label>

                                    <input type="text"
                                           id="nueva-razon"
                                           name="razonSocial"
                                           maxlength="200">

                                </div>

                                <div class="campo-formulario">

                                    <label for="nuevo-rfc">
                                        RFC
                                    </label>

                                    <input type="text"
                                           id="nuevo-rfc"
                                           name="rfc"
                                           minlength="12"
                                           maxlength="13"
                                           pattern="[A-Za-z0-9Ññ&amp;]{12,13}">

                                </div>

                            </div>

                            <h4>Información de contacto</h4>

                            <div class="form-grid">

                                <div class="campo-formulario">

                                    <label for="nuevo-contacto">
                                        Persona de contacto
                                    </label>

                                    <input type="text"
                                           id="nuevo-contacto"
                                           name="contacto"
                                           maxlength="150">

                                </div>

                                <div class="campo-formulario">

                                    <label for="nuevo-telefono">
                                        Teléfono
                                    </label>

                                    <input type="tel"
                                           id="nuevo-telefono"
                                           name="telefono"
                                           maxlength="10"
                                           pattern="[0-9]{10}">

                                </div>

                                <div class="campo-formulario">

                                    <label for="nuevo-correo">
                                        Correo electrónico
                                    </label>

                                    <input type="email"
                                           id="nuevo-correo"
                                           name="correo"
                                           maxlength="150">

                                </div>

                                <div class="campo-formulario">

                                    <label for="nueva-ciudad">
                                        Ciudad
                                    </label>

                                    <input type="text"
                                           id="nueva-ciudad"
                                           name="ciudad"
                                           maxlength="100"
                                           required>

                                </div>

                                <div class="campo-formulario">

                                    <label for="nueva-direccion">
                                        Dirección
                                    </label>

                                    <textarea
                                        id="nueva-direccion"
                                        name="direccion"
                                        maxlength="250"></textarea>

                                </div>

                            </div>

                            <h4>Condiciones comerciales</h4>

                            <div class="form-grid">

                                <div class="campo-formulario">

                                    <label for="nuevas-condiciones">
                                        Condiciones de pago
                                    </label>

                                    <input type="text"
                                           id="nuevas-condiciones"
                                           name="condicionesPago"
                                           maxlength="150"
                                           placeholder="Contado o crédito a 30 días"
                                           required>

                                </div>

                                <div class="campo-formulario">

                                    <label for="nuevo-credito">
                                        Días de crédito
                                    </label>

                                    <input type="number"
                                           id="nuevo-credito"
                                           name="diasCredito"
                                           min="0"
                                           step="1"
                                           value="0"
                                           required>

                                </div>

                                <div class="campo-formulario">

                                    <label for="nueva-entrega">
                                        Tiempo de entrega
                                    </label>

                                    <input type="number"
                                           id="nueva-entrega"
                                           name="tiempoEntrega"
                                           min="0"
                                           step="1"
                                           value="0">

                                    <small>
                                        Tiempo estimado en días.
                                    </small>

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

                                Utiliza cero días de crédito
                                cuando las compras deban pagarse
                                de contado.

                            </div>

                            <label>

                                <input type="checkbox"
                                       required>

                                Confirmo que la información es correcta.

                            </label>

                            <button type="submit"
                                    class="btn btn-primario">

                                Registrar proveedor

                            </button>

                        </form>

                    </details>

                </section>

                <section class="dashboard-panel">

                    <div class="panel-heading">

                        <h3>Catálogo de proveedores</h3>

                        <span>

                            <c:out value="${totalResultados}"/>

                            resultados

                        </span>

                    </div>

                    <c:choose>

                        <c:when test="${empty proveedores}">

                            <div class="empty-state">

                                <div class="empty-state-icon">
                                    🚚
                                </div>

                                <h3>No hay proveedores para mostrar</h3>

                                <p>

                                    Registra un proveedor o modifica
                                    los filtros de búsqueda.

                                </p>

                            </div>

                        </c:when>

                        <c:otherwise>

                            <div class="table-container">

                                <table class="dashboard-table">

                                    <thead>

                                        <tr>

                                            <th>Código</th>
                                            <th>Proveedor</th>
                                            <th>RFC</th>
                                            <th>Contacto</th>
                                            <th>Ciudad</th>
                                            <th>Crédito</th>
                                            <th>Ingredientes</th>
                                            <th>Saldo pendiente</th>
                                            <th>Estado</th>
                                            <th>Acciones</th>

                                        </tr>

                                    </thead>

                                    <tbody>

                                        <c:forEach var="proveedor"
                                                   items="${proveedores}">

                                            <tr>

                                                <td>

                                                    <c:out value="${proveedor.codigo}"/>

                                                </td>

                                                <td>

                                                    <strong>

                                                        <c:out value="${proveedor.nombre}"/>

                                                    </strong>

                                                </td>

                                                <td>

                                                    <c:out value="${proveedor.rfc}"
                                                           default="—"/>

                                                </td>

                                                <td>

                                                    <c:out value="${proveedor.telefono}"
                                                           default="—"/>

                                                </td>

                                                <td>

                                                    <c:out value="${proveedor.ciudad}"/>

                                                </td>

                                                <td>

                                                    <c:choose>

                                                        <c:when test="${proveedor.diasCredito gt 0}">

                                                            <c:out value="${proveedor.diasCredito}"/>

                                                            días

                                                        </c:when>

                                                        <c:otherwise>

                                                            Contado

                                                        </c:otherwise>

                                                    </c:choose>

                                                </td>

                                                <td>

                                                    <c:out value="${proveedor.cantidadIngredientes}"/>

                                                </td>

                                                <td>

                                                    <c:choose>

                                                        <c:when test="${proveedor.saldoPendiente ne null}">

                                                            <fmt:formatNumber
                                                                value="${proveedor.saldoPendiente}"
                                                                type="currency"
                                                                currencyCode="MXN"/>

                                                        </c:when>

                                                        <c:otherwise>—</c:otherwise>

                                                    </c:choose>

                                                </td>

                                                <td>

                                                    <span class="status-label
                                                        ${proveedor.activo
                                                            ? 'status-listo'
                                                            : 'status-inactivo'}">

                                                        ${proveedor.activo
                                                            ? 'Activo'
                                                            : 'Inactivo'}

                                                    </span>

                                                </td>

                                                <td>

                                                    <a class="btn btn-secundario"
                                                       href="#proveedor-${proveedor.idProveedor}">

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
                                       value="/proveedores">

                                    <c:param name="accion"
                                             value="administrar"/>

                                    <c:param name="pagina"
                                             value="${paginaActual - 1}"/>

                                    <c:param name="buscar"
                                             value="${buscar}"/>

                                    <c:param name="estado"
                                             value="${estadoSeleccionado}"/>

                                    <c:param name="ciudad"
                                             value="${ciudadSeleccionada}"/>

                                    <c:param name="condicion"
                                             value="${condicionSeleccionada}"/>

                                </c:url>

                                <a class="btn btn-secundario"
                                   href="${fn:escapeXml(urlAnterior)}">

                                    Anterior

                                </a>

                            </c:if>

                            <c:if test="${paginaActual lt totalPaginas}">

                                <c:url var="urlSiguiente"
                                       value="/proveedores">

                                    <c:param name="accion"
                                             value="administrar"/>

                                    <c:param name="pagina"
                                             value="${paginaActual + 1}"/>

                                    <c:param name="buscar"
                                             value="${buscar}"/>

                                    <c:param name="estado"
                                             value="${estadoSeleccionado}"/>

                                    <c:param name="ciudad"
                                             value="${ciudadSeleccionada}"/>

                                    <c:param name="condicion"
                                             value="${condicionSeleccionada}"/>

                                </c:url>

                                <a class="btn btn-secundario"
                                   href="${fn:escapeXml(urlSiguiente)}">

                                    Siguiente

                                </a>

                            </c:if>

                        </div>

                    </div>

                </section>

                <c:if test="${not empty proveedores}">

                    <div class="section-heading">

                        <h3>Gestión individual de proveedores</h3>

                    </div>

                    <section class="proveedores-grid">

                        <c:forEach var="proveedor"
                                   items="${proveedores}">

                            <article class="proveedor-card"
                                     id="proveedor-${proveedor.idProveedor}">

                                <div class="venta-card-header">

                                    <div>

                                        <small>

                                            <c:out value="${proveedor.codigo}"/>

                                        </small>

                                        <h4>

                                            <c:out value="${proveedor.nombre}"/>

                                        </h4>

                                    </div>

                                    <span class="status-label
                                        ${proveedor.activo
                                            ? 'status-listo'
                                            : 'status-inactivo'}">

                                        ${proveedor.activo
                                            ? 'Activo'
                                            : 'Inactivo'}

                                    </span>

                                </div>

                                <div class="venta-card-datos">

                                    <div class="seguimiento-dato">

                                        <span>Razón social</span>

                                        <strong>

                                            <c:out value="${proveedor.razonSocial}"
                                                   default="No registrada"/>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>RFC</span>

                                        <strong>

                                            <c:out value="${proveedor.rfc}"
                                                   default="No registrado"/>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Contacto</span>

                                        <strong>

                                            <c:out value="${proveedor.contacto}"
                                                   default="No registrado"/>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Teléfono</span>

                                        <strong>

                                            <c:out value="${proveedor.telefono}"
                                                   default="No registrado"/>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Correo</span>

                                        <strong>

                                            <c:out value="${proveedor.correo}"
                                                   default="No registrado"/>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Dirección</span>

                                        <strong>

                                            <c:out value="${proveedor.direccion}"
                                                   default="No registrada"/>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Ciudad</span>

                                        <strong>

                                            <c:out value="${proveedor.ciudad}"/>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Condiciones de pago</span>

                                        <strong>

                                            <c:out value="${proveedor.condicionesPago}"
                                                   default="No registradas"/>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Días de crédito</span>

                                        <strong>

                                            <c:out value="${proveedor.diasCredito}"/>

                                        </strong>

                                    </div>

                                    <div class="seguimiento-dato">

                                        <span>Tiempo de entrega</span>

                                        <strong>

                                            <c:out value="${proveedor.tiempoEntrega}"
                                                   default="—"/>

                                        </strong>

                                    </div>

                                </div>

                                <c:if test="${not empty proveedor.observaciones}">

                                    <div class="venta-observaciones">

                                        <strong>Observaciones</strong>

                                        <p>

                                            <c:out value="${proveedor.observaciones}"/>

                                        </p>

                                    </div>

                                </c:if>

                                <details class="gestion-ingrediente">

                                    <summary>

                                        Resumen financiero

                                    </summary>

                                    <div class="resumen-financiero">

                                        <c:forEach var="concepto"
                                                   items="${fn:split('totalCompras,totalPagado,saldoPendiente,saldoVencido', ',')}">

                                            <div class="resumen-financiero-fila">

                                                <span>

                                                    <c:choose>

                                                        <c:when test="${concepto eq 'totalCompras'}">
                                                            Total de compras
                                                        </c:when>

                                                        <c:when test="${concepto eq 'totalPagado'}">
                                                            Total pagado
                                                        </c:when>

                                                        <c:when test="${concepto eq 'saldoPendiente'}">
                                                            Saldo pendiente
                                                        </c:when>

                                                        <c:otherwise>
                                                            Saldo vencido
                                                        </c:otherwise>

                                                    </c:choose>

                                                </span>

                                                <strong>

                                                    <c:choose>

                                                        <c:when test="${proveedor[concepto] ne null}">

                                                            <fmt:formatNumber
                                                                value="${proveedor[concepto]}"
                                                                type="currency"
                                                                currencyCode="MXN"/>

                                                        </c:when>

                                                        <c:otherwise>

                                                            No disponible

                                                        </c:otherwise>

                                                    </c:choose>

                                                </strong>

                                            </div>

                                        </c:forEach>

                                    </div>

                                    <c:if test="${proveedor.errorFinanciero}">

                                        <p>

                                            No fue posible obtener
                                            toda la información financiera.

                                        </p>

                                    </c:if>

                                </details>

                                <details class="gestion-ingrediente">

                                    <summary>

                                        Editar información comercial

                                    </summary>

                                    <form method="POST"
                                          action="${pageContext.request.contextPath}/proveedores?accion=actualizar">

                                        <input type="hidden"
                                               name="_csrf"
                                               value="${fn:escapeXml(tokenFormulario)}">

                                        <input type="hidden"
                                               name="idProveedor"
                                               value="${proveedor.idProveedor}">

                                        <div class="form-grid">

                                            <div class="campo-formulario">

                                                <label>Código</label>

                                                <input type="text"
                                                       name="codigo"
                                                       maxlength="30"
                                                       value="${fn:escapeXml(proveedor.codigo)}"
                                                       required>

                                            </div>

                                            <div class="campo-formulario">

                                                <label>Nombre comercial</label>

                                                <input type="text"
                                                       name="nombre"
                                                       maxlength="150"
                                                       value="${fn:escapeXml(proveedor.nombre)}"
                                                       required>

                                            </div>

                                            <div class="campo-formulario">

                                                <label>Razón social</label>

                                                <input type="text"
                                                       name="razonSocial"
                                                       maxlength="200"
                                                       value="${fn:escapeXml(proveedor.razonSocial)}">

                                            </div>

                                            <div class="campo-formulario">

                                                <label>RFC</label>

                                                <input type="text"
                                                       name="rfc"
                                                       minlength="12"
                                                       maxlength="13"
                                                       value="${fn:escapeXml(proveedor.rfc)}">

                                            </div>

                                            <div class="campo-formulario">

                                                <label>Contacto</label>

                                                <input type="text"
                                                       name="contacto"
                                                       maxlength="150"
                                                       value="${fn:escapeXml(proveedor.contacto)}">

                                            </div>

                                            <div class="campo-formulario">

                                                <label>Teléfono</label>

                                                <input type="tel"
                                                       name="telefono"
                                                       maxlength="10"
                                                       pattern="[0-9]{10}"
                                                       value="${fn:escapeXml(proveedor.telefono)}">

                                            </div>

                                            <div class="campo-formulario">

                                                <label>Correo electrónico</label>

                                                <input type="email"
                                                       name="correo"
                                                       maxlength="150"
                                                       value="${fn:escapeXml(proveedor.correo)}">

                                            </div>

                                            <div class="campo-formulario">

                                                <label>Ciudad</label>

                                                <input type="text"
                                                       name="ciudad"
                                                       maxlength="100"
                                                       value="${fn:escapeXml(proveedor.ciudad)}"
                                                       required>

                                            </div>

                                            <div class="campo-formulario">

                                                <label>Dirección</label>

                                                <textarea
                                                    name="direccion"
                                                    maxlength="250"><c:out value="${proveedor.direccion}"/></textarea>

                                            </div>

                                            <div class="campo-formulario">

                                                <label>Condiciones de pago</label>

                                                <input type="text"
                                                       name="condicionesPago"
                                                       maxlength="150"
                                                       value="${fn:escapeXml(proveedor.condicionesPago)}"
                                                       required>

                                            </div>

                                            <div class="campo-formulario">

                                                <label>Días de crédito</label>

                                                <input type="number"
                                                       name="diasCredito"
                                                       min="0"
                                                       step="1"
                                                       value="${proveedor.diasCredito}"
                                                       required>

                                            </div>

                                            <div class="campo-formulario">

                                                <label>Tiempo de entrega</label>

                                                <input type="number"
                                                       name="tiempoEntrega"
                                                       min="0"
                                                       step="1"
                                                       value="${fn:escapeXml(proveedor.tiempoEntrega)}">

                                            </div>

                                            <div class="campo-formulario">

                                                <label>Observaciones</label>

                                                <textarea
                                                    name="observaciones"
                                                    maxlength="500"><c:out value="${proveedor.observaciones}"/></textarea>

                                            </div>

                                        </div>

                                        <button type="submit"
                                                class="btn btn-primario">

                                            Guardar cambios

                                        </button>

                                    </form>

                                </details>

                                <details class="gestion-ingrediente">

                                    <summary>

                                        Ingredientes suministrados

                                        (<c:out value="${proveedor.cantidadIngredientes}"/>)

                                    </summary>

                                    <c:choose>

                                        <c:when test="${empty proveedor.catalogo}">

                                            <p>

                                                Este proveedor no tiene
                                                ingredientes asociados
                                                disponibles para mostrar.

                                            </p>

                                        </c:when>

                                        <c:otherwise>

                                            <div class="table-container">

                                                <table class="dashboard-table">

                                                    <thead>

                                                        <tr>

                                                            <th>Ingrediente</th>
                                                            <th>Unidad</th>
                                                            <th>Último precio</th>
                                                            <th>Estado</th>

                                                        </tr>

                                                    </thead>

                                                    <tbody>

                                                        <c:forEach var="ingrediente"
                                                                   items="${proveedor.catalogo}">

                                                            <tr>

                                                                <td>

                                                                    <c:out value="${ingrediente.nombre}"/>

                                                                </td>

                                                                <td>

                                                                    <c:out value="${ingrediente.unidad}"/>

                                                                </td>

                                                                <td>

                                                                    <c:choose>

                                                                        <c:when test="${ingrediente.ultimoPrecio ne null}">

                                                                            <fmt:formatNumber
                                                                                value="${ingrediente.ultimoPrecio}"
                                                                                type="currency"
                                                                                currencyCode="MXN"
                                                                                maxFractionDigits="4"/>

                                                                        </c:when>

                                                                        <c:otherwise>

                                                                            Sin precio

                                                                        </c:otherwise>

                                                                    </c:choose>

                                                                </td>

                                                                <td>

                                                                    ${ingrediente.activo
                                                                        ? 'Activo'
                                                                        : 'Inactivo'}

                                                                </td>

                                                            </tr>

                                                        </c:forEach>

                                                    </tbody>

                                                </table>

                                            </div>

                                        </c:otherwise>

                                    </c:choose>

                                    <c:if test="${proveedor.activo}">

                                        <h4>Asociar ingrediente</h4>

                                        <form method="POST"
                                              action="${pageContext.request.contextPath}/proveedores?accion=asociarIngrediente">

                                            <input type="hidden"
                                                   name="_csrf"
                                                   value="${fn:escapeXml(tokenFormulario)}">

                                            <input type="hidden"
                                                   name="idProveedor"
                                                   value="${proveedor.idProveedor}">

                                            <div class="campo-formulario">

                                                <label>Ingrediente</label>

                                                <select name="idIngrediente"
                                                        required>

                                                    <option value="">
                                                        Seleccionar ingrediente
                                                    </option>

                                                    <c:forEach var="ingrediente"
                                                               items="${ingredientes}">

                                                        <option value="${ingrediente.idIngrediente}">

                                                            <c:out value="${ingrediente.nombre}"/>

                                                            -

                                                            <c:out value="${ingrediente.unidad}"/>

                                                        </option>

                                                    </c:forEach>

                                                </select>

                                            </div>

                                            <div class="campo-formulario">

                                                <label>

                                                    Precio por unidad de inventario

                                                </label>

                                                <input type="number"
                                                       name="ultimoPrecio"
                                                       min="0.0001"
                                                       step="0.0001">

                                            </div>

                                            <button type="submit"
                                                    class="btn btn-primario">

                                                Asociar ingrediente

                                            </button>

                                        </form>

                                        <c:if test="${not empty proveedor.catalogo}">

                                            <h4>Actualizar precio</h4>

                                            <form method="POST"
                                                  action="${pageContext.request.contextPath}/proveedores?accion=actualizarPrecioIngrediente">

                                                <input type="hidden"
                                                       name="_csrf"
                                                       value="${fn:escapeXml(tokenFormulario)}">

                                                <input type="hidden"
                                                       name="idProveedor"
                                                       value="${proveedor.idProveedor}">

                                                <div class="campo-formulario">

                                                    <label>Ingrediente asociado</label>

                                                    <select name="idIngrediente"
                                                            required>

                                                        <option value="">
                                                            Seleccionar
                                                        </option>

                                                        <c:forEach var="ingrediente"
                                                                   items="${proveedor.catalogo}">

                                                            <c:if test="${ingrediente.activo}">

                                                                <option value="${ingrediente.idIngrediente}">

                                                                    <c:out value="${ingrediente.nombre}"/>

                                                                    -

                                                                    <c:out value="${ingrediente.unidad}"/>

                                                                </option>

                                                            </c:if>

                                                        </c:forEach>

                                                    </select>

                                                </div>

                                                <div class="campo-formulario">

                                                    <label>Nuevo precio unitario</label>

                                                    <input type="number"
                                                           name="ultimoPrecio"
                                                           min="0.0001"
                                                           step="0.0001"
                                                           required>

                                                </div>

                                                <button type="submit"
                                                        class="btn btn-secundario">

                                                    Actualizar precio

                                                </button>

                                            </form>

                                        </c:if>

                                        <div class="pedido-aviso">

                                            Los precios del proveedor
                                            sirven como referencia comercial.

                                            Su modificación no debe alterar
                                            automáticamente el costo histórico
                                            del inventario ni de las ventas.

                                        </div>

                                    </c:if>

                                </details>

                                <details class="gestion-ingrediente">

                                    <summary>

                                        Historial reciente de compras

                                    </summary>

                                    <c:choose>

                                        <c:when test="${empty proveedor.compras}">

                                            <p>

                                                No hay compras disponibles
                                                para mostrar.

                                            </p>

                                        </c:when>

                                        <c:otherwise>

                                            <div class="table-container">

                                                <table class="dashboard-table">

                                                    <thead>

                                                        <tr>

                                                            <th>Folio</th>
                                                            <th>Fecha</th>
                                                            <th>Total</th>
                                                            <th>Recepción</th>
                                                            <th>Pago</th>

                                                        </tr>

                                                    </thead>

                                                    <tbody>

                                                        <c:forEach var="compra"
                                                                   items="${proveedor.compras}">

                                                            <tr>

                                                                <td>

                                                                    <c:out value="${compra.folio}"/>

                                                                </td>

                                                                <td>

                                                                    <c:out value="${compra.fechaCompra}"/>

                                                                </td>

                                                                <td>

                                                                    <fmt:formatNumber
                                                                        value="${compra.total}"
                                                                        type="currency"
                                                                        currencyCode="MXN"/>

                                                                </td>

                                                                <td>

                                                                    <c:out value="${compra.estado}"/>

                                                                </td>

                                                                <td>

                                                                    <c:out value="${compra.estadoPago}"/>

                                                                </td>

                                                            </tr>

                                                        </c:forEach>

                                                    </tbody>

                                                </table>

                                            </div>

                                        </c:otherwise>

                                    </c:choose>

                                    <small>

                                        Se muestran hasta las diez
                                        compras más recientes.

                                    </small>

                                    <a class="btn btn-secundario"
                                       href="${pageContext.request.contextPath}/compras?accion=administrar">

                                        Ir al módulo de compras

                                    </a>

                                </details>

                                <details class="gestion-ingrediente">

                                    <summary>

                                        ${proveedor.activo
                                            ? 'Desactivar proveedor'
                                            : 'Activar proveedor'}

                                    </summary>

                                    <form method="POST"
                                          action="${pageContext.request.contextPath}/proveedores?accion=${proveedor.activo ? 'desactivar' : 'activar'}">

                                        <input type="hidden"
                                               name="_csrf"
                                               value="${fn:escapeXml(tokenFormulario)}">

                                        <input type="hidden"
                                               name="idProveedor"
                                               value="${proveedor.idProveedor}">

                                        <c:choose>

                                            <c:when test="${proveedor.activo}">

                                                <div class="pedido-aviso">

                                                    La desactivación conserva
                                                    el historial comercial,
                                                    los ingredientes asociados
                                                    y las obligaciones pendientes.

                                                    El proveedor no deberá
                                                    utilizarse para nuevas compras
                                                    mientras permanezca inactivo.

                                                </div>

                                            </c:when>

                                            <c:otherwise>

                                                <div class="pedido-aviso">

                                                    La activación permitirá
                                                    utilizar nuevamente
                                                    al proveedor para compras.

                                                </div>

                                            </c:otherwise>

                                        </c:choose>

                                        <label>

                                            <input type="checkbox"
                                                   required>

                                            Confirmo el cambio de estado.

                                        </label>

                                        <button type="submit"
                                                class="btn ${proveedor.activo ? 'btn-peligro' : 'btn-verde'}">

                                            ${proveedor.activo
                                                ? 'Desactivar proveedor'
                                                : 'Activar proveedor'}

                                        </button>

                                    </form>

                                </details>

                            </article>

                        </c:forEach>

                    </section>

                </c:if>

                <section class="dashboard-panel">

                    <div class="panel-heading">

                        <h3>Resumen de obligaciones comerciales</h3>

                    </div>

                    <div class="resumen-financiero">

                        <div class="resumen-financiero-fila">

                            <span>Total histórico pagado</span>

                            <strong>

                                <c:choose>

                                    <c:when test="${totalPagado ne null}">

                                        <fmt:formatNumber
                                            value="${totalPagado}"
                                            type="currency"
                                            currencyCode="MXN"/>

                                    </c:when>

                                    <c:otherwise>—</c:otherwise>

                                </c:choose>

                            </strong>

                        </div>

                        <div class="resumen-financiero-fila">

                            <span>Saldo pendiente</span>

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

                            <span>Saldo vencido</span>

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

                        El saldo vencido forma parte del saldo pendiente.

                        Los pagos deberán registrarse en el módulo
                        de compras para conservar la relación
                        con cada operación comercial.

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