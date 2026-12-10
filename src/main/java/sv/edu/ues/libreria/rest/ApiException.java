package sv.edu.ues.libreria.rest;

import jakarta.ejb.ApplicationException;

@ApplicationException(rollback = true)
public class ApiException extends RuntimeException {
   public final int estado;

   public ApiException(int estado, String mensaje) {
      super(mensaje);
      this.estado = estado;
   }
}
