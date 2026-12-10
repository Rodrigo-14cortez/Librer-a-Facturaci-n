package sv.edu.ues.libreria.rest;

import java.util.UUID;

public record ClienteResponse(UUID id, boolean activo, String nombre,
    String tipoIdentificacion, String numeroIdentificacion, String nrc, String correo, String telefono, String direccion) implements java.io.Serializable {
}
