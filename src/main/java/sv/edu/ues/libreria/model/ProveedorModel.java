package sv.edu.ues.libreria.model;

import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.util.List;
import java.util.UUID;
import sv.edu.ues.libreria.rest.ProveedorRequest;
import sv.edu.ues.libreria.control.ProveedorService;
import sv.edu.ues.libreria.rest.ContactoFila;

@Named
@ViewScoped
public class ProveedorModel extends EdicionModel<ContactoFila> {
    private static final long serialVersionUID = 1L;

    @EJB
    ProveedorService service;

    private String nombreEdicion;
    private String nit;
    private String nrc;
    private String correo;
    private String telefono;

    public String getNombreEdicion() {
        return nombreEdicion;
    }

    public void setNombreEdicion(String valor) {
        nombreEdicion = valor;
    }

    public String getNit() {
        return nit;
    }

    public void setNit(String valor) {
        nit = valor;
    }

    public String getNrc() {
        return nrc;
    }

    public void setNrc(String valor) {
        nrc = valor;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String valor) {
        correo = valor;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String valor) {
        telefono = valor;
    }

    @Override
    protected void preparar(UUID id) {
        var fila = id == null ? null : service.consultar(id);
        this.id = id;
        nombreEdicion = fila == null ? null : fila.nombre();
        nit = fila == null ? null : fila.nit();
        nrc = fila == null ? null : fila.nrc();
        correo = fila == null ? null : fila.correo();
        telefono = fila == null ? null : fila.telefono();
    }

    @Override
    protected void persistir() {
        service.guardar(id, new ProveedorRequest(nombreEdicion, nit, nrc, correo, telefono));
    }

    @Override
    protected void estado(UUID id, boolean activo) {
        service.cambiarEstado(id, activo);
    }

    @Override
    protected long contar() {
        return service.contar(getNombre(), activo());
    }

    @Override
    protected List<ContactoFila> obtenerPagina(int pagina, int tamano) {
        return service.obtenerPagina(getNombre(), activo(), pagina, tamano);
    }
}
