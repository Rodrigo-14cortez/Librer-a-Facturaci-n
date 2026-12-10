package sv.edu.ues.libreria.rest;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.json.bind.JsonbException;
import jakarta.json.stream.JsonParsingException;
import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import java.sql.SQLException;
import java.util.Map;
import java.util.TreeMap;
import java.util.logging.Logger;

@ApplicationScoped
@Provider
public class GlobalExceptionMapper implements ExceptionMapper<Exception> {
   private static final Logger LOG = Logger.getLogger(GlobalExceptionMapper.class.getName());

   public Response toResponse(Exception e) {
      int estado = 500;
      String mensaje = "Error interno";
      Map<String, String> campos = new TreeMap<>();
      if (e instanceof ApiException a) {
         estado = a.estado;
         mensaje = a.getMessage();
      } else if (e instanceof ConstraintViolationException v) {
         estado = 400;
         mensaje = "Datos inválidos";
         v.getConstraintViolations().forEach(c -> campos.put(c.getPropertyPath().toString(), c.getMessage()));
      } else if (e instanceof WebApplicationException w) {
         estado = w.getResponse().getStatus();

         mensaje = switch (estado) {
            case 404 -> "Recurso no encontrado";
            case 405 -> "Método no permitido";
            case 415 -> "Tipo de contenido no admitido";
            default -> "Solicitud inválida";
         };
      } else if (!(e instanceof JsonbException) && !(e instanceof JsonParsingException)) {
         for (Throwable causa = e; causa != null; causa = causa.getCause()) {
            if (causa instanceof SQLException sql) {
               String estadoSql = sql.getSQLState();
               if (estadoSql != null && (estadoSql.startsWith("08") || estadoSql.startsWith("28"))) {
                  estado = 503;
                  mensaje = "Base de datos temporalmente no disponible";
               } else if ("25006".equals(estadoSql)) {
                  estado = 403;
                  mensaje = "Escrituras deshabilitadas durante la preparación inicial";
               } else if ("23505".equals(sql.getSQLState())) {
                  estado = 409;
                  mensaje = "Registro duplicado";
               } else if ("23503".equals(sql.getSQLState())) {
                  estado = 409;
                  mensaje = "Referencia no disponible";
               } else if ("23514".equals(sql.getSQLState()) || "22003".equals(sql.getSQLState())) {
                  estado = 422;
                  mensaje = "Datos incompatibles con las restricciones";
               }
               break;
            }
         }
      } else {
         estado = 400;
         mensaje = "JSON inválido";
      }

      if (estado == 500) {
         LOG.severe("Error interno de tipo " + e.getClass().getName());
      }

      return Response.status(estado).type("application/json").entity(new DefaultError(estado, mensaje, campos)).build();
   }
}
