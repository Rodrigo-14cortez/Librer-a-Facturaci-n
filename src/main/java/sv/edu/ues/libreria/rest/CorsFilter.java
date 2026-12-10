package sv.edu.ues.libreria.rest;

import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.container.PreMatching;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import java.util.Map;

@ApplicationScoped
@Provider
@PreMatching
@Priority(500)
public class CorsFilter implements ContainerRequestFilter, ContainerResponseFilter {
   private boolean permitido(String origen) {
      String autorizado = System.getenv("CORS_ORIGIN");
      return origen != null && autorizado != null && !autorizado.equals("*") && origen.equals(autorizado);
   }

   public void filter(ContainerRequestContext r) {
      String origen = r.getHeaderString("Origin");
      if (origen != null && !this.permitido(origen)) {
         r.abortWith(Response.status(403).type("application/json").entity(new DefaultError(403, "Origen no autorizado", Map.of())).build());
      } else {
         if ("OPTIONS".equals(r.getMethod()) && origen != null) {
            r.abortWith(Response.noContent().build());
         }
      }
   }

   public void filter(ContainerRequestContext r, ContainerResponseContext s) {
      if (this.permitido(r.getHeaderString("Origin"))) {
         s.getHeaders().putSingle("Access-Control-Allow-Origin", r.getHeaderString("Origin"));
         s.getHeaders().add("Vary", "Origin");
         s.getHeaders().putSingle("Access-Control-Allow-Methods", "GET,POST,PUT,PATCH,OPTIONS");
         s.getHeaders().putSingle("Access-Control-Allow-Headers", "Authorization,Content-Type");
      }

      s.getHeaders().putSingle("Cache-Control", "no-store");
      s.getHeaders().putSingle("X-Content-Type-Options", "nosniff");
   }
}
