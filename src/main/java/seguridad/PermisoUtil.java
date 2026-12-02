package seguridad;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class PermisoUtil {

    public static final String ADMINISTRADOR = "ADMINISTRADOR";
    public static final String VENDEDOR = "VENDEDOR";
    public static final String CLIENTE = "CLIENTE";

    public static final String PANEL_ADMINISTRADOR = "PANEL_ADMINISTRADOR";
    public static final String PANEL_VENDEDOR = "PANEL_VENDEDOR";

    public static final String CONSULTAR_CATALOGO = "CONSULTAR_CATALOGO";
    public static final String ADMINISTRAR_PRODUCTOS = "ADMINISTRAR_PRODUCTOS";

    public static final String REGISTRAR_PEDIDOS = "REGISTRAR_PEDIDOS";
    public static final String CONSULTAR_PEDIDOS = "CONSULTAR_PEDIDOS";
    public static final String CONSULTAR_PEDIDOS_PROPIOS = "CONSULTAR_PEDIDOS_PROPIOS";
    public static final String ADMINISTRAR_PEDIDOS = "ADMINISTRAR_PEDIDOS";
    public static final String CAMBIAR_ESTADO_PEDIDOS = "CAMBIAR_ESTADO_PEDIDOS";
    public static final String CANCELAR_PEDIDOS = "CANCELAR_PEDIDOS";
    public static final String ASIGNAR_VENDEDOR = "ASIGNAR_VENDEDOR";
    public static final String ACTUALIZAR_PAGO_PEDIDOS = "ACTUALIZAR_PAGO_PEDIDOS";

    public static final String CONSULTAR_INVENTARIO = "CONSULTAR_INVENTARIO";
    public static final String ADMINISTRAR_INVENTARIO = "ADMINISTRAR_INVENTARIO";
    public static final String REGISTRAR_ENTRADAS = "REGISTRAR_ENTRADAS";
    public static final String REGISTRAR_SALIDAS = "REGISTRAR_SALIDAS";
    public static final String REGISTRAR_MERMAS = "REGISTRAR_MERMAS";
    public static final String REGISTRAR_AJUSTES = "REGISTRAR_AJUSTES";
    public static final String INICIAR_PREPARACION = "INICIAR_PREPARACION";

    public static final String CONSULTAR_VENTAS = "CONSULTAR_VENTAS";
    public static final String REGISTRAR_VENTAS = "REGISTRAR_VENTAS";
    public static final String REGISTRAR_PAGOS_VENTAS = "REGISTRAR_PAGOS_VENTAS";
    public static final String CANCELAR_VENTAS = "CANCELAR_VENTAS";
    public static final String APLICAR_DESCUENTOS = "APLICAR_DESCUENTOS";
    public static final String APLICAR_IMPUESTOS = "APLICAR_IMPUESTOS";

    public static final String CONSULTAR_GASTOS = "CONSULTAR_GASTOS";
    public static final String ADMINISTRAR_GASTOS = "ADMINISTRAR_GASTOS";

    public static final String CONSULTAR_COMPRAS = "CONSULTAR_COMPRAS";
    public static final String ADMINISTRAR_COMPRAS = "ADMINISTRAR_COMPRAS";
    public static final String RECIBIR_COMPRAS = "RECIBIR_COMPRAS";

    public static final String CONSULTAR_PROVEEDORES = "CONSULTAR_PROVEEDORES";
    public static final String ADMINISTRAR_PROVEEDORES = "ADMINISTRAR_PROVEEDORES";

    public static final String CONSULTAR_USUARIOS = "CONSULTAR_USUARIOS";
    public static final String ADMINISTRAR_USUARIOS = "ADMINISTRAR_USUARIOS";
    public static final String ADMINISTRAR_ROLES = "ADMINISTRAR_ROLES";
    public static final String RESTABLECER_CONTRASENAS = "RESTABLECER_CONTRASENAS";

    public static final String CONSULTAR_REPORTES = "CONSULTAR_REPORTES";
    public static final String CONSULTAR_FINANZAS = "CONSULTAR_FINANZAS";
    public static final String EXPORTAR_PDF = "EXPORTAR_PDF";
    public static final String EXPORTAR_EXCEL = "EXPORTAR_EXCEL";

    public static final String CONSULTAR_PERFIL = "CONSULTAR_PERFIL";
    public static final String ACTUALIZAR_PERFIL = "ACTUALIZAR_PERFIL";
    public static final String CAMBIAR_CONTRASENA = "CAMBIAR_CONTRASENA";

    private static final Set<String> PERMISOS_ADMINISTRADOR =
            Set.of(
                    PANEL_ADMINISTRADOR,
                    PANEL_VENDEDOR,
                    CONSULTAR_CATALOGO,
                    ADMINISTRAR_PRODUCTOS,
                    REGISTRAR_PEDIDOS,
                    CONSULTAR_PEDIDOS,
                    CONSULTAR_PEDIDOS_PROPIOS,
                    ADMINISTRAR_PEDIDOS,
                    CAMBIAR_ESTADO_PEDIDOS,
                    CANCELAR_PEDIDOS,
                    ASIGNAR_VENDEDOR,
                    ACTUALIZAR_PAGO_PEDIDOS,
                    CONSULTAR_INVENTARIO,
                    ADMINISTRAR_INVENTARIO,
                    REGISTRAR_ENTRADAS,
                    REGISTRAR_SALIDAS,
                    REGISTRAR_MERMAS,
                    REGISTRAR_AJUSTES,
                    INICIAR_PREPARACION,
                    CONSULTAR_VENTAS,
                    REGISTRAR_VENTAS,
                    REGISTRAR_PAGOS_VENTAS,
                    CANCELAR_VENTAS,
                    APLICAR_DESCUENTOS,
                    APLICAR_IMPUESTOS,
                    CONSULTAR_GASTOS,
                    ADMINISTRAR_GASTOS,
                    CONSULTAR_COMPRAS,
                    ADMINISTRAR_COMPRAS,
                    RECIBIR_COMPRAS,
                    CONSULTAR_PROVEEDORES,
                    ADMINISTRAR_PROVEEDORES,
                    CONSULTAR_USUARIOS,
                    ADMINISTRAR_USUARIOS,
                    ADMINISTRAR_ROLES,
                    RESTABLECER_CONTRASENAS,
                    CONSULTAR_REPORTES,
                    CONSULTAR_FINANZAS,
                    EXPORTAR_PDF,
                    EXPORTAR_EXCEL,
                    CONSULTAR_PERFIL,
                    ACTUALIZAR_PERFIL,
                    CAMBIAR_CONTRASENA
            );

    private static final Set<String> PERMISOS_VENDEDOR =
            Set.of(
                    PANEL_VENDEDOR,
                    CONSULTAR_CATALOGO,
                    REGISTRAR_PEDIDOS,
                    CONSULTAR_PEDIDOS,
                    ADMINISTRAR_PEDIDOS,
                    CAMBIAR_ESTADO_PEDIDOS,
                    CANCELAR_PEDIDOS,
                    ACTUALIZAR_PAGO_PEDIDOS,
                    CONSULTAR_INVENTARIO,
                    REGISTRAR_SALIDAS,
                    REGISTRAR_MERMAS,
                    INICIAR_PREPARACION,
                    CONSULTAR_VENTAS,
                    REGISTRAR_VENTAS,
                    REGISTRAR_PAGOS_VENTAS,
                    CONSULTAR_PERFIL,
                    ACTUALIZAR_PERFIL,
                    CAMBIAR_CONTRASENA
            );

    private static final Set<String> PERMISOS_CLIENTE =
            Set.of(
                    CONSULTAR_CATALOGO,
                    REGISTRAR_PEDIDOS,
                    CONSULTAR_PEDIDOS_PROPIOS,
                    CONSULTAR_PERFIL,
                    ACTUALIZAR_PERFIL,
                    CAMBIAR_CONTRASENA
            );

    private static final Map<String, Set<String>> PERMISOS_POR_ROL =
            Map.of(
                    ADMINISTRADOR, PERMISOS_ADMINISTRADOR,
                    VENDEDOR, PERMISOS_VENDEDOR,
                    CLIENTE, PERMISOS_CLIENTE
            );

    private static final Map<String, String> PERMISOS_POR_MODULO =
            Map.ofEntries(
                    Map.entry("administrador", PANEL_ADMINISTRADOR),
                    Map.entry("vendedor", PANEL_VENDEDOR),
                    Map.entry("productos", ADMINISTRAR_PRODUCTOS),
                    Map.entry("catalogo", CONSULTAR_CATALOGO),
                    Map.entry("pedidos", CONSULTAR_PEDIDOS),
                    Map.entry("seguimiento", CONSULTAR_PEDIDOS_PROPIOS),
                    Map.entry("inventario", CONSULTAR_INVENTARIO),
                    Map.entry("ventas", CONSULTAR_VENTAS),
                    Map.entry("gastos", CONSULTAR_GASTOS),
                    Map.entry("compras", CONSULTAR_COMPRAS),
                    Map.entry("proveedores", CONSULTAR_PROVEEDORES),
                    Map.entry("usuarios", ADMINISTRAR_USUARIOS),
                    Map.entry("reportes", CONSULTAR_REPORTES),
                    Map.entry("perfil", CONSULTAR_PERFIL)
            );

    private static final Set<String> RUTAS_PUBLICAS =
            Set.of(
                    "/",
                    "/index.html",
                    "/login",
                    "/login.jsp",
                    "/registro",
                    "/registro.jsp",
                    "/estilos.css",
                    "/menu.js",
                    "/favicon.ico"
            );

    private static final Set<String> PREFIJOS_RECURSOS_PUBLICOS =
            Set.of(
                    "/css/",
                    "/js/",
                    "/img/",
                    "/imagenes/",
                    "/fonts/",
                    "/assets/"
            );

    private PermisoUtil() {
    }

    public static Set<String> obtenerPermisos(String rol) {

        return PERMISOS_POR_ROL.getOrDefault(
                normalizarRol(rol),
                Set.of());
    }

    public static Set<String> obtenerPermisos(
            HttpServletRequest request) {

        if (!SesionUtil.estaAutenticado(request)) {

            return Set.of();
        }

        return obtenerPermisos(
                SesionUtil.obtenerRol(request));
    }

    public static boolean rolValido(String rol) {

        return PERMISOS_POR_ROL.containsKey(
                normalizarRol(rol));
    }

    public static boolean tienePermiso(
            String rol,
            String permiso) {

        if (permiso == null ||
                permiso.isBlank()) {

            return false;
        }

        return obtenerPermisos(rol)
                .contains(
                        normalizarPermiso(permiso));
    }

    public static boolean tienePermiso(
            HttpServletRequest request,
            String permiso) {

        if (!SesionUtil.estaAutenticado(request)) {

            return false;
        }

        return tienePermiso(
                SesionUtil.obtenerRol(request),
                permiso);
    }

    public static boolean tieneTodosLosPermisos(
            HttpServletRequest request,
            String... permisos) {

        if (!SesionUtil.estaAutenticado(request) ||
                permisos == null ||
                permisos.length == 0) {

            return false;
        }

        for (String permiso : permisos) {

            if (!tienePermiso(request, permiso)) {

                return false;
            }
        }

        return true;
    }

    public static boolean tieneAlgunPermiso(
            HttpServletRequest request,
            String... permisos) {

        if (!SesionUtil.estaAutenticado(request) ||
                permisos == null ||
                permisos.length == 0) {

            return false;
        }

        for (String permiso : permisos) {

            if (tienePermiso(request, permiso)) {

                return true;
            }
        }

        return false;
    }

    public static boolean puedeAccederModulo(
            HttpServletRequest request,
            String modulo) {

        if (modulo == null ||
                modulo.isBlank()) {

            return false;
        }

        String nombreModulo =
                modulo.trim()
                        .toLowerCase(Locale.ROOT);

        if ("seguimiento".equals(nombreModulo)) {

            return tieneAlgunPermiso(
                    request,
                    CONSULTAR_PEDIDOS,
                    CONSULTAR_PEDIDOS_PROPIOS);
        }

        if ("pedidos".equals(nombreModulo)) {

            return tieneAlgunPermiso(
                    request,
                    CONSULTAR_PEDIDOS,
                    CONSULTAR_PEDIDOS_PROPIOS);
        }

        String permiso =
                PERMISOS_POR_MODULO.get(nombreModulo);

        return permiso != null &&
                tienePermiso(request, permiso);
    }

    public static boolean esRutaPublica(
            HttpServletRequest request) {

        String ruta =
                obtenerRuta(request);

        String metodo =
                request.getMethod();

        if ("/login".equals(ruta) ||
                "/registro".equals(ruta)) {

            return "GET".equals(metodo) ||
                    "POST".equals(metodo) ||
                    "HEAD".equals(metodo);
        }

        if (!"GET".equals(metodo) &&
                !"HEAD".equals(metodo)) {

            return false;
        }

        if (RUTAS_PUBLICAS.contains(ruta)) {

            return true;
        }

        if ("/productos".equals(ruta)) {

            String accion =
                    obtenerAccion(request);

            return Set.of(
                    "",
                    "catalogo",
                    "buscar",
                    "categoria",
                    "detalle"
            ).contains(accion);
        }

        return esRecursoPublico(ruta);
    }

    public static boolean esRecursoPublico(
            String ruta) {

        if (ruta == null ||
                ruta.isBlank() ||
                ruta.contains("..") ||
                ruta.contains("\\") ||
                ruta.contains(";")) {

            return false;
        }

        String rutaNormalizada =
                ruta.toLowerCase(Locale.ROOT);

        boolean prefijoValido =
                PREFIJOS_RECURSOS_PUBLICOS
                        .stream()
                        .anyMatch(rutaNormalizada::startsWith);

        if (!prefijoValido) {

            return false;
        }

        return rutaNormalizada.matches(
                ".*\\.(css|js|png|jpg|jpeg|webp|gif|svg|ico|woff|woff2|ttf)$");
    }

    public static boolean puedeAccederRuta(
            HttpServletRequest request) {

        if (esRutaPublica(request)) {

            return true;
        }

        if (!SesionUtil.estaAutenticado(request)) {

            return false;
        }

        String ruta =
                obtenerRuta(request);

        String accion =
                obtenerAccion(request);

        String metodo =
                request.getMethod();

        if ("HEAD".equals(metodo)) {

            metodo = "GET";
        }

        if (!"GET".equals(metodo) &&
                !"POST".equals(metodo)) {

            return false;
        }

        return switch (ruta) {

            case "/administrador.jsp" ->
                    "GET".equals(metodo) &&
                    tienePermiso(request, PANEL_ADMINISTRADOR);

            case "/vendedor.jsp" ->
                    "GET".equals(metodo) &&
                    tienePermiso(request, PANEL_VENDEDOR);

            case "/productos.jsp" ->
                    "GET".equals(metodo) &&
                    tienePermiso(request, ADMINISTRAR_PRODUCTOS);

            case "/productos" ->
                    tienePermiso(request, ADMINISTRAR_PRODUCTOS);

            case "/pedidos.jsp" ->
                    "GET".equals(metodo) &&
                    tienePermiso(request, CONSULTAR_PEDIDOS);

            case "/seguimiento.jsp" ->
                    "GET".equals(metodo) &&
                    tieneAlgunPermiso(
                            request,
                            CONSULTAR_PEDIDOS,
                            CONSULTAR_PEDIDOS_PROPIOS);

            case "/pedidos" ->
                    puedeAccederPedidos(
                            request,
                            metodo,
                            accion);

            case "/inventario.jsp" ->
                    "GET".equals(metodo) &&
                    tienePermiso(request, CONSULTAR_INVENTARIO);

            case "/inventario" ->
                    puedeAccederInventario(
                            request,
                            metodo,
                            accion);

            case "/ventas.jsp" ->
                    "GET".equals(metodo) &&
                    tienePermiso(request, CONSULTAR_VENTAS);

            case "/ventas" ->
                    puedeAccederVentas(
                            request,
                            metodo,
                            accion);

            case "/gastos.jsp" ->
                    "GET".equals(metodo) &&
                    tienePermiso(request, CONSULTAR_GASTOS);

            case "/gastos" ->
                    tienePermiso(request, ADMINISTRAR_GASTOS);

            case "/compras.jsp" ->
                    "GET".equals(metodo) &&
                    tienePermiso(request, CONSULTAR_COMPRAS);

            case "/compras" ->
                    tienePermiso(request, ADMINISTRAR_COMPRAS);

            case "/proveedores.jsp" ->
                    "GET".equals(metodo) &&
                    tienePermiso(request, CONSULTAR_PROVEEDORES);

            case "/proveedores" ->
                    tienePermiso(request, ADMINISTRAR_PROVEEDORES);

            case "/usuarios.jsp" ->
                    "GET".equals(metodo) &&
                    tienePermiso(request, ADMINISTRAR_USUARIOS);

            case "/usuarios" ->
                    puedeAccederUsuarios(
                            request,
                            metodo,
                            accion);

            case "/reportes.jsp" ->
                    "GET".equals(metodo) &&
                    tienePermiso(request, CONSULTAR_REPORTES);

            case "/reportes" ->
                    "GET".equals(metodo) &&
                    puedeAccederReportes(request, accion);

            case "/cerrar-sesion" ->
                    "POST".equals(metodo);

            default -> false;
        };
    }

    private static boolean puedeAccederPedidos(
            HttpServletRequest request,
            String metodo,
            String accion) {

        if ("GET".equals(metodo)) {

            return switch (accion) {

                case "detalle",
                     "seguimiento",
                     "misPedidos" ->

                        tieneAlgunPermiso(
                                request,
                                CONSULTAR_PEDIDOS,
                                CONSULTAR_PEDIDOS_PROPIOS);

                case "",
                     "listar",
                     "buscar",
                     "administrar" ->

                        tieneAlgunPermiso(
                                request,
                                CONSULTAR_PEDIDOS,
                                CONSULTAR_PEDIDOS_PROPIOS);

                case "activos" ->

                        tienePermiso(
                                request,
                                CONSULTAR_PEDIDOS);

                default -> false;
            };
        }

        return switch (accion) {

            case "registrar" ->

                    tienePermiso(
                            request,
                            REGISTRAR_PEDIDOS);

            case "cancelar" ->

                    tienePermiso(
                            request,
                            CANCELAR_PEDIDOS);

            case "cambiarEstado",
                 "avanzarEstado" ->

                    tienePermiso(
                            request,
                            CAMBIAR_ESTADO_PEDIDOS);

            case "asignarVendedor" ->

                    tienePermiso(
                            request,
                            ASIGNAR_VENDEDOR) ||
                    SesionUtil.esVendedor(request);

            case "actualizarPago" ->

                    tienePermiso(
                            request,
                            ACTUALIZAR_PAGO_PEDIDOS);

            default -> false;
        };
    }

    private static boolean puedeAccederInventario(
            HttpServletRequest request,
            String metodo,
            String accion) {

        if ("GET".equals(metodo)) {

            if ("nuevo".equals(accion) ||
                    "editar".equals(accion)) {

                return tienePermiso(
                        request,
                        ADMINISTRAR_INVENTARIO);
            }

            return tienePermiso(
                    request,
                    CONSULTAR_INVENTARIO);
        }

        return switch (accion) {

            case "registrar",
                 "actualizar",
                 "activar",
                 "desactivar",
                 "cambiarEstado" ->

                    tienePermiso(
                            request,
                            ADMINISTRAR_INVENTARIO);

            case "entrada" ->

                    tienePermiso(
                            request,
                            REGISTRAR_ENTRADAS);

            case "salida" ->

                    tienePermiso(
                            request,
                            REGISTRAR_SALIDAS);

            case "merma" ->

                    tienePermiso(
                            request,
                            REGISTRAR_MERMAS);

            case "ajuste" ->

                    tienePermiso(
                            request,
                            REGISTRAR_AJUSTES);

            case "registrarMovimiento" ->

                    puedeRegistrarMovimiento(request);

            case "iniciarPreparacion" ->

                    tienePermiso(
                            request,
                            INICIAR_PREPARACION);

            default -> false;
        };
    }

    private static boolean puedeRegistrarMovimiento(
            HttpServletRequest request) {

        String tipo =
                request.getParameter("tipoMovimiento");

        if (tipo == null ||
                tipo.isBlank()) {

            tipo =
                    request.getParameter("tipo");
        }

        if (tipo == null) {

            return false;
        }

        return switch (
                tipo.trim()
                        .toUpperCase(Locale.ROOT)) {

            case "ENTRADA" ->

                    tienePermiso(
                            request,
                            REGISTRAR_ENTRADAS);

            case "SALIDA" ->

                    tienePermiso(
                            request,
                            REGISTRAR_SALIDAS);

            case "MERMA" ->

                    tienePermiso(
                            request,
                            REGISTRAR_MERMAS);

            case "AJUSTE" ->

                    tienePermiso(
                            request,
                            REGISTRAR_AJUSTES);

            default -> false;
        };
    }

    private static boolean puedeAccederVentas(
            HttpServletRequest request,
            String metodo,
            String accion) {

        if ("GET".equals(metodo)) {

            if ("usuario".equals(accion)) {

                return SesionUtil.esAdministrador(request);
            }

            return tienePermiso(
                    request,
                    CONSULTAR_VENTAS);
        }

        return switch (accion) {

            case "registrar",
                 "registrarDesdePedido" ->

                    tienePermiso(
                            request,
                            REGISTRAR_VENTAS);

            case "registrarPago" ->

                    tienePermiso(
                            request,
                            REGISTRAR_PAGOS_VENTAS);

            case "cancelar" ->

                    tienePermiso(
                            request,
                            CANCELAR_VENTAS);

            default -> false;
        };
    }

    private static boolean puedeAccederUsuarios(
            HttpServletRequest request,
            String metodo,
            String accion) {

        if ("GET".equals(metodo)) {

            if ("perfil".equals(accion)) {

                return tienePermiso(
                        request,
                        CONSULTAR_PERFIL);
            }

            return tienePermiso(
                    request,
                    CONSULTAR_USUARIOS);
        }

        return switch (accion) {

            case "actualizarPerfil" ->

                    tienePermiso(
                            request,
                            ACTUALIZAR_PERFIL);

            case "cambiarContrasena" ->

                    tienePermiso(
                            request,
                            CAMBIAR_CONTRASENA);

            case "registrar",
                 "actualizar",
                 "activar",
                 "desactivar",
                 "cambiarEstado" ->

                    tienePermiso(
                            request,
                            ADMINISTRAR_USUARIOS);

            case "cambiarRol" ->

                    tienePermiso(
                            request,
                            ADMINISTRAR_ROLES);

            case "restablecerContrasena" ->

                    tienePermiso(
                            request,
                            RESTABLECER_CONTRASENAS);

            default -> false;
        };
    }

    private static boolean puedeAccederReportes(
            HttpServletRequest request,
            String accion) {

        return switch (accion) {

            case "exportarPDF" ->

                    tienePermiso(
                            request,
                            EXPORTAR_PDF);

            case "exportarExcel" ->

                    tienePermiso(
                            request,
                            EXPORTAR_EXCEL);

            case "estadoResultados",
                 "flujoEfectivo" ->

                    tienePermiso(
                            request,
                            CONSULTAR_FINANZAS);

            default ->

                    tienePermiso(
                            request,
                            CONSULTAR_REPORTES);
        };
    }

    public static boolean puedeConsultarPedido(
            HttpServletRequest request,
            int idClientePedido) {

        if (!SesionUtil.estaAutenticado(request) ||
                idClientePedido <= 0) {

            return false;
        }

        if (tienePermiso(
                request,
                CONSULTAR_PEDIDOS)) {

            return true;
        }

        return tienePermiso(
                request,
                CONSULTAR_PEDIDOS_PROPIOS) &&
                SesionUtil.esUsuarioActual(
                        request,
                        idClientePedido);
    }

    public static boolean puedeModificarUsuario(
            HttpServletRequest request,
            int idUsuario) {

        if (idUsuario <= 0 ||
                !SesionUtil.estaAutenticado(request)) {

            return false;
        }

        return tienePermiso(
                request,
                ADMINISTRAR_USUARIOS) ||
                (tienePermiso(
                        request,
                        ACTUALIZAR_PERFIL) &&
                SesionUtil.esUsuarioActual(
                        request,
                        idUsuario));
    }

    public static boolean puedeCambiarRolUsuario(
            HttpServletRequest request,
            int idUsuario) {

        return idUsuario > 0 &&
                tienePermiso(
                        request,
                        ADMINISTRAR_ROLES) &&
                !SesionUtil.esUsuarioActual(
                        request,
                        idUsuario);
    }

    public static boolean puedeDesactivarUsuario(
            HttpServletRequest request,
            int idUsuario) {

        return idUsuario > 0 &&
                tienePermiso(
                        request,
                        ADMINISTRAR_USUARIOS) &&
                !SesionUtil.esUsuarioActual(
                        request,
                        idUsuario);
    }

    public static boolean esMetodoSeguro(
            HttpServletRequest request) {

        String metodo =
                request.getMethod();

        return "GET".equals(metodo) ||
                "HEAD".equals(metodo) ||
                "OPTIONS".equals(metodo);
    }

    public static String obtenerRuta(
            HttpServletRequest request) {

        String ruta =
                request.getServletPath();

        String informacionRuta =
                request.getPathInfo();

        if (ruta == null) {

            ruta = "";
        }

        if (informacionRuta != null) {

            ruta += informacionRuta;
        }

        if (ruta.isBlank()) {

            return "/";
        }

        return ruta;
    }

    public static String obtenerAccion(
            HttpServletRequest request) {

        String accion =
                request.getParameter("accion");

        return accion == null
                ? ""
                : accion.trim();
    }

    private static String normalizarRol(
            String rol) {

        return rol == null
                ? ""
                : rol.trim()
                        .toUpperCase(Locale.ROOT);
    }

    private static String normalizarPermiso(
            String permiso) {

        return permiso == null
                ? ""
                : permiso.trim()
                        .toUpperCase(Locale.ROOT);
    }
}