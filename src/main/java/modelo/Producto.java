package modelo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

public class Producto {

    private int idProducto;
    private int idCategoria;
    private String codigo;
    private String nombre;
    private String descripcion;
    private String presentacion;
    private BigDecimal precio;
    private BigDecimal costo;
    private String imagen;
    private int maxToppings;
    private String estado = "Disponible";
    private LocalDateTime fechaRegistro;
    private LocalDateTime fechaActualizacion;
    private Categoria categoria;

    public Producto() {
    }

    public Producto(int idProducto, int idCategoria,
                    String codigo, String nombre,
                    String descripcion, String presentacion,
                    BigDecimal precio, BigDecimal costo,
                    String imagen, int maxToppings,
                    String estado, LocalDateTime fechaRegistro,
                    LocalDateTime fechaActualizacion) {

        this.idProducto = idProducto;
        this.idCategoria = idCategoria;
        this.codigo = codigo;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.presentacion = presentacion;
        this.precio = precio;
        this.costo = costo;
        this.imagen = imagen;
        this.maxToppings = maxToppings;
        this.estado = estado;
        this.fechaRegistro = fechaRegistro;
        this.fechaActualizacion = fechaActualizacion;
    }

    public int getIdProducto() {
        return idProducto;
    }

    public void setIdProducto(int idProducto) {
        this.idProducto = idProducto;
    }

    public int getIdCategoria() {
        return idCategoria;
    }

    public void setIdCategoria(int idCategoria) {
        this.idCategoria = idCategoria;

        if (categoria != null &&
                categoria.getIdCategoria() != idCategoria) {
            categoria = null;
        }
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getPresentacion() {
        return presentacion;
    }

    public void setPresentacion(String presentacion) {
        this.presentacion = presentacion;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public void setPrecio(BigDecimal precio) {
        this.precio = precio;
    }

    public BigDecimal getCosto() {
        return costo;
    }

    public void setCosto(BigDecimal costo) {
        this.costo = costo;
    }

    public String getImagen() {
        return imagen;
    }

    public void setImagen(String imagen) {
        this.imagen = imagen;
    }

    public int getMaxToppings() {
        return maxToppings;
    }

    public void setMaxToppings(int maxToppings) {
        this.maxToppings = maxToppings;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(LocalDateTime fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }

    public LocalDateTime getFechaActualizacion() {
        return fechaActualizacion;
    }

    public void setFechaActualizacion(
            LocalDateTime fechaActualizacion) {

        this.fechaActualizacion = fechaActualizacion;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;

        if (categoria != null) {
            this.idCategoria = categoria.getIdCategoria();
        }
    }

    public boolean isDisponible() {
        return "Disponible".equals(estado);
    }

    public boolean isAgotado() {
        return "Agotado".equals(estado);
    }

    public boolean isInactivo() {
        return "Inactivo".equals(estado);
    }

    public boolean permiteToppings() {
        return maxToppings > 0;
    }

    public BigDecimal getUtilidadBruta() {

        if (precio == null || costo == null) {
            return null;
        }

        return precio.subtract(costo)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getPorcentajeCosto() {

        if (precio == null || costo == null ||
                precio.signum() <= 0) {
            return null;
        }

        return costo.multiply(BigDecimal.valueOf(100))
                .divide(precio, 2, RoundingMode.HALF_UP);
    }

    public BigDecimal getMargenBruto() {

        if (precio == null || costo == null ||
                precio.signum() <= 0) {
            return null;
        }

        return precio.subtract(costo)
                .multiply(BigDecimal.valueOf(100))
                .divide(precio, 2, RoundingMode.HALF_UP);
    }

    @Override
    public String toString() {
        return nombre;
    }
}