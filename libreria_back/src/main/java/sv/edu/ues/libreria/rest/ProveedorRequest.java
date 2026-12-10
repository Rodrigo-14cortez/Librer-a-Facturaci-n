package sv.edu.ues.libreria.rest;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProveedorRequest(
    @NotBlank @Size(max = 200) String nombre,
    @Size(max = 40) String nit,
    @Size(max = 30) String nrc,
    @Email @Size(max = 180) String correo,
    @Size(max = 35) String telefono
) {
}
