package modelo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

public class Ingrediente {

    private int idIngrediente;
    private String codigo;
    private String nombre;
    private String categoria;
    private String unidad;
    private BigDecimal existencia = BigDecimal.ZERO;
    private BigDecimal stockMinimo = BigDecimal.ZERO;
    private BigDecimal costoUnitario;
    private String ubicacion;
    private String observaciones;
    private boolean activo = true;
    private LocalDateTime fechaRegistro;

    public static final String DISPONIBLE = "Disponible";
    public static final String STOCK_BAJO = "Stock bajo";
    public static final String AGOTADO = "Agotado";
    public static final String INACTIVO = "Inactivo";

    public Ingrediente() {
    }

    public Ingrediente(int idIngrediente,
                       String codigo,
                       String nombre,
                       String categoria,
                       String unidad,
                       BigDecimal existencia,
                       BigDecimal stockMinimo,
                       BigDecimal costoUnitario,
                       String ubicacion,
                       String observaciones,
                       boolean activo,
                       LocalDateTime fechaRegistro) {

        this.idIngrediente = idIngrediente;
        this.codigo = codigo;
        this.nombre = nombre;
        this.categoria = categoria;
        this.unidad = unidad;
        this.existencia = existencia;
        this.stockMinimo = stockMinimo;
        this.costoUnitario = costoUnitario;
        this.ubicacion = ubicacion;
        this.observaciones = observaciones;
        this.activo = activo;
        this.fechaRegistro = fechaRegistro;
    }

    public int getIdIngrediente() {
        return idIngrediente;
    }

    public void setIdIngrediente(int idIngrediente) {
        this.idIngrediente = idIngrediente;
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

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public String getUnidad() {
        return unidad;
    }

    public void setUnidad(String unidad) {
        this.unidad = unidad;
    }

    public BigDecimal getExistencia() {
        return existencia;
    }

    public void setExistencia(BigDecimal existencia) {
        this.existencia = existencia;
    }

    public BigDecimal getStockMinimo() {
        return stockMinimo;
    }

    public void setStockMinimo(BigDecimal stockMinimo) {
        this.stockMinimo = stockMinimo;
    }

    public BigDecimal getCostoUnitario() {
        return costoUnitario;
    }

    public void setCostoUnitario(BigDecimal costoUnitario) {
        this.costoUnitario = costoUnitario;
    }

    public String getUbicacion() {
        return ubicacion;
    }

    public void setUbicacion(String ubicacion) {
        this.ubicacion = ubicacion;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(
            LocalDateTime fechaRegistro) {

        this.fechaRegistro = fechaRegistro;
    }

    public boolean isAgotado() {

        return existencia != null &&
                existencia.signum() == 0;
    }

    public boolean isStockBajo() {

        return existencia != null &&
                stockMinimo != null &&
                existencia.signum() > 0 &&
                existencia.compareTo(stockMinimo) <= 0;
    }

    public boolean isDisponible() {

        return activo &&
                existencia != null &&
                existencia.signum() > 0;
    }

    public String getEstado() {

        if (!activo) {
            return INACTIVO;
        }

        if (isAgotado()) {
            return AGOTADO;
        }

        if (isStockBajo()) {
            return STOCK_BAJO;
        }

        return DISPONIBLE;
    }

    public BigDecimal getValorInventario() {

        if (existencia == null ||
                costoUnitario == null) {

            return null;
        }

        return existencia.multiply(costoUnitario)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public boolean requiereReposicion() {

        return activo &&
                (isAgotado() || isStockBajo());
    }

    public BigDecimal getCantidadFaltante() {

        if (existencia == null ||
                stockMinimo == null) {

            return null;
        }

        BigDecimal faltante =
                stockMinimo.subtract(existencia);

        return faltante.max(BigDecimal.ZERO)
                .setScale(3, RoundingMode.HALF_UP);
    }

    public boolean esUnidadEntera() {

        return "Pieza".equalsIgnoreCase(unidad) ||
                "Paquete".equalsIgnoreCase(unidad) ||
                "Caja".equalsIgnoreCase(unidad) ||
                "Botella".equalsIgnoreCase(unidad) ||
                "Porción".equalsIgnoreCase(unidad);
    }

    public boolean esUnidadValida() {

        return "Kilogramo".equalsIgnoreCase(unidad) ||
                "Gramo".equalsIgnoreCase(unidad) ||
                "Litro".equalsIgnoreCase(unidad) ||
                "Mililitro".equalsIgnoreCase(unidad) ||
                "Pieza".equalsIgnoreCase(unidad) ||
                "Paquete".equalsIgnoreCase(unidad) ||
                "Caja".equalsIgnoreCase(unidad) ||
                "Botella".equalsIgnoreCase(unidad) ||
                "Porción".equalsIgnoreCase(unidad);
    }

    public boolean esCantidadValida(BigDecimal cantidad) {

        if (cantidad == null ||
                cantidad.signum() <= 0) {

            return false;
        }

        if (esUnidadEntera()) {

            return cantidad.stripTrailingZeros()
                    .scale() <= 0;
        }

        return cantidad.stripTrailingZeros()
                .scale() <= 3;
    }

    public boolean esExistenciaValida() {

        if (existencia == null ||
                existencia.signum() < 0) {

            return false;
        }

        if (esUnidadEntera()) {

            return existencia.stripTrailingZeros()
                    .scale() <= 0;
        }

        return existencia.stripTrailingZeros()
                .scale() <= 3;
    }

    public boolean esStockMinimoValido() {

        if (stockMinimo == null ||
                stockMinimo.signum() < 0) {

            return false;
        }

        if (esUnidadEntera()) {

            return stockMinimo.stripTrailingZeros()
                    .scale() <= 0;
        }

        return stockMinimo.stripTrailingZeros()
                .scale() <= 3;
    }

    public boolean esCostoValido() {

        return costoUnitario == null ||
                (costoUnitario.signum() >= 0 &&
                costoUnitario.stripTrailingZeros()
                        .scale() <= 4);
    }

    public boolean tieneExistenciaSuficiente(
            BigDecimal cantidad) {

        return activo &&
                esCantidadValida(cantidad) &&
                existencia != null &&
                existencia.compareTo(cantidad) >= 0;
    }

    public BigDecimal calcularCostoPromedio(
            BigDecimal cantidadEntrada,
            BigDecimal costoEntrada) {

        if (!esCantidadValida(cantidadEntrada) ||
                costoEntrada == null ||
                costoEntrada.signum() < 0 ||
                !esExistenciaValida()) {

            throw new IllegalArgumentException(
                    "Datos de entrada no validos");
        }

        if (existencia.signum() == 0) {

            return costoEntrada.setScale(
                    4, RoundingMode.HALF_UP);
        }

        if (costoUnitario == null) {

            throw new IllegalStateException(
                    "No se conoce el costo del inventario actual");
        }

        BigDecimal valorActual =
                existencia.multiply(costoUnitario);

        BigDecimal valorEntrada =
                cantidadEntrada.multiply(costoEntrada);

        BigDecimal existenciaTotal =
                existencia.add(cantidadEntrada);

        return valorActual.add(valorEntrada)
                .divide(existenciaTotal, 4,
                        RoundingMode.HALF_UP);
    }

    public boolean registrarEntrada(
            BigDecimal cantidad,
            BigDecimal costoEntrada) {

        if (!activo ||
                !esCantidadValida(cantidad) ||
                costoEntrada == null ||
                costoEntrada.signum() < 0) {

            return false;
        }

        BigDecimal nuevoCosto =
                calcularCostoPromedio(
                        cantidad, costoEntrada);

        existencia = existencia.add(cantidad)
                .setScale(3, RoundingMode.UNNECESSARY);

        costoUnitario = nuevoCosto;

        return true;
    }

    public boolean registrarSalida(
            BigDecimal cantidad) {

        if (!tieneExistenciaSuficiente(cantidad)) {
            return false;
        }

        existencia = existencia.subtract(cantidad)
                .setScale(3, RoundingMode.UNNECESSARY);

        return true;
    }

    public boolean registrarMerma(
            BigDecimal cantidad) {

        return registrarSalida(cantidad);
    }

    public boolean ajustarExistencia(
            BigDecimal nuevaExistencia) {

        if (!activo ||
                nuevaExistencia == null ||
                nuevaExistencia.signum() < 0) {

            return false;
        }

        if (nuevaExistencia.signum() > 0 &&
                !esCantidadValida(nuevaExistencia)) {

            return false;
        }

        existencia = nuevaExistencia.setScale(
                3, RoundingMode.UNNECESSARY);

        return true;
    }

    public BigDecimal calcularCostoCantidad(
            BigDecimal cantidad) {

        if (!esCantidadValida(cantidad) ||
                costoUnitario == null) {

            return null;
        }

        return cantidad.multiply(costoUnitario)
                .setScale(4, RoundingMode.HALF_UP);
    }

    public boolean esValido() {

        return codigo != null &&
                !codigo.isBlank() &&
                codigo.length() <= 20 &&
                nombre != null &&
                !nombre.isBlank() &&
                nombre.length() <= 150 &&
                categoria != null &&
                !categoria.isBlank() &&
                categoria.length() <= 100 &&
                esUnidadValida() &&
                esExistenciaValida() &&
                esStockMinimoValido() &&
                esCostoValido() &&
                (ubicacion == null ||
                ubicacion.length() <= 150) &&
                (observaciones == null ||
                observaciones.length() <= 500);
    }

    @Override
    public String toString() {

        return codigo + " - " + nombre;
    }
}