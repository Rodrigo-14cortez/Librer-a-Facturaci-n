package sv.edu.ues.libreria.control;

import java.util.UUID;

public interface DocumentoFiscalService {
   UUID prepararDesdeVenta(UUID var1);

   void validar(UUID var1);
}
