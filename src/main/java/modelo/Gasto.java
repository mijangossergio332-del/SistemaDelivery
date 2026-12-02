package modelo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public class Gasto {

    private int idGasto;
    private String folio;
    private int idUsuario;
    private Integer idProveedor;
    private String concepto;
    private String categoria;
    private String clasificacion;
    private String tipo;
    private String beneficiario;
    private BigDecimal importe = BigDecimal.ZERO;
    private LocalDate fechaGasto = LocalDate.now();
    private LocalDate fechaVencimiento;
    private LocalDate fechaPago;
    private String metodoPago;
    private String estado = "Pendiente";
    private String comprobante;
    private String referencia;
    private String referenciaPago;
    private String observaciones;
    private LocalDateTime fechaRegistro;

    private Usuario usuario;
    private Proveedor proveedor;

    public static final String ADMINISTRATIVO = "Administrativo";
    public static final String VENTA = "Venta";
    public static final String OPERATIVO = "Operativo";
    public static final String FINANCIERO = "Financiero";

    public static final String FIJO = "Fijo";
    public static final String VARIABLE = "Variable";

    public static final String PENDIENTE = "Pendiente";
    public static final String PAGADO = "Pagado";
    public static final String CANCELADO = "Cancelado";
    public static final String VENCIDO = "Vencido";

    public static final String EFECTIVO = "Efectivo";
    public static final String TRANSFERENCIA = "Transferencia";
    public static final String TARJETA = "Tarjeta";

    public Gasto() {
    }

    public Gasto(
            int idGasto,
            String folio,
            int idUsuario,
            Integer idProveedor,
            String concepto,
            String categoria,
            String clasificacion,
            String tipo,
            String beneficiario,
            BigDecimal importe,
            LocalDate fechaGasto,
            LocalDate fechaVencimiento,
            LocalDate fechaPago,
            String metodoPago,
            String estado,
            String comprobante,
            String referencia,
            String referenciaPago,
            String observaciones,
            LocalDateTime fechaRegistro) {

        this.idGasto = idGasto;
        this.folio = folio;
        this.idUsuario = idUsuario;
        this.idProveedor = idProveedor;
        this.concepto = concepto;
        this.categoria = categoria;
        this.clasificacion = clasificacion;
        this.tipo = tipo;
        this.beneficiario = beneficiario;
        this.importe = importe;
        this.fechaGasto = fechaGasto;
        this.fechaVencimiento = fechaVencimiento;
        this.fechaPago = fechaPago;
        this.metodoPago = metodoPago;
        this.estado = estado;
        this.comprobante = comprobante;
        this.referencia = referencia;
        this.referenciaPago = referenciaPago;
        this.observaciones = observaciones;
        this.fechaRegistro = fechaRegistro;
    }

    public int getIdGasto() {
        return idGasto;
    }

    public void setIdGasto(int idGasto) {
        this.idGasto = idGasto;
    }

    public String getFolio() {
        return folio;
    }

    public void setFolio(String folio) {
        this.folio = folio;
    }

    public int getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(int idUsuario) {
        this.idUsuario = idUsuario;

        if (usuario != null &&
                usuario.getIdUsuario() != idUsuario) {

            usuario = null;
        }
    }

    public Integer getIdProveedor() {
        return idProveedor;
    }

    public void setIdProveedor(Integer idProveedor) {
        this.idProveedor = idProveedor;

        if (proveedor != null &&
                (idProveedor == null ||
                proveedor.getIdProveedor() != idProveedor)) {

            proveedor = null;
        }
    }

    public String getConcepto() {
        return concepto;
    }

    public void setConcepto(String concepto) {
        this.concepto = concepto;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public String getClasificacion() {
        return clasificacion;
    }

    public void setClasificacion(String clasificacion) {
        this.clasificacion = clasificacion;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getBeneficiario() {
        return beneficiario;
    }

    public void setBeneficiario(String beneficiario) {
        this.beneficiario = beneficiario;
    }

    public BigDecimal getImporte() {
        return importe;
    }

    public void setImporte(BigDecimal importe) {
        this.importe = importe;
    }

    public LocalDate getFechaGasto() {
        return fechaGasto;
    }

    public void setFechaGasto(LocalDate fechaGasto) {
        this.fechaGasto = fechaGasto;
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public void setFechaVencimiento(
            LocalDate fechaVencimiento) {

        this.fechaVencimiento = fechaVencimiento;
    }

    public LocalDate getFechaPago() {
        return fechaPago;
    }

    public void setFechaPago(LocalDate fechaPago) {
        this.fechaPago = fechaPago;
    }

    public String getMetodoPago() {
        return metodoPago;
    }

    public void setMetodoPago(String metodoPago) {
        this.metodoPago = metodoPago;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getComprobante() {
        return comprobante;
    }

    public void setComprobante(String comprobante) {
        this.comprobante = comprobante;
    }

    public String getReferencia() {
        return referencia;
    }

    public void setReferencia(String referencia) {
        this.referencia = referencia;
    }

    public String getReferenciaPago() {
        return referenciaPago;
    }

    public void setReferenciaPago(String referenciaPago) {
        this.referenciaPago = referenciaPago;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(
            LocalDateTime fechaRegistro) {

        this.fechaRegistro = fechaRegistro;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;

        if (usuario != null) {

            this.idUsuario = usuario.getIdUsuario();
        }
    }

    public Proveedor getProveedor() {
        return proveedor;
    }

    public void setProveedor(Proveedor proveedor) {
        this.proveedor = proveedor;

        this.idProveedor = proveedor != null
                ? proveedor.getIdProveedor()
                : null;
    }

    public String getNombreUsuario() {

        return usuario != null
                ? usuario.getNombre()
                : null;
    }

    public String getNombreProveedor() {

        return proveedor != null
                ? proveedor.getNombre()
                : null;
    }

    public String getNombreBeneficiario() {

        if (beneficiario != null &&
                !beneficiario.isBlank()) {

            return beneficiario;
        }

        if (proveedor != null) {

            return proveedor.getNombre();
        }

        return "Sin especificar";
    }

    public boolean esAdministrativo() {

        return ADMINISTRATIVO.equals(clasificacion);
    }

    public boolean esGastoVenta() {

        return VENTA.equals(clasificacion);
    }

    public boolean esOperativo() {

        return OPERATIVO.equals(clasificacion);
    }

    public boolean esFinanciero() {

        return FINANCIERO.equals(clasificacion);
    }

    public boolean esClasificacionValida() {

        return esAdministrativo() ||
                esGastoVenta() ||
                esOperativo() ||
                esFinanciero();
    }

    public boolean esFijo() {

        return FIJO.equals(tipo);
    }

    public boolean esVariable() {

        return VARIABLE.equals(tipo);
    }

    public boolean esTipoValido() {

        return esFijo() || esVariable();
    }

    public boolean isPendiente() {

        return PENDIENTE.equals(estado);
    }

    public boolean isPagado() {

        return PAGADO.equals(estado);
    }

    public boolean isCancelado() {

        return CANCELADO.equals(estado);
    }

    public boolean isVencido() {

        return isPendiente() &&
                fechaVencimiento != null &&
                fechaVencimiento.isBefore(
                        LocalDate.now());
    }

    public boolean esEstadoValido() {

        return isPendiente() ||
                isPagado() ||
                isCancelado();
    }

    public String getEstadoActual() {

        if (isVencido()) {

            return VENCIDO;
        }

        return estado;
    }

    public boolean esPagoEfectivo() {

        return EFECTIVO.equals(metodoPago);
    }

    public boolean esPagoTransferencia() {

        return TRANSFERENCIA.equals(metodoPago);
    }

    public boolean esPagoTarjeta() {

        return TARJETA.equals(metodoPago);
    }

    public boolean esMetodoPagoValido() {

        return esPagoEfectivo() ||
                esPagoTransferencia() ||
                esPagoTarjeta();
    }

    public boolean tieneProveedor() {

        return idProveedor != null &&
                idProveedor > 0;
    }

    public boolean tieneBeneficiario() {

        return beneficiario != null &&
                !beneficiario.isBlank();
    }

    public boolean tieneComprobante() {

        return comprobante != null &&
                !comprobante.isBlank();
    }

    public boolean tieneReferencia() {

        return referencia != null &&
                !referencia.isBlank();
    }

    public boolean tieneReferenciaPago() {

        return referenciaPago != null &&
                !referenciaPago.isBlank();
    }

    public boolean tieneObservaciones() {

        return observaciones != null &&
                !observaciones.isBlank();
    }

    public boolean esImporteValido() {

        return importe != null &&
                importe.signum() > 0 &&
                importe.stripTrailingZeros()
                        .scale() <= 2 &&
                importe.compareTo(
                        new BigDecimal(
                                "999999999999.99")) <= 0;
    }

    public boolean esFechaGastoValida() {

        return fechaGasto != null &&
                !fechaGasto.isAfter(
                        LocalDate.now());
    }

    public boolean esFechaVencimientoValida() {

        return fechaVencimiento == null ||
                (fechaGasto != null &&
                !fechaVencimiento.isBefore(fechaGasto));
    }

    public boolean esFechaPagoValida() {

        if (!isPagado()) {

            return fechaPago == null;
        }

        return fechaPago != null &&
                fechaGasto != null &&
                !fechaPago.isBefore(fechaGasto) &&
                !fechaPago.isAfter(LocalDate.now());
    }

    public boolean esInformacionPagoValida() {

        if (isPagado()) {

            return esMetodoPagoValido() &&
                    esFechaPagoValida();
        }

        return fechaPago == null &&
                (metodoPago == null ||
                esMetodoPagoValido());
    }

    public long getDiasVencidos() {

        if (!isVencido()) {

            return 0;
        }

        return ChronoUnit.DAYS.between(
                fechaVencimiento,
                LocalDate.now());
    }

    public Long getDiasParaVencimiento() {

        if (!isPendiente() ||
                fechaVencimiento == null) {

            return null;
        }

        return ChronoUnit.DAYS.between(
                LocalDate.now(),
                fechaVencimiento);
    }

    public boolean venceHoy() {

        return isPendiente() &&
                fechaVencimiento != null &&
                fechaVencimiento.equals(
                        LocalDate.now());
    }

    public boolean venceProximamente(int dias) {

        if (dias < 0 ||
                !isPendiente() ||
                fechaVencimiento == null) {

            return false;
        }

        long diasRestantes =
                ChronoUnit.DAYS.between(
                        LocalDate.now(),
                        fechaVencimiento);

        return diasRestantes >= 0 &&
                diasRestantes <= dias;
    }

    public boolean fuePagadoATiempo() {

        return isPagado() &&
                fechaPago != null &&
                fechaVencimiento != null &&
                !fechaPago.isAfter(
                        fechaVencimiento);
    }

    public boolean fuePagadoConRetraso() {

        return isPagado() &&
                fechaPago != null &&
                fechaVencimiento != null &&
                fechaPago.isAfter(
                        fechaVencimiento);
    }

    public BigDecimal getSaldoPendiente() {

        if (isPendiente()) {

            return importe;
        }

        return BigDecimal.ZERO;
    }

    public BigDecimal getImportePagado() {

        if (isPagado()) {

            return importe;
        }

        return BigDecimal.ZERO;
    }

    public boolean puedeRegistrarsePago() {

        return isPendiente() &&
                esImporteValido() &&
                esFechaGastoValida();
    }

    public boolean registrarPago(
            String metodoPago,
            LocalDate fechaPago,
            String referenciaPago) {

        if (!puedeRegistrarsePago() ||
                fechaPago == null ||
                fechaPago.isBefore(fechaGasto) ||
                fechaPago.isAfter(LocalDate.now()) ||
                (referenciaPago != null &&
                referenciaPago.length() > 150)) {

            return false;
        }

        if (!EFECTIVO.equals(metodoPago) &&
                !TRANSFERENCIA.equals(metodoPago) &&
                !TARJETA.equals(metodoPago)) {

            return false;
        }

        this.metodoPago = metodoPago;
        this.fechaPago = fechaPago;
        this.referenciaPago = referenciaPago;
        this.estado = PAGADO;

        return true;
    }

    public boolean registrarPago(
            String metodoPago,
            String referenciaPago) {

        return registrarPago(
                metodoPago,
                LocalDate.now(),
                referenciaPago);
    }

    public boolean puedeCancelarse() {

        return isPendiente();
    }

    public boolean cancelar(String motivo) {

        if (!puedeCancelarse() ||
                motivo == null ||
                motivo.isBlank() ||
                motivo.length() > 300) {

            return false;
        }

        String nuevasObservaciones =
                "Cancelacion: " + motivo;

        if (tieneObservaciones()) {

            nuevasObservaciones +=
                    " | " + observaciones;
        }

        if (nuevasObservaciones.length() > 500) {

            return false;
        }

        observaciones = nuevasObservaciones;
        estado = CANCELADO;

        return true;
    }

    public boolean puedeEditar() {

        return isPendiente();
    }

    public boolean esConceptoValido() {

        return concepto != null &&
                !concepto.isBlank() &&
                concepto.length() <= 200;
    }

    public boolean esCategoriaValida() {

        return categoria != null &&
                !categoria.isBlank() &&
                categoria.length() <= 100;
    }

    public boolean esFolioValido() {

        return folio == null ||
                (!folio.isBlank() &&
                folio.length() <= 25);
    }

    public boolean esBeneficiarioValido() {

        return beneficiario == null ||
                beneficiario.length() <= 150;
    }

    public boolean esComprobanteValido() {

        return comprobante == null ||
                comprobante.length() <= 100;
    }

    public boolean esReferenciaValida() {

        return referencia == null ||
                referencia.length() <= 150;
    }

    public boolean esReferenciaPagoValida() {

        return referenciaPago == null ||
                referenciaPago.length() <= 150;
    }

    public boolean esObservacionesValido() {

        return observaciones == null ||
                observaciones.length() <= 500;
    }

    public boolean esValido() {

        return idUsuario > 0 &&
                (idProveedor == null ||
                idProveedor > 0) &&
                esFolioValido() &&
                esConceptoValido() &&
                esCategoriaValida() &&
                esClasificacionValida() &&
                esTipoValido() &&
                esBeneficiarioValido() &&
                esImporteValido() &&
                esFechaGastoValida() &&
                esFechaVencimientoValida() &&
                esEstadoValido() &&
                esInformacionPagoValida() &&
                esComprobanteValido() &&
                esReferenciaValida() &&
                esReferenciaPagoValida() &&
                esObservacionesValido();
    }

    @Override
    public String toString() {

        return folio + " - " +
                concepto + " - $" +
                importe + " - " +
                getEstadoActual();
    }
}