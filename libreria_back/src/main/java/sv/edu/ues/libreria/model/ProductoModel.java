package sv.edu.ues.libreria.model;

import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.util.List;
import java.util.UUID;
import java.math.BigDecimal;
import sv.edu.ues.libreria.control.CategoriaService;
import sv.edu.ues.libreria.rest.ProductoRequest;
import sv.edu.ues.libreria.rest.ExistenciaResponse;
import sv.edu.ues.libreria.control.ProductoService;
import sv.edu.ues.libreria.rest.ProductoResponse;

@Named
@ViewScoped
public class ProductoModel extends EdicionModel<ProductoResponse> {
    private static final long serialVersionUID = 1L;

    @EJB
    ProductoService service;

    @EJB
    CategoriaService categorias;

    private ExistenciaResponse existencia;
    private OpcionComercial categoria;
    private OpcionComercial categoriaEdicion;
    private String nombreEdicion;
    private String skuEdicion;
    private String barrasEdicion;
    private String descripcion;
    private String unidad;
    private BigDecimal precio;
    private BigDecimal costo;
    private boolean controlaExistencias;

    public OpcionComercial getCategoria() {
        return categoria;
    }

    public void setCategoria(OpcionComercial valor) {
        categoria = valor;
    }

    public OpcionComercial getCategoriaEdicion() {
        return categoriaEdicion;
    }

    public void setCategoriaEdicion(OpcionComercial valor) {
        categoriaEdicion = valor;
    }

    public String getNombreEdicion() {
        return nombreEdicion;
    }

    public void setNombreEdicion(String valor) {
        nombreEdicion = valor;
    }

    public String getSkuEdicion() {
        return skuEdicion;
    }

    public void setSkuEdicion(String valor) {
        skuEdicion = valor;
    }

    public String getBarrasEdicion() {
        return barrasEdicion;
    }

    public void setBarrasEdicion(String valor) {
        barrasEdicion = valor;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String valor) {
        descripcion = valor;
    }

    public String getUnidad() {
        return unidad;
    }

    public void setUnidad(String valor) {
        unidad = valor;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public void setPrecio(BigDecimal valor) {
        precio = valor;
    }

    public BigDecimal getCosto() {
        return costo;
    }

    public void setCosto(BigDecimal valor) {
        costo = valor;
    }

    public boolean isControlaExistencias() {
        return controlaExistencias;
    }

    public void setControlaExistencias(boolean valor) {
        controlaExistencias = valor;
    }

    public List<OpcionComercial> buscarCategorias(String texto) {
        return categorias.obtenerPagina(limpiar(texto), null, 0, 25).stream()
            .map(fila -> new OpcionComercial(fila.id(), fila.nombre())).toList();
    }

    public ExistenciaResponse getExistencia() {
        return existencia;
    }

    public void ver(ProductoResponse fila) {
        ejecutar(() -> {
            existencia = service.existencia(fila.id());
            seleccionar(fila);
        }, null);
    }

    @Override
    protected void preparar(UUID id) {
        var fila = id == null ? null : service.consultar(id);
        this.id = id;
        nombreEdicion = fila == null ? null : fila.nombre();
        skuEdicion = fila == null ? null : fila.sku();
        barrasEdicion = fila == null ? null : fila.codigoBarras();
        descripcion = fila == null ? null : fila.descripcion();
        categoriaEdicion = null;
        if (fila != null && fila.categoriaId() != null) {
            var categoriaActual = categorias.consultar(fila.categoriaId());
            categoriaEdicion = new OpcionComercial(categoriaActual.id(), categoriaActual.nombre());
        }
        unidad = fila == null ? "UNIDAD" : fila.unidadMedida();
        precio = fila == null ? null : fila.precioVenta();
        costo = fila == null ? null : fila.precioCostoReferencia();
        controlaExistencias = fila == null || fila.controlaExistencias();
    }

    @Override
    protected void persistir() {
        var solicitud = new ProductoRequest(OpcionComercial.id(categoriaEdicion),
            limpiar(skuEdicion), limpiar(barrasEdicion), nombreEdicion, descripcion, unidad,
            precio, costo, controlaExistencias);
        if (id == null) {
            service.crear(solicitud);
        } else {
            service.actualizar(id, solicitud);
        }
    }

    @Override
    protected void estado(UUID id, boolean activo) {
        service.estado(id, activo);
    }

    private String sku;
    private String barras;

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = limpiar(sku);
    }

    public String getBarras() {
        return barras;
    }

    public void setBarras(String barras) {
        this.barras = limpiar(barras);
    }

    @Override
    public void limpiarFiltros() {
        sku = null;
        barras = null;
        categoria = null;
        super.limpiarFiltros();
    }

    @Override
    protected long contar() {
        return service.contar(getNombre(), sku, barras, OpcionComercial.id(categoria), activo());
    }

    @Override
    protected List<ProductoResponse> obtenerPagina(int pagina, int tamano) {
        return service.obtenerPagina(getNombre(), sku, barras, OpcionComercial.id(categoria), activo(), pagina, tamano);
    }
}
