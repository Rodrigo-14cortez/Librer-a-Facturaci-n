package sv.edu.ues.libreria.rest;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UsuarioRequest(@NotBlank @Size(max = 120) String nombre,
    @NotBlank @Email @Size(max = 180) String correo, @NotNull Rol rol, @Size(max = 72) String contrasena) {
    public enum Rol { ADMIN, CAJA }

    @Override
    public String toString() {
        return "UsuarioRequest";
    }
}
