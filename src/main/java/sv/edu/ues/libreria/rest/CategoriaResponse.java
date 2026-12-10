package sv.edu.ues.libreria.rest;

import java.util.UUID;

public record CategoriaResponse(UUID id, String nombre, String descripcion, boolean activa) implements java.io.Serializable {
}
