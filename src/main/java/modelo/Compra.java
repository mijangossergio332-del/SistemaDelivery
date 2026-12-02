package modelo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class Compra {

    private int idCompra;
    private String folio;
    private int idProveedor;
    private int idUsuario;

    private LocalDateTime fechaCompra;
    private LocalDateTime fechaRecepcion;
    private LocalDate fechaVencimiento;
    private LocalDate fechaPago;

    private BigDecimal subtotal = BigDecimal.ZERO;
    private BigDecimal descuento = BigDecimal.ZERO;
    private BigDecimal impuestos = BigDecimal.ZERO;
    private BigDecimal total = BigDecimal.ZERO;

    private String metodoPago;
    private String estado = "Pendiente";
    private String estadoPago = "Pendiente";
    private String comprobante;
    private String observaciones;

    private Proveedor proveedor;
    private Usuario usuario;

    private List<DetalleCompra> detalles =
            new ArrayList<>();

    public static final String PENDIENTE = "Pendiente";
    public static final String RECIBIDA = "Recibida";
    public static final String CANCELADA = "Cancelada";

    public static final String PAGO_PENDIENTE = "Pendiente";
    public static final String PAGADO = "Pagado";
    public static final String REEMBOLSADO = "Reembolsado";

    public static final String EFECTIVO = "Efectivo";
    public static final String TRANSFERENCIA = "Transferencia";
    public static final String TARJETA = "Tarjeta";

    public Compra() {
    }

    public Compra(
            int idCompra,
            String folio,
            int idProveedor,
            int idUsuario,
            LocalDateTime fechaCompra,
            LocalDateTime fechaRecepcion,
            LocalDate fechaVencimiento,
            LocalDate fechaPago,
            BigDecimal subtotal,
            BigDecimal descuento,
            BigDecimal impuestos,
            BigDecimal total,
            String metodoPago,
            String estado,
            String estadoPago,
            String comprobante,
            String observaciones) {

        this.idCompra = idCompra;
        this.folio = folio;
        this.idProveedor = idProveedor;
        this.idUsuario = idUsuario;
        this.fechaCompra = fechaCompra;
        this.fechaRecepcion = fechaRecepcion;
        this.fechaVencimiento = fechaVencimiento;
        this.fechaPago = fechaPago;
        this.subtotal = subtotal;
        this.descuento = descuento;
        this.impuestos = impuestos;
        this.total = total;
        this.metodoPago = metodoPago;
        this.estado = estado;
        this.estadoPago = estadoPago;
        this.comprobante = comprobante;
        this.observaciones = observaciones;
    }

    public int getIdCompra() {
        return idCompra;
    }

    public void setIdCompra(int idCompra) {
        this.idCompra = idCompra;
    }

    public String getFolio() {
        return folio;
    }

    public void setFolio(String folio) {
        this.folio = folio;
    }

    public int getIdProveedor() {
        return idProveedor;
    }

    public void setIdProveedor(int idProveedor) {
        this.idProveedor = idProveedor;

        if (proveedor != null &&
                proveedor.getIdProveedor() != idProveedor) {

            proveedor = null;
        }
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

    public LocalDateTime getFechaCompra() {
        return fechaCompra;
    }

    public void setFechaCompra(
            LocalDateTime fechaCompra) {

        this.fechaCompra = fechaCompra;
    }

    public LocalDateTime getFechaRecepcion() {
        return fechaRecepcion;
    }

    public void setFechaRecepcion(
            LocalDateTime fechaRecepcion) {

        this.fechaRecepcion = fechaRecepcion;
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

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }

    public BigDecimal getDescuento() {
        return descuento;
    }

    public void setDescuento(BigDecimal descuento) {
        this.descuento = descuento;
    }

    public BigDecimal getImpuestos() {
        return impuestos;
    }

    public void setImpuestos(BigDecimal impuestos) {
        this.impuestos = impuestos;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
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

    public String getEstadoPago() {
        return estadoPago;
    }

    public void setEstadoPago(String estadoPago) {
        this.estadoPago = estadoPago;
    }

    public String getComprobante() {
        return comprobante;
    }

    public void setComprobante(String comprobante) {
        this.comprobante = comprobante;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public Proveedor getProveedor() {
        return proveedor;
    }

    public void setProveedor(Proveedor proveedor) {
        this.proveedor = proveedor;

        if (proveedor != null) {

            this.idProveedor =
                    proveedor.getIdProveedor();
        }
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;

        if (usuario != null) {

            this.idUsuario =
                    usuario.getIdUsuario();
        }
    }

    public List<DetalleCompra> getDetalles() {

        return new ArrayList<>(detalles);
    }

    public void setDetalles(
            List<DetalleCompra> detalles) {

        this.detalles = detalles != null
                ? new ArrayList<>(detalles)
                : new ArrayList<>();
    }

    public String getNombreProveedor() {

        return proveedor != null
                ? proveedor.getNombre()
                : "Proveedor #" + idProveedor;
    }

    public String getNombreUsuario() {

        return usuario != null
                ? usuario.getNombre()
                : null;
    }

    public boolean isPendiente() {

        return PENDIENTE.equals(estado);
    }

    public boolean isRecibida() {

        return RECIBIDA.equals(estado);
    }

    public boolean isCancelada() {

        return CANCELADA.equals(estado);
    }

    public boolean isPagoPendiente() {

        return PAGO_PENDIENTE.equals(estadoPago);
    }

    public boolean isPagado() {

        return PAGADO.equals(estadoPago);
    }

    public boolean isReembolsado() {

        return REEMBOLSADO.equals(estadoPago);
    }

    public boolean isVencida() {

        return !isCancelada() &&
                isPagoPendiente() &&
                fechaVencimiento != null &&
                fechaVencimiento.isBefore(
                        LocalDate.now());
    }

    public String getEstadoPagoActual() {

        return isVencida()
                ? "Vencido"
                : estadoPago;
    }

    public boolean esEstadoValido() {

        return isPendiente() ||
                isRecibida() ||
                isCancelada();
    }

    public boolean esEstadoPagoValido() {

        return isPagoPendiente() ||
                isPagado() ||
                isReembolsado();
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

    public boolean tieneDetalles() {

        return !detalles.isEmpty();
    }

    public int getCantidadDetalles() {

        return detalles.size();
    }

    public boolean tieneComprobante() {

        return comprobante != null &&
                !comprobante.isBlank();
    }

    public boolean tieneObservaciones() {

        return observaciones != null &&
                !observaciones.isBlank();
    }

    public void agregarDetalle(
            DetalleCompra detalle) {

        if (!isPendiente()) {

            throw new IllegalStateException(
                    "La compra no puede modificarse");
        }

        if (detalle == null ||
                detalle.getIdIngrediente() <= 0 ||
                detalle.getCantidad() == null ||
                detalle.getCantidad().signum() <= 0 ||
                detalle.getCostoUnitario() == null ||
                detalle.getCostoUnitario().signum() < 0) {

            throw new IllegalArgumentException(
                    "Detalle de compra no valido");
        }

        detalles.add(detalle);
    }

    public boolean eliminarDetalle(int posicion) {

        if (!isPendiente() ||
                posicion < 0 ||
                posicion >= detalles.size()) {

            return false;
        }

        detalles.remove(posicion);

        return true;
    }

    public void limpiarDetalles() {

        if (!isPendiente()) {

            throw new IllegalStateException(
                    "La compra no puede modificarse");
        }

        detalles.clear();

        subtotal = BigDecimal.ZERO;
        descuento = BigDecimal.ZERO;
        impuestos = BigDecimal.ZERO;
        total = BigDecimal.ZERO;
    }

    public BigDecimal calcularSubtotal() {

        BigDecimal resultado = BigDecimal.ZERO;

        for (DetalleCompra detalle : detalles) {

            if (detalle == null ||
                    detalle.getCantidad() == null ||
                    detalle.getCantidad().signum() <= 0 ||
                    detalle.getCostoUnitario() == null ||
                    detalle.getCostoUnitario().signum() < 0) {

                throw new IllegalArgumentException(
                        "Detalle de compra no valido");
            }

            BigDecimal importe =
                    detalle.getCantidad()
                            .multiply(
                                detalle.getCostoUnitario())
                            .setScale(
                                2,
                                RoundingMode.HALF_UP);

            resultado = resultado.add(importe);
        }

        subtotal = resultado.setScale(
                2, RoundingMode.HALF_UP);

        return subtotal;
    }

    private boolean esImporteMonetarioValido(
            BigDecimal importe) {

        return importe != null &&
                importe.signum() >= 0 &&
                importe.stripTrailingZeros()
                        .scale() <= 2 &&
                importe.compareTo(
                    new BigDecimal(
                        "999999999999.99")) <= 0;
    }

    public boolean esSubtotalValido() {

        return esImporteMonetarioValido(subtotal);
    }

    public boolean esDescuentoValido() {

        return esSubtotalValido() &&
                esImporteMonetarioValido(descuento) &&
                descuento.compareTo(subtotal) <= 0;
    }

    public boolean esImpuestoValido() {

        return esImporteMonetarioValido(impuestos);
    }

    public boolean esTotalValido() {

        return esImporteMonetarioValido(total);
    }

    public BigDecimal getSubtotalNeto() {

        if (!esDescuentoValido()) {

            throw new IllegalStateException(
                    "Descuento no valido");
        }

        return subtotal.subtract(descuento)
                .setScale(
                    2, RoundingMode.HALF_UP);
    }

    public BigDecimal calcularTotal() {

        if (!esSubtotalValido() ||
                !esDescuentoValido() ||
                !esImpuestoValido()) {

            throw new IllegalArgumentException(
                    "Importes de compra no validos");
        }

        BigDecimal resultado = subtotal
                .subtract(descuento)
                .add(impuestos)
                .setScale(
                    2, RoundingMode.HALF_UP);

        if (!esImporteMonetarioValido(resultado)) {

            throw new IllegalArgumentException(
                    "El total excede el importe permitido");
        }

        total = resultado;

        return total;
    }

    public void calcularImportes() {

        calcularSubtotal();
        calcularTotal();
    }

    public boolean coincidenImportes() {

        if (!esSubtotalValido() ||
                !esDescuentoValido() ||
                !esImpuestoValido() ||
                !esTotalValido()) {

            return false;
        }

        BigDecimal resultado = subtotal
                .subtract(descuento)
                .add(impuestos);

        return resultado.compareTo(total) == 0;
    }

    public BigDecimal getPorcentajeDescuento() {

        if (!esDescuentoValido() ||
                subtotal.signum() == 0) {

            return BigDecimal.ZERO;
        }

        return descuento
                .multiply(BigDecimal.valueOf(100))
                .divide(
                    subtotal,
                    2,
                    RoundingMode.HALF_UP);
    }

    public void aplicarDescuentoPorcentaje(
            BigDecimal porcentaje) {

        if (!isPendiente() ||
                porcentaje == null ||
                porcentaje.signum() < 0 ||
                porcentaje.compareTo(
                    BigDecimal.valueOf(100)) > 0 ||
                !esSubtotalValido()) {

            throw new IllegalArgumentException(
                    "Porcentaje de descuento no valido");
        }

        descuento = subtotal
                .multiply(porcentaje)
                .divide(
                    BigDecimal.valueOf(100),
                    2,
                    RoundingMode.HALF_UP);

        calcularTotal();
    }

    public void aplicarImpuestoPorcentaje(
            BigDecimal porcentaje) {

        if (!isPendiente() ||
                porcentaje == null ||
                porcentaje.signum() < 0 ||
                porcentaje.compareTo(
                    BigDecimal.valueOf(100)) > 0 ||
                !esDescuentoValido()) {

            throw new IllegalArgumentException(
                    "Porcentaje de impuesto no valido");
        }

        impuestos = getSubtotalNeto()
                .multiply(porcentaje)
                .divide(
                    BigDecimal.valueOf(100),
                    2,
                    RoundingMode.HALF_UP);

        calcularTotal();
    }

    public BigDecimal getSaldoPendiente() {

        if (!isCancelada() &&
                isPagoPendiente()) {

            return total;
        }

        return BigDecimal.ZERO;
    }

    public BigDecimal getImportePagado() {

        return isPagado()
                ? total
                : BigDecimal.ZERO;
    }

    public long getDiasVencidos() {

        if (!isVencida()) {

            return 0;
        }

        return ChronoUnit.DAYS.between(
                fechaVencimiento,
                LocalDate.now());
    }

    public Long getDiasParaVencimiento() {

        if (isCancelada() ||
                !isPagoPendiente() ||
                fechaVencimiento == null) {

            return null;
        }

        return ChronoUnit.DAYS.between(
                LocalDate.now(),
                fechaVencimiento);
    }

    public boolean venceHoy() {

        return !isCancelada() &&
                isPagoPendiente() &&
                fechaVencimiento != null &&
                fechaVencimiento.equals(
                        LocalDate.now());
    }

    public boolean venceProximamente(int dias) {

        if (dias < 0 ||
                isCancelada() ||
                !isPagoPendiente() ||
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

    public boolean puedeEditar() {

        return isPendiente() &&
                isPagoPendiente();
    }

    public boolean puedeRecibirse() {

        return isPendiente() &&
                !isReembolsado() &&
                tieneDetalles() &&
                coincidenImportes();
    }

    public boolean recibirCompra(
            LocalDateTime fechaRecepcion) {

        if (!puedeRecibirse() ||
                fechaRecepcion == null ||
                fechaRecepcion.isAfter(
                        LocalDateTime.now()) ||
                (fechaCompra != null &&
                fechaRecepcion.isBefore(fechaCompra))) {

            return false;
        }

        this.fechaRecepcion = fechaRecepcion;
        this.estado = RECIBIDA;

        return true;
    }

    public boolean recibirCompra() {

        return recibirCompra(
                LocalDateTime.now());
    }

    public boolean puedeRegistrarsePago() {

        return !isCancelada() &&
                isPagoPendiente() &&
                esTotalValido() &&
                coincidenImportes();
    }

    public boolean registrarPago(
            String metodoPago,
            LocalDate fechaPago) {

        if (!puedeRegistrarsePago() ||
                fechaPago == null ||
                fechaPago.isAfter(LocalDate.now()) ||
                (fechaCompra != null &&
                fechaPago.isBefore(
                    fechaCompra.toLocalDate()))) {

            return false;
        }

        if (!EFECTIVO.equals(metodoPago) &&
                !TRANSFERENCIA.equals(metodoPago) &&
                !TARJETA.equals(metodoPago)) {

            return false;
        }

        this.metodoPago = metodoPago;
        this.fechaPago = fechaPago;
        this.estadoPago = PAGADO;

        return true;
    }

    public boolean registrarPago(
            String metodoPago) {

        return registrarPago(
                metodoPago,
                LocalDate.now());
    }

    public boolean puedeCancelarse() {

        return isPendiente() &&
                (isPagoPendiente() ||
                isReembolsado());
    }

    public boolean cancelarCompra(
            String motivo) {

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
        estado = CANCELADA;

        return true;
    }

    public boolean esFechaCompraValida() {

        return fechaCompra == null ||
                !fechaCompra.isAfter(
                        LocalDateTime.now());
    }

    public boolean esFechaRecepcionValida() {

        if (!isRecibida()) {

            return fechaRecepcion == null;
        }

        return fechaRecepcion != null &&
                !fechaRecepcion.isAfter(
                        LocalDateTime.now()) &&
                (fechaCompra == null ||
                !fechaRecepcion.isBefore(fechaCompra));
    }

    public boolean esFechaVencimientoValida() {

        return fechaVencimiento == null ||
                !fechaVencimiento.isBefore(
                    fechaCompra == null
                        ? LocalDate.now()
                        : fechaCompra.toLocalDate());
    }

    public boolean esFechaPagoValida() {

        if (isPagoPendiente()) {

            return fechaPago == null;
        }

        return fechaPago != null &&
                !fechaPago.isAfter(LocalDate.now()) &&
                (fechaCompra == null ||
                !fechaPago.isBefore(
                    fechaCompra.toLocalDate()));
    }

    public boolean esInformacionPagoValida() {

        if (isPagado() ||
                isReembolsado()) {

            return esMetodoPagoValido() &&
                    esFechaPagoValida();
        }

        return isPagoPendiente() &&
                fechaPago == null &&
                (metodoPago == null ||
                esMetodoPagoValido());
    }

    public boolean esFolioValido() {

        return folio == null ||
                (!folio.isBlank() &&
                folio.length() <= 25);
    }

    public boolean esComprobanteValido() {

        return comprobante == null ||
                comprobante.length() <= 150;
    }

    public boolean esObservacionesValido() {

        return observaciones == null ||
                observaciones.length() <= 500;
    }

    public boolean esValido() {

        return idProveedor > 0 &&
                idUsuario > 0 &&
                esFolioValido() &&
                esEstadoValido() &&
                esEstadoPagoValido() &&
                esFechaCompraValida() &&
                esFechaRecepcionValida() &&
                esFechaVencimientoValida() &&
                esInformacionPagoValida() &&
                esSubtotalValido() &&
                esDescuentoValido() &&
                esImpuestoValido() &&
                esTotalValido() &&
                coincidenImportes() &&
                esComprobanteValido() &&
                esObservacionesValido() &&
                (!isCancelada() || !isPagado()) &&
                (!isRecibida() || !isReembolsado());
    }

    @Override
    public String toString() {

        return folio + " - " +
                getNombreProveedor() +
                " - $" + total +
                " - " + estado;
    }
}