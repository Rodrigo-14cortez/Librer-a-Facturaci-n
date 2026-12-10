package sv.edu.ues.libreria.model;

import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.util.List;
import sv.edu.ues.libreria.control.InventarioService;
import sv.edu.ues.libreria.control.ProductoService;
import sv.edu.ues.libreria.rest.MovimientoResponse;

@Named
@ViewScoped
public class HistorialModel extends AbstractModel<MovimientoResponse> {
    @EJB
    InventarioService service;
    @EJB
    ProductoService productos;

    private OpcionComercial producto;

    public List<OpcionComercial> buscarProductos(String texto) {
        return productos.obtenerPagina(limpiar(texto), null, null, null, null, 0, 25).stream()
            .map(fila -> new OpcionComercial(fila.id(), fila.nombre())).toList();
    }

    public OpcionComercial getProducto() {
        return producto;
    }

    public void setProducto(OpcionComercial producto) {
        this.producto = producto;
    }

    @Override
    public void limpiarFiltros() {
        producto = null;
        super.limpiarFiltros();
    }

    @Override
    protected long contar() {
        return service.historial(OpcionComercial.id(producto), 0, 1).total();
    }

    @Override
    protected List<MovimientoResponse> obtenerPagina(int pagina, int tamano) {
        return service.historial(OpcionComercial.id(producto), pagina, tamano).elementos();
    }
}
