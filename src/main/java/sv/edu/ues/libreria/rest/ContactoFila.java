package sv.edu.ues.libreria.rest;

import java.io.Serializable;
import java.util.UUID;

public record ContactoFila(UUID id, String nombre, String correo, String telefono, boolean activo)
    implements Serializable {
}
