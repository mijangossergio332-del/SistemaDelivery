package modelo;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class DetalleCompra {

    private int idDetalleCompra;
    private int idCompra;
    private int idIngrediente;

    private BigDecimal cantidad = BigDecimal.ZERO;
    private BigDecimal costoUnitario = BigDecimal.ZERO;
    private BigDecimal importe = BigDecimal.ZERO;

    private Ingrediente ingrediente;

    public DetalleCompra() {
    }

    public DetalleCompra(
            int idDetalleCompra,
            int idCompra,
            int idIngrediente,
            BigDecimal cantidad,
            BigDecimal costoUnitario,
            BigDecimal importe) {

        this.idDetalleCompra = idDetalleCompra;
        this.idCompra = idCompra;
        this.idIngrediente = idIngrediente;
        this.cantidad = cantidad;
        this.costoUnitario = costoUnitario;
        this.importe = importe;
    }

    public DetalleCompra(
            int idIngrediente,
            BigDecimal cantidad,
            BigDecimal costoUnitario) {

        this.idIngrediente = idIngrediente;
        this.cantidad = cantidad;
        this.costoUnitario = costoUnitario;

        calcularImporte();
    }

    public int getIdDetalleCompra() {
        return idDetalleCompra;
    }

    public void setIdDetalleCompra(int idDetalleCompra) {
        this.idDetalleCompra = idDetalleCompra;
    }

    public int getIdCompra() {
        return idCompra;
    }

    public void setIdCompra(int idCompra) {
        this.idCompra = idCompra;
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

    public BigDecimal getCostoUnitario() {
        return costoUnitario;
    }

    public void setCostoUnitario(BigDecimal costoUnitario) {
        this.costoUnitario = costoUnitario;
    }

    public BigDecimal getImporte() {
        return importe;
    }

    public void setImporte(BigDecimal importe) {
        this.importe = importe;
    }

    public Ingrediente getIngrediente() {
        return ingrediente;
    }

    public void setIngrediente(Ingrediente ingrediente) {

        this.ingrediente = ingrediente;

        if (ingrediente != null) {

            this.idIngrediente =
                    ingrediente.getIdIngrediente();
        }
    }

    public String getNombreIngrediente() {

        return ingrediente != null
                ? ingrediente.getNombre()
                : "Ingrediente #" + idIngrediente;
    }

    public String getCodigoIngrediente() {

        return ingrediente != null
                ? ingrediente.getCodigo()
                : null;
    }

    public String getUnidad() {

        return ingrediente != null
                ? ingrediente.getUnidad()
                : null;
    }

    public String getCategoriaIngrediente() {

        return ingrediente != null
                ? ingrediente.getCategoria()
                : null;
    }

    public BigDecimal getExistenciaActual() {

        if (ingrediente == null ||
                ingrediente.getExistencia() == null) {

            return BigDecimal.ZERO;
        }

        return ingrediente.getExistencia();
    }

    public BigDecimal getCostoActual() {

        return ingrediente != null
                ? ingrediente.getCostoUnitario()
                : null;
    }

    public boolean tieneIngrediente() {

        return idIngrediente > 0;
    }

    public boolean esCantidadValida() {

        return cantidad != null &&
                cantidad.signum() > 0 &&
                cantidad.stripTrailingZeros().scale() <= 3 &&
                cantidad.compareTo(
                    new BigDecimal("99999999999.999")) <= 0;
    }

    public boolean esCostoUnitarioValido() {

        return costoUnitario != null &&
                costoUnitario.signum() >= 0 &&
                costoUnitario.stripTrailingZeros().scale() <= 4 &&
                costoUnitario.compareTo(
                    new BigDecimal("9999999999.9999")) <= 0;
    }

    public boolean esImporteValido() {

        return importe != null &&
                importe.signum() >= 0 &&
                importe.stripTrailingZeros().scale() <= 2 &&
                importe.compareTo(
                    new BigDecimal("999999999999.99")) <= 0;
    }

    public BigDecimal calcularImporte() {

        if (!esCantidadValida()) {

            throw new IllegalArgumentException(
                    "Cantidad del ingrediente no valida");
        }

        if (!esCostoUnitarioValido()) {

            throw new IllegalArgumentException(
                    "Costo unitario no valido");
        }

        BigDecimal resultado = cantidad
                .multiply(costoUnitario)
                .setScale(2, RoundingMode.HALF_UP);

        if (resultado.compareTo(
                new BigDecimal("999999999999.99")) > 0) {

            throw new IllegalArgumentException(
                    "El importe excede el limite permitido");
        }

        importe = resultado;

        return importe;
    }

    public boolean coincideImporte() {

        if (!esCantidadValida() ||
                !esCostoUnitarioValido() ||
                !esImporteValido()) {

            return false;
        }

        BigDecimal resultado = cantidad
                .multiply(costoUnitario)
                .setScale(2, RoundingMode.HALF_UP);

        return resultado.compareTo(importe) == 0;
    }

    public BigDecimal getExistenciaNueva() {

        if (!esCantidadValida()) {

            throw new IllegalStateException(
                    "Cantidad no valida");
        }

        return getExistenciaActual()
                .add(cantidad)
                .setScale(3, RoundingMode.HALF_UP);
    }

    public BigDecimal getValorInventarioActual() {

        BigDecimal costoActual = getCostoActual();

        if (getExistenciaActual().signum() == 0) {

            return BigDecimal.ZERO;
        }

        if (costoActual == null ||
                costoActual.signum() < 0) {

            throw new IllegalStateException(
                    "No existe un costo de inventario valido");
        }

        return getExistenciaActual()
                .multiply(costoActual);
    }

    public BigDecimal calcularCostoPromedio() {

        if (ingrediente == null) {

            throw new IllegalStateException(
                    "No se ha asociado un ingrediente");
        }

        return calcularCostoPromedio(
                getExistenciaActual(),
                getCostoActual());
    }

    public BigDecimal calcularCostoPromedio(
            BigDecimal existenciaAnterior,
            BigDecimal costoAnterior) {

        if (!esCantidadValida() ||
                !esCostoUnitarioValido()) {

            throw new IllegalArgumentException(
                    "Datos de compra no validos");
        }

        if (existenciaAnterior == null ||
                existenciaAnterior.signum() < 0) {

            throw new IllegalArgumentException(
                    "Existencia anterior no valida");
        }

        if (existenciaAnterior.signum() == 0) {

            return costoUnitario.setScale(
                    4, RoundingMode.HALF_UP);
        }

        if (costoAnterior == null ||
                costoAnterior.signum() < 0) {

            throw new IllegalArgumentException(
                    "Costo anterior no valido");
        }

        BigDecimal valorAnterior =
                existenciaAnterior.multiply(costoAnterior);

        BigDecimal valorCompra =
                cantidad.multiply(costoUnitario);

        BigDecimal existenciaNueva =
                existenciaAnterior.add(cantidad);

        return valorAnterior
                .add(valorCompra)
                .divide(
                    existenciaNueva,
                    4,
                    RoundingMode.HALF_UP);
    }

    public BigDecimal getDiferenciaCosto() {

        BigDecimal costoActual = getCostoActual();

        if (costoActual == null ||
                !esCostoUnitarioValido()) {

            return null;
        }

        return costoUnitario
                .subtract(costoActual)
                .setScale(4, RoundingMode.HALF_UP);
    }

    public BigDecimal getPorcentajeVariacionCosto() {

        BigDecimal costoActual = getCostoActual();

        if (costoActual == null ||
                costoActual.signum() <= 0 ||
                !esCostoUnitarioValido()) {

            return null;
        }

        return costoUnitario
                .subtract(costoActual)
                .multiply(BigDecimal.valueOf(100))
                .divide(
                    costoActual,
                    2,
                    RoundingMode.HALF_UP);
    }

    public boolean aumentoCosto() {

        BigDecimal diferencia = getDiferenciaCosto();

        return diferencia != null &&
                diferencia.signum() > 0;
    }

    public boolean disminuyoCosto() {

        BigDecimal diferencia = getDiferenciaCosto();

        return diferencia != null &&
                diferencia.signum() < 0;
    }

    public boolean mantieneCosto() {

        BigDecimal diferencia = getDiferenciaCosto();

        return diferencia != null &&
                diferencia.signum() == 0;
    }

    public boolean esValido() {

        return tieneIngrediente() &&
                esCantidadValida() &&
                esCostoUnitarioValido() &&
                esImporteValido() &&
                coincideImporte();
    }

    @Override
    public String toString() {

        return getNombreIngrediente() +
                " - " + cantidad +
                " " + (getUnidad() != null
                        ? getUnidad() : "") +
                " - $" + costoUnitario +
                " - Importe: $" + importe;
    }
}