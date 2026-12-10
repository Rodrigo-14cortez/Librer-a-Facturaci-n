package sv.edu.ues.libreria.control;

import at.favre.lib.crypto.bcrypt.BCrypt;
import jakarta.enterprise.context.ApplicationScoped;
import java.io.Console;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

@ApplicationScoped
public class PasswordService {
   public boolean verificar(char[] password, String hash) {
      try {
         return password != null && new String(password).getBytes(StandardCharsets.UTF_8).length <= 72 && BCrypt.verifyer().verify(password, hash).verified;
      } catch (IllegalArgumentException var4) {
         return false;
      }
   }

   public String generar(char[] password) {
      int longitud = new String(password).getBytes(StandardCharsets.UTF_8).length;
      if (password.length >= 12 && longitud <= 72) {
         return BCrypt.withDefaults().hashToString(12, password);
      } else {
         throw new IllegalArgumentException("Contraseña: mínimo 12 caracteres y máximo 72 bytes UTF-8");
      }
   }

   public static void main(String[] args) {
      Console consola = System.console();
      if (consola == null) {
         throw new IllegalStateException("Ejecute en una terminal interactiva");
      } else {
         char[] clave = consola.readPassword("Contraseña nueva: ");
         char[] repetir = consola.readPassword("Repetir: ");

         try {
            if (!Arrays.equals(clave, repetir)) {
               throw new IllegalArgumentException("No coinciden");
            }

            System.out.println(new PasswordService().generar(clave));
         } finally {
            Arrays.fill(clave, '\u0000');
            Arrays.fill(repetir, '\u0000');
         }
      }
   }
}
