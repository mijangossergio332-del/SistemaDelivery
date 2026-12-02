
package modelo;

public class Rol {

    // ATRIBUTOS

    private int idRol;
    private String nombre;
    private String descripcion;

    // CONSTANTES DE LOS ROLES

    public static final String ADMINISTRADOR = "ADMINISTRADOR";
    public static final String VENDEDOR = "VENDEDOR";
    public static final String CLIENTE = "CLIENTE";

    // CONSTRUCTOR VACIO

    public Rol() {
    }

    // CONSTRUCTOR COMPLETO

    public Rol(int idRol, String nombre, String descripcion) {
        this.idRol = idRol;
        this.nombre = nombre;
        this.descripcion = descripcion;
    }

    // GETTERS Y SETTERS

    public int getIdRol() {
        return idRol;
    }

    public void setIdRol(int idRol) {
        this.idRol = idRol;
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

    // METODOS PARA IDENTIFICAR LOS ROLES

    public boolean esAdministrador() {
        return ADMINISTRADOR.equals(nombre);
    }

    public boolean esVendedor() {
        return VENDEDOR.equals(nombre);
    }

    public boolean esCliente() {
        return CLIENTE.equals(nombre);
    }

    // REPRESENTACION DEL OBJETO

    @Override
    public String toString() {
        return nombre;
    }
}
