package sv.edu.ues.libreria.model;

import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.util.List;
import java.util.UUID;
import java.math.BigDecimal;
import jakarta.inject.Inject;
import sv.edu.ues.libreria.control.CategoriaService;
import sv.edu.ues.libreria.control.UsuarioEnOperacion;
import sv.edu.ues.libreria.rest.MovimientoRequest;
import sv.edu.ues.libreria.control.InventarioService;
import sv.edu.ues.libreria.control.ProductoService;
import sv.edu.ues.libreria.rest.InventarioFila;
import sv.edu.ues.libreria.rest.ProductoResponse;

@Named
@ViewScoped
public class InventarioModel extends AccionModel<InventarioFila> {
    private static final long serialVersionUID = 1L;

    @EJB
    InventarioService service;
    @EJB
    ProductoService productos;

    private ProductoResponse detalleProducto;

    @EJB
    CategoriaService categorias;
    @Inject
    UsuarioEnOperacion seguridad;

    private OpcionComercial categoria;
    private UUID clave;
    private UUID producto;
    private MovimientoRequest.Tipo tipo;
    private BigDecimal cantidad;
    private String motivo;

    public List<OpcionComercial> buscarCategorias(String texto) {
        return categorias.obtenerPagina(limpiar(texto), null, 0, 25).stream()
            .map(fila -> new OpcionComercial(fila.id(), fila.nombre())).toList();
    }

    public void ver(InventarioFila fila) {
        ejecutar(() -> {
            detalleProducto = productos.consultar(fila.productoId());
            seleccionar(fila);
        }, null);
    }

    public ProductoResponse getDetalleProducto() {
        return detalleProducto;
    }

    public void nuevo(UUID producto) {
        this.producto = producto;
        clave = UUID.randomUUID();
        tipo = null;
        cantidad = null;
        motivo = null;
    }

    public void registrar() {
        ejecutar(() -> {
            service.registrar(new MovimientoRequest(clave, producto, tipo, cantidad, motivo));
            clave = null;
            actualizarListado();
        }, "Movimiento registrado.");
    }

    public boolean isAdministrador() {
        return seguridad.administrador();
    }

    public MovimientoRequest.Tipo[] getTipos() {
        return MovimientoRequest.Tipo.values();
    }

    public OpcionComercial getCategoria() {
        return categoria;
    }

    public void setCategoria(OpcionComercial valor) {
        categoria = valor;
    }

    public MovimientoRequest.Tipo getTipo() {
        return tipo;
    }

    public void setTipo(MovimientoRequest.Tipo valor) {
        tipo = valor;
    }

    public BigDecimal getCantidad() {
        return cantidad;
    }

    public void setCantidad(BigDecimal valor) {
        cantidad = valor;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String valor) {
        motivo = valor;
    }

    @Override
    public void limpiarFiltros() {
        categoria = null;
        super.limpiarFiltros();
    }

    @Override
    protected long contar() {
        return service.contar(getNombre(), OpcionComercial.id(categoria));
    }

    @Override
    protected List<InventarioFila> obtenerPagina(int pagina, int tamano) {
        return service.obtenerPagina(getNombre(), OpcionComercial.id(categoria), pagina, tamano);
    }
}
