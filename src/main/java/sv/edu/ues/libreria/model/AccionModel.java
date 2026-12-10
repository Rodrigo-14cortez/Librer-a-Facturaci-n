package sv.edu.ues.libreria.model;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.validation.ConstraintViolationException;
import java.io.Serializable;
import java.sql.SQLException;
import org.primefaces.PrimeFaces;
import sv.edu.ues.libreria.rest.ApiException;

public abstract class AccionModel<T extends Serializable> extends AbstractModel<T> {
    protected void actualizarListado() {
        buscar();
        PrimeFaces.current().ajax().update("consulta:tabla", "consulta:mensajes", "consulta:detalle");
    }

    protected void ejecutar(Runnable accion, String exito) {
        try {
            accion.run();
            if (exito != null) {
                mensaje(FacesMessage.SEVERITY_INFO, exito);
            }
        } catch (RuntimeException e) {
            FacesContext.getCurrentInstance().validationFailed();
            mensaje(FacesMessage.SEVERITY_ERROR, mensajeError(e));
        }
    }

    private String mensajeError(RuntimeException e) {
        for (Throwable causa = e; causa != null; causa = causa.getCause()) {
            if (causa instanceof ApiException dominio) {
                return dominio.getMessage();
            }
            if (causa instanceof ConstraintViolationException validacion) {
                return mostrarValidacion(validacion);
            }
            if (causa instanceof SQLException sql && "23505".equals(sql.getSQLState())) {
                return "Ya existe un registro con esos datos.";
            }
        }
        java.util.logging.Logger.getLogger(getClass().getName()).warning(
            "Operación administrativa fallida: " + e.getClass().getSimpleName());
        return "No se pudo completar la operación.";
    }

    private String mostrarValidacion(ConstraintViolationException validacion) {
        FacesContext contexto = FacesContext.getCurrentInstance();
        boolean tieneCampo = false;
        var avisos = new java.util.TreeSet<String>();
        for (var violacion : validacion.getConstraintViolations()) {
            String ruta = violacion.getPropertyPath().toString();
            String propiedad = ruta.substring(ruta.lastIndexOf('.') + 1);
            String campo = switch (propiedad) {
                case "nombre" -> "nombreEdicion";
                case "precioVenta" -> "precio";
                case "precioCostoReferencia" -> "costo";
                case "unidadMedida" -> "unidad";
                case "sku" -> "skuEdicion";
                case "codigoBarras" -> "barrasEdicion";
                default -> propiedad;
            };
            var componente = contexto.getViewRoot().findComponent("edicion:" + campo);
            if (componente == null) {
                if ("lineas".equals(propiedad)) {
                    avisos.add("Agrega al menos un artículo.");
                } else {
                    avisos.add(violacion.getMessage());
                }
            } else {
                contexto.addMessage(componente.getClientId(contexto),
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, violacion.getMessage(), null));
                tieneCampo = true;
            }
        }
        if (tieneCampo) {
            avisos.add("Revisa los campos señalados.");
        }
        return String.join(" ", avisos);
    }

    private void mensaje(FacesMessage.Severity nivel, String texto) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(nivel, texto, null));
    }
}
