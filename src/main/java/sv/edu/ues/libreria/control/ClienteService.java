package sv.edu.ues.libreria.control;

import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import sv.edu.ues.libreria.entity.Cliente;
import sv.edu.ues.libreria.rest.ClienteRequest;
import sv.edu.ues.libreria.rest.ClienteResponse;
import sv.edu.ues.libreria.rest.ApiException;
import sv.edu.ues.libreria.rest.ContactoFila;

@Stateless
public class ClienteService {
    @Inject
    ClienteDAO dao;

    public List<ContactoFila> obtenerPagina(String nombre, Boolean activo, int pagina, int tamano) {
        Parametros.pagina(pagina, tamano);
        return dao.obtenerPagina(pagina * tamano, tamano, filtros(nombre, activo), "nombreRazonSocial").stream()
            .map(contacto -> new ContactoFila(contacto.id, contacto.nombreRazonSocial, contacto.correo,
                contacto.telefono, contacto.activo))
            .toList();
    }

    public long contar(String nombre, Boolean activo) {
        return dao.contar(filtros(nombre, activo));
    }

    @Inject
    ModoDatos acceso;

    public ClienteResponse consultar(UUID id) {
        return respuesta(requerir(dao.buscarPorId(id)));
    }

    public ClienteResponse guardar(UUID id, @NotNull @Valid ClienteRequest solicitud) {
        acceso.exigirEscrituraCatalogo("/paginas/Clientes.xhtml");
        Cliente contacto = id == null ? new Cliente() : requerir(dao.bloquear(id));
        contacto.nombreRazonSocial = solicitud.nombre().strip();
        contacto.tipoIdentificacion = Parametros.texto(solicitud.tipoIdentificacion());
        contacto.numeroIdentificacion = Parametros.texto(solicitud.numeroIdentificacion());
        contacto.nrc = Parametros.texto(solicitud.nrc());
        contacto.correo = Parametros.texto(solicitud.correo());
        contacto.telefono = Parametros.texto(solicitud.telefono());
        contacto.direccion = Parametros.texto(solicitud.direccion());
        return respuesta(id == null ? dao.guardar(contacto) : dao.actualizar(contacto));
    }

    public ClienteResponse cambiarEstado(UUID id, boolean activo) {
        acceso.exigirEscrituraCatalogo("/paginas/Clientes.xhtml");
        Cliente contacto = requerir(dao.bloquear(id));
        contacto.activo = activo;
        return respuesta(dao.actualizar(contacto));
    }

    private Cliente requerir(Cliente contacto) {
        if (contacto == null) {
            throw new ApiException(404, "Registro no encontrado");
        }
        return contacto;
    }

    private ClienteResponse respuesta(Cliente contacto) {
        return new ClienteResponse(contacto.id, contacto.activo, contacto.nombreRazonSocial,
            contacto.tipoIdentificacion, contacto.numeroIdentificacion, contacto.nrc, contacto.correo, contacto.telefono, contacto.direccion);
    }

    private Map<String, Object> filtros(String nombre, Boolean activo) {
        Map<String, Object> filtros = new HashMap<>();
        if (nombre != null) {
            filtros.put("nombreRazonSocial", nombre);
        }
        if (activo != null) {
            filtros.put("activo", activo);
        }
        return filtros;
    }
}
