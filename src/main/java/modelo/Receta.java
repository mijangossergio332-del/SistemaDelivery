package modelo;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class Receta {

    private int idReceta;
    private int idProducto;
    private int idIngrediente;
    private BigDecimal cantidad;
    private Producto producto;
    private Ingrediente ingrediente;

    public Receta() {
    }

    public Receta(int idReceta, int idProducto,
                  int idIngrediente, BigDecimal cantidad) {

        this.idReceta = idReceta;
        this.idProducto = idProducto;
        this.idIngrediente = idIngrediente;
        this.cantidad = cantidad;
    }

    public int getIdReceta() {
        return idReceta;
    }

    public void setIdReceta(int idReceta) {
        this.idReceta = idReceta;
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

    public int getIdIngrediente() {
        return idIngrediente;
    }

    public void setIdIngrediente(int idIngrediente) {
        this.idIngrediente = idIngrediente;

        if (ingrediente != null &&
                ingrediente.getIdIngrediente() != idIngrediente) {
            ingrediente = null;
        }
    }

    public BigDecimal getCantidad() {
        return cantidad;
    }

    public void setCantidad(BigDecimal cantidad) {
        this.cantidad = cantidad;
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

    public Ingrediente getIngrediente() {
        return ingrediente;
    }

    public void setIngrediente(Ingrediente ingrediente) {
        this.ingrediente = ingrediente;

        if (ingrediente != null) {
            this.idIngrediente = ingrediente.getIdIngrediente();
        }
    }

    public String getNombreIngrediente() {

        if (ingrediente == null) {
            return null;
        }

        return ingrediente.getNombre();
    }

    public String getUnidad() {

        if (ingrediente == null) {
            return null;
        }

        return ingrediente.getUnidad();
    }

    public BigDecimal getCostoIngrediente() {

        if (ingrediente == null ||
                ingrediente.getCostoUnitario() == null ||
                cantidad == null) {
            return null;
        }

        return cantidad.multiply(ingrediente.getCostoUnitario())
                .setScale(4, RoundingMode.HALF_UP);
    }

    public BigDecimal calcularCantidadNecesaria(
            int cantidadProductos) {

        if (cantidad == null || cantidadProductos <= 0) {
            return null;
        }

        return cantidad.multiply(
                BigDecimal.valueOf(cantidadProductos));
    }

    public boolean tieneExistenciaSuficiente(
            int cantidadProductos) {

        if (ingrediente == null) {
            return false;
        }

        BigDecimal cantidadNecesaria =
                calcularCantidadNecesaria(cantidadProductos);

        return cantidadNecesaria != null &&
                ingrediente.tieneExistenciaSuficiente(
                        cantidadNecesaria);
    }

    public boolean esCantidadValida() {
        return cantidad != null &&
                cantidad.signum() > 0;
    }

    @Override
    public String toString() {

        return getNombreIngrediente() + " - " +
                cantidad + " " + getUnidad();
    }
}