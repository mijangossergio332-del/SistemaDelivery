package modelo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Proveedor {

    private int idProveedor;
    private String codigo;
    private String nombre;
    private String razonSocial;
    private String rfc;
    private String contacto;
    private String telefono;
    private String correo;
    private String direccion;
    private String ciudad;
    private String condicionesPago;
    private int diasCredito;
    private String tiempoEntrega;
    private String observaciones;
    private boolean activo = true;
    private LocalDateTime fechaRegistro;

    private BigDecimal totalCompras = BigDecimal.ZERO;
    private BigDecimal saldoPendiente = BigDecimal.ZERO;
    private BigDecimal saldoVencido = BigDecimal.ZERO;

    private List<Ingrediente> ingredientes =
            new ArrayList<>();

    public Proveedor() {
    }

    public Proveedor(
            int idProveedor,
            String codigo,
            String nombre,
            String razonSocial,
            String rfc,
            String contacto,
            String telefono,
            String correo,
            String direccion,
            String ciudad,
            String condicionesPago,
            int diasCredito,
            String tiempoEntrega,
            String observaciones,
            boolean activo,
            LocalDateTime fechaRegistro) {

        this.idProveedor = idProveedor;
        this.codigo = codigo;
        this.nombre = nombre;
        this.razonSocial = razonSocial;
        this.rfc = rfc;
        this.contacto = contacto;
        this.telefono = telefono;
        this.correo = correo;
        this.direccion = direccion;
        this.ciudad = ciudad;
        this.condicionesPago = condicionesPago;
        this.diasCredito = diasCredito;
        this.tiempoEntrega = tiempoEntrega;
        this.observaciones = observaciones;
        this.activo = activo;
        this.fechaRegistro = fechaRegistro;
    }

    public int getIdProveedor() {
        return idProveedor;
    }

    public void setIdProveedor(int idProveedor) {
        this.idProveedor = idProveedor;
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

    public String getRazonSocial() {
        return razonSocial;
    }

    public void setRazonSocial(String razonSocial) {
        this.razonSocial = razonSocial;
    }

    public String getRfc() {
        return rfc;
    }

    public void setRfc(String rfc) {

        this.rfc = rfc == null
                ? null
                : rfc.trim().toUpperCase(
                        java.util.Locale.ROOT);
    }

    public String getContacto() {
        return contacto;
    }

    public void setContacto(String contacto) {
        this.contacto = contacto;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getCiudad() {
        return ciudad;
    }

    public void setCiudad(String ciudad) {
        this.ciudad = ciudad;
    }

    public String getCondicionesPago() {
        return condicionesPago;
    }

    public void setCondicionesPago(
            String condicionesPago) {

        this.condicionesPago = condicionesPago;
    }

    public int getDiasCredito() {
        return diasCredito;
    }

    public void setDiasCredito(int diasCredito) {
        this.diasCredito = diasCredito;
    }

    public String getTiempoEntrega() {
        return tiempoEntrega;
    }

    public void setTiempoEntrega(
            String tiempoEntrega) {

        this.tiempoEntrega = tiempoEntrega;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(
            String observaciones) {

        this.observaciones = observaciones;
    }

    public boolean isActivo() {
        return activo;
    }

    public boolean getActivo() {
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

    public BigDecimal getTotalCompras() {
        return totalCompras;
    }

    public void setTotalCompras(
            BigDecimal totalCompras) {

        this.totalCompras = totalCompras == null
                ? BigDecimal.ZERO
                : totalCompras;
    }

    public BigDecimal getSaldoPendiente() {
        return saldoPendiente;
    }

    public void setSaldoPendiente(
            BigDecimal saldoPendiente) {

        this.saldoPendiente = saldoPendiente == null
                ? BigDecimal.ZERO
                : saldoPendiente;
    }

    public BigDecimal getSaldoVencido() {
        return saldoVencido;
    }

    public void setSaldoVencido(
            BigDecimal saldoVencido) {

        this.saldoVencido = saldoVencido == null
                ? BigDecimal.ZERO
                : saldoVencido;
    }

    public List<Ingrediente> getIngredientes() {

        return new ArrayList<>(ingredientes);
    }

    public void setIngredientes(
            List<Ingrediente> ingredientes) {

        this.ingredientes = ingredientes == null
                ? new ArrayList<>()
                : new ArrayList<>(ingredientes);
    }

    public String getEstado() {

        return activo
                ? "Activo"
                : "Inactivo";
    }

    public void activar() {

        activo = true;
    }

    public void desactivar() {

        activo = false;
    }

    public boolean tieneCredito() {

        return diasCredito > 0;
    }

    public boolean esContado() {

        return diasCredito == 0;
    }

    public String getTipoPago() {

        return tieneCredito()
                ? "Credito"
                : "Contado";
    }

    public boolean tieneRazonSocial() {

        return razonSocial != null &&
                !razonSocial.isBlank();
    }

    public boolean tieneRfc() {

        return rfc != null &&
                !rfc.isBlank();
    }

    public boolean tieneContacto() {

        return contacto != null &&
                !contacto.isBlank();
    }

    public boolean tieneTelefono() {

        return telefono != null &&
                !telefono.isBlank();
    }

    public boolean tieneCorreo() {

        return correo != null &&
                !correo.isBlank();
    }

    public boolean tieneDireccion() {

        return direccion != null &&
                !direccion.isBlank();
    }

    public boolean tieneObservaciones() {

        return observaciones != null &&
                !observaciones.isBlank();
    }

    public String getNombreFiscal() {

        return tieneRazonSocial()
                ? razonSocial
                : nombre;
    }

    public String getDireccionCompleta() {

        String domicilio = direccion == null
                ? ""
                : direccion.trim();

        String localidad = ciudad == null
                ? ""
                : ciudad.trim();

        if (domicilio.isEmpty()) {

            return localidad;
        }

        if (localidad.isEmpty()) {

            return domicilio;
        }

        return domicilio + ", " + localidad;
    }

    public boolean tieneSaldoPendiente() {

        return saldoPendiente.signum() > 0;
    }

    public boolean tieneSaldoVencido() {

        return saldoVencido.signum() > 0;
    }

    public BigDecimal getSaldoPorVencer() {

        return saldoPendiente
                .subtract(saldoVencido)
                .max(BigDecimal.ZERO);
    }

    public String getEstadoFinanciero() {

        if (tieneSaldoVencido()) {

            return "Con adeudo vencido";
        }

        if (tieneSaldoPendiente()) {

            return "Con saldo pendiente";
        }

        return "Sin adeudos";
    }

    public int getCantidadIngredientes() {

        return ingredientes.size();
    }

    public boolean tieneIngredientes() {

        return !ingredientes.isEmpty();
    }

    public boolean suministraIngrediente(
            int idIngrediente) {

        for (Ingrediente ingrediente : ingredientes) {

            if (ingrediente != null &&
                    ingrediente.getIdIngrediente()
                            == idIngrediente) {

                return true;
            }
        }

        return false;
    }

    public boolean agregarIngrediente(
            Ingrediente ingrediente) {

        if (ingrediente == null ||
                ingrediente.getIdIngrediente() <= 0 ||
                suministraIngrediente(
                        ingrediente.getIdIngrediente())) {

            return false;
        }

        ingredientes.add(ingrediente);

        return true;
    }

    public boolean eliminarIngrediente(
            int idIngrediente) {

        return ingredientes.removeIf(
                ingrediente ->
                        ingrediente != null &&
                        ingrediente.getIdIngrediente()
                                == idIngrediente);
    }

    public void limpiarIngredientes() {

        ingredientes.clear();
    }

    public List<String> getNombresIngredientes() {

        List<String> nombres = new ArrayList<>();

        for (Ingrediente ingrediente : ingredientes) {

            if (ingrediente != null &&
                    ingrediente.getNombre() != null) {

                nombres.add(
                        ingrediente.getNombre());
            }
        }

        return nombres;
    }

    public String getProductosSuministrados() {

        return String.join(
                ", ",
                getNombresIngredientes());
    }

    public boolean esCodigoValido() {

        return codigo != null &&
                !codigo.isBlank() &&
                codigo.length() <= 20;
    }

    public boolean esNombreValido() {

        return nombre != null &&
                !nombre.isBlank() &&
                nombre.length() <= 150;
    }

    public boolean esRazonSocialValida() {

        return razonSocial == null ||
                razonSocial.length() <= 200;
    }

    public boolean esRfcValido() {

        if (!tieneRfc()) {

            return true;
        }

        return rfc.matches(
                "[A-ZÑ&]{3,4}[0-9]{6}[A-Z0-9]{3}");
    }

    public boolean esContactoValido() {

        return contacto == null ||
                contacto.length() <= 120;
    }

    public boolean esTelefonoValido() {

        if (!tieneTelefono()) {

            return true;
        }

        if (telefono.length() > 20 ||
                !telefono.matches("[0-9+()\\- ]+")) {

            return false;
        }

        String digitos = telefono.replaceAll(
                "[^0-9]", "");

        return digitos.length() >= 7 &&
                digitos.length() <= 15;
    }

    public boolean esCorreoValido() {

        if (!tieneCorreo()) {

            return true;
        }

        return correo.length() <= 150 &&
                correo.matches(
                        "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    }

    public boolean esDireccionValida() {

        return direccion == null ||
                direccion.length() <= 250;
    }

    public boolean esCiudadValida() {

        return ciudad == null ||
                ciudad.length() <= 100;
    }

    public boolean esCondicionesPagoValido() {

        return condicionesPago == null ||
                condicionesPago.length() <= 150;
    }

    public boolean esDiasCreditoValido() {

        return diasCredito >= 0;
    }

    public boolean esTiempoEntregaValido() {

        return tiempoEntrega == null ||
                tiempoEntrega.length() <= 100;
    }

    public boolean esObservacionesValido() {

        return observaciones == null ||
                observaciones.length() <= 500;
    }

    public boolean esFechaRegistroValida() {

        return fechaRegistro == null ||
                !fechaRegistro.isAfter(
                        LocalDateTime.now());
    }

    public boolean esValido() {

        return esCodigoValido() &&
                esNombreValido() &&
                esRazonSocialValida() &&
                esRfcValido() &&
                esContactoValido() &&
                esTelefonoValido() &&
                esCorreoValido() &&
                esDireccionValida() &&
                esCiudadValida() &&
                esCondicionesPagoValido() &&
                esDiasCreditoValido() &&
                esTiempoEntregaValido() &&
                esObservacionesValido() &&
                esFechaRegistroValida();
    }

    public List<String> obtenerErroresValidacion() {

        List<String> errores = new ArrayList<>();

        if (!esCodigoValido()) {
            errores.add("Codigo no valido");
        }

        if (!esNombreValido()) {
            errores.add("Nombre no valido");
        }

        if (!esRazonSocialValida()) {
            errores.add("Razon social no valida");
        }

        if (!esRfcValido()) {
            errores.add("RFC no valido");
        }

        if (!esContactoValido()) {
            errores.add("Contacto no valido");
        }

        if (!esTelefonoValido()) {
            errores.add("Telefono no valido");
        }

        if (!esCorreoValido()) {
            errores.add("Correo no valido");
        }

        if (!esDireccionValida()) {
            errores.add("Direccion no valida");
        }

        if (!esCiudadValida()) {
            errores.add("Ciudad no valida");
        }

        if (!esCondicionesPagoValido()) {
            errores.add("Condiciones de pago no validas");
        }

        if (!esDiasCreditoValido()) {
            errores.add("Dias de credito no validos");
        }

        if (!esTiempoEntregaValido()) {
            errores.add("Tiempo de entrega no valido");
        }

        if (!esObservacionesValido()) {
            errores.add("Observaciones no validas");
        }

        if (!esFechaRegistroValida()) {
            errores.add("Fecha de registro no valida");
        }

        return errores;
    }

    public void normalizarDatos() {

        codigo = limpiarTexto(codigo);
        nombre = limpiarTexto(nombre);
        razonSocial = limpiarTexto(razonSocial);
        rfc = limpiarTexto(rfc);
        contacto = limpiarTexto(contacto);
        telefono = limpiarTexto(telefono);
        correo = limpiarTexto(correo);
        direccion = limpiarTexto(direccion);
        ciudad = limpiarTexto(ciudad);
        condicionesPago = limpiarTexto(condicionesPago);
        tiempoEntrega = limpiarTexto(tiempoEntrega);
        observaciones = limpiarTexto(observaciones);

        if (rfc != null) {

            rfc = rfc.toUpperCase(
                    java.util.Locale.ROOT);
        }
    }

    private String limpiarTexto(String texto) {

        if (texto == null ||
                texto.isBlank()) {

            return null;
        }

        return texto.trim();
    }

    @Override
    public String toString() {

        return codigo + " - " + nombre;
    }
}