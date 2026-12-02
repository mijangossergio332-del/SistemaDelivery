package modelo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Venta {

    private int idVenta;
    private String folio;
    private Integer idPedido;
    private Integer idCliente;
    private int idUsuario;
    private LocalDateTime fechaVenta;
    private LocalDateTime fechaPago;
    private String canal;
    private String metodoPago;
    private String estado = "Pendiente";
    private BigDecimal subtotal = BigDecimal.ZERO;
    private BigDecimal descuento = BigDecimal.ZERO;
    private BigDecimal costoEnvio = BigDecimal.ZERO;
    private BigDecimal impuestos = BigDecimal.ZERO;
    private BigDecimal total = BigDecimal.ZERO;
    private BigDecimal costoVenta;
    private BigDecimal utilidadBruta;
    private String observaciones;

    private Pedido pedido;
    private Usuario cliente;
    private Usuario usuario;

    private List<DetalleVenta> detalles =
            new ArrayList<>();

    public static final String PENDIENTE = "Pendiente";
    public static final String PAGADO = "Pagado";
    public static final String CANCELADO = "Cancelado";

    public static final String ESTABLECIMIENTO =
            "Establecimiento";

    public static final String EN_LINEA = "En línea";

    public Venta() {
    }

    public Venta(
            int idVenta,
            String folio,
            Integer idPedido,
            Integer idCliente,
            int idUsuario,
            LocalDateTime fechaVenta,
            LocalDateTime fechaPago,
            String canal,
            String metodoPago,
            String estado,
            BigDecimal subtotal,
            BigDecimal descuento,
            BigDecimal costoEnvio,
            BigDecimal impuestos,
            BigDecimal total,
            BigDecimal costoVenta,
            BigDecimal utilidadBruta,
            String observaciones) {

        this.idVenta = idVenta;
        this.folio = folio;
        this.idPedido = idPedido;
        this.idCliente = idCliente;
        this.idUsuario = idUsuario;
        this.fechaVenta = fechaVenta;
        this.fechaPago = fechaPago;
        this.canal = canal;
        this.metodoPago = metodoPago;
        this.estado = estado;
        this.subtotal = subtotal;
        this.descuento = descuento;
        this.costoEnvio = costoEnvio;
        this.impuestos = impuestos;
        this.total = total;
        this.costoVenta = costoVenta;
        this.utilidadBruta = utilidadBruta;
        this.observaciones = observaciones;
    }

    public int getIdVenta() {
        return idVenta;
    }

    public void setIdVenta(int idVenta) {
        this.idVenta = idVenta;
    }

    public String getFolio() {
        return folio;
    }

    public void setFolio(String folio) {
        this.folio = folio;
    }

    public Integer getIdPedido() {
        return idPedido;
    }

    public void setIdPedido(Integer idPedido) {
        this.idPedido = idPedido;

        if (pedido != null &&
                (idPedido == null ||
                pedido.getIdPedido() != idPedido)) {

            pedido = null;
        }
    }

    public Integer getIdCliente() {
        return idCliente;
    }

    public void setIdCliente(Integer idCliente) {
        this.idCliente = idCliente;

        if (cliente != null &&
                (idCliente == null ||
                cliente.getIdUsuario() != idCliente)) {

            cliente = null;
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

    public LocalDateTime getFechaVenta() {
        return fechaVenta;
    }

    public void setFechaVenta(
            LocalDateTime fechaVenta) {

        this.fechaVenta = fechaVenta;
    }

    public LocalDateTime getFechaPago() {
        return fechaPago;
    }

    public void setFechaPago(
            LocalDateTime fechaPago) {

        this.fechaPago = fechaPago;
    }

    public String getCanal() {
        return canal;
    }

    public void setCanal(String canal) {
        this.canal = canal;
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

    public BigDecimal getCostoEnvio() {
        return costoEnvio;
    }

    public void setCostoEnvio(BigDecimal costoEnvio) {
        this.costoEnvio = costoEnvio;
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

    public BigDecimal getCostoVenta() {
        return costoVenta;
    }

    public void setCostoVenta(BigDecimal costoVenta) {
        this.costoVenta = costoVenta;
    }

    public BigDecimal getUtilidadBruta() {
        return utilidadBruta;
    }

    public void setUtilidadBruta(
            BigDecimal utilidadBruta) {

        this.utilidadBruta = utilidadBruta;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(
            String observaciones) {

        this.observaciones = observaciones;
    }

    public Pedido getPedido() {
        return pedido;
    }

    public void setPedido(Pedido pedido) {
        this.pedido = pedido;

        this.idPedido = pedido != null
                ? pedido.getIdPedido() : null;
    }

    public Usuario getCliente() {
        return cliente;
    }

    public void setCliente(Usuario cliente) {
        this.cliente = cliente;

        this.idCliente = cliente != null
                ? cliente.getIdUsuario() : null;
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

    public List<DetalleVenta> getDetalles() {

        return new ArrayList<>(detalles);
    }

    public void setDetalles(
            List<DetalleVenta> detalles) {

        this.detalles = detalles != null
                ? new ArrayList<>(detalles)
                : new ArrayList<>();
    }

    public String getNombreCliente() {

        return cliente != null
                ? cliente.getNombre()
                : idCliente == null
                    ? "Publico general"
                    : "Cliente #" + idCliente;
    }

    public String getNombreUsuario() {

        return usuario != null
                ? usuario.getNombre() : null;
    }

    public String getFolioPedido() {

        return pedido != null
                ? pedido.getFolio() : null;
    }

    public boolean esVentaEnLinea() {

        return EN_LINEA.equalsIgnoreCase(canal);
    }

    public boolean esVentaEstablecimiento() {

        return ESTABLECIMIENTO.equalsIgnoreCase(canal);
    }

    public boolean esCanalValido() {

        return esVentaEnLinea() ||
                esVentaEstablecimiento();
    }

    public boolean esPagoEfectivo() {

        return "Efectivo".equalsIgnoreCase(metodoPago);
    }

    public boolean esPagoTransferencia() {

        return "Transferencia".equalsIgnoreCase(metodoPago);
    }

    public boolean esPagoTarjeta() {

        return "Tarjeta".equalsIgnoreCase(metodoPago);
    }

    public boolean esMetodoPagoValido() {

        return esPagoEfectivo() ||
                esPagoTransferencia() ||
                esPagoTarjeta();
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

    public boolean tienePedidoAsociado() {

        return idPedido != null &&
                idPedido > 0;
    }

    public boolean tieneClienteRegistrado() {

        return idCliente != null &&
                idCliente > 0;
    }

    public boolean tieneDetalles() {

        return !detalles.isEmpty();
    }

    public void agregarDetalle(DetalleVenta detalle) {

        if (detalle == null ||
                detalle.getIdProducto() <= 0 ||
                detalle.getCantidad() <= 0 ||
                detalle.getPrecioUnitario() == null ||
                detalle.getPrecioUnitario().signum() < 0) {

            throw new IllegalArgumentException(
                    "Detalle de venta no valido");
        }

        detalles.add(detalle);
    }

    public boolean eliminarDetalle(int posicion) {

        if (posicion < 0 ||
                posicion >= detalles.size()) {

            return false;
        }

        detalles.remove(posicion);

        return true;
    }

    public void limpiarDetalles() {

        detalles.clear();

        subtotal = BigDecimal.ZERO;
        descuento = BigDecimal.ZERO;
        impuestos = BigDecimal.ZERO;
        costoEnvio = BigDecimal.ZERO;
        total = BigDecimal.ZERO;
        costoVenta = null;
        utilidadBruta = null;
    }

    public int getCantidadProductos() {

        int cantidad = 0;

        for (DetalleVenta detalle : detalles) {

            cantidad += detalle.getCantidad();
        }

        return cantidad;
    }

    public BigDecimal calcularSubtotal() {

        BigDecimal importe = BigDecimal.ZERO;

        for (DetalleVenta detalle : detalles) {

            if (detalle == null ||
                    detalle.getCantidad() <= 0 ||
                    detalle.getPrecioUnitario() == null ||
                    detalle.getPrecioUnitario().signum() < 0) {

                throw new IllegalArgumentException(
                        "Detalle de venta no valido");
            }

            BigDecimal importeDetalle =
                    detalle.getPrecioUnitario()
                            .multiply(
                                BigDecimal.valueOf(
                                    detalle.getCantidad()))
                            .setScale(
                                2, RoundingMode.HALF_UP);

            importe = importe.add(importeDetalle);
        }

        subtotal = importe.setScale(
                2, RoundingMode.HALF_UP);

        return subtotal;
    }

    public BigDecimal calcularCostoVenta() {

        BigDecimal costo = BigDecimal.ZERO;

        for (DetalleVenta detalle : detalles) {

            if (detalle == null ||
                    detalle.getCantidad() <= 0 ||
                    detalle.getCostoUnitario() == null ||
                    detalle.getCostoUnitario().signum() < 0) {

                costoVenta = null;
                utilidadBruta = null;

                return null;
            }

            BigDecimal costoDetalle =
                    detalle.getCostoUnitario()
                            .multiply(
                                BigDecimal.valueOf(
                                    detalle.getCantidad()))
                            .setScale(
                                2, RoundingMode.HALF_UP);

            costo = costo.add(costoDetalle);
        }

        costoVenta = costo.setScale(
                2, RoundingMode.HALF_UP);

        utilidadBruta = null;

        return costoVenta;
    }

    public boolean esDescuentoValido() {

        return descuento != null &&
                subtotal != null &&
                descuento.signum() >= 0 &&
                descuento.compareTo(subtotal) <= 0;
    }

    public boolean esCostoEnvioValido() {

        return costoEnvio != null &&
                costoEnvio.signum() >= 0;
    }

    public boolean esImpuestoValido() {

        return impuestos != null &&
                impuestos.signum() >= 0;
    }

    public BigDecimal getSubtotalNeto() {

        if (!esDescuentoValido()) {

            throw new IllegalStateException(
                    "Descuento no valido");
        }

        return subtotal.subtract(descuento)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calcularTotal() {

        if (subtotal == null ||
                subtotal.signum() < 0 ||
                !esDescuentoValido() ||
                !esCostoEnvioValido() ||
                !esImpuestoValido()) {

            throw new IllegalArgumentException(
                    "Importes de venta no validos");
        }

        total = subtotal
                .subtract(descuento)
                .add(costoEnvio)
                .add(impuestos)
                .setScale(
                    2, RoundingMode.HALF_UP);

        return total;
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

        if (porcentaje == null ||
                porcentaje.signum() < 0 ||
                porcentaje.compareTo(
                    BigDecimal.valueOf(100)) > 0 ||
                subtotal == null ||
                subtotal.signum() < 0) {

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

    public BigDecimal getMargenBruto() {

        if (utilidadBruta == null ||
                !esDescuentoValido()) {

            return null;
        }

        BigDecimal ingresoNeto =
                getSubtotalNeto();

        if (ingresoNeto.signum() <= 0) {

            return null;
        }

        return utilidadBruta
                .multiply(BigDecimal.valueOf(100))
                .divide(
                    ingresoNeto,
                    2,
                    RoundingMode.HALF_UP);
    }

    public BigDecimal getPorcentajeCosto() {

        if (costoVenta == null ||
                !esDescuentoValido()) {

            return null;
        }

        BigDecimal ingresoNeto =
                getSubtotalNeto();

        if (ingresoNeto.signum() <= 0) {

            return null;
        }

        return costoVenta
                .multiply(BigDecimal.valueOf(100))
                .divide(
                    ingresoNeto,
                    2,
                    RoundingMode.HALF_UP);
    }

    public void calcularImportes() {

        calcularSubtotal();
        calcularCostoVenta();
        calcularTotal();

        utilidadBruta = null;
    }

    public boolean puedeRegistrarsePago() {

        return isPendiente() &&
                esMetodoPagoValido() &&
                total != null &&
                total.signum() >= 0;
    }

    public boolean registrarPago() {

        if (!puedeRegistrarsePago()) {

            return false;
        }

        estado = PAGADO;
        fechaPago = LocalDateTime.now();

        return true;
    }

    public boolean puedeCancelarse() {

        return isPendiente() &&
                !tienePedidoAsociado();
    }

    public boolean cancelarVenta() {

        if (!puedeCancelarse()) {

            return false;
        }

        estado = CANCELADO;

        return true;
    }

    public boolean tieneUtilidad() {

        return utilidadBruta != null &&
                utilidadBruta.signum() > 0;
    }

    public boolean tienePerdida() {

        return utilidadBruta != null &&
                utilidadBruta.signum() < 0;
    }

    public boolean esValido() {

        return idUsuario > 0 &&
                (idPedido == null || idPedido > 0) &&
                (idCliente == null || idCliente > 0) &&
                esCanalValido() &&
                esMetodoPagoValido() &&
                (isPendiente() || isPagado()) &&
                subtotal != null &&
                subtotal.signum() >= 0 &&
                esDescuentoValido() &&
                esCostoEnvioValido() &&
                esImpuestoValido() &&
                (costoVenta == null ||
                costoVenta.signum() >= 0) &&
                (folio == null ||
                folio.length() <= 25) &&
                (observaciones == null ||
                observaciones.length() <= 500) &&
                (!esVentaEnLinea() ||
                tienePedidoAsociado()) &&
                (isPagado() == (fechaPago != null));
    }

    @Override
    public String toString() {

        return folio + " - " +
                getNombreCliente() +
                " - $" + total;
    }
}