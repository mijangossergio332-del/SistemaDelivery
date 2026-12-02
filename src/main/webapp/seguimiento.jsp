<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="seguridad.SesionUtil"%>
<%@page import="seguridad.CsrfFilter"%>
<%@page import="dao.PedidoDAO"%>
<%@page import="modelo.Pedido"%>
<%@page import="modelo.DetallePedido"%>
<%@page import="modelo.DetallePedidoOpcion"%>
<%@page import="java.util.List"%>
<%@page import="java.util.ArrayList"%>
<%@page import="java.util.Map"%>
<%@page import="java.util.HashMap"%>
<%@page import="java.util.Locale"%>
<%@page import="java.time.format.DateTimeFormatter"%>
<%@taglib prefix="c" uri="jakarta.tags.core"%>
<%@taglib prefix="fn" uri="jakarta.tags.functions"%>
<%@taglib prefix="fmt" uri="jakarta.tags.fmt"%>

<%
    if (!SesionUtil.estaAutenticado(request)) {

        response.sendRedirect(
            request.getContextPath() +
            "/login?sesionRequerida=1"
        );

        return;

    }

    response.setHeader(
        "Cache-Control",
        "no-store, no-cache, must-revalidate"
    );

    response.setHeader(
        "Pragma",
        "no-cache"
    );

    boolean esAdministrador =
        SesionUtil.esAdministrador(request);

    boolean esPersonal =
        SesionUtil.esPersonal(request);

    boolean esCliente =
        SesionUtil.esCliente(request);

    int idUsuario =
        SesionUtil.obtenerIdUsuario(request);

    request.setAttribute(
        "esAdministrador",
        esAdministrador
    );

    request.setAttribute(
        "esPersonal",
        esPersonal
    );

    request.setAttribute(
        "esCliente",
        esCliente
    );

    request.setAttribute(
        "nombreUsuario",
        SesionUtil.obtenerNombreUsuario(request)
    );

    request.setAttribute(
        "tokenFormulario",
        CsrfFilter.obtenerOCrearToken(request)
    );

    String folio =
        request.getParameter("folio");

    folio = folio == null
        ? ""
        : folio.trim().toUpperCase(Locale.ROOT);

    Pedido pedidoEncontrado = null;

    List<Pedido> historial =
        new ArrayList<>();

    List<DetallePedido> detalles =
        new ArrayList<>();

    Map<Integer, List<DetallePedidoOpcion>>
        opcionesDetalles = new HashMap<>();

    String errorSeguimiento = null;

    String errorHistorial = null;

    String errorDetalles = null;

    String fechaPedidoFormateada = "";

    String fechaEntregaFormateada = "";

    int pasoActual = 0;

    boolean pedidoCancelado = false;

    boolean pedidoEntregado = false;

    boolean entregaDomicilio = false;

    DateTimeFormatter formatoFecha =
        DateTimeFormatter.ofPattern(
            "dd/MM/yyyy HH:mm",
            Locale.forLanguageTag("es-MX")
        );

    PedidoDAO pedidoDAO = new PedidoDAO();

    if (!folio.isEmpty()) {

        if (!folio.matches("[A-Z0-9-]{1,50}")) {

            errorSeguimiento =
                "Introduce un folio válido.";

        } else {

            try {

                if (esPersonal) {

                    pedidoEncontrado =
                        pedidoDAO.buscarPorFolio(folio);

                } else if (esCliente) {

                    pedidoEncontrado =
                        pedidoDAO.buscarPorFolioYCliente(
                            folio,
                            idUsuario
                        );

                }

                if (pedidoEncontrado == null) {

                    errorSeguimiento =
                        "No se encontró un pedido disponible con ese folio.";

                }

            } catch (Exception e) {

                application.log(
                    "Error consultando seguimiento",
                    e
                );

                errorSeguimiento =
                    "No fue posible consultar el pedido. Intenta nuevamente.";

            }

        }

    }

    if (pedidoEncontrado != null) {

        entregaDomicilio =
            "Domicilio".equalsIgnoreCase(
                pedidoEncontrado.getTipoEntrega()
            );

        String estadoPedido =
            pedidoEncontrado.getEstado();

        if (estadoPedido != null) {

            switch (estadoPedido) {

                case "Pendiente":
                    pasoActual = 1;
                    break;

                case "Confirmado":
                    pasoActual = 2;
                    break;

                case "En preparación":
                    pasoActual = 3;
                    break;

                case "Listo":
                    pasoActual = 4;
                    break;

                case "En camino":
                    pasoActual = 5;
                    break;

                case "Entregado":

                    pasoActual =
                        entregaDomicilio ? 6 : 5;

                    pedidoEntregado = true;

                    break;

                case "Cancelado":

                    pedidoCancelado = true;

                    break;

                default:

                    pasoActual = 0;

                    break;

            }

        }

        if (pedidoEncontrado.getFechaPedido() != null) {

            fechaPedidoFormateada =
                pedidoEncontrado
                    .getFechaPedido()
                    .format(formatoFecha);

        }

        if (pedidoEncontrado.getFechaEntrega() != null) {

            fechaEntregaFormateada =
                pedidoEncontrado
                    .getFechaEntrega()
                    .format(formatoFecha);

        }

        try {

            detalles =
                pedidoDAO.listarDetalles(
                    pedidoEncontrado.getIdPedido()
                );

            for (DetallePedido detalle : detalles) {

                List<DetallePedidoOpcion> opciones =
                    pedidoDAO.listarOpcionesDetalle(
                        detalle.getIdDetallePedido()
                    );

                opcionesDetalles.put(
                    detalle.getIdDetallePedido(),
                    opciones
                );

            }

        } catch (Exception e) {

            application.log(
                "Error consultando productos del pedido",
                e
            );

            errorDetalles =
                "No fue posible consultar todos los productos y complementos.";

        }

    }

    if (esCliente) {

        try {

            historial =
                pedidoDAO.listarPorCliente(idUsuario);

            historial.sort(
                (a, b) -> Integer.compare(
                    b.getIdPedido(),
                    a.getIdPedido()
                )
            );

        } catch (Exception e) {

            application.log(
                "Error consultando historial del cliente",
                e
            );

            errorHistorial =
                "No fue posible consultar tu historial de pedidos.";

        }

    }

    int pagina = 1;

    int registrosPorPagina = 10;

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

    int totalHistorial =
        historial.size();

    int totalPaginas = Math.max(
        1,
        (int) Math.ceil(
            totalHistorial /
            (double) registrosPorPagina
        )
    );

    pagina = Math.min(
        pagina,
        totalPaginas
    );

    int desde = Math.min(
        (pagina - 1) * registrosPorPagina,
        totalHistorial
    );

    int hasta = Math.min(
        desde + registrosPorPagina,
        totalHistorial
    );

    List<Pedido> historialPagina =
        new ArrayList<>(
            historial.subList(desde, hasta)
        );

    request.setAttribute("folioBuscado", folio);

    request.setAttribute(
        "pedidoEncontrado",
        pedidoEncontrado
    );

    request.setAttribute("detallesPedido", detalles);

    request.setAttribute(
        "opcionesDetalles",
        opcionesDetalles
    );

    request.setAttribute(
        "historialPedidos",
        historialPagina
    );

    request.setAttribute(
        "errorSeguimiento",
        errorSeguimiento
    );

    request.setAttribute(
        "errorHistorial",
        errorHistorial
    );

    request.setAttribute(
        "errorDetalles",
        errorDetalles
    );

    request.setAttribute(
        "fechaPedidoFormateada",
        fechaPedidoFormateada
    );

    request.setAttribute(
        "fechaEntregaFormateada",
        fechaEntregaFormateada
    );

    request.setAttribute("pasoActual", pasoActual);

    request.setAttribute(
        "pedidoCancelado",
        pedidoCancelado
    );

    request.setAttribute(
        "pedidoEntregado",
        pedidoEntregado
    );

    request.setAttribute(
        "entregaDomicilio",
        entregaDomicilio
    );

    request.setAttribute(
        "totalHistorial",
        totalHistorial
    );

    request.setAttribute("paginaActual", pagina);

    request.setAttribute(
        "totalPaginas",
        totalPaginas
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

    <title>Seguimiento de pedidos | Dulce Placer</title>

    <link rel="stylesheet"
          href="${pageContext.request.contextPath}/estilos.css?v=5">

</head>

<body class="seguimiento-page">

    <fmt:setLocale value="es_MX"/>

    <header class="seguimiento-header">

        <div class="seguimiento-header-content">

            <a class="seguimiento-logo"
               href="${pageContext.request.contextPath}/index.html">

                <span>🧁</span>

                <div>

                    <h1>Dulce Placer</h1>

                    <small>Momentos que saben mejor</small>

                </div>

            </a>

            <nav class="seguimiento-nav">

                <a href="${pageContext.request.contextPath}/index.html">

                    Inicio

                </a>

                <a class="activo"
                   href="${pageContext.request.contextPath}/seguimiento.jsp">

                    Mis pedidos

                </a>

                <c:if test="${esPersonal}">

                    <a href="${pageContext.request.contextPath}/pedidos?accion=administrar">

                        Administrar pedidos

                    </a>

                </c:if>

                <c:choose>

                    <c:when test="${esAdministrador}">

                        <a href="${pageContext.request.contextPath}/administrador.jsp">

                            Panel administrativo

                        </a>

                    </c:when>

                    <c:when test="${esPersonal}">

                        <a href="${pageContext.request.contextPath}/vendedor.jsp">

                            Panel de operaciones

                        </a>

                    </c:when>

                </c:choose>

                <form method="POST"
                      action="${pageContext.request.contextPath}/cerrar-sesion">

                    <input type="hidden"
                           name="_csrf"
                           value="${fn:escapeXml(tokenFormulario)}">

                    <button type="submit"
                            class="btn btn-secundario">

                        Cerrar sesión

                    </button>

                </form>

            </nav>

        </div>

    </header>

    <main class="seguimiento-main">

        <section class="seguimiento-hero">

            <div class="seguimiento-hero-icon">

                📦

            </div>

            <h2>Sigue tu pedido</h2>

            <p>

                Consulta el estado de preparación y entrega
                de tus productos favoritos.

            </p>

            <div class="seguimiento-usuario">

                Hola,

                <strong>

                    <c:out value="${nombreUsuario}"/>

                </strong>

            </div>

        </section>

        <section class="seguimiento-buscador">

            <h3>Consulta por folio</h3>

            <p>

                Introduce el folio que recibiste
                al registrar tu pedido.

            </p>

            <form method="GET"
                  action="${pageContext.request.contextPath}/seguimiento.jsp"
                  class="seguimiento-form">

                <div class="campo-formulario">

                    <label for="folio">

                        Folio del pedido

                    </label>

                    <input type="text"
                           id="folio"
                           name="folio"
                           value="${fn:escapeXml(folioBuscado)}"
                           maxlength="50"
                           pattern="[A-Za-z0-9-]{1,50}"
                           placeholder="DP-..."
                           autocomplete="off"
                           required>

                </div>

                <button type="submit"
                        class="btn btn-primario">

                    Buscar pedido

                </button>

            </form>

            <c:if test="${not empty errorSeguimiento}">

                <div class="alerta-error"
                     role="alert">

                    <c:out value="${errorSeguimiento}"/>

                </div>

            </c:if>

        </section>

        <c:if test="${not empty pedidoEncontrado}">

            <section class="seguimiento-resultado">

                <div class="seguimiento-pedido-header">

                    <div>

                        <small>Folio del pedido</small>

                        <h2>

                            <c:out value="${pedidoEncontrado.folio}"/>

                        </h2>

                        <p>

                            Registrado el

                            <c:out value="${fechaPedidoFormateada}"/>

                        </p>

                    </div>

                    <div class="seguimiento-estado">

                        <c:choose>

                            <c:when test="${pedidoCancelado}">

                                <span class="status-label status-agotado">

                                    Cancelado

                                </span>

                            </c:when>

                            <c:when test="${pedidoEntregado}">

                                <span class="status-label status-listo">

                                    Entregado

                                </span>

                            </c:when>

                            <c:otherwise>

                                <span class="status-label status-confirmado">

                                    <c:out value="${pedidoEncontrado.estado}"/>

                                </span>

                            </c:otherwise>

                        </c:choose>

                    </div>

                </div>

                <c:choose>

                    <c:when test="${pedidoCancelado}">

                        <div class="seguimiento-cancelado">

                            <div class="seguimiento-aviso-icon">

                                ✕

                            </div>

                            <h3>Pedido cancelado</h3>

                            <p>

                                Este pedido fue cancelado
                                y ya no continuará con su preparación.

                            </p>

                            <c:if test="${not empty pedidoEncontrado.motivoCancelacion}">

                                <p>

                                    <strong>Motivo:</strong>

                                    <c:out value="${pedidoEncontrado.motivoCancelacion}"/>

                                </p>

                            </c:if>

                        </div>

                    </c:when>

                    <c:otherwise>

                        <section class="seguimiento-progreso">

                            <h3>Estado de tu pedido</h3>

                            <div class="seguimiento-timeline">

                                <div class="timeline-step
                                     ${pasoActual gt 1 or pedidoEntregado ? 'completado' : ''}
                                     ${pasoActual eq 1 and not pedidoEntregado ? 'actual' : ''}">

                                    <div class="timeline-icon">

                                        📋

                                    </div>

                                    <div class="timeline-content">

                                        <h4>Pedido recibido</h4>

                                        <p>

                                            Tu pedido fue registrado
                                            en nuestro sistema.

                                        </p>

                                        <c:if test="${pasoActual eq 1}">

                                            <span class="timeline-label">

                                                Estado actual

                                            </span>

                                        </c:if>

                                    </div>

                                </div>

                                <div class="timeline-step
                                     ${pasoActual gt 2 or pedidoEntregado ? 'completado' : ''}
                                     ${pasoActual eq 2 and not pedidoEntregado ? 'actual' : ''}">

                                    <div class="timeline-icon">

                                        ✓

                                    </div>

                                    <div class="timeline-content">

                                        <h4>Pedido confirmado</h4>

                                        <p>

                                            Nuestro personal ha confirmado
                                            la solicitud.

                                        </p>

                                        <c:if test="${pasoActual eq 2}">

                                            <span class="timeline-label">

                                                Estado actual

                                            </span>

                                        </c:if>

                                    </div>

                                </div>

                                <div class="timeline-step
                                     ${pasoActual gt 3 or pedidoEntregado ? 'completado' : ''}
                                     ${pasoActual eq 3 and not pedidoEntregado ? 'actual' : ''}">

                                    <div class="timeline-icon">

                                        👨‍🍳

                                    </div>

                                    <div class="timeline-content">

                                        <h4>En preparación</h4>

                                        <p>

                                            Estamos preparando
                                            tus productos.

                                        </p>

                                        <c:if test="${pasoActual eq 3}">

                                            <span class="timeline-label">

                                                Estado actual

                                            </span>

                                        </c:if>

                                    </div>

                                </div>

                                <div class="timeline-step
                                     ${pasoActual gt 4 or pedidoEntregado ? 'completado' : ''}
                                     ${pasoActual eq 4 and not pedidoEntregado ? 'actual' : ''}">

                                    <div class="timeline-icon">

                                        🧁

                                    </div>

                                    <div class="timeline-content">

                                        <h4>Pedido listo</h4>

                                        <c:choose>

                                            <c:when test="${entregaDomicilio}">

                                                <p>

                                                    Tus productos están listos
                                                    para salir a domicilio.

                                                </p>

                                            </c:when>

                                            <c:otherwise>

                                                <p>

                                                    Tu pedido está listo
                                                    para recoger en tienda.

                                                </p>

                                            </c:otherwise>

                                        </c:choose>

                                        <c:if test="${pasoActual eq 4}">

                                            <span class="timeline-label">

                                                Estado actual

                                            </span>

                                        </c:if>

                                    </div>

                                </div>

                                <c:if test="${entregaDomicilio}">

                                    <div class="timeline-step
                                         ${pasoActual gt 5 or pedidoEntregado ? 'completado' : ''}
                                         ${pasoActual eq 5 and not pedidoEntregado ? 'actual' : ''}">

                                        <div class="timeline-icon">

                                            🚚

                                        </div>

                                        <div class="timeline-content">

                                            <h4>En camino</h4>

                                            <p>

                                                Tu pedido salió
                                                hacia el domicilio registrado.

                                            </p>

                                            <c:if test="${pasoActual eq 5 and not pedidoEntregado}">

                                                <span class="timeline-label">

                                                    Estado actual

                                                </span>

                                            </c:if>

                                        </div>

                                    </div>

                                </c:if>

                                <div class="timeline-step
                                     ${pedidoEntregado ? 'completado actual' : ''}">

                                    <div class="timeline-icon">

                                        🎉

                                    </div>

                                    <div class="timeline-content">

                                        <h4>Pedido entregado</h4>

                                        <p>

                                            Tu pedido ha sido entregado.

                                        </p>

                                        <c:if test="${pedidoEntregado}">

                                            <span class="timeline-label">

                                                Completado

                                            </span>

                                            <c:if test="${not empty fechaEntregaFormateada}">

                                                <small>

                                                    <c:out value="${fechaEntregaFormateada}"/>

                                                </small>

                                            </c:if>

                                        </c:if>

                                    </div>

                                </div>

                            </div>

                        </section>

                        <c:if test="${pedidoEntregado}">

                            <div class="alerta-exito">

                                ¡Gracias por elegir Dulce Placer!
                                Esperamos que hayas disfrutado tu pedido.

                            </div>

                        </c:if>

                    </c:otherwise>

                </c:choose>

                <div class="seguimiento-detalles-grid">

                    <section class="seguimiento-card">

                        <h3>Información de entrega</h3>

                        <div class="seguimiento-dato">

                            <span>Tipo de entrega</span>

                            <strong>

                                <c:choose>

                                    <c:when test="${entregaDomicilio}">

                                        A domicilio

                                    </c:when>

                                    <c:otherwise>

                                        Recoger en tienda

                                    </c:otherwise>

                                </c:choose>

                            </strong>

                        </div>

                        <div class="seguimiento-dato">

                            <span>Teléfono</span>

                            <strong>

                                <c:out value="${pedidoEncontrado.telefono}"/>

                            </strong>

                        </div>

                        <c:if test="${entregaDomicilio}">

                            <div class="seguimiento-dato">

                                <span>Dirección</span>

                                <strong>

                                    <c:out value="${pedidoEncontrado.direccionEntrega}"/>

                                </strong>

                            </div>

                            <div class="seguimiento-dato">

                                <span>Referencias</span>

                                <strong>

                                    <c:out value="${pedidoEncontrado.referencias}"
                                           default="Sin referencias"/>

                                </strong>

                            </div>

                        </c:if>

                        <c:if test="${not empty pedidoEncontrado.observaciones}">

                            <div class="seguimiento-dato">

                                <span>Observaciones</span>

                                <strong>

                                    <c:out value="${pedidoEncontrado.observaciones}"/>

                                </strong>

                            </div>

                        </c:if>

                    </section>

                    <section class="seguimiento-card">

                        <h3>Información de pago</h3>

                        <div class="seguimiento-dato">

                            <span>Método de pago</span>

                            <strong>

                                <c:out value="${pedidoEncontrado.metodoPago}"/>

                            </strong>

                        </div>

                        <div class="seguimiento-dato">

                            <span>Estado del pago</span>

                            <c:choose>

                                <c:when test="${pedidoEncontrado.estadoPago eq 'Pagado'}">

                                    <span class="status-label status-listo">

                                        Pagado

                                    </span>

                                </c:when>

                                <c:when test="${pedidoEncontrado.estadoPago eq 'Por verificar'}">

                                    <span class="status-label status-confirmado">

                                        Por verificar

                                    </span>

                                </c:when>

                                <c:otherwise>

                                    <span class="status-label status-pendiente">

                                        <c:out value="${pedidoEncontrado.estadoPago}"/>

                                    </span>

                                </c:otherwise>

                            </c:choose>

                        </div>

                        <div class="seguimiento-dato">

                            <span>Subtotal</span>

                            <strong>

                                <fmt:formatNumber
                                    value="${pedidoEncontrado.subtotal}"
                                    type="currency"
                                    currencyCode="MXN"/>

                            </strong>

                        </div>

                        <div class="seguimiento-dato">

                            <span>Costo de envío</span>

                            <strong>

                                <fmt:formatNumber
                                    value="${pedidoEncontrado.costoEnvio}"
                                    type="currency"
                                    currencyCode="MXN"/>

                            </strong>

                        </div>

                        <div class="seguimiento-total">

                            <span>Total del pedido</span>

                            <strong>

                                <fmt:formatNumber
                                    value="${pedidoEncontrado.total}"
                                    type="currency"
                                    currencyCode="MXN"/>

                            </strong>

                        </div>

                    </section>

                </div>

                <section class="seguimiento-card">

                    <h3>Productos solicitados</h3>

                    <c:if test="${not empty errorDetalles}">

                        <div class="alerta-error"
                             role="alert">

                            <c:out value="${errorDetalles}"/>

                        </div>

                    </c:if>

                    <c:choose>

                        <c:when test="${empty detallesPedido}">

                            <div class="empty-state">

                                No hay detalles disponibles
                                para mostrar.

                            </div>

                        </c:when>

                        <c:otherwise>

                            <div class="seguimiento-productos">

                                <c:forEach var="detalle"
                                           items="${detallesPedido}">

                                    <article class="seguimiento-producto">

                                        <div class="seguimiento-producto-icon">

                                            🧁

                                        </div>

                                        <div class="seguimiento-producto-info">

                                            <h4>

                                                Producto

                                                <c:out value="${detalle.idProducto}"/>

                                            </h4>

                                            <p>

                                                Cantidad:

                                                <c:out value="${detalle.cantidad}"/>

                                            </p>

                                            <p>

                                                Precio unitario:

                                                <fmt:formatNumber
                                                    value="${detalle.precioUnitario}"
                                                    type="currency"
                                                    currencyCode="MXN"/>

                                            </p>

                                            <c:if test="${not empty opcionesDetalles[detalle.idDetallePedido]}">

                                                <div class="seguimiento-complementos">

                                                    <strong>

                                                        Complementos seleccionados

                                                    </strong>

                                                    <ul>

                                                        <c:forEach var="opcion"
                                                                   items="${opcionesDetalles[detalle.idDetallePedido]}">

                                                            <li>

                                                                Opción

                                                                <c:out value="${opcion.idOpcion}"/>

                                                                ×

                                                                <c:out value="${opcion.cantidad}"/>

                                                                <span>

                                                                    <fmt:formatNumber
                                                                        value="${opcion.precioExtra}"
                                                                        type="currency"
                                                                        currencyCode="MXN"/>

                                                                </span>

                                                            </li>

                                                        </c:forEach>

                                                    </ul>

                                                </div>

                                            </c:if>

                                            <c:if test="${not empty detalle.observaciones}">

                                                <p>

                                                    <strong>

                                                        Indicaciones especiales:

                                                    </strong>

                                                    <c:out value="${detalle.observaciones}"/>

                                                </p>

                                            </c:if>

                                        </div>

                                        <div class="seguimiento-producto-precio">

                                            <fmt:formatNumber
                                                value="${detalle.precioUnitario * detalle.cantidad}"
                                                type="currency"
                                                currencyCode="MXN"/>

                                            <small>

                                                Importe base

                                            </small>

                                        </div>

                                    </article>

                                </c:forEach>

                            </div>

                        </c:otherwise>

                    </c:choose>

                </section>

                <div class="seguimiento-acciones">

                    <c:url var="urlActualizar"
                           value="/seguimiento.jsp">

                        <c:param name="folio"
                                 value="${pedidoEncontrado.folio}"/>

                    </c:url>

                    <a class="btn btn-primario"
                       href="${fn:escapeXml(urlActualizar)}">

                        ↻ Actualizar seguimiento

                    </a>

                    <a class="btn btn-secundario"
                       href="${pageContext.request.contextPath}/seguimiento.jsp">

                        Buscar otro pedido

                    </a>

                    <a class="btn btn-secundario"
                       href="${pageContext.request.contextPath}/index.html">

                        Volver al catálogo

                    </a>

                </div>

            </section>

        </c:if>

        <c:if test="${esCliente}">

            <section class="seguimiento-historial">

                <div class="section-heading">

                    <div>

                        <h3>Mi historial de pedidos</h3>

                        <p>

                            Consulta los pedidos que has realizado
                            en Dulce Placer.

                        </p>

                    </div>

                    <span class="historial-contador">

                        <c:out value="${totalHistorial}"/>

                        pedidos

                    </span>

                </div>

                <c:if test="${not empty errorHistorial}">

                    <div class="alerta-error"
                         role="alert">

                        <c:out value="${errorHistorial}"/>

                    </div>

                </c:if>

                <c:choose>

                    <c:when test="${empty historialPedidos and empty errorHistorial}">

                        <div class="empty-state">

                            <div class="empty-state-icon">

                                🛍️

                            </div>

                            <h3>Aún no tienes pedidos</h3>

                            <p>

                                Explora nuestro catálogo y realiza
                                tu primer pedido.

                            </p>

                            <a class="btn btn-primario"
                               href="${pageContext.request.contextPath}/index.html">

                                Explorar catálogo

                            </a>

                        </div>

                    </c:when>

                    <c:when test="${not empty historialPedidos}">

                        <div class="historial-grid">

                            <c:forEach var="pedido"
                                       items="${historialPedidos}">

                                <article class="historial-card">

                                    <div class="historial-card-header">

                                        <div>

                                            <small>Folio</small>

                                            <h4>

                                                <c:out value="${pedido.folio}"/>

                                            </h4>

                                        </div>

                                        <c:choose>

                                            <c:when test="${pedido.estado eq 'Cancelado'}">

                                                <span class="status-label status-agotado">

                                                    Cancelado

                                                </span>

                                            </c:when>

                                            <c:when test="${pedido.estado eq 'Entregado'
                                                            or pedido.estado eq 'Listo'}">

                                                <span class="status-label status-listo">

                                                    <c:out value="${pedido.estado}"/>

                                                </span>

                                            </c:when>

                                            <c:when test="${pedido.estado eq 'Pendiente'}">

                                                <span class="status-label status-pendiente">

                                                    Pendiente

                                                </span>

                                            </c:when>

                                            <c:otherwise>

                                                <span class="status-label status-confirmado">

                                                    <c:out value="${pedido.estado}"/>

                                                </span>

                                            </c:otherwise>

                                        </c:choose>

                                    </div>

                                    <div class="historial-card-body">

                                        <div class="seguimiento-dato">

                                            <span>Fecha</span>

                                            <strong>

                                                <c:out value="${fn:replace(pedido.fechaPedido, 'T', ' ')}"/>

                                            </strong>

                                        </div>

                                        <div class="seguimiento-dato">

                                            <span>Entrega</span>

                                            <strong>

                                                <c:out value="${pedido.tipoEntrega}"/>

                                            </strong>

                                        </div>

                                        <div class="seguimiento-dato">

                                            <span>Estado del pago</span>

                                            <strong>

                                                <c:out value="${pedido.estadoPago}"/>

                                            </strong>

                                        </div>

                                        <div class="seguimiento-total">

                                            <span>Total</span>

                                            <strong>

                                                <fmt:formatNumber
                                                    value="${pedido.total}"
                                                    type="currency"
                                                    currencyCode="MXN"/>

                                            </strong>

                                        </div>

                                    </div>

                                    <c:url var="urlPedido"
                                           value="/seguimiento.jsp">

                                        <c:param name="folio"
                                                 value="${pedido.folio}"/>

                                    </c:url>

                                    <a class="btn btn-primario"
                                       href="${fn:escapeXml(urlPedido)}">

                                        Ver seguimiento

                                    </a>

                                </article>

                            </c:forEach>

                        </div>

                        <div class="paginacion">

                            <c:if test="${paginaActual gt 1}">

                                <c:url var="urlAnterior"
                                       value="/seguimiento.jsp">

                                    <c:param name="pagina"
                                             value="${paginaActual - 1}"/>

                                    <c:param name="folio"
                                             value="${folioBuscado}"/>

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
                                       value="/seguimiento.jsp">

                                    <c:param name="pagina"
                                             value="${paginaActual + 1}"/>

                                    <c:param name="folio"
                                             value="${folioBuscado}"/>

                                </c:url>

                                <a class="btn btn-secundario"
                                   href="${fn:escapeXml(urlSiguiente)}">

                                    Siguiente

                                </a>

                            </c:if>

                        </div>

                    </c:when>

                </c:choose>

            </section>

        </c:if>

        <section class="seguimiento-ayuda">

            <div class="seguimiento-ayuda-icon">

                💬

            </div>

            <div>

                <h3>¿Necesitas ayuda con tu pedido?</h3>

                <p>

                    Comunícate con el personal de Dulce Placer
                    y proporciona el folio de tu pedido para
                    facilitar su identificación.

                </p>

            </div>

        </section>

    </main>

    <footer class="seguimiento-footer">

        <h3>Dulce Placer</h3>

        <p>Momentos que saben mejor.</p>

        <small>

            Sistema de Gestión de Pedidos y Ventas en Línea

        </small>

    </footer>

</body>

</html>