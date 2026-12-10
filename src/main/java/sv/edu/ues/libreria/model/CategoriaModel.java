package sv.edu.ues.libreria.model;

import jakarta.ejb.EJB;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.util.List;
import java.util.UUID;
import org.primefaces.PrimeFaces;
import sv.edu.ues.libreria.control.CategoriaService;
import sv.edu.ues.libreria.control.ModoDatos;
import sv.edu.ues.libreria.rest.ApiException;
import sv.edu.ues.libreria.rest.CategoriaRequest;
import sv.edu.ues.libreria.rest.CategoriaResponse;

@Named
@ViewScoped
public class CategoriaModel extends AbstractModel<CategoriaResponse> {
    private static final long serialVersionUID = 1L;

    @EJB
    CategoriaService service;
    @Inject
    ModoDatos modoDatos;

    private boolean formularioAbierto;
    private UUID idEdicion;
    private String nombreEdicion;
    private String descripcionEdicion;

    @Override
    protected long contar() {
        return service.contar(getNombre(), activo());
    }

    @Override
    protected List<CategoriaResponse> obtenerPagina(int pagina, int tamano) {
        return service.obtenerPagina(getNombre(), activo(), pagina, tamano);
    }

    public boolean isEscrituraPermitida() {
        return modoDatos.puedeEditarCategoriasEnFaces();
    }

    public boolean isEditando() {
        return idEdicion != null;
    }

    public void nueva() {
        cancelar();
        if (autorizar()) {
            formularioAbierto = true;
        }
    }

    public void editar(UUID id) {
        cancelar();
        if (!autorizar()) {
            return;
        }
        try {
            CategoriaResponse categoria = service.consultar(id);
            seleccionar(categoria);
            idEdicion = categoria.id();
            nombreEdicion = categoria.nombre();
            descripcionEdicion = categoria.descripcion();
            formularioAbierto = true;
        } catch (ApiException e) {
            mostrarError(e.getMessage());
        } catch (jakarta.ejb.EJBException e) {
            mostrarError("No se pudo cargar la categoría para editar.");
        }
    }

    public void guardar() {
        if (!autorizar()) {
            return;
        }
        if (!formularioAbierto) {
            mostrarError("Abre el formulario antes de guardar.");
            return;
        }
        try {
            var datos = new CategoriaRequest(nombreEdicion, descripcionEdicion);
            boolean editando = isEditando();
            if (editando) {
                service.actualizar(idEdicion, datos);
            } else {
                service.crear(datos);
            }
            cancelar();
            actualizarListado(editando ? "Categoría actualizada." : "Categoría registrada.");
        } catch (ApiException e) {
            mostrarError(e.getMessage());
        }
    }

    public void cambiarEstado(UUID id, boolean activa) {
        if (!autorizar()) {
            return;
        }
        try {
            service.estado(id, activa);
            cancelar();
            actualizarListado(activa ? "Categoría activada." : "Categoría desactivada.");
        } catch (ApiException e) {
            mostrarError(e.getMessage());
        }
    }

    public void cancelar() {
        formularioAbierto = false;
        idEdicion = null;
        nombreEdicion = null;
        descripcionEdicion = null;
    }

    public String getNombreEdicion() {
        return nombreEdicion;
    }

    public void setNombreEdicion(String nombreEdicion) {
        this.nombreEdicion = nombreEdicion;
    }

    public String getDescripcionEdicion() {
        return descripcionEdicion;
    }

    public void setDescripcionEdicion(String descripcionEdicion) {
        this.descripcionEdicion = descripcionEdicion;
    }

    private boolean autorizar() {
        if (isEscrituraPermitida()) {
            return true;
        }
        mostrarError("Las escrituras de categorías están deshabilitadas.");
        return false;
    }

    private void actualizarListado(String mensaje) {
        buscar();
        FacesContext.getCurrentInstance().addMessage(null,
            new FacesMessage(FacesMessage.SEVERITY_INFO, mensaje, null));
        PrimeFaces.current().ajax().update("consulta:tabla", "consulta:detalle", "consulta:mensajes");
    }

    private void mostrarError(String mensaje) {
        var contexto = FacesContext.getCurrentInstance();
        contexto.validationFailed();
        contexto.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, mensaje, null));
    }
}
