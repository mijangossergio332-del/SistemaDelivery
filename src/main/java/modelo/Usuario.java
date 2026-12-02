package modelo;

import java.time.LocalDateTime;

public class Usuario {

    private int idUsuario;
    private int idRol;
    private String nombre;
    private String correo;
    private String contrasenaHash;
    private String telefono;
    private String direccion;
    private String colonia;
    private String codigoPostal;
    private String ciudad;
    private String referencias;
    private boolean activo = true;
    private LocalDateTime fechaRegistro;
    private Rol rol;

    public Usuario() {
    }

    public Usuario(int idUsuario, int idRol, String nombre,
                   String correo, String contrasenaHash,
                   String telefono, String direccion,
                   String colonia, String codigoPostal,
                   String ciudad, String referencias,
                   boolean activo, LocalDateTime fechaRegistro) {

        this.idUsuario = idUsuario;
        this.idRol = idRol;
        this.nombre = nombre;
        this.correo = correo;
        this.contrasenaHash = contrasenaHash;
        this.telefono = telefono;
        this.direccion = direccion;
        this.colonia = colonia;
        this.codigoPostal = codigoPostal;
        this.ciudad = ciudad;
        this.referencias = referencias;
        this.activo = activo;
        this.fechaRegistro = fechaRegistro;
    }

    public int getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(int idUsuario) {
        this.idUsuario = idUsuario;
    }

    public int getIdRol() {
        return idRol;
    }

    public void setIdRol(int idRol) {
        this.idRol = idRol;

        if (rol != null && rol.getIdRol() != idRol) {
            rol = null;
        }
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getContrasenaHash() {
        return contrasenaHash;
    }

    public void setContrasenaHash(String contrasenaHash) {
        this.contrasenaHash = contrasenaHash;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getColonia() {
        return colonia;
    }

    public void setColonia(String colonia) {
        this.colonia = colonia;
    }

    public String getCodigoPostal() {
        return codigoPostal;
    }

    public void setCodigoPostal(String codigoPostal) {
        this.codigoPostal = codigoPostal;
    }

    public String getCiudad() {
        return ciudad;
    }

    public void setCiudad(String ciudad) {
        this.ciudad = ciudad;
    }

    public String getReferencias() {
        return referencias;
    }

    public void setReferencias(String referencias) {
        this.referencias = referencias;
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

    public void setFechaRegistro(LocalDateTime fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }

    public Rol getRol() {
        return rol;
    }

    public void setRol(Rol rol) {
        this.rol = rol;

        if (rol != null) {
            this.idRol = rol.getIdRol();
        }
    }

    public boolean esAdministrador() {
        return activo && idRol == 1;
    }

    public boolean esVendedor() {
        return activo && idRol == 2;
    }

    public boolean esCliente() {
        return activo && idRol == 3;
    }

    public String getNombreRol() {
        return switch (idRol) {
            case 1 -> Rol.ADMINISTRADOR;
            case 2 -> Rol.VENDEDOR;
            case 3 -> Rol.CLIENTE;
            default -> "DESCONOCIDO";
        };
    }

    @Override
    public String toString() {
        return nombre;
    }
}