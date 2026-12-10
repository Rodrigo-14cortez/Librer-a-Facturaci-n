package sv.edu.ues.libreria.model;

import java.io.Serializable;
import java.util.UUID;

public record OpcionComercial(UUID id, String nombre) implements Serializable {
    static UUID id(OpcionComercial opcion) {
        return opcion == null ? null : opcion.id();
    }
}
