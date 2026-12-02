package modelo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

public class MovimientoInventario {

    private int idMovimiento;
    private int idIngrediente;
    private int idUsuario;
    private Integer idCompra;
    private Integer idPedido;
    private String tipoMovimiento;
    private BigDecimal cantidad = BigDecimal.ZERO;
    private BigDecimal existenciaAnterior = BigDecimal.ZERO;
    private BigDecimal existenciaNueva = BigDecimal.ZERO;
    private BigDecimal costoUnitario;
    private String motivo;
    private LocalDateTime fechaMovimiento;

    private Ingrediente ingrediente;
    private Usuario usuario;
    private Compra compra;
    private Pedido pedido;

    public static final String ENTRADA = "Entrada";
    public static final String SALIDA = "Salida";
    public static final String MERMA = "Merma";
    public static final String AJUSTE = "Ajuste";

    public MovimientoInventario() {
    }

    public MovimientoInventario(
            int idMovimiento,
            int idIngrediente,
            int idUsuario,
            Integer idCompra,
            Integer idPedido,
            String tipoMovimiento,
            BigDecimal cantidad,
            BigDecimal existenciaAnterior,
            BigDecimal existenciaNueva,
            BigDecimal costoUnitario,
            String motivo,
            LocalDateTime fechaMovimiento) {

        this.idMovimiento = idMovimiento;
        this.idIngrediente = idIngrediente;
        this.idUsuario = idUsuario;
        this.idCompra = idCompra;
        this.idPedido = idPedido;
        this.tipoMovimiento = tipoMovimiento;
        this.cantidad = cantidad;
        this.existenciaAnterior = existenciaAnterior;
        this.existenciaNueva = existenciaNueva;
        this.costoUnitario = costoUnitario;
        this.motivo = motivo;
        this.fechaMovimiento = fechaMovimiento;
    }

    public int getIdMovimiento() {
        return idMovimiento;
    }

    public void setIdMovimiento(int idMovimiento) {
        this.idMovimiento = idMovimiento;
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

    public Integer getIdCompra() {
        return idCompra;
    }

    public void setIdCompra(Integer idCompra) {
        this.idCompra = idCompra;

        if (compra != null &&
                (idCompra == null ||
                compra.getIdCompra() != idCompra)) {

            compra = null;
        }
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

    public String getTipoMovimiento() {
        return tipoMovimiento;
    }

    public void setTipoMovimiento(String tipoMovimiento) {
        this.tipoMovimiento = tipoMovimiento;
    }

    public String getTipo() {
        return tipoMovimiento;
    }

    public void setTipo(String tipo) {
        this.tipoMovimiento = tipo;
    }

    public BigDecimal getCantidad() {
        return cantidad;
    }

    public void setCantidad(BigDecimal cantidad) {
        this.cantidad = cantidad;
    }

    public BigDecimal getExistenciaAnterior() {
        return existenciaAnterior;
    }

    public void setExistenciaAnterior(
            BigDecimal existenciaAnterior) {

        this.existenciaAnterior = existenciaAnterior;
    }

    public BigDecimal getExistenciaNueva() {
        return existenciaNueva;
    }

    public void setExistenciaNueva(
            BigDecimal existenciaNueva) {

        this.existenciaNueva = existenciaNueva;
    }

    public BigDecimal getCostoUnitario() {
        return costoUnitario;
    }

    public void setCostoUnitario(
            BigDecimal costoUnitario) {

        this.costoUnitario = costoUnitario;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public LocalDateTime getFechaMovimiento() {
        return fechaMovimiento;
    }

    public void setFechaMovimiento(
            LocalDateTime fechaMovimiento) {

        this.fechaMovimiento = fechaMovimiento;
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

    public Compra getCompra() {
        return compra;
    }

    public void setCompra(Compra compra) {
        this.compra = compra;

        this.idCompra = compra != null
                ? compra.getIdCompra() : null;
    }

    public Pedido getPedido() {
        return pedido;
    }

    public void setPedido(Pedido pedido) {
        this.pedido = pedido;

        this.idPedido = pedido != null
                ? pedido.getIdPedido() : null;
    }

    public String getNombreIngrediente() {

        return ingrediente != null
                ? ingrediente.getNombre() : null;
    }

    public String getCodigoIngrediente() {

        return ingrediente != null
                ? ingrediente.getCodigo() : null;
    }

    public String getNombreUsuario() {

        return usuario != null
                ? usuario.getNombre() : null;
    }

    public String getUnidad() {

        return ingrediente != null
                ? ingrediente.getUnidad() : null;
    }

    public boolean esEntrada() {
        return ENTRADA.equalsIgnoreCase(tipoMovimiento);
    }

    public boolean esSalida() {
        return SALIDA.equalsIgnoreCase(tipoMovimiento);
    }

    public boolean esMerma() {
        return MERMA.equalsIgnoreCase(tipoMovimiento);
    }

    public boolean esAjuste() {
        return AJUSTE.equalsIgnoreCase(tipoMovimiento);
    }

    public boolean esTipoValido() {

        return esEntrada() ||
                esSalida() ||
                esMerma() ||
                esAjuste();
    }

    public boolean tieneCompraAsociada() {

        return idCompra != null &&
                idCompra > 0;
    }

    public boolean tienePedidoAsociado() {

        return idPedido != null &&
                idPedido > 0;
    }

    public String getReferencia() {

        if (tieneCompraAsociada()) {
            return "Compra #" + idCompra;
        }

        if (tienePedidoAsociado()) {
            return "Pedido #" + idPedido;
        }

        return "Movimiento manual";
    }

    public boolean esCantidadValida() {

        if (cantidad == null ||
                cantidad.stripTrailingZeros().scale() > 3) {

            return false;
        }

        if (esAjuste()) {

            if (cantidad.signum() < 0) {
                return false;
            }

        } else if (cantidad.signum() <= 0) {

            return false;
        }

        if (ingrediente != null &&
                ingrediente.esUnidadEntera()) {

            return cantidad.stripTrailingZeros()
                    .scale() <= 0;
        }

        return true;
    }

    public boolean esCostoValido() {

        return costoUnitario == null ||
                (costoUnitario.signum() >= 0 &&
                costoUnitario.stripTrailingZeros()
                        .scale() <= 4);
    }

    public boolean esExistenciaAnteriorValida() {

        return existenciaAnterior != null &&
                existenciaAnterior.signum() >= 0 &&
                existenciaAnterior.stripTrailingZeros()
                        .scale() <= 3;
    }

    public boolean esExistenciaNuevaValida() {

        return existenciaNueva != null &&
                existenciaNueva.signum() >= 0 &&
                existenciaNueva.stripTrailingZeros()
                        .scale() <= 3;
    }

    public boolean requiereMotivo() {
        return true;
    }

    public boolean esMotivoValido() {

        return motivo != null &&
                !motivo.isBlank() &&
                motivo.length() <= 300;
    }

    public BigDecimal calcularExistenciaNueva() {

        if (!esTipoValido() ||
                !esCantidadValida() ||
                !esExistenciaAnteriorValida()) {

            throw new IllegalArgumentException(
                    "Datos del movimiento no validos");
        }

        BigDecimal resultado;

        if (esEntrada()) {

            resultado = existenciaAnterior.add(cantidad);

        } else if (esSalida() || esMerma()) {

            resultado = existenciaAnterior.subtract(cantidad);

        } else {

            resultado = cantidad;
        }

        if (resultado.signum() < 0) {

            throw new IllegalStateException(
                    "Existencia insuficiente");
        }

        existenciaNueva = resultado.setScale(
                3, RoundingMode.UNNECESSARY);

        return existenciaNueva;
    }

    public BigDecimal getVariacionExistencia() {

        if (!esExistenciaAnteriorValida() ||
                !esExistenciaNuevaValida()) {

            return null;
        }

        return existenciaNueva
                .subtract(existenciaAnterior)
                .setScale(3, RoundingMode.UNNECESSARY);
    }

    public BigDecimal getCantidadMovimiento() {

        if (!esCantidadValida()) {
            return null;
        }

        if (esAjuste()) {

            if (!esExistenciaAnteriorValida()) {
                return null;
            }

            return cantidad
                    .subtract(existenciaAnterior)
                    .abs()
                    .setScale(3, RoundingMode.UNNECESSARY);
        }

        return cantidad.setScale(
                3, RoundingMode.UNNECESSARY);
    }

    public BigDecimal calcularImporteMovimiento() {

        if (!esCantidadValida() ||
                !esCostoValido() ||
                costoUnitario == null) {

            return null;
        }

        BigDecimal cantidadMovimiento =
                getCantidadMovimiento();

        if (cantidadMovimiento == null) {
            return null;
        }

        return cantidadMovimiento
                .multiply(costoUnitario)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public boolean incrementaInventario() {

        BigDecimal variacion =
                getVariacionExistencia();

        return variacion != null &&
                variacion.signum() > 0;
    }

    public boolean disminuyeInventario() {

        BigDecimal variacion =
                getVariacionExistencia();

        return variacion != null &&
                variacion.signum() < 0;
    }

    public boolean esReferenciaValida() {

        if (idCompra != null && idCompra <= 0) {
            return false;
        }

        if (idPedido != null && idPedido <= 0) {
            return false;
        }

        return !(tieneCompraAsociada() &&
                tienePedidoAsociado());
    }

    public boolean esValido() {

        return idIngrediente > 0 &&
                idUsuario > 0 &&
                esTipoValido() &&
                esCantidadValida() &&
                esCostoValido() &&
                esMotivoValido() &&
                esReferenciaValida() &&
                esExistenciaAnteriorValida();
    }

    @Override
    public String toString() {

        return tipoMovimiento + " - " +
                getNombreIngrediente() + " - " +
                cantidad;
    }
}