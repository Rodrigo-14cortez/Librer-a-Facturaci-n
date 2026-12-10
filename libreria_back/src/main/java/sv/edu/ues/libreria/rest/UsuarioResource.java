package sv.edu.ues.libreria.rest;

import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import sv.edu.ues.libreria.control.UsuarioService;
import sv.edu.ues.libreria.control.Parametros;

@Path("/usuarios")
@RolesAllowed("ADMIN")
@Produces("application/json")
@Consumes("application/json")
public class UsuarioResource {
    @Inject
    UsuarioService service;

    @GET
    public DefaultResponse<Pagina<UsuarioResponse>> listar(@QueryParam("nombre") String nombre,
        @QueryParam("activo") Boolean activo, @QueryParam("pagina") @DefaultValue("0") int pagina,
        @QueryParam("tamano") @DefaultValue("20") int tamano) {
        return new DefaultResponse<>(service.listar(nombre, activo, pagina, tamano));
    }

    @GET
    @Path("{id}")
    public DefaultResponse<UsuarioResponse> consultar(@PathParam("id") String id) {
        return new DefaultResponse<>(service.consultar(Parametros.uuid(id)));
    }

    @POST
    public Response crear(@NotNull @Valid UsuarioRequest datos, @Context UriInfo uri) {
        var registro = service.guardar(null, datos);
        return Response.created(uri.getAbsolutePathBuilder().path(registro.id().toString()).build())
            .entity(new DefaultResponse<>(registro)).build();
    }

    @PUT
    @Path("{id}")
    public DefaultResponse<UsuarioResponse> editar(@PathParam("id") String id, @NotNull @Valid UsuarioRequest datos) {
        return new DefaultResponse<>(service.guardar(Parametros.uuid(id), datos));
    }

    @PATCH
    @Path("{id}/estado")
    public DefaultResponse<UsuarioResponse> estado(@PathParam("id") String id, @NotNull @Valid EstadoRequest datos) {
        return new DefaultResponse<>(service.estado(Parametros.uuid(id), datos.activo()));
    }
}
