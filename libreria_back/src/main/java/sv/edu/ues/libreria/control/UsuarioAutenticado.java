package sv.edu.ues.libreria.control;

import java.security.Principal;
import java.util.UUID;

public record UsuarioAutenticado(UUID id, String correo, String rol) implements Principal {
   public static final String ATRIBUTO = UsuarioAutenticado.class.getName();

   @Override
   public String getName() {
      return this.id.toString();
   }
}
