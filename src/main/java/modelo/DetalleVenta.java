package modelo;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class DetalleVenta {

    private int idDetalleVenta;
    private int idVenta;
    private int idProducto;
    private int cantidad = 1;
    private BigDecimal precioUnitario = BigDecimal.ZERO;
    private BigDecimal costoUnitario;
    private BigDecimal importe = BigDecimal.ZERO;
    private BigDecimal costoTotal;

    private Venta venta;
    private Producto producto;

    public DetalleVenta() {
    }

    public DetalleVenta(
            int idDetalleVenta,
            int idVenta,
            int idProducto,
            int cantidad,
            BigDecimal precioUnitario,
            BigDecimal costoUnitario,
            BigDecimal importe,
            BigDecimal costoTotal) {

        this.idDetalleVenta = idDetalleVenta;
        this.idVenta = idVenta;
        this.idProducto = idProducto;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
        this.costoUnitario = costoUnitario;
        this.importe = importe;
        this.costoTotal = costoTotal;
    }

    public int getIdDetalleVenta() {
        return idDetalleVenta;
    }

    public void setIdDetalleVenta(int idDetalleVenta) {
        this.idDetalleVenta = idDetalleVenta;
    }

    public int getIdVenta() {
        return idVenta;
    }

    public void setIdVenta(int idVenta) {
        this.idVenta = idVenta;

        if (venta != null &&
                venta.getIdVenta() != idVenta) {

            venta = null;
        }
    }

    public int getIdProducto() {
        return idProducto;
    }

    public void setIdProducto(int idProducto) {
        this.idProducto = idProducto;

        if (producto != null &&
                producto.getIdProducto() != idProducto) {

            producto = null;
        }
    }

    public int getCantidad() {
        return cantidad;
    }

    public void setCantidad(int cantidad) {
        this.cantidad = cantidad;
    }

    public BigDecimal getPrecioUnitario() {
        return precioUnitario;
    }

    public void setPrecioUnitario(
            BigDecimal precioUnitario) {

        this.precioUnitario = precioUnitario;
    }

    public BigDecimal getCostoUnitario() {
        return costoUnitario;
    }

    public void setCostoUnitario(
            BigDecimal costoUnitario) {

        this.costoUnitario = costoUnitario;
    }

    public BigDecimal getImporte() {
        return importe;
    }

    public void setImporte(BigDecimal importe) {
        this.importe = importe;
    }

    public BigDecimal getSubtotal() {
        return importe;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.importe = subtotal;
    }

    public BigDecimal getCostoTotal() {
        return costoTotal;
    }

    public void setCostoTotal(BigDecimal costoTotal) {
        this.costoTotal = costoTotal;
    }

    public Venta getVenta() {
        return venta;
    }

    public void setVenta(Venta venta) {
        this.venta = venta;

        if (venta != null) {
            this.idVenta = venta.getIdVenta();
        }
    }

    public Producto getProducto() {
        return producto;
    }

    public void setProducto(Producto producto) {
        this.producto = producto;

        if (producto != null) {
            this.idProducto = producto.getIdProducto();
        }
    }

    public String getNombreProducto() {

        return producto != null
                ? producto.getNombre()
                : "Producto #" + idProducto;
    }

    public String getCodigoProducto() {

        return producto != null
                ? producto.getCodigo() : null;
    }

    public boolean esCantidadValida() {

        return cantidad > 0;
    }

    public boolean esPrecioValido() {

        return precioUnitario != null &&
                precioUnitario.signum() >= 0 &&
                precioUnitario.stripTrailingZeros()
                        .scale() <= 2 &&
                precioUnitario.compareTo(
                    new BigDecimal("9999999999.99")) <= 0;
    }

    public boolean esCostoValido() {

        return costoUnitario == null ||
                (costoUnitario.signum() >= 0 &&
                costoUnitario.stripTrailingZeros()
                        .scale() <= 4 &&
                costoUnitario.compareTo(
                    new BigDecimal("9999999999.9999")) <= 0);
    }

    public boolean tieneCostoRegistrado() {

        return costoUnitario != null &&
                esCostoValido();
    }

    public BigDecimal calcularImporte() {

        if (!esCantidadValida() ||
                !esPrecioValido()) {

            throw new IllegalArgumentException(
                    "Cantidad o precio no valido");
        }

        importe = precioUnitario
                .multiply(BigDecimal.valueOf(cantidad))
                .setScale(2, RoundingMode.HALF_UP);

        return importe;
    }

    public BigDecimal calcularSubtotal() {

        return calcularImporte();
    }

    public BigDecimal calcularCostoTotal() {

        if (!esCantidadValida() ||
                !esCostoValido()) {

            throw new IllegalArgumentException(
                    "Cantidad o costo no valido");
        }

        if (costoUnitario == null) {

            costoTotal = null;

            return null;
        }

        costoTotal = costoUnitario
                .multiply(BigDecimal.valueOf(cantidad))
                .setScale(2, RoundingMode.HALF_UP);

        return costoTotal;
    }

    public BigDecimal getUtilidadUnitaria() {

        if (!esPrecioValido() ||
                !tieneCostoRegistrado()) {

            return null;
        }

        return precioUnitario
                .subtract(costoUnitario)
                .setScale(4, RoundingMode.HALF_UP);
    }

    public BigDecimal getUtilidadBruta() {

        if (!esCantidadValida() ||
                !esPrecioValido() ||
                !tieneCostoRegistrado()) {

            return null;
        }

        return calcularImporte()
                .subtract(calcularCostoTotal())
                .setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getMargenBruto() {

        BigDecimal utilidad = getUtilidadBruta();

        if (utilidad == null ||
                importe.signum() <= 0) {

            return null;
        }

        return utilidad
                .multiply(BigDecimal.valueOf(100))
                .divide(
                    importe,
                    2,
                    RoundingMode.HALF_UP);
    }

    public BigDecimal getPorcentajeCosto() {

        if (!esPrecioValido() ||
                !tieneCostoRegistrado() ||
                precioUnitario.signum() <= 0) {

            return null;
        }

        return costoUnitario
                .multiply(BigDecimal.valueOf(100))
                .divide(
                    precioUnitario,
                    2,
                    RoundingMode.HALF_UP);
    }

    public BigDecimal getRentabilidadSobreCosto() {

        BigDecimal utilidad = getUtilidadBruta();

        if (utilidad == null ||
                costoTotal == null ||
                costoTotal.signum() <= 0) {

            return null;
        }

        return utilidad
                .multiply(BigDecimal.valueOf(100))
                .divide(
                    costoTotal,
                    2,
                    RoundingMode.HALF_UP);
    }

    public boolean tieneUtilidad() {

        BigDecimal utilidad = getUtilidadBruta();

        return utilidad != null &&
                utilidad.signum() > 0;
    }

    public boolean tienePerdida() {

        BigDecimal utilidad = getUtilidadBruta();

        return utilidad != null &&
                utilidad.signum() < 0;
    }

    public boolean estaEnPuntoEquilibrio() {

        BigDecimal utilidad = getUtilidadBruta();

        return utilidad != null &&
                utilidad.signum() == 0;
    }

    public void calcularImportes() {

        calcularImporte();
        calcularCostoTotal();
    }

    public boolean aumentarCantidad(int cantidadAdicional) {

        if (cantidadAdicional <= 0 ||
                !esCantidadValida() ||
                !esPrecioValido() ||
                !esCostoValido() ||
                cantidad > Integer.MAX_VALUE
                        - cantidadAdicional) {

            return false;
        }

        cantidad += cantidadAdicional;

        calcularImportes();

        return true;
    }

    public boolean disminuirCantidad(int cantidadReducida) {

        if (cantidadReducida <= 0 ||
                cantidadReducida >= cantidad ||
                !esPrecioValido() ||
                !esCostoValido()) {

            return false;
        }

        cantidad -= cantidadReducida;

        calcularImportes();

        return true;
    }

    public boolean esValido() {

        if (idProducto <= 0 ||
                !esCantidadValida() ||
                !esPrecioValido() ||
                !esCostoValido()) {

            return false;
        }

        BigDecimal limite =
                new BigDecimal("999999999999.99");

        BigDecimal importeCalculado =
                calcularImporte();

        BigDecimal costoCalculado =
                calcularCostoTotal();

        return importeCalculado.compareTo(limite) <= 0 &&
                (costoCalculado == null ||
                costoCalculado.compareTo(limite) <= 0);
    }

    @Override
    public String toString() {

        return cantidad + " x " +
                getNombreProducto() +
                " - $" + importe;
    }
}