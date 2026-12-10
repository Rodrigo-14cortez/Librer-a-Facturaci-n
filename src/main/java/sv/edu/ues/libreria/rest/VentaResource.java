package sv.edu.ues.libreria.rest;

import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import sv.edu.ues.libreria.control.VentaService;
import sv.edu.ues.libreria.control.Parametros;

@Path("/ventas")
@RolesAllowed({"ADMIN", "CAJA"})
@Produces("application/json")
@Consumes("application/json")
public class VentaResource {
    @Inject
    VentaService service;

    @GET
    public DefaultResponse<Pagina<OperacionResumen>> listar(@QueryParam("cliente_id") String contacto,
        @QueryParam("estado") String estado, @QueryParam("desde") String desde, @QueryParam("hasta") String hasta,
        @QueryParam("pagina") @DefaultValue("0") int pagina, @QueryParam("tamano") @DefaultValue("20") int tamano) {
        return new DefaultResponse<>(service.listar(Parametros.uuidOpcional(contacto), Parametros.texto(estado),
            Parametros.fecha(desde), Parametros.fecha(hasta), pagina, tamano));
    }

    @GET
    @Path("{id}")
    public DefaultResponse<OperacionDetalle> consultar(@PathParam("id") String id) {
        return new DefaultResponse<>(service.detalle(Parametros.uuid(id)));
    }

    @POST
    public Response registrar(@NotNull @Valid VentaRequest datos, @Context UriInfo uri) {
        var registro = service.registrar(datos);
        return Response.created(uri.getAbsolutePathBuilder().path(registro.id().toString()).build())
            .entity(new DefaultResponse<>(registro)).build();
    }

    @PATCH
    @Path("{id}/confirmar")
    public DefaultResponse<OperacionResumen> confirmar(@PathParam("id") String id) {
        return new DefaultResponse<>(service.confirmar(Parametros.uuid(id)));
    }

    @PATCH
    @Path("{id}/anular")
    public DefaultResponse<OperacionResumen> anular(@PathParam("id") String id) {
        return new DefaultResponse<>(service.anularBorrador(Parametros.uuid(id)));
    }
}
