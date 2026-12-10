package sv.edu.ues.libreria.rest;

import java.util.UUID;

public record ProveedorResponse(UUID id, boolean activo, String nombre,
    String nit, String nrc, String correo, String telefono) implements java.io.Serializable {
}
