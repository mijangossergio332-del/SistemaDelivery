package modelo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

public class Pedido {

    private int idPedido;
    private Integer idCliente;
    private Integer idVendedor;
    private String folio;
    private String nombreCliente;
    private String telefono;
    private String tipoEntrega;
    private String direccion;
    private String referencias;
    private String metodoPago;
    private String estadoPago = "Pendiente";
    private String estado = "Pendiente";
    private BigDecimal subtotal = BigDecimal.ZERO;
    private BigDecimal costoEnvio = BigDecimal.ZERO;
    private BigDecimal descuento = BigDecimal.ZERO;
    private BigDecimal total = BigDecimal.ZERO;
    private String observaciones;
    private String motivoCancelacion;
    private LocalDateTime fechaPedido;
    private LocalDateTime fechaActualizacion;
    private LocalDateTime fechaEntrega;
    private Usuario cliente;
    private Usuario vendedor;

    public static final String PENDIENTE = "Pendiente";
    public static final String CONFIRMADO = "Confirmado";
    public static final String EN_PREPARACION = "En preparación";
    public static final String LISTO = "Listo";
    public static final String EN_CAMINO = "En camino";
    public static final String ENTREGADO = "Entregado";
    public static final String CANCELADO = "Cancelado";

    public static final String PAGO_PENDIENTE = "Pendiente";
    public static final String PAGO_POR_VERIFICAR = "Por verificar";
    public static final String PAGO_PAGADO = "Pagado";

    public Pedido() {
    }

    public Pedido(int idPedido,
                  Integer idCliente,
                  Integer idVendedor,
                  String folio,
                  String nombreCliente,
                  String telefono,
                  String tipoEntrega,
                  String direccion,
                  String referencias,
                  String metodoPago,
                  String estadoPago,
                  String estado,
                  BigDecimal subtotal,
                  BigDecimal costoEnvio,
                  BigDecimal total,
                  String observaciones,
                  String motivoCancelacion,
                  LocalDateTime fechaPedido,
                  LocalDateTime fechaActualizacion,
                  LocalDateTime fechaEntrega) {

        this.idPedido = idPedido;
        this.idCliente = idCliente;
        this.idVendedor = idVendedor;
        this.folio = folio;
        this.nombreCliente = nombreCliente;
        this.telefono = telefono;
        this.tipoEntrega = tipoEntrega;
        this.direccion = direccion;
        this.referencias = referencias;
        this.metodoPago = metodoPago;
        this.estadoPago = estadoPago;
        this.estado = estado;
        this.subtotal = subtotal;
        this.costoEnvio = costoEnvio;
        this.total = total;
        this.observaciones = observaciones;
        this.motivoCancelacion = motivoCancelacion;
        this.fechaPedido = fechaPedido;
        this.fechaActualizacion = fechaActualizacion;
        this.fechaEntrega = fechaEntrega;
    }

    public int getIdPedido() {
        return idPedido;
    }

    public void setIdPedido(int idPedido) {
        this.idPedido = idPedido;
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

    public Integer getIdVendedor() {
        return idVendedor;
    }

    public void setIdVendedor(Integer idVendedor) {
        this.idVendedor = idVendedor;

        if (vendedor != null &&
                (idVendedor == null ||
                vendedor.getIdUsuario() != idVendedor)) {

            vendedor = null;
        }
    }

    public String getFolio() {
        return folio;
    }

    public void setFolio(String folio) {
        this.folio = folio;
    }

    public String getNombreCliente() {
        return nombreCliente;
    }

    public void setNombreCliente(String nombreCliente) {
        this.nombreCliente = nombreCliente;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getTipoEntrega() {
        return tipoEntrega;
    }

    public void setTipoEntrega(String tipoEntrega) {
        this.tipoEntrega = tipoEntrega;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getReferencias() {
        return referencias;
    }

    public void setReferencias(String referencias) {
        this.referencias = referencias;
    }

    public String getMetodoPago() {
        return metodoPago;
    }

    public void setMetodoPago(String metodoPago) {
        this.metodoPago = metodoPago;
    }

    public String getEstadoPago() {
        return estadoPago;
    }

    public void setEstadoPago(String estadoPago) {
        this.estadoPago = estadoPago;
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

    public BigDecimal getCostoEnvio() {
        return costoEnvio;
    }

    public void setCostoEnvio(BigDecimal costoEnvio) {
        this.costoEnvio = costoEnvio;
    }

    public BigDecimal getDescuento() {
        return descuento;
    }

    public void setDescuento(BigDecimal descuento) {
        this.descuento = descuento;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public String getMotivoCancelacion() {
        return motivoCancelacion;
    }

    public void setMotivoCancelacion(String motivoCancelacion) {
        this.motivoCancelacion = motivoCancelacion;
    }

    public LocalDateTime getFechaPedido() {
        return fechaPedido;
    }

    public void setFechaPedido(LocalDateTime fechaPedido) {
        this.fechaPedido = fechaPedido;
    }

    public LocalDateTime getFechaActualizacion() {
        return fechaActualizacion;
    }

    public void setFechaActualizacion(
            LocalDateTime fechaActualizacion) {

        this.fechaActualizacion = fechaActualizacion;
    }

    public LocalDateTime getFechaEntrega() {
        return fechaEntrega;
    }

    public void setFechaEntrega(LocalDateTime fechaEntrega) {
        this.fechaEntrega = fechaEntrega;
    }

    public Usuario getCliente() {
        return cliente;
    }

    public void setCliente(Usuario cliente) {
        this.cliente = cliente;

        if (cliente != null) {
            this.idCliente = cliente.getIdUsuario();
            this.nombreCliente = cliente.getNombre();
        }
    }

    public Usuario getVendedor() {
        return vendedor;
    }

    public void setVendedor(Usuario vendedor) {
        this.vendedor = vendedor;

        this.idVendedor = vendedor != null
                ? vendedor.getIdUsuario() : null;
    }

    public String getNombreVendedor() {

        return vendedor != null
                ? vendedor.getNombre() : null;
    }

    public boolean esDomicilio() {
        return "Domicilio".equalsIgnoreCase(tipoEntrega);
    }

    public boolean esParaRecoger() {
        return "Recoger".equalsIgnoreCase(tipoEntrega);
    }

    public boolean esTipoEntregaValido() {
        return esDomicilio() || esParaRecoger();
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

    public boolean isPagoPendiente() {
        return PAGO_PENDIENTE.equals(estadoPago);
    }

    public boolean isPagoPorVerificar() {
        return PAGO_POR_VERIFICAR.equals(estadoPago);
    }

    public boolean isPagado() {
        return PAGO_PAGADO.equals(estadoPago);
    }

    public boolean isPendiente() {
        return PENDIENTE.equals(estado);
    }

    public boolean isConfirmado() {
        return CONFIRMADO.equals(estado);
    }

    public boolean isEnPreparacion() {
        return EN_PREPARACION.equals(estado);
    }

    public boolean isListo() {
        return LISTO.equals(estado);
    }

    public boolean isEnCamino() {
        return EN_CAMINO.equals(estado);
    }

    public boolean isEntregado() {
        return ENTREGADO.equals(estado);
    }

    public boolean isCancelado() {
        return CANCELADO.equals(estado);
    }

    public boolean isFinalizado() {
        return isEntregado() || isCancelado();
    }

    public boolean esEstadoValido() {

        return isPendiente() ||
                isConfirmado() ||
                isEnPreparacion() ||
                isListo() ||
                isEnCamino() ||
                isEntregado() ||
                isCancelado();
    }

    public BigDecimal calcularTotal() {

        if (subtotal == null ||
                costoEnvio == null ||
                descuento == null) {

            throw new IllegalStateException(
                    "Importes incompletos");
        }

        if (subtotal.signum() < 0 ||
                costoEnvio.signum() < 0) {

            throw new IllegalArgumentException(
                    "Importes no validos");
        }

        if (descuento.signum() != 0) {

            throw new IllegalArgumentException(
                    "No se admiten descuentos en pedidos");
        }

        if (!esTipoEntregaValido()) {

            throw new IllegalArgumentException(
                    "Tipo de entrega no valido");
        }

        BigDecimal envio = esParaRecoger()
                ? BigDecimal.ZERO : costoEnvio;

        total = subtotal.add(envio)
                .setScale(2, RoundingMode.HALF_UP);

        return total;
    }

    public String getSiguienteEstado() {

        if (estado == null) {
            return null;
        }

        return switch (estado) {

            case PENDIENTE -> CONFIRMADO;

            case CONFIRMADO -> EN_PREPARACION;

            case EN_PREPARACION -> LISTO;

            case LISTO -> esDomicilio()
                    ? EN_CAMINO
                    : esParaRecoger() ? ENTREGADO : null;

            case EN_CAMINO -> ENTREGADO;

            default -> null;
        };
    }

    public boolean puedeCambiarEstado(String nuevoEstado) {

        if (nuevoEstado == null || isFinalizado()) {
            return false;
        }

        return nuevoEstado.equals(getSiguienteEstado());
    }

    public boolean avanzarEstado() {

        String siguienteEstado = getSiguienteEstado();

        if (siguienteEstado == null) {
            return false;
        }

        estado = siguienteEstado;
        fechaActualizacion = LocalDateTime.now();

        if (isEntregado()) {
            fechaEntrega = fechaActualizacion;
        }

        return true;
    }

    public boolean puedeCancelarse() {

        return (isPendiente() || isConfirmado()) &&
                isPagoPendiente();
    }

    public boolean cancelarPedido(String motivo) {

        if (!puedeCancelarse() ||
                motivo == null ||
                motivo.isBlank() ||
                motivo.length() > 500) {

            return false;
        }

        estado = CANCELADO;
        motivoCancelacion = motivo.trim();
        fechaActualizacion = LocalDateTime.now();

        return true;
    }

    public boolean puedeVerificarsePago() {

        return !isCancelado() &&
                isPagoPendiente();
    }

    public boolean marcarPagoPorVerificar() {

        if (!puedeVerificarsePago()) {
            return false;
        }

        estadoPago = PAGO_POR_VERIFICAR;
        fechaActualizacion = LocalDateTime.now();

        return true;
    }

    public boolean puedeRegistrarsePago() {

        return !isCancelado() &&
                esMetodoPagoValido() &&
                (isPagoPendiente() || isPagoPorVerificar()) &&
                total != null &&
                total.signum() >= 0;
    }

    public boolean registrarPago() {

        if (!puedeRegistrarsePago()) {
            return false;
        }

        estadoPago = PAGO_PAGADO;
        fechaActualizacion = LocalDateTime.now();

        return true;
    }

    public boolean tieneDatosEntregaValidos() {

        if (esParaRecoger()) {
            return true;
        }

        return esDomicilio() &&
                direccion != null &&
                !direccion.isBlank() &&
                direccion.length() <= 300 &&
                telefono != null &&
                telefono.matches("\\d{10}");
    }

    public boolean esValido() {

        return idCliente != null &&
                idCliente > 0 &&
                esTipoEntregaValido() &&
                esMetodoPagoValido() &&
                tieneDatosEntregaValidos() &&
                esEstadoValido() &&
                subtotal != null &&
                subtotal.signum() >= 0 &&
                costoEnvio != null &&
                costoEnvio.signum() >= 0 &&
                descuento != null &&
                descuento.signum() == 0;
    }

    @Override
    public String toString() {
        return folio + " - " + nombreCliente;
    }
}