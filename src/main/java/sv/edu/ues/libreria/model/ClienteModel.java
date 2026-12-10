package sv.edu.ues.libreria.model;

import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.util.List;
import java.util.UUID;
import sv.edu.ues.libreria.rest.ClienteRequest;
import sv.edu.ues.libreria.control.ClienteService;
import sv.edu.ues.libreria.rest.ContactoFila;

@Named
@ViewScoped
public class ClienteModel extends EdicionModel<ContactoFila> {
    private static final long serialVersionUID = 1L;

    @EJB
    ClienteService service;

    private String nombreEdicion;
    private String tipoIdentificacion;
    private String numeroIdentificacion;
    private String nrc;
    private String correo;
    private String telefono;
    private String direccion;

    public String getNombreEdicion() {
        return nombreEdicion;
    }

    public void setNombreEdicion(String valor) {
        nombreEdicion = valor;
    }

    public String getTipoIdentificacion() {
        return tipoIdentificacion;
    }

    public void setTipoIdentificacion(String valor) {
        tipoIdentificacion = valor;
    }

    public String getNumeroIdentificacion() {
        return numeroIdentificacion;
    }

    public void setNumeroIdentificacion(String valor) {
        numeroIdentificacion = valor;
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

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String valor) {
        direccion = valor;
    }

    @Override
    protected void preparar(UUID id) {
        var fila = id == null ? null : service.consultar(id);
        this.id = id;
        nombreEdicion = fila == null ? null : fila.nombre();
        tipoIdentificacion = fila == null ? null : fila.tipoIdentificacion();
        numeroIdentificacion = fila == null ? null : fila.numeroIdentificacion();
        nrc = fila == null ? null : fila.nrc();
        correo = fila == null ? null : fila.correo();
        telefono = fila == null ? null : fila.telefono();
        direccion = fila == null ? null : fila.direccion();
    }

    @Override
    protected void persistir() {
        service.guardar(id, new ClienteRequest(nombreEdicion, tipoIdentificacion, numeroIdentificacion, nrc, correo, telefono, direccion));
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
