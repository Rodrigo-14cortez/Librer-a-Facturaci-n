package sv.edu.ues.libreria.rest;

import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import sv.edu.ues.libreria.control.ProductoService;
import sv.edu.ues.libreria.control.Parametros;

@Path("/productos")
@Produces("application/json")
@Consumes("application/json")
@RequestScoped
@RolesAllowed({"ADMIN", "CAJA"})
public class ProductoResource {
   @Inject
   ProductoService service;

   @GET
   public DefaultResponse<Pagina<ProductoResponse>> listar(
      @QueryParam("nombre") String nombre,
      @QueryParam("sku") String sku,
      @QueryParam("codigo_barras") String barras,
      @QueryParam("categoria_id") String categoria,
      @QueryParam("activo") Boolean activo,
      @QueryParam("pagina") @DefaultValue("0") int pagina,
      @QueryParam("tamano") @DefaultValue("20") int tamano
   ) {
      return new DefaultResponse<>(this.service.listar(nombre, sku, barras, categoria == null ? null : Parametros.uuid(categoria), activo, pagina, tamano));
   }

   @GET
   @Path("{id}")
   public DefaultResponse<ProductoResponse> consultar(@PathParam("id") String id) {
      return new DefaultResponse<>(this.service.consultar(Parametros.uuid(id)));
   }

   @POST
   @RolesAllowed("ADMIN")
   public Response crear(@NotNull @Valid ProductoRequest r, @Context UriInfo uri) {
      ProductoResponse dato = this.service.crear(r);
      return Response.created(uri.getAbsolutePathBuilder().path(dato.id().toString()).build(new Object[0])).entity(new DefaultResponse<>(dato)).build();
   }

   @PUT
   @Path("{id}")
   @RolesAllowed("ADMIN")
   public DefaultResponse<ProductoResponse> actualizar(@PathParam("id") String id, @NotNull @Valid ProductoRequest r) {
      return new DefaultResponse<>(this.service.actualizar(Parametros.uuid(id), r));
   }

   @PATCH
   @Path("{id}/estado")
   @RolesAllowed("ADMIN")
   public DefaultResponse<ProductoResponse> estado(@PathParam("id") String id, @NotNull @Valid EstadoRequest r) {
      return new DefaultResponse<>(this.service.estado(Parametros.uuid(id), r.activo()));
   }

   @GET
   @Path("{id}/existencia")
   public DefaultResponse<ExistenciaResponse> existencia(@PathParam("id") String id) {
      return new DefaultResponse<>(this.service.existencia(Parametros.uuid(id)));
   }
}
