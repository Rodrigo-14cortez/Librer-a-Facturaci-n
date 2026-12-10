package sv.edu.ues.libreria.control;

import sv.edu.ues.libreria.rest.CategoriaResponse;
import sv.edu.ues.libreria.rest.ProductoResponse;
import sv.edu.ues.libreria.entity.Categoria;
import sv.edu.ues.libreria.entity.Producto;

public final class CatalogoMapper {
   private CatalogoMapper() {
   }

   public static CategoriaResponse categoria(Categoria c) {
      return new CategoriaResponse(c.getId(), c.getNombre(), c.getDescripcion(), c.getActiva());
   }

   public static ProductoResponse producto(Producto p) {
      return new ProductoResponse(
         p.getId(),
         p.getCategoriaId(),
         p.getSku(),
         p.getCodigoBarras(),
         p.getNombre(),
         p.getDescripcion(),
         p.getUnidadMedida(),
         p.getPrecioVenta(),
         p.getPrecioCostoReferencia(),
         p.getControlaExistencias(),
         p.getActivo(),
         p.getCreadoEn(),
         p.getActualizadoEn()
      );
   }
}
