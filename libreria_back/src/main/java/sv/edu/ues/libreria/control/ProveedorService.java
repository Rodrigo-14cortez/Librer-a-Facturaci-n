package sv.edu.ues.libreria.control;

import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import sv.edu.ues.libreria.entity.Proveedor;
import sv.edu.ues.libreria.rest.ProveedorRequest;
import sv.edu.ues.libreria.rest.ProveedorResponse;
import sv.edu.ues.libreria.rest.ApiException;
import sv.edu.ues.libreria.rest.ContactoFila;

@Stateless
public class ProveedorService {
    @Inject
    ProveedorDAO dao;

    public List<ContactoFila> obtenerPagina(String nombre, Boolean activo, int pagina, int tamano) {
        Parametros.pagina(pagina, tamano);
        return dao.obtenerPagina(pagina * tamano, tamano, filtros(nombre, activo), "nombre").stream()
            .map(contacto -> new ContactoFila(contacto.id, contacto.nombre, contacto.correo,
                contacto.telefono, contacto.activo))
            .toList();
    }

    public long contar(String nombre, Boolean activo) {
        return dao.contar(filtros(nombre, activo));
    }

    @Inject
    ModoDatos acceso;

    public ProveedorResponse consultar(UUID id) {
        return respuesta(requerir(dao.buscarPorId(id)));
    }

    public ProveedorResponse guardar(UUID id, @NotNull @Valid ProveedorRequest solicitud) {
        acceso.exigirEscrituraCatalogo("/paginas/Proveedores.xhtml");
        Proveedor contacto = id == null ? new Proveedor() : requerir(dao.bloquear(id));
        contacto.nombre = solicitud.nombre().strip();
        contacto.nit = Parametros.texto(solicitud.nit());
        contacto.nrc = Parametros.texto(solicitud.nrc());
        contacto.correo = Parametros.texto(solicitud.correo());
        contacto.telefono = Parametros.texto(solicitud.telefono());
        return respuesta(id == null ? dao.guardar(contacto) : dao.actualizar(contacto));
    }

    public ProveedorResponse cambiarEstado(UUID id, boolean activo) {
        acceso.exigirEscrituraCatalogo("/paginas/Proveedores.xhtml");
        Proveedor contacto = requerir(dao.bloquear(id));
        contacto.activo = activo;
        return respuesta(dao.actualizar(contacto));
    }

    private Proveedor requerir(Proveedor contacto) {
        if (contacto == null) {
            throw new ApiException(404, "Registro no encontrado");
        }
        return contacto;
    }

    private ProveedorResponse respuesta(Proveedor contacto) {
        return new ProveedorResponse(contacto.id, contacto.activo, contacto.nombre,
            contacto.nit, contacto.nrc, contacto.correo, contacto.telefono);
    }

    private Map<String, Object> filtros(String nombre, Boolean activo) {
        Map<String, Object> filtros = new HashMap<>();
        if (nombre != null) {
            filtros.put("nombre", nombre);
        }
        if (activo != null) {
            filtros.put("activo", activo);
        }
        return filtros;
    }
}
