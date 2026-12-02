package modelo;

import java.math.BigDecimal;

public class Opcion {

    private int idOpcion;
    private String nombre;
    private String tipo;
    private BigDecimal precioExtra = BigDecimal.ZERO;
    private boolean activo = true;

    public static final String TOPPING = "TOPPING";
    public static final String SALSA = "SALSA";
    public static final String JARABE = "JARABE";

    public Opcion() {
    }

    public Opcion(int idOpcion, String nombre,
                  String tipo, BigDecimal precioExtra,
                  boolean activo) {

        this.idOpcion = idOpcion;
        this.nombre = nombre;
        this.tipo = tipo;
        this.precioExtra = precioExtra;
        this.activo = activo;
    }

    public int getIdOpcion() {
        return idOpcion;
    }

    public void setIdOpcion(int idOpcion) {
        this.idOpcion = idOpcion;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public BigDecimal getPrecioExtra() {
        return precioExtra;
    }

    public void setPrecioExtra(BigDecimal precioExtra) {
        this.precioExtra = precioExtra;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public boolean esTopping() {
        return TOPPING.equals(tipo);
    }

    public boolean esSalsa() {
        return SALSA.equals(tipo);
    }

    public boolean esJarabe() {
        return JARABE.equals(tipo);
    }

    public boolean tieneCostoExtra() {
        return precioExtra != null &&
                precioExtra.signum() > 0;
    }

    public boolean esTipoValido() {
        return esTopping() || esSalsa() || esJarabe();
    }

    @Override
    public String toString() {
        return nombre;
    }
}