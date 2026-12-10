package sv.edu.ues.libreria.model;

import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import sv.edu.ues.libreria.control.CompraService;
import sv.edu.ues.libreria.control.ProveedorService;
import sv.edu.ues.libreria.rest.*;

@Named
@ViewScoped
public class CompraModel extends OperacionModel {
    @EJB
    CompraService service;
    @EJB
    ProveedorService contactos;

    @Override
    public boolean isCompra() {
        return true;
    }

    @Override
    public List<OpcionComercial> buscarContactos(String texto) {
        return contactos.obtenerPagina(limpiar(texto), null, 0, 25).stream()
            .map(fila -> new OpcionComercial(fila.id(), fila.nombre())).toList();
    }

    @Override
    protected Pagina<OperacionResumen> listar(UUID contacto, String estado, OffsetDateTime desde,
        OffsetDateTime hasta, int pagina, int tamano) {
        return service.listar(contacto, estado, desde, hasta, pagina, tamano);
    }

    @Override
    protected OperacionDetalle detalle(UUID id) {
        return service.detalle(id);
    }

    @Override
    protected OperacionResumen registrar(UUID clave, UUID contacto) {
        return service.registrar(new CompraRequest(clave, contacto, OpcionComercial.id(getResponsable()), getReferencia(), getObservaciones(),
            getLineas().stream().map(l -> new CompraRequest.Linea(l.id(), l.cantidad(), l.precio())).toList()));
    }

    @Override
    protected void confirmar(UUID id) {
        service.recibir(id);
    }

    @Override
    protected void anular(UUID id) {
        service.anularBorrador(id);
    }
}
