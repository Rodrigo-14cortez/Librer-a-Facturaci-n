package sv.edu.ues.libreria.rest;

import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Response;
import sv.edu.ues.libreria.control.InventarioService;
import sv.edu.ues.libreria.control.Parametros;

@Path("/inventario")
@RolesAllowed("ADMIN")
@Produces("application/json")
@Consumes("application/json")
public class InventarioResource {
    @Inject
    InventarioService service;

    @GET
    public DefaultResponse<Pagina<InventarioFila>> listar(@QueryParam("nombre") String nombre,
        @QueryParam("categoria_id") String categoria, @QueryParam("pagina") @DefaultValue("0") int pagina,
        @QueryParam("tamano") @DefaultValue("20") int tamano) {
        var categoriaId = Parametros.uuidOpcional(categoria);
        return new DefaultResponse<>(new Pagina<>(service.obtenerPagina(nombre, categoriaId, pagina, tamano),
            service.contar(nombre, categoriaId), pagina, tamano));
    }

    @GET
    @Path("movimientos")
    public DefaultResponse<Pagina<MovimientoResponse>> historial(@QueryParam("producto_id") String producto,
        @QueryParam("pagina") @DefaultValue("0") int pagina, @QueryParam("tamano") @DefaultValue("20") int tamano) {
        return new DefaultResponse<>(service.historial(Parametros.uuidOpcional(producto), pagina, tamano));
    }

    @POST
    @Path("movimientos")
    public Response registrar(@NotNull @Valid MovimientoRequest datos) {
        return Response.status(Response.Status.CREATED).entity(new DefaultResponse<>(service.registrar(datos))).build();
    }
}
