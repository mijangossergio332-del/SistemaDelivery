package modelo;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class DetallePedidoOpcion {

    private int idDetallePedidoOpcion;
    private int idDetallePedido;
    private int idOpcion;
    private int cantidad = 1;
    private BigDecimal precioExtra = BigDecimal.ZERO;
    private DetallePedido detallePedido;
    private Opcion opcion;

    public DetallePedidoOpcion() {
    }

    public DetallePedidoOpcion(int idDetallePedidoOpcion,
                              int idDetallePedido,
                              int idOpcion,
                              int cantidad,
                              BigDecimal precioExtra) {

        this.idDetallePedidoOpcion = idDetallePedidoOpcion;
        this.idDetallePedido = idDetallePedido;
        this.idOpcion = idOpcion;
        this.cantidad = cantidad;
        this.precioExtra = precioExtra;
    }

    public int getIdDetallePedidoOpcion() {
        return idDetallePedidoOpcion;
    }

    public void setIdDetallePedidoOpcion(
            int idDetallePedidoOpcion) {
        this.idDetallePedidoOpcion = idDetallePedidoOpcion;
    }

    public int getIdDetallePedido() {
        return idDetallePedido;
    }

    public void setIdDetallePedido(int idDetallePedido) {
        this.idDetallePedido = idDetallePedido;

        if (detallePedido != null &&
                detallePedido.getIdDetallePedido() != idDetallePedido) {
            detallePedido = null;
        }
    }

    public int getIdOpcion() {
        return idOpcion;
    }

    public void setIdOpcion(int idOpcion) {
        this.idOpcion = idOpcion;

        if (opcion != null &&
                opcion.getIdOpcion() != idOpcion) {
            opcion = null;
        }
    }

    public int getCantidad() {
        return cantidad;
    }

    public void setCantidad(int cantidad) {
        this.cantidad = cantidad;
    }

    public BigDecimal getPrecioExtra() {
        return precioExtra;
    }

    public void setPrecioExtra(BigDecimal precioExtra) {
        this.precioExtra = precioExtra;
    }

    public DetallePedido getDetallePedido() {
        return detallePedido;
    }

    public void setDetallePedido(DetallePedido detallePedido) {
        this.detallePedido = detallePedido;

        if (detallePedido != null) {
            this.idDetallePedido =
                    detallePedido.getIdDetallePedido();
        }
    }

    public Opcion getOpcion() {
        return opcion;
    }

    public void setOpcion(Opcion opcion) {
        this.opcion = opcion;

        if (opcion != null) {
            this.idOpcion = opcion.getIdOpcion();
        }
    }

    public String getNombreOpcion() {
        return opcion != null
                ? opcion.getNombre() : null;
    }

    public String getTipoOpcion() {
        return opcion != null
                ? opcion.getTipo() : null;
    }

    public boolean esTopping() {
        return opcion != null &&
                opcion.esTopping();
    }

    public boolean esSalsa() {
        return opcion != null &&
                opcion.esSalsa();
    }

    public boolean esJarabe() {
        return opcion != null &&
                opcion.esJarabe();
    }

    public boolean esCantidadValida() {
        return cantidad > 0;
    }

    public boolean esPrecioValido() {
        return precioExtra != null &&
                precioExtra.signum() >= 0;
    }

    public boolean isDisponible() {
        return opcion != null &&
                opcion.isActivo();
    }

    public boolean tieneCostoExtra() {
        return precioExtra != null &&
                precioExtra.signum() > 0;
    }

    public BigDecimal calcularSubtotal() {

        if (!esCantidadValida() || !esPrecioValido()) {
            throw new IllegalArgumentException(
                    "Cantidad o precio extra no valido");
        }

        return precioExtra
                .multiply(BigDecimal.valueOf(cantidad))
                .setScale(2, RoundingMode.HALF_UP);
    }

    public boolean esValido() {
        return idDetallePedido > 0 &&
                idOpcion > 0 &&
                esCantidadValida() &&
                esPrecioValido() &&
                isDisponible();
    }

    @Override
    public String toString() {
        return cantidad + " x " + getNombreOpcion();
    }
}