<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="seguridad.SesionUtil"%>
<%@page import="dao.PedidoDAO"%>
<%@page import="modelo.Pedido"%>
<%@page import="java.util.List"%>
<%@page import="java.util.ArrayList"%>
<%@page import="java.time.LocalDate"%>
<%@page import="java.time.format.DateTimeFormatter"%>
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
        SesionUtil.esAdministrador(request)
    );

    request.setAttribute(
        "tokenFormulario",
        session.getAttribute("tokenCsrf")
    );

    DateTimeFormatter formatoFecha =
        DateTimeFormatter.ofPattern(
            "EEEE, d 'de' MMMM 'de' yyyy",
            Locale.forLanguageTag("es-MX")
        );

    request.setAttribute(
        "fechaActual",
        LocalDate.now().format(formatoFecha)
    );

    List<Pedido> pedidosActivos = new ArrayList<>();

    Integer pendientes = null;
    Integer confirmados = null;
    Integer preparacion = null;
    Integer listos = null;
    Integer enCamino = null;
    Integer pedidosHoy = null;

    try {
        PedidoDAO pedidoDAO = new PedidoDAO();

        pedidosActivos = pedidoDAO.listarActivos();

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

        pedidosHoy =
            pedidoDAO.contarPedidosHoy();

    } catch (Exception e) {
        application.log(
            "Error consultando panel del vendedor",
            e
        );

        request.setAttribute(
            "errorPanel",
            "No fue posible consultar toda la información de los pedidos."
        );
    }

    request.setAttribute("pedidosActivos", pedidosActivos);
    request.setAttribute("pendientes", pendientes);
    request.setAttribute("confirmados", confirmados);
    request.setAttribute("preparacion", preparacion);
    request.setAttribute("listos", listos);
    request.setAttribute("enCamino", enCamino);
    request.setAttribute("pedidosHoy", pedidosHoy);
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

    <title>Panel del vendedor | Dulce Placer</title>

    <link rel="stylesheet"
          href="${pageContext.request.contextPath}/estilos.css?v=5">

    <style>

        * {
            box-sizing: border-box;
        }

        body.vendedor-page {
            margin: 0;
            background: #faf7f5;
            color: #49302b;
            font-family: Arial, sans-serif;
        }

        .vendedor-layout {
            display: grid;
            grid-template-columns: 240px minmax(0, 1fr);
            min-height: 100vh;
        }

        .vendedor-sidebar {
            position: sticky;
            top: 0;
            height: 100vh;
            overflow-y: auto;
            background: #49302b;
            color: white;
            padding: 25px 16px;
            display: flex;
            flex-direction: column;
        }

        .vendedor-brand {
            text-align: center;
            padding: 15px 0 25px;
            border-bottom: 1px solid #70534c;
        }

        .vendedor-brand span {
            font-size: 42px;
        }

        .vendedor-brand h1 {
            color: white;
            font-size: 23px;
            margin: 12px 0 6px;
        }

        .vendedor-brand p {
            color: #e4c9c1;
            font-size: 12px;
            margin: 0;
        }

        .vendedor-menu {
            display: flex;
            flex-direction: column;
            gap: 6px;
            margin-top: 25px;
        }

        .menu-label {
            color: #d8b9b1;
            font-size: 10px;
            text-transform: uppercase;
            letter-spacing: 1px;
            margin: 18px 10px 6px;
        }

        .vendedor-menu a {
            display: flex;
            align-items: center;
            gap: 10px;
            color: #fff7f4;
            text-decoration: none;
            padding: 13px;
            border-radius: 8px;
            font-size: 13px;
        }

        .vendedor-menu a:hover {
            background: #64443d;
        }

        .vendedor-menu a.activo {
            background: #d94f70;
        }

        .sidebar-bottom {
            margin-top: auto;
            padding-top: 25px;
        }

        .usuario-sidebar {
            border-top: 1px solid #70534c;
            padding: 16px 8px;
        }

        .usuario-sidebar strong {
            display: block;
            color: white;
            font-size: 13px;
            overflow-wrap: anywhere;
        }

        .usuario-sidebar small {
            color: #e4c9c1;
            font-size: 11px;
        }

        .btn-salir {
            width: 100%;
            background: transparent;
            border: 1px solid #9d7770;
            border-radius: 8px;
            color: white;
            padding: 12px;
            cursor: pointer;
        }

        .btn-salir:hover {
            background: #d94f70;
            border-color: #d94f70;
        }

        .vendedor-main {
            min-width: 0;
        }

        .vendedor-header {
            background: white;
            border-bottom: 1px solid #eee3df;
            padding: 22px 28px;
            display: flex;
            justify-content: space-between;
            align-items: center;
            gap: 15px;
        }

        .vendedor-header h2 {
            font-size: 22px;
            margin: 0 0 6px;
            color: #49302b;
        }

        .vendedor-header p {
            margin: 0;
            color: #927c75;
            font-size: 12px;
            text-transform: capitalize;
        }

        .rol-etiqueta {
            padding: 9px 15px;
            background: #fce1e8;
            color: #b93659;
            border-radius: 20px;
            font-size: 12px;
            font-weight: bold;
        }

        .vendedor-content {
            padding: 28px;
        }

        .bienvenida {
            background: linear-gradient(
                120deg,
                #d94f70,
                #b93659
            );
            color: white;
            border-radius: 16px;
            padding: 28px;
            display: flex;
            justify-content: space-between;
            align-items: center;
            gap: 20px;
            margin-bottom: 24px;
        }

        .bienvenida h2 {
            color: white;
            margin: 0 0 10px;
            font-size: 25px;
        }

        .bienvenida p {
            color: #fff0f4;
            font-size: 13px;
            line-height: 1.7;
            margin: 0;
        }

        .bienvenida-icono {
            font-size: 65px;
        }

        .resumen-grid {
            display: grid;
            grid-template-columns: repeat(6, minmax(0, 1fr));
            gap: 12px;
            margin-bottom: 25px;
        }

        .resumen-card {
            background: white;
            border: 1px solid #eee3df;
            border-radius: 12px;
            padding: 17px;
        }

        .resumen-icono {
            display: flex;
            justify-content: center;
            align-items: center;
            width: 40px;
            height: 40px;
            background: #fce1e8;
            border-radius: 10px;
            font-size: 20px;
            margin-bottom: 12px;
        }

        .resumen-card p {
            font-size: 11px;
            color: #927c75;
            margin: 0 0 8px;
        }

        .resumen-card strong {
            font-size: 27px;
            color: #49302b;
        }

        .section-header {
            display: flex;
            align-items: center;
            justify-content: space-between;
            gap: 15px;
            flex-wrap: wrap;
            margin: 25px 0 16px;
        }

        .section-header h3 {
            margin: 0;
            font-size: 19px;
        }

        .btn {
            display: inline-flex;
            justify-content: center;
            align-items: center;
            gap: 7px;
            border: none;
            border-radius: 8px;
            padding: 11px 15px;
            font-size: 12px;
            font-weight: bold;
            text-decoration: none;
            cursor: pointer;
            font-family: inherit;
        }

        .btn-primario {
            background: #d94f70;
            color: white;
        }

        .btn-primario:hover {
            background: #b93659;
        }

        .btn-secundario {
            background: white;
            color: #49302b;
            border: 1px solid #e7d8d3;
        }

        .btn-secundario:hover {
            color: #d94f70;
            border-color: #d94f70;
        }

        .btn-verde {
            background: #278252;
            color: white;
        }

        .btn-azul {
            background: #3269a5;
            color: white;
        }

        .btn-peligro {
            background: #ffe3e3;
            color: #a82f39;
        }

        .btn:disabled {
            opacity: 0.5;
            cursor: not-allowed;
        }

        .filtros-pedidos {
            display: flex;
            align-items: center;
            flex-wrap: wrap;
            gap: 12px;
            background: white;
            border: 1px solid #eee3df;
            border-radius: 12px;
            padding: 15px;
            margin-bottom: 20px;
        }

        .campo-busqueda {
            flex: 1;
            min-width: 200px;
        }

        .campo-busqueda input,
        .filtros-pedidos select,
        .campo-formulario input,
        .campo-formulario select,
        .campo-formulario textarea {
            width: 100%;
            border: 1px solid #e7d8d3;
            border-radius: 8px;
            padding: 12px;
            background: white;
            color: #49302b;
            font-size: 13px;
            font-family: inherit;
        }

        .filtros-pedidos select {
            width: auto;
            min-width: 160px;
        }

        .campo-busqueda input:focus,
        .campo-formulario textarea:focus,
        .campo-formulario select:focus {
            outline: 2px solid #f5c4d0;
            border-color: #d94f70;
        }

        .pedidos-grid {
            display: grid;
            grid-template-columns: repeat(2, minmax(0, 1fr));
            gap: 18px;
        }

        .pedido-card {
            background: white;
            border: 1px solid #eee3df;
            border-radius: 14px;
            padding: 20px;
            min-width: 0;
            box-shadow: 0 4px 15px rgba(73, 48, 43, 0.035);
        }

        .pedido-card[hidden] {
            display: none;
        }

        .pedido-header {
            display: flex;
            justify-content: space-between;
            align-items: flex-start;
            flex-wrap: wrap;
            gap: 12px;
            padding-bottom: 15px;
            border-bottom: 1px solid #f0e6e2;
        }

        .pedido-header h4 {
            font-size: 16px;
            margin: 0 0 6px;
            overflow-wrap: anywhere;
        }

        .pedido-header small {
            color: #927c75;
            font-size: 11px;
        }

        .estado {
            display: inline-block;
            border-radius: 20px;
            padding: 7px 11px;
            font-size: 11px;
            font-weight: bold;
            background: #eee9e7;
            color: #6c514b;
        }

        .estado-pendiente {
            background: #fff0d4;
            color: #996a18;
        }

        .estado-confirmado {
            background: #e2efff;
            color: #3269a5;
        }

        .estado-preparacion {
            background: #fce1e8;
            color: #b93659;
        }

        .estado-listo {
            background: #e1f4e9;
            color: #278252;
        }

        .estado-camino {
            background: #eee4ff;
            color: #7551a9;
        }

        .pedido-informacion {
            display: grid;
            grid-template-columns: 1fr 1fr;
            gap: 14px;
            padding: 18px 0;
        }

        .dato-pedido small {
            display: block;
            font-size: 11px;
            color: #927c75;
            margin-bottom: 5px;
        }

        .dato-pedido strong {
            font-size: 13px;
            overflow-wrap: anywhere;
        }

        .pedido-total {
            background: #fff5f7;
            border-radius: 9px;
            padding: 15px;
            display: flex;
            justify-content: space-between;
            align-items: center;
            margin-bottom: 15px;
        }

        .pedido-total span {
            font-size: 12px;
            color: #805c55;
        }

        .pedido-total strong {
            font-size: 21px;
            color: #b93659;
        }

        .pedido-acciones {
            display: flex;
            flex-wrap: wrap;
            gap: 8px;
        }

        .pedido-acciones form {
            margin: 0;
        }

        .pedido-aviso {
            margin-top: 15px;
            padding: 12px;
            background: #fff4e2;
            color: #8d621e;
            border-radius: 8px;
            font-size: 12px;
            line-height: 1.6;
        }

        .panel-vacio {
            background: white;
            border: 1px dashed #e7d8d3;
            border-radius: 12px;
            padding: 40px 20px;
            text-align: center;
            color: #927c75;
            font-size: 13px;
        }

        .panel-vacio[hidden] {
            display: none;
        }

        .panel-vacio span {
            display: block;
            font-size: 40px;
            margin-bottom: 15px;
        }

        .alerta-error {
            background: #ffe3e3;
            color: #a82f39;
            border: 1px solid #f1b9bd;
            border-radius: 9px;
            padding: 15px;
            font-size: 13px;
            margin-bottom: 20px;
        }

        .alerta-exito {
            background: #e1f4e9;
            color: #278252;
            border: 1px solid #b6dfc7;
            border-radius: 9px;
            padding: 15px;
            font-size: 13px;
            margin-bottom: 20px;
        }

        .accesos-grid {
            display: grid;
            grid-template-columns: repeat(4, minmax(0, 1fr));
            gap: 15px;
        }

        .acceso-card {
            background: white;
            border: 1px solid #eee3df;
            border-radius: 12px;
            padding: 20px;
            text-decoration: none;
            color: #49302b;
            display: flex;
            flex-direction: column;
            gap: 10px;
        }

        .acceso-card:hover {
            border-color: #d94f70;
        }

        .acceso-card span {
            font-size: 28px;
        }

        .acceso-card strong {
            font-size: 14px;
        }

        .acceso-card small {
            font-size: 11px;
            color: #927c75;
            line-height: 1.6;
        }

        dialog {
            border: none;
            border-radius: 16px;
            padding: 0;
            width: min(650px, 92vw);
            max-height: 85vh;
            overflow-y: auto;
            color: #49302b;
            box-shadow: 0 20px 70px rgba(0, 0, 0, 0.2);
        }

        dialog::backdrop {
            background: rgba(49, 28, 24, 0.55);
        }

        .modal-header {
            display: flex;
            justify-content: space-between;
            align-items: center;
            gap: 12px;
            padding: 20px;
            border-bottom: 1px solid #eee3df;
        }

        .modal-header h3 {
            margin: 0;
            font-size: 18px;
        }

        .modal-cerrar {
            border: none;
            background: #fce1e8;
            color: #b93659;
            width: 35px;
            height: 35px;
            border-radius: 50%;
            font-size: 20px;
            cursor: pointer;
        }

        .modal-body {
            padding: 22px;
        }

        .modal-footer {
            display: flex;
            justify-content: flex-end;
            gap: 10px;
            flex-wrap: wrap;
            padding: 18px 22px;
            border-top: 1px solid #eee3df;
        }

        .campo-formulario {
            margin-bottom: 18px;
        }

        .campo-formulario label {
            display: block;
            margin-bottom: 8px;
            font-size: 13px;
            font-weight: bold;
        }

        .campo-formulario textarea {
            min-height: 100px;
            resize: vertical;
        }

        .detalle-fila {
            display: flex;
            justify-content: space-between;
            gap: 15px;
            padding: 12px 0;
            border-bottom: 1px solid #eee3df;
            font-size: 13px;
        }

        .detalle-fila span {
            color: #927c75;
        }

        .detalle-fila strong {
            text-align: right;
            overflow-wrap: anywhere;
        }

        .detalle-producto {
            border: 1px solid #eee3df;
            border-radius: 9px;
            padding: 15px;
            margin: 12px 0;
        }

        .detalle-producto h4 {
            margin: 0 0 10px;
            font-size: 14px;
        }

        .detalle-producto p {
            margin: 6px 0;
            font-size: 12px;
            line-height: 1.6;
        }

        .vendedor-footer {
            margin-top: 30px;
            border-top: 1px solid #eee3df;
            padding: 20px;
            text-align: center;
            font-size: 11px;
            color: #927c75;
        }

        [hidden] {
            display: none !important;
        }

        @media (max-width: 1250px) {

            .resumen-grid {
                grid-template-columns: repeat(3, minmax(0, 1fr));
            }

            .accesos-grid {
                grid-template-columns: repeat(2, minmax(0, 1fr));
            }

        }

        @media (max-width: 950px) {

            .pedidos-grid {
                grid-template-columns: 1fr;
            }

        }

        @media (max-width: 760px) {

            .vendedor-layout {
                grid-template-columns: 1fr;
            }

            .vendedor-sidebar {
                position: relative;
                height: auto;
            }

            .vendedor-menu {
                display: grid;
                grid-template-columns: repeat(2, minmax(0, 1fr));
            }

            .menu-label {
                grid-column: 1 / -1;
            }

            .vendedor-content {
                padding: 18px;
            }

            .vendedor-header {
                padding: 18px;
            }

            .bienvenida-icono {
                display: none;
            }

            .resumen-grid {
                grid-template-columns: repeat(2, minmax(0, 1fr));
            }

        }

        @media (max-width: 420px) {

            .accesos-grid {
                grid-template-columns: 1fr;
            }

            .rol-etiqueta {
                display: none;
            }

            .pedido-informacion {
                grid-template-columns: 1fr;
            }

            .filtros-pedidos select {
                width: 100%;
            }

        }

    </style>

</head>

<body class="vendedor-page"
      data-contexto="${pageContext.request.contextPath}">

    <fmt:setLocale value="es_MX"/>

    <div class="vendedor-layout">

        <aside class="vendedor-sidebar">

            <div class="vendedor-brand">

                <span>🧁</span>

                <h1>Dulce Placer</h1>

                <p>Panel de operaciones</p>

            </div>

            <nav class="vendedor-menu">

                <div class="menu-label">
                    General
                </div>

                <a class="activo"
                   href="${pageContext.request.contextPath}/vendedor.jsp">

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

                <a href="${pageContext.request.contextPath}/inventario?accion=administrar">

                    📦 Inventario

                </a>

                <a href="${pageContext.request.contextPath}/ventas?accion=administrar">

                    💵 Ventas

                </a>

                <div class="menu-label">
                    Sistema
                </div>

                <a href="${pageContext.request.contextPath}/index.html">

                    🌐 Ver tienda

                </a>

                <c:if test="${esAdministrador}">

                    <a href="${pageContext.request.contextPath}/administrador.jsp">

                        ⚙ Panel administrativo

                    </a>

                </c:if>

            </nav>

            <div class="sidebar-bottom">

                <div class="usuario-sidebar">

                    <strong>

                        <c:out value="${nombrePersonal}"/>

                    </strong>

                    <small>

                        <c:choose>

                            <c:when test="${esAdministrador}">
                                Administrador
                            </c:when>

                            <c:otherwise>
                                Vendedor / Preparador
                            </c:otherwise>

                        </c:choose>

                    </small>

                </div>

                <form method="POST"
                      action="${pageContext.request.contextPath}/cerrar-sesion">

                    <input type="hidden"
                           name="_csrf"
                           value="${fn:escapeXml(tokenFormulario)}">

                    <button type="submit"
                            class="btn-salir">

                        Cerrar sesión

                    </button>

                </form>

            </div>

        </aside>

        <main class="vendedor-main">

            <header class="vendedor-header">

                <div>

                    <h2>Panel de operaciones</h2>

                    <p>

                        <c:out value="${fechaActual}"/>

                    </p>

                </div>

                <span class="rol-etiqueta">

                    <c:choose>

                        <c:when test="${esAdministrador}">
                            Administrador
                        </c:when>

                        <c:otherwise>
                            Vendedor / Preparador
                        </c:otherwise>

                    </c:choose>

                </span>

            </header>

            <div class="vendedor-content">

                <section class="bienvenida">

                    <div>

                        <h2>

                            ¡Bienvenido,
                            <c:out value="${nombrePersonal}"/>!

                        </h2>

                        <p>

                            Administra los pedidos, organiza la preparación
                            de productos y registra las operaciones
                            de Dulce Placer.

                        </p>

                    </div>

                    <div class="bienvenida-icono"
                         aria-hidden="true">

                        👨‍🍳

                    </div>

                </section>

                <c:if test="${not empty errorPanel}">

                    <div class="alerta-error"
                         role="alert">

                        <c:out value="${errorPanel}"/>

                    </div>

                </c:if>

                <div id="mensajeOperacion"
                     role="status"
                     aria-live="polite"
                     hidden>

                </div>

                <section class="resumen-grid">

                    <article class="resumen-card">

                        <div class="resumen-icono">📋</div>

                        <p>Pedidos de hoy</p>

                        <strong>

                            <c:out value="${pedidosHoy}"
                                   default="—"/>

                        </strong>

                    </article>

                    <article class="resumen-card">

                        <div class="resumen-icono">⏳</div>

                        <p>Pendientes</p>

                        <strong>

                            <c:out value="${pendientes}"
                                   default="—"/>

                        </strong>

                    </article>

                    <article class="resumen-card">

                        <div class="resumen-icono">📝</div>

                        <p>Confirmados</p>

                        <strong>

                            <c:out value="${confirmados}"
                                   default="—"/>

                        </strong>

                    </article>

                    <article class="resumen-card">

                        <div class="resumen-icono">👨‍🍳</div>

                        <p>En preparación</p>

                        <strong>

                            <c:out value="${preparacion}"
                                   default="—"/>

                        </strong>

                    </article>

                    <article class="resumen-card">

                        <div class="resumen-icono">✓</div>

                        <p>Listos</p>

                        <strong>

                            <c:out value="${listos}"
                                   default="—"/>

                        </strong>

                    </article>

                    <article class="resumen-card">

                        <div class="resumen-icono">🚚</div>

                        <p>En camino</p>

                        <strong>

                            <c:out value="${enCamino}"
                                   default="—"/>

                        </strong>

                    </article>

                </section>

                <div class="section-header">

                    <h3>Pedidos activos</h3>

                    <a class="btn btn-secundario"
                       href="${pageContext.request.contextPath}/vendedor.jsp">

                        ↻ Actualizar pedidos

                    </a>

                </div>

                <div class="filtros-pedidos">

                    <div class="campo-busqueda">

                        <input type="search"
                               id="buscarPedido"
                               aria-label="Buscar pedido"
                               placeholder="Buscar por folio o teléfono...">

                    </div>

                    <select id="filtroEstado"
                            aria-label="Filtrar por estado">

                        <option value="">
                            Todos los estados
                        </option>

                        <option value="Pendiente">
                            Pendientes
                        </option>

                        <option value="Confirmado">
                            Confirmados
                        </option>

                        <option value="En preparación">
                            En preparación
                        </option>

                        <option value="Listo">
                            Listos
                        </option>

                        <option value="En camino">
                            En camino
                        </option>

                    </select>

                    <select id="filtroEntrega"
                            aria-label="Filtrar por entrega">

                        <option value="">
                            Todas las entregas
                        </option>

                        <option value="Recoger">
                            Recoger en tienda
                        </option>

                        <option value="Domicilio">
                            A domicilio
                        </option>

                    </select>

                    <button type="button"
                            id="btnLimpiarFiltros"
                            class="btn btn-secundario">

                        Limpiar

                    </button>

                </div>

                <c:if test="${empty pedidosActivos}">

                    <div class="panel-vacio">

                        <span>📋</span>

                        <c:choose>

                            <c:when test="${not empty errorPanel}">

                                No fue posible obtener los pedidos.

                            </c:when>

                            <c:otherwise>

                                No hay pedidos activos en este momento.

                            </c:otherwise>

                        </c:choose>

                    </div>

                </c:if>

                <div id="sinResultados"
                     class="panel-vacio"
                     hidden>

                    No se encontraron pedidos con los filtros seleccionados.

                </div>

                <section class="pedidos-grid"
                         id="contenedorPedidos">

                    <c:forEach var="pedido"
                               items="${pedidosActivos}">

                        <article class="pedido-card"
                                 data-id="${pedido.idPedido}"
                                 data-folio="${fn:escapeXml(pedido.folio)}"
                                 data-estado="${fn:escapeXml(pedido.estado)}"
                                 data-entrega="${fn:escapeXml(pedido.tipoEntrega)}"
                                 data-telefono="${fn:escapeXml(pedido.telefono)}">

                            <div class="pedido-header">

                                <div>

                                    <h4>

                                        <c:out value="${pedido.folio}"/>

                                    </h4>

                                    <small>

                                        <c:out value="${pedido.fechaPedido}"/>

                                    </small>

                                </div>

                                <c:choose>

                                    <c:when test="${pedido.estado eq 'Pendiente'}">

                                        <span class="estado estado-pendiente">
                                            Pendiente
                                        </span>

                                    </c:when>

                                    <c:when test="${pedido.estado eq 'Confirmado'}">

                                        <span class="estado estado-confirmado">
                                            Confirmado
                                        </span>

                                    </c:when>

                                    <c:when test="${pedido.estado eq 'En preparación'}">

                                        <span class="estado estado-preparacion">
                                            En preparación
                                        </span>

                                    </c:when>

                                    <c:when test="${pedido.estado eq 'Listo'}">

                                        <span class="estado estado-listo">
                                            Listo
                                        </span>

                                    </c:when>

                                    <c:when test="${pedido.estado eq 'En camino'}">

                                        <span class="estado estado-camino">
                                            En camino
                                        </span>

                                    </c:when>

                                    <c:otherwise>

                                        <span class="estado">

                                            <c:out value="${pedido.estado}"/>

                                        </span>

                                    </c:otherwise>

                                </c:choose>

                            </div>

                            <div class="pedido-informacion">

                                <div class="dato-pedido">

                                    <small>Tipo de entrega</small>

                                    <strong>

                                        <c:out value="${pedido.tipoEntrega}"/>

                                    </strong>

                                </div>

                                <div class="dato-pedido">

                                    <small>Teléfono</small>

                                    <strong>

                                        <c:out value="${pedido.telefono}"/>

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

                                </c:if>

                            </div>

                            <div class="pedido-total">

                                <span>Total del pedido</span>

                                <strong>

                                    <fmt:formatNumber
                                        value="${pedido.total}"
                                        type="currency"
                                        currencyCode="MXN"/>

                                </strong>

                            </div>

                            <div class="pedido-acciones">

                                <button type="button"
                                        class="btn btn-secundario"
                                        data-accion="detalle"
                                        data-id="${pedido.idPedido}">

                                    Ver detalle

                                </button>

                                <c:choose>

                                    <c:when test="${pedido.estado eq 'Pendiente'}">

                                        <button type="button"
                                                class="btn btn-azul"
                                                data-accion="confirmar"
                                                data-id="${pedido.idPedido}">

                                            Confirmar pedido

                                        </button>

                                    </c:when>

                                    <c:when test="${pedido.estado eq 'Confirmado'}">

                                        <button type="button"
                                                class="btn btn-primario"
                                                data-accion="preparar"
                                                data-id="${pedido.idPedido}">

                                            Iniciar preparación

                                        </button>

                                    </c:when>

                                    <c:when test="${pedido.estado eq 'En preparación'}">

                                        <button type="button"
                                                class="btn btn-verde"
                                                data-accion="listo"
                                                data-id="${pedido.idPedido}">

                                            Marcar como listo

                                        </button>

                                    </c:when>

                                    <c:when test="${pedido.estado eq 'Listo'
                                                    and pedido.tipoEntrega eq 'Domicilio'}">

                                        <button type="button"
                                                class="btn btn-azul"
                                                data-accion="enCamino"
                                                data-id="${pedido.idPedido}">

                                            Enviar a domicilio

                                        </button>

                                    </c:when>

                                </c:choose>

                                <c:if test="${pedido.estadoPago eq 'Pendiente'
                                              or pedido.estadoPago eq 'Por verificar'}">

                                    <button type="button"
                                            class="btn btn-secundario"
                                            data-accion="pago"
                                            data-id="${pedido.idPedido}"
                                            data-pago="${fn:escapeXml(pedido.estadoPago)}">

                                        Actualizar pago

                                    </button>

                                </c:if>

                                <c:if test="${(pedido.estado eq 'Pendiente'
                                              or pedido.estado eq 'Confirmado')
                                              and pedido.estadoPago eq 'Pendiente'}">

                                    <button type="button"
                                            class="btn btn-peligro"
                                            data-accion="cancelar"
                                            data-id="${pedido.idPedido}">

                                        Cancelar

                                    </button>

                                </c:if>

                            </div>

                            <c:if test="${pedido.estado eq 'En camino'
                                          or (pedido.estado eq 'Listo'
                                          and pedido.tipoEntrega eq 'Recoger')}">

                                <div class="pedido-aviso">

                                    El cierre definitivo de la entrega
                                    requiere completar la integración
                                    con el módulo de ventas.

                                </div>

                            </c:if>

                        </article>

                    </c:forEach>

                </section>

                <div class="section-header">

                    <h3>Accesos rápidos</h3>

                </div>

                <section class="accesos-grid">

                    <a class="acceso-card"
                       href="${pageContext.request.contextPath}/pedidos?accion=administrar">

                        <span>📋</span>

                        <strong>Gestionar pedidos</strong>

                        <small>

                            Consulta los pedidos y su historial.

                        </small>

                    </a>

                    <a class="acceso-card"
                       href="${pageContext.request.contextPath}/inventario?accion=administrar">

                        <span>📦</span>

                        <strong>Consultar inventario</strong>

                        <small>

                            Verifica las existencias de materia prima.

                        </small>

                    </a>

                    <a class="acceso-card"
                       href="${pageContext.request.contextPath}/ventas?accion=administrar">

                        <span>💵</span>

                        <strong>Módulo de ventas</strong>

                        <small>

                            Consulta y registra operaciones de venta.

                        </small>

                    </a>

                    <a class="acceso-card"
                       href="${pageContext.request.contextPath}/index.html">

                        <span>🧁</span>

                        <strong>Catálogo de productos</strong>

                        <small>

                            Consulta los productos disponibles.

                        </small>

                    </a>

                </section>

                <footer class="vendedor-footer">

                    Dulce Placer |
                    Sistema de Gestión de Pedidos y Ventas en Línea

                </footer>

            </div>

        </main>

    </div>

    <dialog id="modalDetalle">

        <div class="modal-header">

            <h3>Detalle del pedido</h3>

            <button type="button"
                    class="modal-cerrar"
                    data-cerrar="modalDetalle"
                    aria-label="Cerrar">

                ×

            </button>

        </div>

        <div class="modal-body"
             id="contenidoDetalle">

        </div>

        <div class="modal-footer">

            <button type="button"
                    class="btn btn-secundario"
                    data-cerrar="modalDetalle">

                Cerrar

            </button>

        </div>

    </dialog>

    <dialog id="modalPago">

        <form id="formPago">

            <div class="modal-header">

                <h3>Actualizar estado del pago</h3>

                <button type="button"
                        class="modal-cerrar"
                        data-cerrar="modalPago"
                        aria-label="Cerrar">

                    ×

                </button>

            </div>

            <div class="modal-body">

                <input type="hidden"
                       id="idPedidoPago">

                <div class="campo-formulario">

                    <label for="estadoPago">

                        Nuevo estado del pago

                    </label>

                    <select id="estadoPago"
                            required>

                        <option value="">
                            Selecciona una opción
                        </option>

                        <option value="Por verificar">
                            Por verificar
                        </option>

                        <option value="Pagado">
                            Pagado
                        </option>

                    </select>

                </div>

                <div class="pedido-aviso">

                    Marca el pedido como pagado únicamente después
                    de verificar que el importe fue recibido.

                </div>

                <div id="errorPago"
                     class="alerta-error"
                     role="alert"
                     hidden>

                </div>

            </div>

            <div class="modal-footer">

                <button type="button"
                        class="btn btn-secundario"
                        data-cerrar="modalPago">

                    Regresar

                </button>

                <button type="submit"
                        class="btn btn-primario">

                    Guardar pago

                </button>

            </div>

        </form>

    </dialog>

    <dialog id="modalCancelar">

        <form id="formCancelar">

            <div class="modal-header">

                <h3>Cancelar pedido</h3>

                <button type="button"
                        class="modal-cerrar"
                        data-cerrar="modalCancelar"
                        aria-label="Cerrar">

                    ×

                </button>

            </div>

            <div class="modal-body">

                <input type="hidden"
                       id="idPedidoCancelar">

                <div class="campo-formulario">

                    <label for="motivoCancelacion">

                        Motivo de cancelación

                    </label>

                    <textarea id="motivoCancelacion"
                              maxlength="500"
                              required
                              placeholder="Escribe el motivo de la cancelación..."></textarea>

                </div>

                <div class="pedido-aviso">

                    Esta operación solamente está permitida
                    para pedidos pendientes o confirmados
                    que todavía no han sido pagados.

                </div>

                <div id="errorCancelar"
                     class="alerta-error"
                     role="alert"
                     hidden>

                </div>

            </div>

            <div class="modal-footer">

                <button type="button"
                        class="btn btn-secundario"
                        data-cerrar="modalCancelar">

                    Regresar

                </button>

                <button type="submit"
                        class="btn btn-peligro">

                    Confirmar cancelación

                </button>

            </div>

        </form>

    </dialog>

    <script>

        "use strict";

        const contexto = document.body.dataset.contexto;

        const moneda = new Intl.NumberFormat("es-MX", {
            style: "currency",
            currency: "MXN"
        });

        const $ = id => document.getElementById(id);

        let tokenCsrf = document.querySelector(
            'meta[name="csrf-token"]'
        ).content;

        let operacionActiva = false;

        document.addEventListener(
            "DOMContentLoaded",
            configurarEventos
        );

        function configurarEventos() {

            $("buscarPedido").addEventListener(
                "input",
                filtrarPedidos
            );

            $("filtroEstado").addEventListener(
                "change",
                filtrarPedidos
            );

            $("filtroEntrega").addEventListener(
                "change",
                filtrarPedidos
            );

            $("btnLimpiarFiltros").addEventListener(
                "click",
                limpiarFiltros
            );

            document.querySelectorAll(
                "[data-accion]"
            ).forEach(boton => {

                boton.addEventListener("click", () => {

                    ejecutarAccion(
                        boton.dataset.accion,
                        Number(boton.dataset.id),
                        boton.dataset.pago || ""
                    );

                });

            });

            document.querySelectorAll(
                "[data-cerrar]"
            ).forEach(boton => {

                boton.addEventListener("click", () => {

                    if (!operacionActiva) {
                        $(boton.dataset.cerrar).close();
                    }

                });

            });

            document.querySelectorAll(
                "dialog"
            ).forEach(modal => {

                modal.addEventListener("cancel", evento => {

                    if (operacionActiva) {
                        evento.preventDefault();
                    }

                });

            });

            $("formPago").addEventListener(
                "submit",
                actualizarPago
            );

            $("formCancelar").addEventListener(
                "submit",
                cancelarPedido
            );

        }

        function normalizarTexto(texto) {

            return String(texto || "")
                .normalize("NFD")
                .replace(/[\u0300-\u036f]/g, "")
                .toLowerCase()
                .trim();

        }

        function filtrarPedidos() {

            const busqueda = normalizarTexto(
                $("buscarPedido").value
            );

            const estado = $("filtroEstado").value;

            const entrega = $("filtroEntrega").value;

            const tarjetas = document.querySelectorAll(
                ".pedido-card"
            );

            let visibles = 0;

            tarjetas.forEach(tarjeta => {

                const texto = normalizarTexto(
                    tarjeta.dataset.folio + " " +
                    tarjeta.dataset.telefono
                );

                const coincideBusqueda =
                    texto.includes(busqueda);

                const coincideEstado =
                    !estado ||
                    tarjeta.dataset.estado === estado;

                const coincideEntrega =
                    !entrega ||
                    tarjeta.dataset.entrega === entrega;

                const mostrar =
                    coincideBusqueda &&
                    coincideEstado &&
                    coincideEntrega;

                tarjeta.hidden = !mostrar;

                if (mostrar) {
                    visibles++;
                }

            });

            $("sinResultados").hidden =
                visibles > 0 || tarjetas.length === 0;

        }

        function limpiarFiltros() {

            $("buscarPedido").value = "";
            $("filtroEstado").value = "";
            $("filtroEntrega").value = "";

            filtrarPedidos();

        }

        async function solicitar(
            ruta,
            metodo = "GET",
            parametros = null
        ) {

            const encabezados = new Headers();

            encabezados.set(
                "Accept",
                "application/json"
            );

            const configuracion = {
                method: metodo,
                headers: encabezados,
                credentials: "same-origin",
                cache: "no-store"
            };

            if (metodo === "POST") {

                if (!tokenCsrf) {

                    throw new Error(
                        "No se encontró el token de seguridad. Actualiza la página."
                    );

                }

                encabezados.set(
                    "Content-Type",
                    "application/x-www-form-urlencoded;charset=UTF-8"
                );

                encabezados.set(
                    "X-CSRF-Token",
                    tokenCsrf
                );

                const datos = new URLSearchParams(
                    parametros || {}
                );

                datos.set("_csrf", tokenCsrf);

                configuracion.body = datos;

            }

            const respuesta = await fetch(
                contexto + ruta,
                configuracion
            );

            const nuevoToken = respuesta.headers.get(
                "X-CSRF-Token"
            );

            if (nuevoToken) {

                tokenCsrf = nuevoToken;

                document.querySelectorAll(
                    'input[name="_csrf"]'
                ).forEach(campo => {

                    campo.value = nuevoToken;

                });

            }

            if (respuesta.redirected) {

                const destino = new URL(respuesta.url);

                if (/\/login(?:\.jsp)?$/.test(destino.pathname)) {

                    window.location.href = contexto + "/login";

                    throw new Error("La sesión ha expirado.");

                }

            }

            if (respuesta.status === 401) {

                window.location.href = contexto + "/login";

                throw new Error("La sesión ha expirado.");

            }

            const tipo = respuesta.headers.get(
                "Content-Type"
            ) || "";

            let datos = null;

            if (tipo.includes("application/json")) {

                datos = await respuesta.json();

            }

            if (!respuesta.ok) {

                const mensajes = {
                    400: "Los datos enviados no son válidos.",
                    403: "No tienes permiso o la solicitud de seguridad expiró.",
                    404: "No se encontró el pedido.",
                    409: "El estado del pedido no permite realizar esta operación.",
                    429: "Demasiadas solicitudes.",
                    500: "Ocurrió un error en el servidor.",
                    503: "El servicio no está disponible."
                };

                throw new Error(
                    datos?.mensaje ||
                    datos?.error ||
                    mensajes[respuesta.status] ||
                    "No fue posible completar la operación."
                );

            }

            if (datos === null) {

                throw new Error(
                    "Respuesta inesperada del servidor. Actualiza y verifica el estado del pedido."
                );

            }

            if (datos.exito === false) {

                throw new Error(
                    datos.mensaje ||
                    "No fue posible completar la operación."
                );

            }

            return datos;

        }

        async function ejecutarAccion(
            accion,
            idPedido,
            estadoPago
        ) {

            if (
                !Number.isInteger(idPedido) ||
                idPedido <= 0 ||
                operacionActiva
            ) {
                return;
            }

            switch (accion) {

                case "detalle":

                    await consultarDetalle(idPedido);
                    break;

                case "confirmar":

                    await cambiarEstado(
                        idPedido,
                        "Confirmado",
                        "¿Deseas confirmar este pedido?"
                    );

                    break;

                case "preparar":

                    await iniciarPreparacion(idPedido);
                    break;

                case "listo":

                    await cambiarEstado(
                        idPedido,
                        "Listo",
                        "¿El pedido está completamente preparado?"
                    );

                    break;

                case "enCamino":

                    await cambiarEstado(
                        idPedido,
                        "En camino",
                        "¿Confirmas que el pedido salió a domicilio?"
                    );

                    break;

                case "pago":

                    abrirModalPago(
                        idPedido,
                        estadoPago
                    );

                    break;

                case "cancelar":

                    abrirModalCancelar(idPedido);
                    break;

            }

        }

        function bloquearOperaciones(bloquear) {

            operacionActiva = bloquear;

            document.querySelectorAll(
                "[data-accion], dialog button"
            ).forEach(boton => {

                boton.disabled = bloquear;

            });

        }

        function mostrarMensaje(
            mensaje,
            tipo = "exito"
        ) {

            const elemento = $("mensajeOperacion");

            elemento.textContent = mensaje;

            elemento.className =
                tipo === "error"
                    ? "alerta-error"
                    : "alerta-exito";

            elemento.hidden = false;

            elemento.scrollIntoView({
                behavior: "smooth",
                block: "center"
            });

        }

        function guardarMensaje(mensaje) {

            try {

                sessionStorage.setItem(
                    "mensajeVendedor",
                    mensaje
                );

            } catch {

                mostrarMensaje(mensaje);

            }

        }

        function recuperarMensaje() {

            try {

                const mensaje = sessionStorage.getItem(
                    "mensajeVendedor"
                );

                if (mensaje) {

                    sessionStorage.removeItem(
                        "mensajeVendedor"
                    );

                    mostrarMensaje(mensaje);

                }

            } catch {

                return;

            }

        }

        document.addEventListener(
            "DOMContentLoaded",
            recuperarMensaje
        );

        async function cambiarEstado(
            idPedido,
            estado,
            confirmacion
        ) {

            if (!window.confirm(confirmacion)) {
                return;
            }

            bloquearOperaciones(true);

            try {

                const respuesta = await solicitar(
                    "/pedidos?accion=cambiarEstado",
                    "POST",
                    {
                        idPedido,
                        estado
                    }
                );

                guardarMensaje(
                    respuesta.mensaje ||
                    "Estado del pedido actualizado correctamente."
                );

                window.location.reload();

            } catch (error) {

                mostrarMensaje(
                    error.message,
                    "error"
                );

            } finally {

                bloquearOperaciones(false);

            }

        }

        async function iniciarPreparacion(idPedido) {

            const confirmado = window.confirm(
                "Al iniciar la preparación se descontarán los ingredientes del inventario. ¿Deseas continuar?"
            );

            if (!confirmado) {
                return;
            }

            bloquearOperaciones(true);

            try {

                const respuesta = await solicitar(
                    "/inventario?accion=iniciarPreparacion",
                    "POST",
                    {
                        idPedido
                    }
                );

                guardarMensaje(
                    respuesta.mensaje ||
                    "Preparación iniciada correctamente."
                );

                window.location.reload();

            } catch (error) {

                mostrarMensaje(
                    error.message,
                    "error"
                );

            } finally {

                bloquearOperaciones(false);

            }

        }

        async function consultarDetalle(idPedido) {

            const contenedor = $("contenidoDetalle");

            contenedor.textContent =
                "Consultando información del pedido...";

            if (!$("modalDetalle").open) {

                $("modalDetalle").showModal();

            }

            try {

                const respuesta = await solicitar(
                    "/pedidos?accion=detalle&idPedido=" +
                    encodeURIComponent(idPedido)
                );

                const datos =
                    respuesta.datos ||
                    respuesta.data ||
                    respuesta;

                const pedido =
                    datos.pedido || datos;

                const detalles =
                    datos.detalles ||
                    datos.productos ||
                    pedido.detalles ||
                    [];

                renderizarDetalle(
                    pedido,
                    detalles
                );

            } catch (error) {

                contenedor.textContent = error.message;

            }

        }

        function agregarFilaDetalle(
            contenedor,
            etiqueta,
            valor
        ) {

            const fila = document.createElement("div");

            fila.className = "detalle-fila";

            const titulo = document.createElement("span");

            titulo.textContent = etiqueta;

            const contenido = document.createElement("strong");

            contenido.textContent =
                valor === null ||
                valor === undefined ||
                valor === ""
                    ? "No registrado"
                    : String(valor);

            fila.append(
                titulo,
                contenido
            );

            contenedor.appendChild(fila);

        }

        function formatearMoneda(valor) {

            if (
                valor === null ||
                valor === undefined ||
                valor === "" ||
                !Number.isFinite(Number(valor))
            ) {

                return "No disponible";

            }

            return moneda.format(Number(valor));

        }

        function renderizarDetalle(
            pedido,
            detalles
        ) {

            const contenedor = $("contenidoDetalle");

            contenedor.replaceChildren();

            agregarFilaDetalle(
                contenedor,
                "Folio",
                pedido.folio
            );

            agregarFilaDetalle(
                contenedor,
                "Cliente",
                pedido.nombreCliente ||
                pedido.cliente?.nombre ||
                pedido.idCliente
            );

            agregarFilaDetalle(
                contenedor,
                "Teléfono",
                pedido.telefono
            );

            agregarFilaDetalle(
                contenedor,
                "Estado",
                pedido.estado
            );

            agregarFilaDetalle(
                contenedor,
                "Tipo de entrega",
                pedido.tipoEntrega
            );

            agregarFilaDetalle(
                contenedor,
                "Método de pago",
                pedido.metodoPago
            );

            agregarFilaDetalle(
                contenedor,
                "Estado del pago",
                pedido.estadoPago
            );

            if (pedido.tipoEntrega === "Domicilio") {

                agregarFilaDetalle(
                    contenedor,
                    "Dirección",
                    pedido.direccionEntrega ||
                    pedido.direccion
                );

                agregarFilaDetalle(
                    contenedor,
                    "Referencias",
                    pedido.referencias
                );

            }

            const titulo = document.createElement("h3");

            titulo.textContent = "Productos solicitados";

            contenedor.appendChild(titulo);

            if (
                !Array.isArray(detalles) ||
                detalles.length === 0
            ) {

                const aviso = document.createElement("p");

                aviso.textContent =
                    "No se recibieron los detalles de los productos.";

                contenedor.appendChild(aviso);

            } else {

                detalles.forEach(detalle => {

                    contenedor.appendChild(
                        crearDetalleProducto(detalle)
                    );

                });

            }

            if (pedido.observaciones) {

                agregarFilaDetalle(
                    contenedor,
                    "Observaciones generales",
                    pedido.observaciones
                );

            }

            agregarFilaDetalle(
                contenedor,
                "Subtotal",
                formatearMoneda(pedido.subtotal)
            );

            agregarFilaDetalle(
                contenedor,
                "Costo de envío",
                formatearMoneda(pedido.costoEnvio)
            );

            agregarFilaDetalle(
                contenedor,
                "Total",
                formatearMoneda(pedido.total)
            );

        }

        function crearDetalleProducto(detalle) {

            const articulo = document.createElement("article");

            articulo.className = "detalle-producto";

            const nombre = document.createElement("h4");

            nombre.textContent =
                detalle.nombre ||
                detalle.nombreProducto ||
                detalle.producto?.nombre ||
                "Producto " + detalle.idProducto;

            const cantidad = document.createElement("p");

            cantidad.textContent =
                "Cantidad: " + detalle.cantidad;

            const precio = document.createElement("p");

            precio.textContent =
                "Precio unitario: " +
                formatearMoneda(detalle.precioUnitario);

            articulo.append(
                nombre,
                cantidad,
                precio
            );

            const opciones =
                detalle.opciones ||
                detalle.complementos ||
                [];

            if (
                Array.isArray(opciones) &&
                opciones.length > 0
            ) {

                const titulo = document.createElement("strong");

                titulo.textContent = "Complementos:";

                articulo.appendChild(titulo);

                const lista = document.createElement("ul");

                opciones.forEach(opcion => {

                    const elemento = document.createElement("li");

                    elemento.textContent =
                        (opcion.nombre ||
                        opcion.nombreOpcion ||
                        opcion.opcion?.nombre ||
                        "Opción " + opcion.idOpcion) +
                        " × " +
                        (opcion.cantidad || 1);

                    lista.appendChild(elemento);

                });

                articulo.appendChild(lista);

            }

            if (detalle.observaciones) {

                const observaciones =
                    document.createElement("p");

                observaciones.textContent =
                    "Observaciones: " +
                    detalle.observaciones;

                articulo.appendChild(observaciones);

            }

            const importe = document.createElement("p");

            importe.textContent =
                "Importe: " +
                formatearMoneda(detalle.importe);

            articulo.appendChild(importe);

            return articulo;

        }

        function abrirModalPago(
            idPedido,
            estadoPago
        ) {

            $("formPago").reset();

            $("idPedidoPago").value = idPedido;

            $("errorPago").hidden = true;

            const opcionVerificar = $("estadoPago")
                .querySelector(
                    'option[value="Por verificar"]'
                );

            opcionVerificar.disabled =
                estadoPago === "Por verificar";

            if (!$("modalPago").open) {

                $("modalPago").showModal();

            }

        }

        async function actualizarPago(evento) {

            evento.preventDefault();

            if (operacionActiva) {
                return;
            }

            $("errorPago").hidden = true;

            const idPedido = Number(
                $("idPedidoPago").value
            );

            const estadoPago = $("estadoPago").value;

            if (
                !Number.isInteger(idPedido) ||
                idPedido <= 0 ||
                !["Por verificar", "Pagado"].includes(estadoPago)
            ) {

                mostrarErrorModal(
                    "errorPago",
                    "Selecciona un estado de pago válido."
                );

                return;

            }

            if (
                estadoPago === "Pagado" &&
                !window.confirm(
                    "¿Confirmas que el pago fue recibido y verificado?"
                )
            ) {

                return;

            }

            bloquearOperaciones(true);

            try {

                const respuesta = await solicitar(
                    "/pedidos?accion=actualizarPago",
                    "POST",
                    {
                        idPedido,
                        estadoPago
                    }
                );

                $("modalPago").close();

                guardarMensaje(
                    respuesta.mensaje ||
                    "Estado del pago actualizado correctamente."
                );

                window.location.reload();

            } catch (error) {

                mostrarErrorModal(
                    "errorPago",
                    error.message
                );

            } finally {

                bloquearOperaciones(false);

            }

        }

        function abrirModalCancelar(idPedido) {

            $("formCancelar").reset();

            $("idPedidoCancelar").value = idPedido;

            $("errorCancelar").hidden = true;

            if (!$("modalCancelar").open) {

                $("modalCancelar").showModal();

            }

        }

        async function cancelarPedido(evento) {

            evento.preventDefault();

            if (operacionActiva) {
                return;
            }

            $("errorCancelar").hidden = true;

            const idPedido = Number(
                $("idPedidoCancelar").value
            );

            const motivo = $("motivoCancelacion")
                .value.trim();

            if (
                !Number.isInteger(idPedido) ||
                idPedido <= 0 ||
                motivo.length === 0 ||
                motivo.length > 500
            ) {

                mostrarErrorModal(
                    "errorCancelar",
                    "Introduce un motivo de cancelación válido."
                );

                return;

            }

            if (!window.confirm(
                "¿Confirmas la cancelación definitiva del pedido?"
            )) {

                return;

            }

            bloquearOperaciones(true);

            try {

                const respuesta = await solicitar(
                    "/pedidos?accion=cancelar",
                    "POST",
                    {
                        idPedido,
                        motivo
                    }
                );

                $("modalCancelar").close();

                guardarMensaje(
                    respuesta.mensaje ||
                    "Pedido cancelado correctamente."
                );

                window.location.reload();

            } catch (error) {

                mostrarErrorModal(
                    "errorCancelar",
                    error.message
                );

            } finally {

                bloquearOperaciones(false);

            }

        }

        function mostrarErrorModal(id, mensaje) {

            const elemento = $(id);

            elemento.textContent = mensaje;

            elemento.hidden = false;

        }

    </script>

</body>

</html>