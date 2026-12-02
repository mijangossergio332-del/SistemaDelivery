package modelo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public class DetallePedido {

    private int idDetallePedido;
    private int idPedido;
    private int idProducto;
    private int cantidad = 1;
    private BigDecimal precioUnitario = BigDecimal.ZERO;
    private BigDecimal costoUnitario;
    private BigDecimal precioExtras = BigDecimal.ZERO;
    private BigDecimal subtotal = BigDecimal.ZERO;
    private String observaciones;
    private Pedido pedido;
    private Producto producto;

    private List<DetallePedidoOpcion> opciones =
            new ArrayList<>();

    public DetallePedido() {
    }

    public DetallePedido(int idDetallePedido,
                         int idPedido,
                         int idProducto,
                         int cantidad,
                         BigDecimal precioUnitario,
                         BigDecimal costoUnitario,
                         BigDecimal precioExtras,
                         BigDecimal subtotal,
                         String observaciones) {

        this.idDetallePedido = idDetallePedido;
        this.idPedido = idPedido;
        this.idProducto = idProducto;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
        this.costoUnitario = costoUnitario;
        this.precioExtras = precioExtras;
        this.subtotal = subtotal;
        this.observaciones = observaciones;
    }

    public int getIdDetallePedido() {
        return idDetallePedido;
    }

    public void setIdDetallePedido(int idDetallePedido) {
        this.idDetallePedido = idDetallePedido;
    }

    public int getIdPedido() {
        return idPedido;
    }

    public void setIdPedido(int idPedido) {
        this.idPedido = idPedido;

        if (pedido != null &&
                pedido.getIdPedido() != idPedido) {

            pedido = null;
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

    public BigDecimal getPrecioExtras() {
        return precioExtras;
    }

    public void setPrecioExtras(
            BigDecimal precioExtras) {

        this.precioExtras = precioExtras;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public Pedido getPedido() {
        return pedido;
    }

    public void setPedido(Pedido pedido) {
        this.pedido = pedido;

        if (pedido != null) {
            this.idPedido = pedido.getIdPedido();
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

    public List<DetallePedidoOpcion> getOpciones() {
        return new ArrayList<>(opciones);
    }

    public void setOpciones(
            List<DetallePedidoOpcion> opciones) {

        this.opciones = opciones != null
                ? new ArrayList<>(opciones)
                : new ArrayList<>();

        calcularPrecioExtras();
    }

    public String getNombreProducto() {

        return producto != null
                ? producto.getNombre() : null;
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
                precioUnitario.signum() >= 0;
    }

    public boolean esCostoValido() {

        return costoUnitario != null &&
                costoUnitario.signum() >= 0;
    }

    public boolean esPrecioExtrasValido() {

        return precioExtras != null &&
                precioExtras.signum() >= 0;
    }

    public boolean tieneOpciones() {
        return !opciones.isEmpty();
    }

    public void agregarOpcion(
            DetallePedidoOpcion opcion) {

        if (opcion == null ||
                opcion.getCantidad() <= 0 ||
                opcion.getPrecioExtra() == null ||
                opcion.getPrecioExtra().signum() < 0) {

            throw new IllegalArgumentException(
                    "Opcion no valida");
        }

        opciones.add(opcion);

        calcularPrecioExtras();
        calcularSubtotal();
    }

    public boolean eliminarOpcion(int idOpcion) {

        boolean eliminada = opciones.removeIf(
                opcion -> opcion.getIdOpcion() == idOpcion);

        if (eliminada) {

            calcularPrecioExtras();
            calcularSubtotal();
        }

        return eliminada;
    }

    public void limpiarOpciones() {

        opciones.clear();

        precioExtras = BigDecimal.ZERO;

        calcularSubtotal();
    }

    public BigDecimal calcularPrecioExtras() {

        BigDecimal totalExtras = BigDecimal.ZERO;

        for (DetallePedidoOpcion opcion : opciones) {

            if (opcion == null ||
                    opcion.getCantidad() <= 0 ||
                    opcion.getPrecioExtra() == null ||
                    opcion.getPrecioExtra().signum() < 0) {

                throw new IllegalArgumentException(
                        "Datos de opcion no validos");
            }

            BigDecimal importeOpcion =
                    opcion.getPrecioExtra()
                            .multiply(
                                BigDecimal.valueOf(
                                    opcion.getCantidad()));

            totalExtras = totalExtras.add(importeOpcion);
        }

        precioExtras = totalExtras.setScale(
                2, RoundingMode.HALF_UP);

        return precioExtras;
    }

    public BigDecimal getPrecioUnitarioFinal() {

        if (!esPrecioValido() ||
                !esPrecioExtrasValido()) {

            throw new IllegalStateException(
                    "Precios no validos");
        }

        return precioUnitario.add(precioExtras)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getImporteBase() {

        if (!esCantidadValida() ||
                !esPrecioValido()) {

            throw new IllegalArgumentException(
                    "Cantidad o precio no valido");
        }

        return precioUnitario
                .multiply(BigDecimal.valueOf(cantidad))
                .setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getImporteExtras() {

        if (!esCantidadValida() ||
                !esPrecioExtrasValido()) {

            throw new IllegalArgumentException(
                    "Cantidad o extras no validos");
        }

        return precioExtras
                .multiply(BigDecimal.valueOf(cantidad))
                .setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calcularSubtotal() {

        if (!esCantidadValida() ||
                !esPrecioValido() ||
                !esPrecioExtrasValido()) {

            throw new IllegalArgumentException(
                    "Datos del detalle no validos");
        }

        subtotal = precioUnitario
                .add(precioExtras)
                .multiply(BigDecimal.valueOf(cantidad))
                .setScale(2, RoundingMode.HALF_UP);

        return subtotal;
    }

    public BigDecimal getCostoTotal() {

        if (!esCantidadValida() ||
                !esCostoValido()) {

            return null;
        }

        return costoUnitario
                .multiply(BigDecimal.valueOf(cantidad))
                .setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getUtilidadUnitaria() {

        if (!esPrecioValido() ||
                !esPrecioExtrasValido() ||
                !esCostoValido()) {

            return null;
        }

        return getPrecioUnitarioFinal()
                .subtract(costoUnitario)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getUtilidadBruta() {

        if (!esCantidadValida() ||
                !esPrecioValido() ||
                !esPrecioExtrasValido() ||
                !esCostoValido()) {

            return null;
        }

        return calcularSubtotal()
                .subtract(getCostoTotal())
                .setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getMargenBruto() {

        if (!esPrecioValido() ||
                !esPrecioExtrasValido() ||
                !esCostoValido()) {

            return null;
        }

        BigDecimal precioFinal =
                getPrecioUnitarioFinal();

        if (precioFinal.signum() <= 0) {
            return null;
        }

        return precioFinal
                .subtract(costoUnitario)
                .multiply(BigDecimal.valueOf(100))
                .divide(precioFinal, 2,
                        RoundingMode.HALF_UP);
    }

    public BigDecimal getPorcentajeCosto() {

        if (!esPrecioValido() ||
                !esPrecioExtrasValido() ||
                !esCostoValido()) {

            return null;
        }

        BigDecimal precioFinal =
                getPrecioUnitarioFinal();

        if (precioFinal.signum() <= 0) {
            return null;
        }

        return costoUnitario
                .multiply(BigDecimal.valueOf(100))
                .divide(precioFinal, 2,
                        RoundingMode.HALF_UP);
    }

    public int contarToppings() {

        int total = 0;

        for (DetallePedidoOpcion opcion : opciones) {

            if (opcion.getOpcion() != null &&
                    opcion.getOpcion().esTopping()) {

                total += opcion.getCantidad();
            }
        }

        return total;
    }

    public int contarSalsas() {

        int total = 0;

        for (DetallePedidoOpcion opcion : opciones) {

            if (opcion.getOpcion() != null &&
                    opcion.getOpcion().esSalsa()) {

                total += opcion.getCantidad();
            }
        }

        return total;
    }

    public int contarJarabes() {

        int total = 0;

        for (DetallePedidoOpcion opcion : opciones) {

            if (opcion.getOpcion() != null &&
                    opcion.getOpcion().esJarabe()) {

                total += opcion.getCantidad();
            }
        }

        return total;
    }

    public boolean esLimiteToppingsValido() {

        if (producto == null) {
            return false;
        }

        return contarToppings() <=
                producto.getMaxToppings();
    }

    public boolean esLimiteOpcionesValido() {

        return esLimiteToppingsValido() &&
                contarSalsas() <= 1 &&
                contarJarabes() <= 1;
    }

    public boolean tieneObservaciones() {

        return observaciones != null &&
                !observaciones.isBlank();
    }

    public boolean esValido() {

        return idProducto > 0 &&
                esCantidadValida() &&
                esPrecioValido() &&
                esPrecioExtrasValido() &&
                (costoUnitario == null ||
                esCostoValido()) &&
                (observaciones == null ||
                observaciones.length() <= 300);
    }

    @Override
    public String toString() {

        return cantidad + " x " +
                getNombreProducto() +
                " - $" + subtotal;
    }
}