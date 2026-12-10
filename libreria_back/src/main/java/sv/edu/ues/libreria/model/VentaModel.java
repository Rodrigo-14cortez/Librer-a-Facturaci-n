package sv.edu.ues.libreria.model;

import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import sv.edu.ues.libreria.control.VentaService;
import sv.edu.ues.libreria.control.ClienteService;
import sv.edu.ues.libreria.rest.*;

@Named
@ViewScoped
public class VentaModel extends OperacionModel {
    @EJB
    VentaService service;
    @EJB
    ClienteService contactos;

    @Override
    public boolean isCompra() {
        return false;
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
        return service.registrar(new VentaRequest(clave, contacto, OpcionComercial.id(getResponsable()), isConfirmar(), getObservaciones(),
            getLineas().stream().map(l -> new VentaRequest.Linea(l.id(), l.cantidad())).toList()));
    }

    @Override
    protected void confirmar(UUID id) {
        service.confirmar(id);
    }

    @Override
    protected void anular(UUID id) {
        service.anularBorrador(id);
    }
}
