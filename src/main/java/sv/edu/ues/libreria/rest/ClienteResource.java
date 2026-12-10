package sv.edu.ues.libreria.rest;

import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import sv.edu.ues.libreria.control.ClienteService;
import sv.edu.ues.libreria.control.Parametros;

@Path("/clientes")
@RolesAllowed("ADMIN")
@Produces("application/json")
@Consumes("application/json")
public class ClienteResource {
    @Inject
    ClienteService service;

    @GET
    public DefaultResponse<Pagina<ContactoFila>> listar(@QueryParam("nombre") String nombre,
        @QueryParam("activo") Boolean activo, @QueryParam("pagina") @DefaultValue("0") int pagina,
        @QueryParam("tamano") @DefaultValue("20") int tamano) {
        return new DefaultResponse<>(new Pagina<>(service.obtenerPagina(nombre, activo, pagina, tamano),
            service.contar(nombre, activo), pagina, tamano));
    }

    @GET
    @Path("{id}")
    public DefaultResponse<ClienteResponse> consultar(@PathParam("id") String id) {
        return new DefaultResponse<>(service.consultar(Parametros.uuid(id)));
    }

    @POST
    public Response crear(@NotNull @Valid ClienteRequest datos, @Context UriInfo uri) {
        var registro = service.guardar(null, datos);
        return Response.created(uri.getAbsolutePathBuilder().path(registro.id().toString()).build())
            .entity(new DefaultResponse<>(registro)).build();
    }

    @PUT
    @Path("{id}")
    public DefaultResponse<ClienteResponse> editar(@PathParam("id") String id, @NotNull @Valid ClienteRequest datos) {
        return new DefaultResponse<>(service.guardar(Parametros.uuid(id), datos));
    }

    @PATCH
    @Path("{id}/estado")
    public DefaultResponse<ClienteResponse> estado(@PathParam("id") String id, @NotNull @Valid EstadoRequest datos) {
        return new DefaultResponse<>(service.cambiarEstado(Parametros.uuid(id), datos.activo()));
    }
}
