package sv.edu.ues.libreria.rest;

import java.io.Serializable;
import java.util.UUID;

public record UsuarioResponse(UUID id, String nombre, String correo, String rol, boolean activo)
    implements Serializable {
}
