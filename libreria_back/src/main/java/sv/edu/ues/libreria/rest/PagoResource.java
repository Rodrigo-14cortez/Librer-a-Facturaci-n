package sv.edu.ues.libreria.rest;

import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Response;
import sv.edu.ues.libreria.control.PagoService;
import sv.edu.ues.libreria.control.Parametros;

@Path("/ventas/{id}/pagos")
@RolesAllowed({"ADMIN", "CAJA"})
@Produces("application/json")
@Consumes("application/json")
public class PagoResource {
    @Inject
    PagoService service;

    @GET
    public DefaultResponse<EstadoPagos> consultar(@PathParam("id") String id,
        @QueryParam("pagina") @DefaultValue("0") int pagina, @QueryParam("tamano") @DefaultValue("20") int tamano) {
        return new DefaultResponse<>(service.consultar(Parametros.uuid(id), pagina, tamano));
    }

    @POST
    public Response registrar(@PathParam("id") String id, @NotNull @Valid PagoRequest datos) {
        return Response.status(Response.Status.CREATED)
            .entity(new DefaultResponse<>(service.registrar(Parametros.uuid(id), datos))).build();
    }
}
