package sv.edu.ues.libreria.model;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import java.io.Serializable;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import org.primefaces.component.datatable.DataTable;
import org.primefaces.model.FilterMeta;
import org.primefaces.model.LazyDataModel;
import org.primefaces.model.SortMeta;

public abstract class AbstractModel<T extends Serializable> implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(AbstractModel.class.getName());

    private String nombre;
    private String estado = "";
    private T seleccionado;
    private boolean errorConsulta;
    private final LazyDataModel<T> listado = new LazyDataModel<>() {
        @Override
        public int count(Map<String, FilterMeta> filtros) {
            errorConsulta = false;
            try {
                return (int) Math.min(Integer.MAX_VALUE, contar());
            } catch (RuntimeException e) {
                mostrarError(e);
                return 0;
            }
        }

        @Override
        public List<T> load(int primero, int tamano, Map<String, SortMeta> orden,
                            Map<String, FilterMeta> filtros) {
            if (errorConsulta || getRowCount() == 0) {
                return List.of();
            }
            try {
                return obtenerPagina(primero / tamano, tamano);
            } catch (RuntimeException e) {
                mostrarError(e);
                return List.of();
            }
        }
    };

    protected abstract long contar();
    protected abstract List<T> obtenerPagina(int pagina, int tamano);

    public void buscar() {
        seleccionado = null;
        var contexto = FacesContext.getCurrentInstance();
        if (contexto != null && contexto.getViewRoot().findComponent("consulta:tabla") instanceof DataTable tabla) {
            tabla.setFirst(0);
        }
    }

    public void limpiarFiltros() {
        nombre = null;
        estado = "";
        buscar();
    }

    public void seleccionar(T fila) {
        seleccionado = fila;
    }

    public T getSeleccionado() {
        return seleccionado;
    }

    public LazyDataModel<T> getListado() {
        return listado;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = limpiar(nombre);
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public boolean isErrorConsulta() {
        return errorConsulta;
    }

    protected Boolean activo() {
        if ("true".equals(estado)) {
            return Boolean.TRUE;
        }
        if ("false".equals(estado)) {
            return Boolean.FALSE;
        }
        return null;
    }

    protected static String limpiar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }

    private void mostrarError(RuntimeException e) {
        errorConsulta = true;
        LOG.warning("Consulta administrativa fallida: " + e.getClass().getSimpleName());
        var contexto = FacesContext.getCurrentInstance();
        if (contexto != null) {
            contexto.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR,
                "No se pudo cargar el listado. Vuelva a intentar la consulta.", null));
        }
    }
}
