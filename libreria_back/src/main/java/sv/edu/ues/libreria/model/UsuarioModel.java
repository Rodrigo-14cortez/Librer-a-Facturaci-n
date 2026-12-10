package sv.edu.ues.libreria.model;

import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.util.List;
import java.util.UUID;
import sv.edu.ues.libreria.control.UsuarioService;
import sv.edu.ues.libreria.rest.UsuarioRequest;
import sv.edu.ues.libreria.rest.UsuarioResponse;

@Named
@ViewScoped
public class UsuarioModel extends EdicionModel<UsuarioResponse> {
    @EJB
    UsuarioService service;

    private String nombreEdicion;
    private String correo;
    private UsuarioRequest.Rol rol;
    private transient String contrasena;

    @Override
    protected void preparar(UUID id) {
        var fila = id == null ? null : service.consultar(id);
        this.id = id;
        nombreEdicion = fila == null ? null : fila.nombre();
        correo = fila == null ? null : fila.correo();
        rol = fila == null ? UsuarioRequest.Rol.CAJA : UsuarioRequest.Rol.valueOf(fila.rol());
        contrasena = null;
    }

    @Override
    protected void persistir() {
        try {
            service.guardar(id, new UsuarioRequest(nombreEdicion, correo, rol, contrasena));
        } finally {
            contrasena = null;
        }
    }

    @Override
    protected void estado(UUID id, boolean activo) {
        service.estado(id, activo);
    }

    @Override
    protected long contar() {
        return service.listar(getNombre(), activo(), 0, 1).total();
    }

    @Override
    protected List<UsuarioResponse> obtenerPagina(int pagina, int tamano) {
        return service.listar(getNombre(), activo(), pagina, tamano).elementos();
    }

    public UsuarioRequest.Rol[] getRoles() {
        return UsuarioRequest.Rol.values();
    }

    public String getNombreEdicion() {
        return nombreEdicion;
    }

    public void setNombreEdicion(String valor) {
        nombreEdicion = valor;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String valor) {
        correo = valor;
    }

    public UsuarioRequest.Rol getRol() {
        return rol;
    }

    public void setRol(UsuarioRequest.Rol valor) {
        rol = valor;
    }

    public String getContrasena() {
        return contrasena;
    }

    public void setContrasena(String valor) {
        contrasena = valor;
    }

}
