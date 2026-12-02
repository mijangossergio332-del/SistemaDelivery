<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="seguridad.SesionUtil"%>
<%@page import="seguridad.CsrfFilter"%>
<%@page import="dao.UsuarioDAO"%>
<%@page import="modelo.Usuario"%>
<%@page import="modelo.Rol"%>
<%@page import="java.util.List"%>
<%@page import="java.util.ArrayList"%>
<%@page import="java.util.Locale"%>
<%@taglib prefix="c" uri="jakarta.tags.core"%>
<%@taglib prefix="fn" uri="jakarta.tags.functions"%>

<%
    if (!SesionUtil.estaAutenticado(request)) {

        response.sendRedirect(
            request.getContextPath() + "/login"
        );

        return;

    }

    response.setHeader(
        "Cache-Control",
        "no-store, no-cache, must-revalidate"
    );

    boolean administrador =
        SesionUtil.esAdministrador(request);

    int idUsuarioActual =
        SesionUtil.obtenerIdUsuario(request);

    String accion =
        request.getParameter("accion");

    boolean modoPerfil =
        "perfil".equals(accion);

    if (!administrador && !modoPerfil) {

        response.sendError(403);

        return;

    }

    String token =
        CsrfFilter.obtenerOCrearToken(request);

    request.setAttribute(
        "tokenFormulario",
        token
    );

    request.setAttribute(
        "nombrePersonal",
        SesionUtil.obtenerNombreUsuario(request)
    );

    request.setAttribute(
        "rolPersonal",
        SesionUtil.obtenerRol(request)
    );

    request.setAttribute(
        "esAdministrador",
        administrador
    );

    request.setAttribute(
        "idUsuarioActual",
        idUsuarioActual
    );

    request.setAttribute(
        "modoPerfil",
        modoPerfil
    );

    UsuarioDAO usuarioDAO =
        new UsuarioDAO();

    List<Usuario> usuarios =
        new ArrayList<>();

    List<Rol> roles =
        new ArrayList<>();

    List<String> errores =
        new ArrayList<>();

    Usuario perfil = null;

    Integer totalUsuarios = null;

    Integer usuariosActivos = null;

    Integer usuariosInactivos = null;

    Integer administradores = null;

    Integer vendedores = null;

    Integer clientes = null;

    String buscar =
        request.getParameter("buscar");

    buscar = buscar == null
        ? "" : buscar.trim();

    if (buscar.length() > 150) {

        buscar = buscar.substring(0, 150);

    }

    String rolSeleccionado =
        request.getParameter("rol");

    rolSeleccionado = rolSeleccionado == null
        ? "" : rolSeleccionado.trim();

    String estadoSeleccionado =
        request.getParameter("estado");

    estadoSeleccionado = estadoSeleccionado == null
        ? "" : estadoSeleccionado.trim();

    if (
        !rolSeleccionado.isEmpty() &&
        !rolSeleccionado.equals("ADMINISTRADOR") &&
        !rolSeleccionado.equals("VENDEDOR") &&
        !rolSeleccionado.equals("CLIENTE")
    ) {

        rolSeleccionado = "";

    }

    if (
        !estadoSeleccionado.equals("activo") &&
        !estadoSeleccionado.equals("inactivo")
    ) {

        estadoSeleccionado = "";

    }

    try {

        perfil = usuarioDAO.buscarPorId(
            idUsuarioActual
        );

        if (perfil == null || !perfil.isActivo()) {

            SesionUtil.cerrarSesion(request);

            response.sendRedirect(
                request.getContextPath() + "/login"
            );

            return;

        }

    } catch (Exception e) {

        application.log(
            "Error consultando perfil de usuario",
            e
        );

        response.sendError(503);

        return;

    }

    if (administrador && !modoPerfil) {

        try {

            roles = usuarioDAO.listarRoles();

            totalUsuarios =
                usuarioDAO.contarUsuarios();

            usuariosActivos =
                usuarioDAO.contarUsuariosActivos();

            usuariosInactivos =
                totalUsuarios - usuariosActivos;

            administradores =
                usuarioDAO.contarPorRol(
                    "ADMINISTRADOR"
                );

            vendedores =
                usuarioDAO.contarPorRol(
                    "VENDEDOR"
                );

            clientes =
                usuarioDAO.contarPorRol(
                    "CLIENTE"
                );

            List<Usuario> registros =
                usuarioDAO.listar();

            String termino =
                buscar.toLowerCase(Locale.ROOT);

            for (Usuario usuario : registros) {

                String nombre =
                    usuario.getNombre() == null
                    ? ""
                    : usuario.getNombre()
                        .toLowerCase(Locale.ROOT);

                String correo =
                    usuario.getCorreo() == null
                    ? ""
                    : usuario.getCorreo()
                        .toLowerCase(Locale.ROOT);

                String telefono =
                    usuario.getTelefono() == null
                    ? ""
                    : usuario.getTelefono();

                String nombreRol =
                    usuario.getRol() == null
                    ? ""
                    : usuario.getRol()
                        .getNombre()
                        .toUpperCase(Locale.ROOT);

                boolean coincideBusqueda =
                    termino.isEmpty() ||
                    nombre.contains(termino) ||
                    correo.contains(termino) ||
                    telefono.contains(termino);

                boolean coincideRol =
                    rolSeleccionado.isEmpty() ||
                    nombreRol.equals(
                        rolSeleccionado
                    );

                boolean coincideEstado =
                    estadoSeleccionado.isEmpty() ||
                    (
                        estadoSeleccionado.equals("activo") &&
                        usuario.isActivo()
                    ) ||
                    (
                        estadoSeleccionado.equals("inactivo") &&
                        !usuario.isActivo()
                    );

                if (
                    coincideBusqueda &&
                    coincideRol &&
                    coincideEstado
                ) {

                    usuarios.add(usuario);

                }

            }

            usuarios.sort(
                (a, b) -> Integer.compare(
                    b.getIdUsuario(),
                    a.getIdUsuario()
                )
            );

        } catch (Exception e) {

            application.log(
                "Error consultando usuarios",
                e
            );

            errores.add(
                "No fue posible consultar todos los usuarios."
            );

        }

    }

    int pagina = 1;

    int registrosPorPagina = 15;

    try {

        pagina = Integer.parseInt(
            request.getParameter("pagina")
        );

    } catch (Exception e) {

        pagina = 1;

    }

    int totalResultados = usuarios.size();

    int totalPaginas = Math.max(
        1,
        (int) Math.ceil(
            (double) totalResultados /
            registrosPorPagina
        )
    );

    pagina = Math.max(
        1,
        Math.min(pagina, totalPaginas)
    );

    int desde =
        (pagina - 1) * registrosPorPagina;

    int hasta = Math.min(
        desde + registrosPorPagina,
        totalResultados
    );

    List<Usuario> usuariosPagina =
        new ArrayList<>(
            usuarios.subList(desde, hasta)
        );

    request.setAttribute("perfil", perfil);

    request.setAttribute("usuarios", usuariosPagina);

    request.setAttribute("roles", roles);

    request.setAttribute("erroresUsuarios", errores);

    request.setAttribute("totalUsuarios", totalUsuarios);

    request.setAttribute("usuariosActivos", usuariosActivos);

    request.setAttribute("usuariosInactivos", usuariosInactivos);

    request.setAttribute("administradores", administradores);

    request.setAttribute("vendedores", vendedores);

    request.setAttribute("clientes", clientes);

    request.setAttribute("buscar", buscar);

    request.setAttribute("rolSeleccionado", rolSeleccionado);

    request.setAttribute(
        "estadoSeleccionado",
        estadoSeleccionado
    );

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

    <title>Usuarios | Dulce Placer</title>

    <link rel="stylesheet"
          href="${pageContext.request.contextPath}/estilos.css?v=5">

</head>

<body class="admin-page usuarios-page">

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

                <c:choose>

                    <c:when test="${esAdministrador}">

                        <a href="${pageContext.request.contextPath}/administrador.jsp">

                            🏠 Panel principal

                        </a>

                    </c:when>

                    <c:when test="${rolPersonal eq 'VENDEDOR'}">

                        <a href="${pageContext.request.contextPath}/vendedor.jsp">

                            🏠 Panel de preparación

                        </a>

                    </c:when>

                    <c:otherwise>

                        <a href="${pageContext.request.contextPath}/index.html">

                            🏠 Inicio

                        </a>

                    </c:otherwise>

                </c:choose>

                <c:if test="${esAdministrador or rolPersonal eq 'VENDEDOR'}">

                    <div class="menu-label">Operaciones</div>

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

                    <a href="${pageContext.request.contextPath}/ventas?accion=administrar">

                        💵 Ventas

                    </a>

                </c:if>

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

                    <a class="${not modoPerfil ? 'activo' : ''}"
                       href="${pageContext.request.contextPath}/usuarios?accion=administrar">

                        👥 Usuarios

                    </a>

                </c:if>

                <c:if test="${rolPersonal eq 'CLIENTE'}">

                    <a href="${pageContext.request.contextPath}/pedidos?accion=misPedidos">

                        📋 Mis pedidos

                    </a>

                    <a href="${pageContext.request.contextPath}/pedidos?accion=seguimiento">

                        🚚 Seguimiento

                    </a>

                </c:if>

                <div class="menu-label">Cuenta</div>

                <a class="${modoPerfil ? 'activo' : ''}"
                   href="${pageContext.request.contextPath}/usuarios?accion=perfil">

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

                    <h2>

                        ${modoPerfil
                            ? 'Mi perfil'
                            : 'Administración de usuarios'}

                    </h2>

                    <p>

                        Gestión de cuentas y seguridad

                    </p>

                </div>

                <span class="admin-role">

                    <c:out value="${rolPersonal}"/>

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
                           items="${erroresUsuarios}">

                    <div class="dashboard-alert" role="alert">

                        <c:out value="${error}"/>

                    </div>

                </c:forEach>

                <c:choose>

                    <c:when test="${modoPerfil}">

                        <section class="welcome-panel">

                            <div>

                                <h2>

                                    Hola,

                                    <c:out value="${perfil.nombre}"/>

                                </h2>

                                <p>

                                    Administra tus datos personales
                                    y protege el acceso a tu cuenta.

                                </p>

                            </div>

                            <div class="welcome-icon">

                                👤

                            </div>

                        </section>

                        <section class="dashboard-panel">

                            <div class="panel-heading">

                                <h3>Información de la cuenta</h3>

                                <span class="status-label status-listo">

                                    Cuenta activa

                                </span>

                            </div>

                            <div class="form-grid">

                                <div class="dato-pedido">

                                    <span>Identificador</span>

                                    <strong>

                                        <c:out value="${perfil.idUsuario}"/>

                                    </strong>

                                </div>

                                <div class="dato-pedido">

                                    <span>Rol asignado</span>

                                    <strong>

                                        <c:out value="${perfil.rol.nombre}"/>

                                    </strong>

                                </div>

                                <div class="dato-pedido">

                                    <span>Fecha de registro</span>

                                    <strong>

                                        <c:out value="${perfil.fechaRegistro}"/>

                                    </strong>

                                </div>

                            </div>

                        </section>

                        <section class="dashboard-panel">

                            <div class="panel-heading">

                                <h3>Datos personales</h3>

                            </div>

                            <form method="POST"
                                  action="${pageContext.request.contextPath}/usuarios?accion=actualizarPerfil">

                                <input type="hidden"
                                       name="<%= CsrfFilter.TOKEN_SOLICITUD %>"
                                       value="${fn:escapeXml(tokenFormulario)}">

                                <div class="form-grid">

                                    <div class="campo-formulario">

                                        <label for="perfilNombre">

                                            Nombre completo

                                        </label>

                                        <input type="text"
                                               id="perfilNombre"
                                               name="nombre"
                                               minlength="3"
                                               maxlength="120"
                                               value="${fn:escapeXml(perfil.nombre)}"
                                               autocomplete="name"
                                               required>

                                    </div>

                                    <div class="campo-formulario">

                                        <label for="perfilCorreo">

                                            Correo electrónico

                                        </label>

                                        <input type="email"
                                               id="perfilCorreo"
                                               name="correo"
                                               maxlength="150"
                                               value="${fn:escapeXml(perfil.correo)}"
                                               autocomplete="email"
                                               required>

                                    </div>

                                    <div class="campo-formulario">

                                        <label for="perfilTelefono">

                                            Teléfono

                                        </label>

                                        <input type="tel"
                                               id="perfilTelefono"
                                               name="telefono"
                                               pattern="[0-9]{10}"
                                               maxlength="10"
                                               value="${fn:escapeXml(perfil.telefono)}"
                                               autocomplete="tel">

                                    </div>

                                    <div class="campo-formulario">

                                        <label for="perfilDireccion">

                                            Dirección

                                        </label>

                                        <input type="text"
                                               id="perfilDireccion"
                                               name="direccion"
                                               maxlength="200"
                                               value="${fn:escapeXml(perfil.direccion)}"
                                               autocomplete="street-address">

                                    </div>

                                    <div class="campo-formulario">

                                        <label for="perfilColonia">

                                            Colonia

                                        </label>

                                        <input type="text"
                                               id="perfilColonia"
                                               name="colonia"
                                               maxlength="100"
                                               value="${fn:escapeXml(perfil.colonia)}">

                                    </div>

                                    <div class="campo-formulario">

                                        <label for="perfilCodigoPostal">

                                            Código postal

                                        </label>

                                        <input type="text"
                                               id="perfilCodigoPostal"
                                               name="codigoPostal"
                                               pattern="[0-9]{5}"
                                               maxlength="5"
                                               value="${fn:escapeXml(perfil.codigoPostal)}"
                                               autocomplete="postal-code">

                                    </div>

                                    <div class="campo-formulario">

                                        <label for="perfilCiudad">

                                            Ciudad

                                        </label>

                                        <input type="text"
                                               id="perfilCiudad"
                                               name="ciudad"
                                               maxlength="100"
                                               value="${fn:escapeXml(perfil.ciudad)}">

                                    </div>

                                    <div class="campo-formulario">

                                        <label for="perfilReferencias">

                                            Referencias

                                        </label>

                                        <textarea id="perfilReferencias"
                                                  name="referencias"
                                                  maxlength="300"
                                                  rows="3"><c:out value="${perfil.referencias}"/></textarea>

                                    </div>

                                </div>

                                <div class="campo-formulario">

                                    <label for="confirmacionPerfil">

                                        Contraseña actual

                                    </label>

                                    <input type="password"
                                           id="confirmacionPerfil"
                                           name="contrasenaActual"
                                           autocomplete="current-password"
                                           required>

                                </div>

                                <button type="submit"
                                        class="btn btn-primario">

                                    Guardar cambios

                                </button>

                            </form>

                        </section>

                        <section class="dashboard-panel">

                            <div class="panel-heading">

                                <h3>Cambiar contraseña</h3>

                            </div>

                            <form method="POST"
                                  action="${pageContext.request.contextPath}/usuarios?accion=cambiarContrasena">

                                <input type="hidden"
                                       name="<%= CsrfFilter.TOKEN_SOLICITUD %>"
                                       value="${fn:escapeXml(tokenFormulario)}">

                                <div class="form-grid">

                                    <div class="campo-formulario">

                                        <label for="contrasenaActual">

                                            Contraseña actual

                                        </label>

                                        <input type="password"
                                               id="contrasenaActual"
                                               name="contrasenaActual"
                                               autocomplete="current-password"
                                               required>

                                    </div>

                                    <div class="campo-formulario">

                                        <label for="contrasenaNueva">

                                            Nueva contraseña

                                        </label>

                                        <input type="password"
                                               id="contrasenaNueva"
                                               name="contrasenaNueva"
                                               minlength="8"
                                               maxlength="72"
                                               autocomplete="new-password"
                                               required>

                                    </div>

                                    <div class="campo-formulario">

                                        <label for="confirmarContrasena">

                                            Confirmar nueva contraseña

                                        </label>

                                        <input type="password"
                                               id="confirmarContrasena"
                                               name="confirmarContrasena"
                                               minlength="8"
                                               maxlength="72"
                                               autocomplete="new-password"
                                               required>

                                    </div>

                                </div>

                                <div class="pedido-aviso">

                                    Utiliza una contraseña única.

                                    Se recomienda emplear al menos
                                    12 caracteres y evitar datos personales.

                                </div>

                                <button type="submit"
                                        class="btn btn-primario">

                                    Actualizar contraseña

                                </button>

                            </form>

                        </section>

                    </c:when>

                    <c:otherwise>

                        <section class="welcome-panel">

                            <div>

                                <h2>Control de usuarios</h2>

                                <p>

                                    Administra las cuentas registradas,
                                    sus funciones y permisos dentro
                                    de Dulce Placer.

                                </p>

                            </div>

                            <div class="welcome-icon">

                                👥

                            </div>

                        </section>

                        <section class="metrics-grid">

                            <article class="metric-card">

                                <div class="metric-icon">👥</div>

                                <div class="metric-label">

                                    Usuarios registrados

                                </div>

                                <strong class="metric-value">

                                    <c:out value="${totalUsuarios}"
                                           default="—"/>

                                </strong>

                            </article>

                            <article class="metric-card">

                                <div class="metric-icon green">✓</div>

                                <div class="metric-label">

                                    Usuarios activos

                                </div>

                                <strong class="metric-value">

                                    <c:out value="${usuariosActivos}"
                                           default="—"/>

                                </strong>

                            </article>

                            <article class="metric-card">

                                <div class="metric-icon red">🔒</div>

                                <div class="metric-label">

                                    Usuarios inactivos

                                </div>

                                <strong class="metric-value">

                                    <c:out value="${usuariosInactivos}"
                                           default="—"/>

                                </strong>

                            </article>

                            <article class="metric-card">

                                <div class="metric-icon">🛡️</div>

                                <div class="metric-label">

                                    Administradores

                                </div>

                                <strong class="metric-value">

                                    <c:out value="${administradores}"
                                           default="—"/>

                                </strong>

                            </article>

                            <article class="metric-card">

                                <div class="metric-icon">👨‍🍳</div>

                                <div class="metric-label">

                                    Vendedores

                                </div>

                                <strong class="metric-value">

                                    <c:out value="${vendedores}"
                                           default="—"/>

                                </strong>

                            </article>

                            <article class="metric-card">

                                <div class="metric-icon">🛍️</div>

                                <div class="metric-label">

                                    Clientes

                                </div>

                                <strong class="metric-value">

                                    <c:out value="${clientes}"
                                           default="—"/>

                                </strong>

                            </article>

                        </section>

                        <div class="section-heading">

                            <h3>Gestión de cuentas</h3>

                            <div class="acciones-superiores">

                                <a class="btn btn-primario"
                                   href="#nuevo-usuario">

                                    + Nuevo usuario

                                </a>

                                <a class="btn btn-secundario"
                                   href="${pageContext.request.contextPath}/usuarios?accion=perfil">

                                    Mi perfil

                                </a>

                            </div>

                        </div>

                        <section class="dashboard-panel">

                            <div class="panel-heading">

                                <h3>Buscar usuarios</h3>

                            </div>

                            <form method="GET"
                                  action="${pageContext.request.contextPath}/usuarios">

                                <input type="hidden"
                                       name="accion"
                                       value="administrar">

                                <div class="form-grid">

                                    <div class="campo-formulario">

                                        <label for="buscar">

                                            Nombre, correo o teléfono

                                        </label>

                                        <input type="search"
                                               id="buscar"
                                               name="buscar"
                                               maxlength="150"
                                               value="${fn:escapeXml(buscar)}"
                                               placeholder="Buscar usuario">

                                    </div>

                                    <div class="campo-formulario">

                                        <label for="rol">

                                            Rol

                                        </label>

                                        <select id="rol"
                                                name="rol">

                                            <option value="">

                                                Todos los roles

                                            </option>

                                            <option value="ADMINISTRADOR"
                                                ${rolSeleccionado eq 'ADMINISTRADOR' ? 'selected' : ''}>

                                                Administrador

                                            </option>

                                            <option value="VENDEDOR"
                                                ${rolSeleccionado eq 'VENDEDOR' ? 'selected' : ''}>

                                                Vendedor

                                            </option>

                                            <option value="CLIENTE"
                                                ${rolSeleccionado eq 'CLIENTE' ? 'selected' : ''}>

                                                Cliente

                                            </option>

                                        </select>

                                    </div>

                                    <div class="campo-formulario">

                                        <label for="estado">

                                            Estado

                                        </label>

                                        <select id="estado"
                                                name="estado">

                                            <option value="">

                                                Todos

                                            </option>

                                            <option value="activo"
                                                ${estadoSeleccionado eq 'activo' ? 'selected' : ''}>

                                                Activo

                                            </option>

                                            <option value="inactivo"
                                                ${estadoSeleccionado eq 'inactivo' ? 'selected' : ''}>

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
                                       href="${pageContext.request.contextPath}/usuarios?accion=administrar">

                                        Limpiar filtros

                                    </a>

                                </div>

                            </form>

                        </section>

                        <section class="dashboard-panel">

                            <div class="panel-heading">

                                <h3>Usuarios registrados</h3>

                                <span>

                                    ${totalResultados} resultados

                                </span>

                            </div>

                            <div class="table-container">

                                <table class="dashboard-table">

                                    <thead>

                                        <tr>

                                            <th>ID</th>

                                            <th>Nombre</th>

                                            <th>Correo</th>

                                            <th>Teléfono</th>

                                            <th>Rol</th>

                                            <th>Estado</th>

                                            <th>Acciones</th>

                                        </tr>

                                    </thead>

                                    <tbody>

                                        <c:forEach var="usuario"
                                                   items="${usuarios}">

                                            <tr>

                                                <td>

                                                    ${usuario.idUsuario}

                                                </td>

                                                <td>

                                                    <strong>

                                                        <c:out value="${usuario.nombre}"/>

                                                    </strong>

                                                    <c:if test="${usuario.idUsuario eq idUsuarioActual}">

                                                        <small>

                                                            Tu cuenta

                                                        </small>

                                                    </c:if>

                                                </td>

                                                <td>

                                                    <c:out value="${usuario.correo}"/>

                                                </td>

                                                <td>

                                                    <c:out value="${usuario.telefono}"
                                                           default="—"/>

                                                </td>

                                                <td>

                                                    <span class="status-label
                                                        ${fn:toUpperCase(usuario.rol.nombre) eq 'ADMINISTRADOR'
                                                        ? 'status-preparacion'
                                                        : fn:toUpperCase(usuario.rol.nombre) eq 'VENDEDOR'
                                                        ? 'status-confirmado'
                                                        : 'status-listo'}">

                                                        <c:out value="${usuario.rol.nombre}"/>

                                                    </span>

                                                </td>

                                                <td>

                                                    <span class="status-label
                                                        ${usuario.activo
                                                        ? 'status-listo'
                                                        : 'status-agotado'}">

                                                        ${usuario.activo
                                                            ? 'Activo'
                                                            : 'Inactivo'}

                                                    </span>

                                                </td>

                                                <td>

                                                    <c:choose>

                                                        <c:when test="${usuario.idUsuario eq idUsuarioActual}">

                                                            <a class="btn btn-secundario"
                                                               href="${pageContext.request.contextPath}/usuarios?accion=perfil">

                                                                Mi perfil

                                                            </a>

                                                        </c:when>

                                                        <c:otherwise>

                                                            <a class="btn btn-secundario"
                                                               href="#usuario-${usuario.idUsuario}">

                                                                Gestionar

                                                            </a>

                                                        </c:otherwise>

                                                    </c:choose>

                                                </td>

                                            </tr>

                                        </c:forEach>

                                        <c:if test="${empty usuarios}">

                                            <tr>

                                                <td colspan="7">

                                                    <div class="empty-state">

                                                        No se encontraron usuarios
                                                        disponibles.

                                                    </div>

                                                </td>

                                            </tr>

                                        </c:if>

                                    </tbody>

                                </table>

                            </div>

                            <div class="paginacion">

                                <span>

                                    Página ${paginaActual}
                                    de ${totalPaginas}

                                </span>

                                <div class="paginacion-botones">

                                    <c:if test="${paginaActual gt 1}">

                                        <c:url var="anterior"
                                               value="/usuarios">

                                            <c:param name="accion"
                                                     value="administrar"/>

                                            <c:param name="buscar"
                                                     value="${buscar}"/>

                                            <c:param name="rol"
                                                     value="${rolSeleccionado}"/>

                                            <c:param name="estado"
                                                     value="${estadoSeleccionado}"/>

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
                                               value="/usuarios">

                                            <c:param name="accion"
                                                     value="administrar"/>

                                            <c:param name="buscar"
                                                     value="${buscar}"/>

                                            <c:param name="rol"
                                                     value="${rolSeleccionado}"/>

                                            <c:param name="estado"
                                                     value="${estadoSeleccionado}"/>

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
                                 id="nuevo-usuario">

                            <div class="panel-heading">

                                <h3>Registrar nuevo usuario</h3>

                            </div>

                            <details>

                                <summary class="btn btn-primario">

                                    Abrir formulario de registro

                                </summary>

                                <form method="POST"
                                      action="${pageContext.request.contextPath}/usuarios?accion=registrar">

                                    <input type="hidden"
                                           name="<%= CsrfFilter.TOKEN_SOLICITUD %>"
                                           value="${fn:escapeXml(tokenFormulario)}">

                                    <div class="form-grid">

                                        <div class="campo-formulario">

                                            <label for="nuevoNombre">

                                                Nombre completo

                                            </label>

                                            <input type="text"
                                                   id="nuevoNombre"
                                                   name="nombre"
                                                   minlength="3"
                                                   maxlength="120"
                                                   required>

                                        </div>

                                        <div class="campo-formulario">

                                            <label for="nuevoCorreo">

                                                Correo electrónico

                                            </label>

                                            <input type="email"
                                                   id="nuevoCorreo"
                                                   name="correo"
                                                   maxlength="150"
                                                   required>

                                        </div>

                                        <div class="campo-formulario">

                                            <label for="nuevoTelefono">

                                                Teléfono

                                            </label>

                                            <input type="tel"
                                                   id="nuevoTelefono"
                                                   name="telefono"
                                                   maxlength="10"
                                                   pattern="[0-9]{10}">

                                        </div>

                                        <div class="campo-formulario">

                                            <label for="nuevoRol">

                                                Rol asignado

                                            </label>

                                            <select id="nuevoRol"
                                                    name="idRol"
                                                    required>

                                                <option value="">

                                                    Seleccionar rol

                                                </option>

                                                <c:forEach var="rol"
                                                           items="${roles}">

                                                    <option value="${rol.idRol}"
                                                        ${fn:toUpperCase(rol.nombre) eq 'CLIENTE' ? 'selected' : ''}>

                                                        <c:out value="${rol.nombre}"/>

                                                    </option>

                                                </c:forEach>

                                            </select>

                                        </div>

                                        <div class="campo-formulario">

                                            <label for="nuevoDireccion">

                                                Dirección

                                            </label>

                                            <input type="text"
                                                   id="nuevoDireccion"
                                                   name="direccion"
                                                   maxlength="200">

                                        </div>

                                        <div class="campo-formulario">

                                            <label for="nuevoColonia">

                                                Colonia

                                            </label>

                                            <input type="text"
                                                   id="nuevoColonia"
                                                   name="colonia"
                                                   maxlength="100">

                                        </div>

                                        <div class="campo-formulario">

                                            <label for="nuevoCodigoPostal">

                                                Código postal

                                            </label>

                                            <input type="text"
                                                   id="nuevoCodigoPostal"
                                                   name="codigoPostal"
                                                   maxlength="5"
                                                   pattern="[0-9]{5}">

                                        </div>

                                        <div class="campo-formulario">

                                            <label for="nuevoCiudad">

                                                Ciudad

                                            </label>

                                            <input type="text"
                                                   id="nuevoCiudad"
                                                   name="ciudad"
                                                   maxlength="100">

                                        </div>

                                        <div class="campo-formulario">

                                            <label for="nuevoReferencias">

                                                Referencias

                                            </label>

                                            <textarea id="nuevoReferencias"
                                                      name="referencias"
                                                      maxlength="300"
                                                      rows="3"></textarea>

                                        </div>

                                        <div class="campo-formulario">

                                            <label for="nuevoContrasena">

                                                Contraseña inicial

                                            </label>

                                            <input type="password"
                                                   id="nuevoContrasena"
                                                   name="contrasena"
                                                   minlength="8"
                                                   maxlength="72"
                                                   autocomplete="new-password"
                                                   required>

                                        </div>

                                        <div class="campo-formulario">

                                            <label for="nuevoConfirmacion">

                                                Confirmar contraseña

                                            </label>

                                            <input type="password"
                                                   id="nuevoConfirmacion"
                                                   name="confirmarContrasena"
                                                   minlength="8"
                                                   maxlength="72"
                                                   autocomplete="new-password"
                                                   required>

                                        </div>

                                        <div class="campo-formulario">

                                            <label for="nuevoEstado">

                                                Estado inicial

                                            </label>

                                            <select id="nuevoEstado"
                                                    name="activo">

                                                <option value="true">

                                                    Activo

                                                </option>

                                                <option value="false">

                                                    Inactivo

                                                </option>

                                            </select>

                                        </div>

                                        <div class="campo-formulario">

                                            <label for="nuevoAdminContrasena">

                                                Contraseña del administrador

                                            </label>

                                            <input type="password"
                                                   id="nuevoAdminContrasena"
                                                   name="contrasenaAdministrador"
                                                   autocomplete="current-password"
                                                   required>

                                        </div>

                                    </div>

                                    <div class="pedido-aviso">

                                        Asigna únicamente los permisos
                                        necesarios para las funciones
                                        que realizará el usuario.

                                    </div>

                                    <button type="submit"
                                            class="btn btn-primario">

                                        Registrar usuario

                                    </button>

                                </form>

                            </details>

                        </section>

                        <div class="section-heading">

                            <h3>Administración individual</h3>

                        </div>

                        <c:forEach var="usuario"
                                   items="${usuarios}">

                            <c:if test="${usuario.idUsuario ne idUsuarioActual}">

                                <section class="dashboard-panel"
                                         id="usuario-${usuario.idUsuario}">

                                    <div class="panel-heading">

                                        <div>

                                            <h3>

                                                <c:out value="${usuario.nombre}"/>

                                            </h3>

                                            <small>

                                                <c:out value="${usuario.correo}"/>

                                            </small>

                                        </div>

                                        <span class="status-label
                                            ${usuario.activo
                                            ? 'status-listo'
                                            : 'status-agotado'}">

                                            ${usuario.activo
                                                ? 'Activo'
                                                : 'Inactivo'}

                                        </span>

                                    </div>

                                    <div class="form-grid">

                                        <div class="dato-pedido">

                                            <span>ID de usuario</span>

                                            <strong>

                                                ${usuario.idUsuario}

                                            </strong>

                                        </div>

                                        <div class="dato-pedido">

                                            <span>Rol actual</span>

                                            <strong>

                                                <c:out value="${usuario.rol.nombre}"/>

                                            </strong>

                                        </div>

                                        <div class="dato-pedido">

                                            <span>Fecha de registro</span>

                                            <strong>

                                                <c:out value="${usuario.fechaRegistro}"/>

                                            </strong>

                                        </div>

                                    </div>

                                    <details>

                                        <summary>

                                            Editar información personal

                                        </summary>

                                        <form method="POST"
                                              action="${pageContext.request.contextPath}/usuarios?accion=actualizar">

                                            <input type="hidden"
                                                   name="<%= CsrfFilter.TOKEN_SOLICITUD %>"
                                                   value="${fn:escapeXml(tokenFormulario)}">

                                            <input type="hidden"
                                                   name="idUsuario"
                                                   value="${usuario.idUsuario}">

                                            <div class="form-grid">

                                                <div class="campo-formulario">

                                                    <label for="nombre-${usuario.idUsuario}">

                                                        Nombre completo

                                                    </label>

                                                    <input type="text"
                                                           id="nombre-${usuario.idUsuario}"
                                                           name="nombre"
                                                           minlength="3"
                                                           maxlength="120"
                                                           value="${fn:escapeXml(usuario.nombre)}"
                                                           required>

                                                </div>

                                                <div class="campo-formulario">

                                                    <label for="correo-${usuario.idUsuario}">

                                                        Correo electrónico

                                                    </label>

                                                    <input type="email"
                                                           id="correo-${usuario.idUsuario}"
                                                           name="correo"
                                                           maxlength="150"
                                                           value="${fn:escapeXml(usuario.correo)}"
                                                           required>

                                                </div>

                                                <div class="campo-formulario">

                                                    <label for="telefono-${usuario.idUsuario}">

                                                        Teléfono

                                                    </label>

                                                    <input type="tel"
                                                           id="telefono-${usuario.idUsuario}"
                                                           name="telefono"
                                                           maxlength="10"
                                                           pattern="[0-9]{10}"
                                                           value="${fn:escapeXml(usuario.telefono)}">

                                                </div>

                                                <div class="campo-formulario">

                                                    <label for="direccion-${usuario.idUsuario}">

                                                        Dirección

                                                    </label>

                                                    <input type="text"
                                                           id="direccion-${usuario.idUsuario}"
                                                           name="direccion"
                                                           maxlength="200"
                                                           value="${fn:escapeXml(usuario.direccion)}">

                                                </div>

                                                <div class="campo-formulario">

                                                    <label for="colonia-${usuario.idUsuario}">

                                                        Colonia

                                                    </label>

                                                    <input type="text"
                                                           id="colonia-${usuario.idUsuario}"
                                                           name="colonia"
                                                           maxlength="100"
                                                           value="${fn:escapeXml(usuario.colonia)}">

                                                </div>

                                                <div class="campo-formulario">

                                                    <label for="cp-${usuario.idUsuario}">

                                                        Código postal

                                                    </label>

                                                    <input type="text"
                                                           id="cp-${usuario.idUsuario}"
                                                           name="codigoPostal"
                                                           maxlength="5"
                                                           pattern="[0-9]{5}"
                                                           value="${fn:escapeXml(usuario.codigoPostal)}">

                                                </div>

                                                <div class="campo-formulario">

                                                    <label for="ciudad-${usuario.idUsuario}">

                                                        Ciudad

                                                    </label>

                                                    <input type="text"
                                                           id="ciudad-${usuario.idUsuario}"
                                                           name="ciudad"
                                                           maxlength="100"
                                                           value="${fn:escapeXml(usuario.ciudad)}">

                                                </div>

                                                <div class="campo-formulario">

                                                    <label for="referencias-${usuario.idUsuario}">

                                                        Referencias

                                                    </label>

                                                    <textarea id="referencias-${usuario.idUsuario}"
                                                              name="referencias"
                                                              maxlength="300"
                                                              rows="3"><c:out value="${usuario.referencias}"/></textarea>

                                                </div>

                                                <div class="campo-formulario">

                                                    <label>

                                                        Contraseña del administrador

                                                    </label>

                                                    <input type="password"
                                                           name="contrasenaAdministrador"
                                                           autocomplete="current-password"
                                                           required>

                                                </div>

                                            </div>

                                            <button type="submit"
                                                    class="btn btn-primario">

                                                Guardar información

                                            </button>

                                        </form>

                                    </details>

                                    <details>

                                        <summary>

                                            Cambiar rol y permisos

                                        </summary>

                                        <form method="POST"
                                              action="${pageContext.request.contextPath}/usuarios?accion=cambiarRol">

                                            <input type="hidden"
                                                   name="<%= CsrfFilter.TOKEN_SOLICITUD %>"
                                                   value="${fn:escapeXml(tokenFormulario)}">

                                            <input type="hidden"
                                                   name="idUsuario"
                                                   value="${usuario.idUsuario}">

                                            <div class="form-grid">

                                                <div class="campo-formulario">

                                                    <label for="rol-${usuario.idUsuario}">

                                                        Nuevo rol

                                                    </label>

                                                    <select id="rol-${usuario.idUsuario}"
                                                            name="idRol"
                                                            required>

                                                        <c:forEach var="rol"
                                                                   items="${roles}">

                                                            <option value="${rol.idRol}"
                                                                ${rol.idRol eq usuario.idRol ? 'selected' : ''}>

                                                                <c:out value="${rol.nombre}"/>

                                                            </option>

                                                        </c:forEach>

                                                    </select>

                                                </div>

                                                <div class="campo-formulario">

                                                    <label>

                                                        Contraseña del administrador

                                                    </label>

                                                    <input type="password"
                                                           name="contrasenaAdministrador"
                                                           autocomplete="current-password"
                                                           required>

                                                </div>

                                            </div>

                                            <div class="pedido-aviso">

                                                Cambiar el rol modifica
                                                los módulos y operaciones
                                                a los que tiene acceso
                                                esta cuenta.

                                            </div>

                                            <label>

                                                <input type="checkbox"
                                                       required>

                                                Confirmo el cambio de permisos.

                                            </label>

                                            <button type="submit"
                                                    class="btn btn-azul">

                                                Actualizar rol

                                            </button>

                                        </form>

                                    </details>

                                    <details>

                                        <summary>

                                            Restablecer contraseña

                                        </summary>

                                        <form method="POST"
                                              action="${pageContext.request.contextPath}/usuarios?accion=restablecerContrasena">

                                            <input type="hidden"
                                                   name="<%= CsrfFilter.TOKEN_SOLICITUD %>"
                                                   value="${fn:escapeXml(tokenFormulario)}">

                                            <input type="hidden"
                                                   name="idUsuario"
                                                   value="${usuario.idUsuario}">

                                            <div class="form-grid">

                                                <div class="campo-formulario">

                                                    <label>

                                                        Nueva contraseña

                                                    </label>

                                                    <input type="password"
                                                           name="contrasenaNueva"
                                                           minlength="8"
                                                           maxlength="72"
                                                           autocomplete="new-password"
                                                           required>

                                                </div>

                                                <div class="campo-formulario">

                                                    <label>

                                                        Confirmar contraseña

                                                    </label>

                                                    <input type="password"
                                                           name="confirmarContrasena"
                                                           minlength="8"
                                                           maxlength="72"
                                                           autocomplete="new-password"
                                                           required>

                                                </div>

                                                <div class="campo-formulario">

                                                    <label>

                                                        Contraseña del administrador

                                                    </label>

                                                    <input type="password"
                                                           name="contrasenaAdministrador"
                                                           autocomplete="current-password"
                                                           required>

                                                </div>

                                            </div>

                                            <div class="pedido-aviso">

                                                La contraseña anterior
                                                dejará de ser válida.

                                                Comunica la nueva contraseña
                                                mediante un medio seguro.

                                            </div>

                                            <label>

                                                <input type="checkbox"
                                                       required>

                                                Confirmo el restablecimiento.

                                            </label>

                                            <button type="submit"
                                                    class="btn btn-azul">

                                                Restablecer contraseña

                                            </button>

                                        </form>

                                    </details>

                                    <details>

                                        <summary>

                                            ${usuario.activo
                                                ? 'Desactivar cuenta'
                                                : 'Activar cuenta'}

                                        </summary>

                                        <form method="POST"
                                              action="${pageContext.request.contextPath}/usuarios?accion=${usuario.activo ? 'desactivar' : 'activar'}">

                                            <input type="hidden"
                                                   name="<%= CsrfFilter.TOKEN_SOLICITUD %>"
                                                   value="${fn:escapeXml(tokenFormulario)}">

                                            <input type="hidden"
                                                   name="idUsuario"
                                                   value="${usuario.idUsuario}">

                                            <div class="pedido-aviso">

                                                <c:choose>

                                                    <c:when test="${usuario.activo}">

                                                        La cuenta perderá
                                                        el acceso al sistema.

                                                        Sus pedidos, ventas
                                                        y demás registros
                                                        permanecerán almacenados.

                                                    </c:when>

                                                    <c:otherwise>

                                                        La cuenta podrá
                                                        iniciar sesión nuevamente
                                                        con sus permisos asignados.

                                                    </c:otherwise>

                                                </c:choose>

                                            </div>

                                            <div class="campo-formulario">

                                                <label>

                                                    Contraseña del administrador

                                                </label>

                                                <input type="password"
                                                       name="contrasenaAdministrador"
                                                       autocomplete="current-password"
                                                       required>

                                            </div>

                                            <label>

                                                <input type="checkbox"
                                                       required>

                                                Confirmo esta operación.

                                            </label>

                                            <button type="submit"
                                                    class="btn ${usuario.activo
                                                        ? 'btn-peligro'
                                                        : 'btn-verde'}">

                                                ${usuario.activo
                                                    ? 'Desactivar usuario'
                                                    : 'Activar usuario'}

                                            </button>

                                        </form>

                                    </details>

                                </section>

                            </c:if>

                        </c:forEach>

                        <section class="dashboard-panel">

                            <div class="panel-heading">

                                <h3>Roles del sistema</h3>

                            </div>

                            <div class="reportes-grid">

                                <article class="reporte-card">

                                    <div class="reporte-icono">

                                        🛡️

                                    </div>

                                    <h4>Administrador</h4>

                                    <p>

                                        Responsable de la administración
                                        general del negocio.

                                    </p>

                                    <ul>

                                        <li>Gestión de usuarios</li>

                                        <li>Administración de productos</li>

                                        <li>Control de inventarios</li>

                                        <li>Administración de pedidos</li>

                                        <li>Ventas y gastos</li>

                                        <li>Compras y proveedores</li>

                                        <li>Reportes financieros</li>

                                    </ul>

                                </article>

                                <article class="reporte-card">

                                    <div class="reporte-icono">

                                        👨‍🍳

                                    </div>

                                    <h4>Vendedor / Preparador</h4>

                                    <p>

                                        Responsable de las operaciones
                                        de atención y preparación.

                                    </p>

                                    <ul>

                                        <li>Consulta de pedidos</li>

                                        <li>Preparación de productos</li>

                                        <li>Actualización de estados</li>

                                        <li>Consulta de inventario</li>

                                        <li>Registro de salidas y mermas</li>

                                        <li>Registro de ventas y cobros</li>

                                    </ul>

                                </article>

                                <article class="reporte-card">

                                    <div class="reporte-icono">

                                        🛍️

                                    </div>

                                    <h4>Cliente</h4>

                                    <p>

                                        Usuario de la tienda en línea.

                                    </p>

                                    <ul>

                                        <li>Consulta del catálogo</li>

                                        <li>Personalización de productos</li>

                                        <li>Registro de pedidos</li>

                                        <li>Seguimiento de pedidos propios</li>

                                        <li>Consulta de historial personal</li>

                                        <li>Administración de su perfil</li>

                                    </ul>

                                </article>

                            </div>

                        </section>

                    </c:otherwise>

                </c:choose>

                <footer class="admin-footer">

                    Dulce Placer |
                    Sistema de Gestión de Pedidos y Ventas en Línea

                </footer>

            </div>

        </main>

    </div>

</body>

</html>