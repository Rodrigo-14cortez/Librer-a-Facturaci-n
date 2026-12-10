package sv.edu.ues.libreria.rest;

import jakarta.annotation.security.PermitAll;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;
import java.util.Map;
import sv.edu.ues.libreria.control.DatabaseHealthService;

@Path("/health")
@Produces("application/json")
@RequestScoped
@PermitAll
public class HealthResource {
   @Inject
   DatabaseHealthService database;

   @GET
   public DefaultResponse<Map<String, String>> health() {
      return new DefaultResponse<>(Map.of("estado", "UP", "modulo", "comercial"));
   }

   @GET
   @Path("/db")
   public Response db() {
      try {
         this.database.comprobar();
         return Response.ok(new DefaultResponse<>(Map.of("estado", "UP"))).build();
      } catch (RuntimeException var2) {
         return Response.status(Status.SERVICE_UNAVAILABLE).entity(new DefaultResponse<>(Map.of("estado", "DOWN"))).build();
      }
   }
}
