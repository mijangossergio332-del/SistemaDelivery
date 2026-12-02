package dao;

import conexion.Conexion;
import modelo.Gasto;
import modelo.Usuario;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.UUID;

public class GastoDAO {

    private static final String CONSULTA_BASE = """
        SELECT g.*,
               u.nombre AS nombre_usuario
        FROM gastos g
        INNER JOIN usuarios u
            ON g.id_usuario = u.id_usuario
        """;

    private Gasto mapearGasto(ResultSet rs)
            throws SQLException {

        Gasto gasto = new Gasto();

        gasto.setIdGasto(rs.getInt("id_gasto"));
        gasto.setFolio(rs.getString("folio"));
        gasto.setIdUsuario(rs.getInt("id_usuario"));

        gasto.setIdProveedor(
                rs.getObject("id_proveedor", Integer.class));

        gasto.setConcepto(rs.getString("concepto"));
        gasto.setCategoria(rs.getString("categoria"));
        gasto.setClasificacion(rs.getString("clasificacion"));
        gasto.setTipo(rs.getString("tipo"));
        gasto.setBeneficiario(rs.getString("beneficiario"));
        gasto.setImporte(rs.getBigDecimal("importe"));

        gasto.setFechaGasto(
                rs.getObject("fecha_gasto", LocalDate.class));

        gasto.setFechaVencimiento(
                rs.getObject(
                        "fecha_vencimiento", LocalDate.class));

        gasto.setFechaPago(
                rs.getObject("fecha_pago", LocalDate.class));

        gasto.setMetodoPago(rs.getString("metodo_pago"));
        gasto.setEstado(rs.getString("estado"));
        gasto.setComprobante(rs.getString("comprobante"));
        gasto.setReferencia(rs.getString("referencia"));
        gasto.setReferenciaPago(rs.getString("referencia_pago"));
        gasto.setObservaciones(rs.getString("observaciones"));

        Timestamp fechaRegistro =
                rs.getTimestamp("fecha_registro");

        if (fechaRegistro != null) {

            gasto.setFechaRegistro(
                    fechaRegistro.toLocalDateTime());
        }

        Usuario usuario = new Usuario();

        usuario.setIdUsuario(gasto.getIdUsuario());

        usuario.setNombre(
                rs.getString("nombre_usuario"));

        gasto.setUsuario(usuario);

        return gasto;
    }

    private String generarFolio() {

        return "G-" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 20)
                .toUpperCase();
    }

    private boolean validarUsuario(
            Connection cn,
            int idUsuario)
            throws SQLException {

        String sql = """
            SELECT u.id_usuario
            FROM usuarios u
            INNER JOIN roles r
                ON u.id_rol = r.id_rol
            WHERE u.id_usuario = ?
            AND u.activo = 1
            AND UPPER(r.nombre) = 'ADMINISTRADOR'
            """;

        try (PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idUsuario);

            try (ResultSet rs = ps.executeQuery()) {

                return rs.next();
            }
        }
    }

    private void verificarPermiso(
            Connection cn,
            int idUsuario)
            throws SQLException {

        if (!validarUsuario(cn, idUsuario)) {

            throw new SQLException(
                    "Usuario no autorizado para gestionar gastos");
        }
    }

    private boolean validarProveedor(
            Connection cn,
            Integer idProveedor)
            throws SQLException {

        if (idProveedor == null) {

            return true;
        }

        String sql = """
            SELECT id_proveedor
            FROM proveedores
            WHERE id_proveedor = ?
            """;

        try (PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setInt(1, idProveedor);

            try (ResultSet rs = ps.executeQuery()) {

                return rs.next();
            }
        }
    }

    private void establecerFecha(
            PreparedStatement ps,
            int posicion,
            LocalDate fecha)
            throws SQLException {

        if (fecha == null) {

            ps.setNull(posicion, Types.DATE);

        } else {

            ps.setDate(
                    posicion,
                    java.sql.Date.valueOf(fecha));
        }
    }

    private void establecerProveedor(
            PreparedStatement ps,
            int posicion,
            Integer idProveedor)
            throws SQLException {

        if (idProveedor == null) {

            ps.setNull(posicion, Types.INTEGER);

        } else {

            ps.setInt(posicion, idProveedor);
        }
    }

    public boolean registrar(Gasto gasto)
            throws SQLException {

        if (gasto == null ||
                !gasto.esValido() ||
                gasto.isCancelado()) {

            throw new IllegalArgumentException(
                    "Datos del gasto no validos");
        }

        String sql = """
            INSERT INTO gastos (
                folio,
                id_usuario,
                id_proveedor,
                concepto,
                categoria,
                clasificacion,
                tipo,
                beneficiario,
                importe,
                fecha_gasto,
                fecha_vencimiento,
                fecha_pago,
                metodo_pago,
                estado,
                comprobante,
                referencia,
                referencia_pago,
                observaciones
            ) VALUES (
                ?, ?, ?, ?, ?, ?, ?, ?, ?,
                ?, ?, ?, ?, ?, ?, ?, ?, ?
            )
            """;

        try (Connection cn = Conexion.getConexion()) {

            verificarPermiso(cn, gasto.getIdUsuario());

            if (!validarProveedor(
                    cn, gasto.getIdProveedor())) {

                throw new SQLException(
                        "Proveedor no encontrado");
            }

            gasto.setFolio(generarFolio());

            try (PreparedStatement ps =
                         cn.prepareStatement(
                                 sql,
                                 Statement.RETURN_GENERATED_KEYS)) {

                ps.setString(1, gasto.getFolio());
                ps.setInt(2, gasto.getIdUsuario());

                establecerProveedor(
                        ps, 3, gasto.getIdProveedor());

                ps.setString(4, gasto.getConcepto());
                ps.setString(5, gasto.getCategoria());
                ps.setString(6, gasto.getClasificacion());
                ps.setString(7, gasto.getTipo());
                ps.setString(8, gasto.getBeneficiario());
                ps.setBigDecimal(9, gasto.getImporte());

                establecerFecha(
                        ps, 10, gasto.getFechaGasto());

                establecerFecha(
                        ps, 11, gasto.getFechaVencimiento());

                establecerFecha(
                        ps, 12, gasto.getFechaPago());

                ps.setString(13, gasto.getMetodoPago());
                ps.setString(14, gasto.getEstado());
                ps.setString(15, gasto.getComprobante());
                ps.setString(16, gasto.getReferencia());
                ps.setString(17, gasto.getReferenciaPago());
                ps.setString(18, gasto.getObservaciones());

                if (ps.executeUpdate() != 1) {

                    return false;
                }

                try (ResultSet rs = ps.getGeneratedKeys()) {

                    if (rs.next()) {

                        gasto.setIdGasto(rs.getInt(1));
                    }
                }

                return true;
            }
        }
    }

    public boolean actualizar(
            Gasto gasto,
            int idUsuario)
            throws SQLException {

        if (gasto == null ||
                gasto.getIdGasto() <= 0 ||
                !gasto.esValido() ||
                !gasto.isPendiente()) {

            throw new IllegalArgumentException(
                    "Datos del gasto no validos");
        }

        String sql = """
            UPDATE gastos
            SET id_proveedor = ?,
                concepto = ?,
                categoria = ?,
                clasificacion = ?,
                tipo = ?,
                beneficiario = ?,
                importe = ?,
                fecha_gasto = ?,
                fecha_vencimiento = ?,
                metodo_pago = ?,
                comprobante = ?,
                referencia = ?,
                observaciones = ?
            WHERE id_gasto = ?
            AND estado = 'Pendiente'
            """;

        try (Connection cn = Conexion.getConexion()) {

            verificarPermiso(cn, idUsuario);

            if (!validarProveedor(
                    cn, gasto.getIdProveedor())) {

                throw new SQLException(
                        "Proveedor no encontrado");
            }

            try (PreparedStatement ps =
                         cn.prepareStatement(sql)) {

                establecerProveedor(
                        ps, 1, gasto.getIdProveedor());

                ps.setString(2, gasto.getConcepto());
                ps.setString(3, gasto.getCategoria());
                ps.setString(4, gasto.getClasificacion());
                ps.setString(5, gasto.getTipo());
                ps.setString(6, gasto.getBeneficiario());
                ps.setBigDecimal(7, gasto.getImporte());

                establecerFecha(
                        ps, 8, gasto.getFechaGasto());

                establecerFecha(
                        ps, 9, gasto.getFechaVencimiento());

                ps.setString(10, gasto.getMetodoPago());
                ps.setString(11, gasto.getComprobante());
                ps.setString(12, gasto.getReferencia());
                ps.setString(13, gasto.getObservaciones());
                ps.setInt(14, gasto.getIdGasto());

                return ps.executeUpdate() == 1;
            }
        }
    }

    public boolean registrarPago(
            int idGasto,
            int idUsuario,
            String metodoPago,
            LocalDate fechaPago,
            String referenciaPago)
            throws SQLException {

        if (idGasto <= 0 ||
                metodoPago == null ||
                !List.of(
                    "Efectivo",
                    "Transferencia",
                    "Tarjeta").contains(metodoPago) ||
                fechaPago == null ||
                fechaPago.isAfter(LocalDate.now()) ||
                (referenciaPago != null &&
                referenciaPago.length() > 150)) {

            throw new IllegalArgumentException(
                    "Datos del pago no validos");
        }

        String sql = """
            UPDATE gastos
            SET estado = 'Pagado',
                metodo_pago = ?,
                fecha_pago = ?,
                referencia_pago = ?
            WHERE id_gasto = ?
            AND estado = 'Pendiente'
            AND fecha_gasto <= ?
            """;

        try (Connection cn = Conexion.getConexion()) {

            verificarPermiso(cn, idUsuario);

            try (PreparedStatement ps =
                         cn.prepareStatement(sql)) {

                ps.setString(1, metodoPago);

                establecerFecha(ps, 2, fechaPago);

                ps.setString(3, referenciaPago);
                ps.setInt(4, idGasto);

                establecerFecha(ps, 5, fechaPago);

                return ps.executeUpdate() == 1;
            }
        }
    }

    public boolean registrarPago(
            int idGasto,
            int idUsuario,
            String metodoPago,
            String referenciaPago)
            throws SQLException {

        return registrarPago(
                idGasto,
                idUsuario,
                metodoPago,
                LocalDate.now(),
                referenciaPago);
    }

    public boolean cancelar(
            int idGasto,
            int idUsuario,
            String motivo)
            throws SQLException {

        if (idGasto <= 0 ||
                motivo == null ||
                motivo.isBlank() ||
                motivo.length() > 300) {

            throw new IllegalArgumentException(
                    "Motivo de cancelacion no valido");
        }

        String sql = """
            UPDATE gastos
            SET estado = 'Cancelado',
                observaciones = CONCAT(
                    'Cancelacion: ',
                    ?,
                    CASE
                        WHEN observaciones IS NULL
                             OR observaciones = ''
                        THEN ''
                        ELSE CONCAT(' | ', observaciones)
                    END
                )
            WHERE id_gasto = ?
            AND estado = 'Pendiente'
            AND CHAR_LENGTH(
                CONCAT(
                    'Cancelacion: ',
                    ?,
                    CASE
                        WHEN observaciones IS NULL
                             OR observaciones = ''
                        THEN ''
                        ELSE CONCAT(' | ', observaciones)
                    END
                )
            ) <= 500
            """;

        try (Connection cn = Conexion.getConexion()) {

            verificarPermiso(cn, idUsuario);

            try (PreparedStatement ps =
                         cn.prepareStatement(sql)) {

                ps.setString(1, motivo);
                ps.setInt(2, idGasto);
                ps.setString(3, motivo);

                return ps.executeUpdate() == 1;
            }
        }
    }

    private List<Gasto> consultarGastos(
            String sql,
            Object... parametros)
            throws SQLException {

        List<Gasto> gastos = new ArrayList<>();

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            for (int i = 0;
                    i < parametros.length; i++) {

                ps.setObject(
                        i + 1, parametros[i]);
            }

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    gastos.add(mapearGasto(rs));
                }
            }
        }

        return gastos;
    }

    public List<Gasto> listar()
            throws SQLException {

        return consultarGastos(
                CONSULTA_BASE +
                " ORDER BY g.fecha_gasto DESC, " +
                "g.id_gasto DESC");
    }

    public Gasto buscarPorId(int idGasto)
            throws SQLException {

        List<Gasto> gastos = consultarGastos(
                CONSULTA_BASE +
                " WHERE g.id_gasto = ?",
                idGasto);

        return gastos.isEmpty()
                ? null : gastos.get(0);
    }

    public Gasto buscarPorFolio(String folio)
            throws SQLException {

        List<Gasto> gastos = consultarGastos(
                CONSULTA_BASE +
                " WHERE g.folio = ?",
                folio);

        return gastos.isEmpty()
                ? null : gastos.get(0);
    }

    public List<Gasto> buscar(String texto)
            throws SQLException {

        String filtro = "%" +
                (texto == null ? "" : texto.trim()) +
                "%";

        return consultarGastos(
                CONSULTA_BASE + """
                WHERE g.folio LIKE ?
                   OR g.concepto LIKE ?
                   OR g.categoria LIKE ?
                   OR g.beneficiario LIKE ?
                   OR g.referencia LIKE ?
                ORDER BY g.fecha_gasto DESC
                """,
                filtro,
                filtro,
                filtro,
                filtro,
                filtro);
    }

    public List<Gasto> listarPorEstado(String estado)
            throws SQLException {

        if ("Vencido".equals(estado)) {

            return listarVencidos();
        }

        return consultarGastos(
                CONSULTA_BASE + """
                WHERE g.estado = ?
                ORDER BY g.fecha_gasto DESC
                """,
                estado);
    }

    public List<Gasto> listarPendientes()
            throws SQLException {

        return listarPorEstado("Pendiente");
    }

    public List<Gasto> listarPagados()
            throws SQLException {

        return listarPorEstado("Pagado");
    }

    public List<Gasto> listarCancelados()
            throws SQLException {

        return listarPorEstado("Cancelado");
    }

    public List<Gasto> listarVencidos()
            throws SQLException {

        return consultarGastos(
                CONSULTA_BASE + """
                WHERE g.estado = 'Pendiente'
                AND g.fecha_vencimiento < CURRENT_DATE
                ORDER BY g.fecha_vencimiento ASC
                """);
    }

    public List<Gasto> listarPorVencer(int dias)
            throws SQLException {

        if (dias < 0) {

            throw new IllegalArgumentException(
                    "Numero de dias no valido");
        }

        LocalDate hoy = LocalDate.now();

        return consultarGastos(
                CONSULTA_BASE + """
                WHERE g.estado = 'Pendiente'
                AND g.fecha_vencimiento BETWEEN ? AND ?
                ORDER BY g.fecha_vencimiento ASC
                """,
                hoy,
                hoy.plusDays(dias));
    }

    public List<Gasto> listarVencimientosHoy()
            throws SQLException {

        return listarPorVencer(0);
    }

    public List<Gasto> listarPorCategoria(
            String categoria)
            throws SQLException {

        return consultarGastos(
                CONSULTA_BASE + """
                WHERE g.categoria = ?
                ORDER BY g.fecha_gasto DESC
                """,
                categoria);
    }

    public List<Gasto> listarPorClasificacion(
            String clasificacion)
            throws SQLException {

        return consultarGastos(
                CONSULTA_BASE + """
                WHERE g.clasificacion = ?
                ORDER BY g.fecha_gasto DESC
                """,
                clasificacion);
    }

    public List<Gasto> listarPorTipo(String tipo)
            throws SQLException {

        return consultarGastos(
                CONSULTA_BASE + """
                WHERE g.tipo = ?
                ORDER BY g.fecha_gasto DESC
                """,
                tipo);
    }

    public List<Gasto> listarFijos()
            throws SQLException {

        return listarPorTipo("Fijo");
    }

    public List<Gasto> listarVariables()
            throws SQLException {

        return listarPorTipo("Variable");
    }

    public List<Gasto> listarPorProveedor(
            int idProveedor)
            throws SQLException {

        return consultarGastos(
                CONSULTA_BASE + """
                WHERE g.id_proveedor = ?
                ORDER BY g.fecha_gasto DESC
                """,
                idProveedor);
    }

    public List<Gasto> listarPorUsuario(
            int idUsuario)
            throws SQLException {

        return consultarGastos(
                CONSULTA_BASE + """
                WHERE g.id_usuario = ?
                ORDER BY g.fecha_gasto DESC
                """,
                idUsuario);
    }

    public List<Gasto> listarPorMetodoPago(
            String metodoPago)
            throws SQLException {

        return consultarGastos(
                CONSULTA_BASE + """
                WHERE g.metodo_pago = ?
                AND g.estado = 'Pagado'
                ORDER BY g.fecha_pago DESC
                """,
                metodoPago);
    }

    private void validarPeriodo(
            LocalDate inicio,
            LocalDate fin) {

        if (inicio == null ||
                fin == null ||
                inicio.isAfter(fin)) {

            throw new IllegalArgumentException(
                    "Periodo no valido");
        }
    }

    public List<Gasto> listarPorPeriodo(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        validarPeriodo(inicio, fin);

        return consultarGastos(
                CONSULTA_BASE + """
                WHERE g.fecha_gasto BETWEEN ? AND ?
                ORDER BY g.fecha_gasto DESC
                """,
                inicio,
                fin);
    }

    public List<Gasto> listarPagadosPorPeriodo(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        validarPeriodo(inicio, fin);

        return consultarGastos(
                CONSULTA_BASE + """
                WHERE g.estado = 'Pagado'
                AND g.fecha_pago BETWEEN ? AND ?
                ORDER BY g.fecha_pago DESC
                """,
                inicio,
                fin);
    }

    public List<Gasto> listarHoy()
            throws SQLException {

        LocalDate hoy = LocalDate.now();

        return listarPorPeriodo(hoy, hoy);
    }

    public List<Gasto> listarMes()
            throws SQLException {

        LocalDate hoy = LocalDate.now();

        return listarPorPeriodo(
                hoy.withDayOfMonth(1),
                hoy.withDayOfMonth(
                        hoy.lengthOfMonth()));
    }

    private BigDecimal consultarImporte(
            String sql,
            Object... parametros)
            throws SQLException {

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            for (int i = 0;
                    i < parametros.length; i++) {

                ps.setObject(
                        i + 1, parametros[i]);
            }

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    BigDecimal resultado =
                            rs.getBigDecimal(1);

                    return resultado == null
                            ? BigDecimal.ZERO
                            : resultado;
                }
            }
        }

        return BigDecimal.ZERO;
    }

    public BigDecimal obtenerTotalGastos()
            throws SQLException {

        return consultarImporte("""
            SELECT COALESCE(SUM(importe), 0)
            FROM gastos
            WHERE estado <> 'Cancelado'
            """);
    }

    public BigDecimal obtenerTotalPagado()
            throws SQLException {

        return consultarImporte("""
            SELECT COALESCE(SUM(importe), 0)
            FROM gastos
            WHERE estado = 'Pagado'
            """);
    }

    public BigDecimal obtenerTotalPendiente()
            throws SQLException {

        return consultarImporte("""
            SELECT COALESCE(SUM(importe), 0)
            FROM gastos
            WHERE estado = 'Pendiente'
            """);
    }

    public BigDecimal obtenerTotalVencido()
            throws SQLException {

        return consultarImporte("""
            SELECT COALESCE(SUM(importe), 0)
            FROM gastos
            WHERE estado = 'Pendiente'
            AND fecha_vencimiento < CURRENT_DATE
            """);
    }

    public BigDecimal obtenerTotalPorVencer(
            int dias)
            throws SQLException {

        if (dias < 0) {

            throw new IllegalArgumentException(
                    "Numero de dias no valido");
        }

        LocalDate hoy = LocalDate.now();

        return consultarImporte("""
            SELECT COALESCE(SUM(importe), 0)
            FROM gastos
            WHERE estado = 'Pendiente'
            AND fecha_vencimiento BETWEEN ? AND ?
            """,
            hoy,
            hoy.plusDays(dias));
    }

    public BigDecimal obtenerGastosPeriodo(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        validarPeriodo(inicio, fin);

        return consultarImporte("""
            SELECT COALESCE(SUM(importe), 0)
            FROM gastos
            WHERE estado <> 'Cancelado'
            AND fecha_gasto BETWEEN ? AND ?
            """,
            inicio,
            fin);
    }

    public BigDecimal obtenerEgresosPeriodo(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        validarPeriodo(inicio, fin);

        return consultarImporte("""
            SELECT COALESCE(SUM(importe), 0)
            FROM gastos
            WHERE estado = 'Pagado'
            AND fecha_pago BETWEEN ? AND ?
            """,
            inicio,
            fin);
    }

    public BigDecimal obtenerGastosHoy()
            throws SQLException {

        LocalDate hoy = LocalDate.now();

        return obtenerGastosPeriodo(hoy, hoy);
    }

    public BigDecimal obtenerEgresosHoy()
            throws SQLException {

        LocalDate hoy = LocalDate.now();

        return obtenerEgresosPeriodo(hoy, hoy);
    }

    public BigDecimal obtenerGastosMes()
            throws SQLException {

        LocalDate hoy = LocalDate.now();

        return obtenerGastosPeriodo(
                hoy.withDayOfMonth(1),
                hoy.withDayOfMonth(
                        hoy.lengthOfMonth()));
    }

    public BigDecimal obtenerEgresosMes()
            throws SQLException {

        LocalDate hoy = LocalDate.now();

        return obtenerEgresosPeriodo(
                hoy.withDayOfMonth(1),
                hoy.withDayOfMonth(
                        hoy.lengthOfMonth()));
    }

    public BigDecimal obtenerGastosAnuales(
            int anio)
            throws SQLException {

        return obtenerGastosPeriodo(
                LocalDate.of(anio, 1, 1),
                LocalDate.of(anio, 12, 31));
    }

    public BigDecimal obtenerGastosFijos(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        validarPeriodo(inicio, fin);

        return consultarImporte("""
            SELECT COALESCE(SUM(importe), 0)
            FROM gastos
            WHERE estado <> 'Cancelado'
            AND tipo = 'Fijo'
            AND fecha_gasto BETWEEN ? AND ?
            """,
            inicio,
            fin);
    }

    public BigDecimal obtenerGastosVariables(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        validarPeriodo(inicio, fin);

        return consultarImporte("""
            SELECT COALESCE(SUM(importe), 0)
            FROM gastos
            WHERE estado <> 'Cancelado'
            AND tipo = 'Variable'
            AND fecha_gasto BETWEEN ? AND ?
            """,
            inicio,
            fin);
    }

    public BigDecimal obtenerGastosPorClasificacion(
            String clasificacion,
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        validarPeriodo(inicio, fin);

        return consultarImporte("""
            SELECT COALESCE(SUM(importe), 0)
            FROM gastos
            WHERE estado <> 'Cancelado'
            AND clasificacion = ?
            AND fecha_gasto BETWEEN ? AND ?
            """,
            clasificacion,
            inicio,
            fin);
    }

    public BigDecimal obtenerGastosAdministrativos(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        return obtenerGastosPorClasificacion(
                "Administrativo", inicio, fin);
    }

    public BigDecimal obtenerGastosVenta(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        return obtenerGastosPorClasificacion(
                "Venta", inicio, fin);
    }

    public BigDecimal obtenerGastosOperativos(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        return obtenerGastosPorClasificacion(
                "Operativo", inicio, fin);
    }

    public BigDecimal obtenerGastosFinancieros(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        return obtenerGastosPorClasificacion(
                "Financiero", inicio, fin);
    }

    public int contarGastos()
            throws SQLException {

        return consultarImporte("""
            SELECT COUNT(*)
            FROM gastos
            """).intValueExact();
    }

    public int contarPendientes()
            throws SQLException {

        return consultarImporte("""
            SELECT COUNT(*)
            FROM gastos
            WHERE estado = 'Pendiente'
            """).intValueExact();
    }

    public int contarPagados()
            throws SQLException {

        return consultarImporte("""
            SELECT COUNT(*)
            FROM gastos
            WHERE estado = 'Pagado'
            """).intValueExact();
    }

    public int contarCancelados()
            throws SQLException {

        return consultarImporte("""
            SELECT COUNT(*)
            FROM gastos
            WHERE estado = 'Cancelado'
            """).intValueExact();
    }

    public int contarVencidos()
            throws SQLException {

        return consultarImporte("""
            SELECT COUNT(*)
            FROM gastos
            WHERE estado = 'Pendiente'
            AND fecha_vencimiento < CURRENT_DATE
            """).intValueExact();
    }

    private Map<String, BigDecimal> consultarAgrupacion(
            String sql,
            Object... parametros)
            throws SQLException {

        Map<String, BigDecimal> resultado =
                new LinkedHashMap<>();

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            for (int i = 0;
                    i < parametros.length; i++) {

                ps.setObject(
                        i + 1, parametros[i]);
            }

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    resultado.put(
                            rs.getString(1),
                            rs.getBigDecimal(2));
                }
            }
        }

        return resultado;
    }

    public Map<String, BigDecimal> obtenerGastosPorCategoria(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        validarPeriodo(inicio, fin);

        return consultarAgrupacion("""
            SELECT categoria,
                   SUM(importe) AS total
            FROM gastos
            WHERE estado <> 'Cancelado'
            AND fecha_gasto BETWEEN ? AND ?
            GROUP BY categoria
            ORDER BY total DESC
            """,
            inicio,
            fin);
    }

    public Map<String, BigDecimal> obtenerGastosPorClasificacion(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        validarPeriodo(inicio, fin);

        Map<String, BigDecimal> resultado =
                new LinkedHashMap<>();

        resultado.put(
                "Administrativo", BigDecimal.ZERO);

        resultado.put(
                "Venta", BigDecimal.ZERO);

        resultado.put(
                "Operativo", BigDecimal.ZERO);

        resultado.put(
                "Financiero", BigDecimal.ZERO);

        resultado.putAll(
                consultarAgrupacion("""
                    SELECT clasificacion,
                           SUM(importe) AS total
                    FROM gastos
                    WHERE estado <> 'Cancelado'
                    AND fecha_gasto BETWEEN ? AND ?
                    GROUP BY clasificacion
                    """,
                    inicio,
                    fin));

        return resultado;
    }

    public Map<String, BigDecimal> obtenerGastosPorTipo(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        validarPeriodo(inicio, fin);

        Map<String, BigDecimal> resultado =
                new LinkedHashMap<>();

        resultado.put("Fijo", BigDecimal.ZERO);
        resultado.put("Variable", BigDecimal.ZERO);

        resultado.putAll(
                consultarAgrupacion("""
                    SELECT tipo,
                           SUM(importe) AS total
                    FROM gastos
                    WHERE estado <> 'Cancelado'
                    AND fecha_gasto BETWEEN ? AND ?
                    GROUP BY tipo
                    """,
                    inicio,
                    fin));

        return resultado;
    }

    public Map<String, BigDecimal> obtenerEgresosPorMetodoPago(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        validarPeriodo(inicio, fin);

        Map<String, BigDecimal> resultado =
                new LinkedHashMap<>();

        resultado.put("Efectivo", BigDecimal.ZERO);
        resultado.put("Transferencia", BigDecimal.ZERO);
        resultado.put("Tarjeta", BigDecimal.ZERO);

        resultado.putAll(
                consultarAgrupacion("""
                    SELECT metodo_pago,
                           SUM(importe) AS total
                    FROM gastos
                    WHERE estado = 'Pagado'
                    AND metodo_pago IS NOT NULL
                    AND fecha_pago BETWEEN ? AND ?
                    GROUP BY metodo_pago
                    """,
                    inicio,
                    fin));

        return resultado;
    }

    public Map<String, BigDecimal> obtenerGastosMensuales(
            int anio)
            throws SQLException {

        Map<String, BigDecimal> resultado =
                new LinkedHashMap<>();

        String[] meses = {
            "Enero",
            "Febrero",
            "Marzo",
            "Abril",
            "Mayo",
            "Junio",
            "Julio",
            "Agosto",
            "Septiembre",
            "Octubre",
            "Noviembre",
            "Diciembre"
        };

        for (String mes : meses) {

            resultado.put(mes, BigDecimal.ZERO);
        }

        String sql = """
            SELECT MONTH(fecha_gasto) AS mes,
                   SUM(importe) AS total
            FROM gastos
            WHERE estado <> 'Cancelado'
            AND fecha_gasto BETWEEN ? AND ?
            GROUP BY MONTH(fecha_gasto)
            ORDER BY mes
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            establecerFecha(
                    ps, 1, LocalDate.of(anio, 1, 1));

            establecerFecha(
                    ps, 2, LocalDate.of(anio, 12, 31));

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    int mes = rs.getInt("mes");

                    if (mes >= 1 && mes <= 12) {

                        resultado.put(
                                meses[mes - 1],
                                rs.getBigDecimal("total"));
                    }
                }
            }
        }

        return resultado;
    }

    public List<String> listarCategorias()
            throws SQLException {

        List<String> categorias =
                new ArrayList<>();

        String sql = """
            SELECT DISTINCT categoria
            FROM gastos
            ORDER BY categoria ASC
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                categorias.add(
                        rs.getString("categoria"));
            }
        }

        return categorias;
    }

    public List<Map<String, Object>> obtenerVistaGastos(
            LocalDate inicio,
            LocalDate fin)
            throws SQLException {

        validarPeriodo(inicio, fin);

        List<Map<String, Object>> resultado =
                new ArrayList<>();

        String sql = """
            SELECT id_gasto,
                   folio,
                   concepto,
                   categoria,
                   clasificacion,
                   tipo,
                   importe,
                   fecha_gasto,
                   fecha_vencimiento,
                   fecha_pago,
                   estado_actual
            FROM vista_gastos
            WHERE fecha_gasto BETWEEN ? AND ?
            ORDER BY fecha_gasto DESC
            """;

        try (Connection cn = Conexion.getConexion();
             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            establecerFecha(ps, 1, inicio);
            establecerFecha(ps, 2, fin);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    Map<String, Object> fila =
                            new LinkedHashMap<>();

                    fila.put(
                            "idGasto",
                            rs.getInt("id_gasto"));

                    fila.put(
                            "folio",
                            rs.getString("folio"));

                    fila.put(
                            "concepto",
                            rs.getString("concepto"));

                    fila.put(
                            "categoria",
                            rs.getString("categoria"));

                    fila.put(
                            "clasificacion",
                            rs.getString("clasificacion"));

                    fila.put(
                            "tipo",
                            rs.getString("tipo"));

                    fila.put(
                            "importe",
                            rs.getBigDecimal("importe"));

                    fila.put(
                            "fechaGasto",
                            rs.getObject(
                                "fecha_gasto",
                                LocalDate.class));

                    fila.put(
                            "fechaVencimiento",
                            rs.getObject(
                                "fecha_vencimiento",
                                LocalDate.class));

                    fila.put(
                            "fechaPago",
                            rs.getObject(
                                "fecha_pago",
                                LocalDate.class));

                    fila.put(
                            "estadoActual",
                            rs.getString("estado_actual"));

                    resultado.add(fila);
                }
            }
        }

        return resultado;
    }

    public Map<String, Object> obtenerResumen()
            throws SQLException {

        Map<String, Object> resumen =
                new LinkedHashMap<>();

        resumen.put(
                "totalGastos",
                obtenerTotalGastos());

        resumen.put(
                "totalPagado",
                obtenerTotalPagado());

        resumen.put(
                "totalPendiente",
                obtenerTotalPendiente());

        resumen.put(
                "totalVencido",
                obtenerTotalVencido());

        resumen.put(
                "gastosHoy",
                obtenerGastosHoy());

        resumen.put(
                "egresosHoy",
                obtenerEgresosHoy());

        resumen.put(
                "gastosMes",
                obtenerGastosMes());

        resumen.put(
                "egresosMes",
                obtenerEgresosMes());

        resumen.put(
                "cantidadGastos",
                contarGastos());

        resumen.put(
                "cantidadPendientes",
                contarPendientes());

        resumen.put(
                "cantidadPagados",
                contarPagados());

        resumen.put(
                "cantidadCancelados",
                contarCancelados());

        resumen.put(
                "cantidadVencidos",
                contarVencidos());

        return resumen;
    }
}