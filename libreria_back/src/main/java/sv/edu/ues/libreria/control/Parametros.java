package sv.edu.ues.libreria.control;

import java.util.UUID;
import sv.edu.ues.libreria.rest.ApiException;

public final class Parametros {
   private Parametros() {
   }

   public static UUID uuid(String valor) {
      try {
         if (valor != null && valor.matches("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")) {
            return UUID.fromString(valor);
         } else {
            throw new IllegalArgumentException();
         }
      } catch (IllegalArgumentException var2) {
         throw new ApiException(400, "UUID inválido");
      }
   }

   public static void pagina(int pagina, int tamano) {
      if (pagina < 0 || tamano < 1 || tamano > 100 || (long)pagina * tamano > 2147483647L) {
         throw new ApiException(400, "Paginación inválida: pagina >= 0 y tamano entre 1 y 100");
      }
   }

   public static String texto(String valor) {
      return valor == null || valor.isBlank() ? null : valor.strip();
   }

   public static UUID uuidOpcional(String valor) {
      return texto(valor) == null ? null : uuid(valor.strip());
   }

   public static java.time.OffsetDateTime fecha(String valor) {
      try {
         return texto(valor) == null ? null : java.time.OffsetDateTime.parse(valor.strip());
      } catch (java.time.format.DateTimeParseException ex) {
         throw new ApiException(400, "Fecha inválida. Use ISO 8601 con zona horaria");
      }
   }

   public static String busqueda(String s) {
      return s == null ? null : s.replace("!", "!!").replace("%", "!%").replace("_", "!_");
   }
}
