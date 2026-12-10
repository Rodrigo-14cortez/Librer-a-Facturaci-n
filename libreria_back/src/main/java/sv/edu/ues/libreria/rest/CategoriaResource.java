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
import sv.edu.ues.libreria.control.CategoriaService;
import sv.edu.ues.libreria.control.Parametros;

@Path("/categorias")
@Produces("application/json")
@Consumes("application/json")
@RequestScoped
@RolesAllowed({"ADMIN", "CAJA"})
public class CategoriaResource {
   @Inject
   CategoriaService service;

   @GET
   public DefaultResponse<Pagina<CategoriaResponse>> listar(
      @QueryParam("nombre") String nombre,
      @QueryParam("activa") Boolean activa,
      @QueryParam("pagina") @DefaultValue("0") int pagina,
      @QueryParam("tamano") @DefaultValue("20") int tamano
   ) {
      return new DefaultResponse<>(this.service.listar(nombre, activa, pagina, tamano));
   }

   @GET
   @Path("{id}")
   public DefaultResponse<CategoriaResponse> consultar(@PathParam("id") String id) {
      return new DefaultResponse<>(this.service.consultar(Parametros.uuid(id)));
   }

   @POST
   @RolesAllowed("ADMIN")
   public Response crear(CategoriaRequest r, @Context UriInfo uri) {
      CategoriaResponse dato = this.service.crear(r);
      return Response.created(uri.getAbsolutePathBuilder().path(dato.id().toString()).build(new Object[0])).entity(new DefaultResponse<>(dato)).build();
   }

   @PUT
   @Path("{id}")
   @RolesAllowed("ADMIN")
   public DefaultResponse<CategoriaResponse> actualizar(@PathParam("id") String id, CategoriaRequest r) {
      return new DefaultResponse<>(this.service.actualizar(Parametros.uuid(id), r));
   }

   @PATCH
   @Path("{id}/estado")
   @RolesAllowed("ADMIN")
   public DefaultResponse<CategoriaResponse> estado(@PathParam("id") String id, @NotNull @Valid EstadoRequest r) {
      return new DefaultResponse<>(this.service.estado(Parametros.uuid(id), r.activo()));
   }
}
