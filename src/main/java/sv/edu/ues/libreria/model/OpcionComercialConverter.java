package sv.edu.ues.libreria.model;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import jakarta.faces.convert.Converter;
import jakarta.faces.convert.ConverterException;
import jakarta.faces.convert.FacesConverter;
import sv.edu.ues.libreria.control.Parametros;
import sv.edu.ues.libreria.rest.ApiException;

@FacesConverter("opcionComercial")
public class OpcionComercialConverter implements Converter<OpcionComercial> {
    @Override
    public OpcionComercial getAsObject(FacesContext context, UIComponent component, String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        int separador = valor.indexOf('|');
        String id = separador < 0 ? valor : valor.substring(0, separador);
        String nombre = separador < 0 ? id : valor.substring(separador + 1);
        try {
            return new OpcionComercial(Parametros.uuid(id), nombre);
        } catch (ApiException ex) {
            throw new ConverterException(new FacesMessage(FacesMessage.SEVERITY_ERROR,
                "Seleccione un registro de la lista.", null));
        }
    }

    @Override
    public String getAsString(FacesContext context, UIComponent component, OpcionComercial opcion) {
        return opcion == null ? "" : opcion.id() + "|" + opcion.nombre();
    }
}
