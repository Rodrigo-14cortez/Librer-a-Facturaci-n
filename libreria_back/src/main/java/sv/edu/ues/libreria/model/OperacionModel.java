package sv.edu.ues.libreria.model;

import jakarta.ejb.EJB;
import jakarta.inject.Inject;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import sv.edu.ues.libreria.control.Importes;
import sv.edu.ues.libreria.control.ModoDatos;
import sv.edu.ues.libreria.control.UsuarioService;
import sv.edu.ues.libreria.control.ProductoService;
import sv.edu.ues.libreria.rest.*;

public abstract class OperacionModel extends AccionModel<OperacionResumen> {
    private static final ZoneId ZONA = ZoneId.of("America/El_Salvador");

    @EJB
    ProductoService productos;
    @EJB
    UsuarioService usuarios;
    @Inject
    ModoDatos acceso;


    private UUID clave;
    private OpcionComercial contacto;
    private OpcionComercial responsable;
    private OpcionComercial filtroContacto;
    private LocalDate desde;
    private LocalDate hasta;
    private String observaciones;
    private String referencia;
    private OpcionComercial producto;
    private BigDecimal cantidad;
    private BigDecimal costo;
    private boolean confirmar;
    private final List<Linea> lineas = new ArrayList<>();
    private OperacionDetalle detalle;
    private OperacionResumen ultimaVenta;
    private Linea lineaEnEdicion;

    public record Linea(UUID id, String nombre, BigDecimal cantidad, BigDecimal precio, BigDecimal importe)
        implements Serializable {
    }

    protected abstract Pagina<OperacionResumen> listar(UUID contacto, String estado, OffsetDateTime desde,
        OffsetDateTime hasta, int pagina, int tamano);
    protected abstract OperacionDetalle detalle(UUID id);
    protected abstract OperacionResumen registrar(UUID clave, UUID contacto);
    protected abstract void confirmar(UUID id);
    protected abstract void anular(UUID id);
    public abstract boolean isCompra();
    public abstract List<OpcionComercial> buscarContactos(String texto);

    public List<OpcionComercial> buscarProductos(String texto) {
        return productos.obtenerPagina(limpiar(texto), null, null, null, true, 0, 25).stream()
            .map(fila -> new OpcionComercial(fila.id(), fila.nombre())).toList();
    }

    public boolean isDesarrolloLocal() {
        return acceso.desarrolloLocal();
    }

    public List<OpcionComercial> buscarResponsables(String texto) {
        return usuarios.listar(limpiar(texto), true, 0, 25).elementos().stream()
            .map(fila -> new OpcionComercial(fila.id(), fila.nombre())).toList();
    }

    public OpcionComercial getResponsable() {
        return responsable;
    }

    public void setResponsable(OpcionComercial responsable) {
        this.responsable = responsable;
    }

    public void nuevo() {
        clave = UUID.randomUUID();
        contacto = null;
        responsable = null;
        observaciones = null;
        referencia = null;
        confirmar = true;
        lineas.clear();
        limpiarLinea();
    }

    public void agregar() {
        ejecutar(() -> {
            UUID id = OpcionComercial.id(producto);
            if (id == null) {
                throw new ApiException(400, "Seleccione un producto");
            }
            boolean nuevo = lineaEnEdicion == null;
            if ((nuevo && lineas.size() >= 100)
                || lineas.stream().anyMatch(linea -> linea != lineaEnEdicion && linea.id().equals(id))) {
                throw new ApiException(400, "Se admite una línea por producto y hasta 100 líneas");
            }
            var fila = productos.consultar(id);
            BigDecimal precio = isCompra() ? costo : fila.precioVenta();
            if (cantidad == null || cantidad.signum() <= 0) {
                throw new ApiException(400, "Ingresa una cantidad mayor que cero.");
            }
            if (precio == null || precio.signum() < 0) {
                throw new ApiException(400, "Ingresa un costo válido.");
            }
            var linea = new Linea(id, fila.nombre(), cantidad, precio, Importes.linea(cantidad, precio));
            if (nuevo) {
                lineas.add(linea);
            } else {
                lineas.set(lineas.indexOf(lineaEnEdicion), linea);
            }
            limpiarLinea();
        }, null);
    }

    public void limpiarLinea() {
        producto = null;
        cantidad = isCompra() ? null : BigDecimal.ONE;
        costo = null;
        lineaEnEdicion = null;
    }

    public boolean isEditandoLinea() {
        return lineaEnEdicion != null;
    }

    public void editarLinea(Linea linea) {
        lineaEnEdicion = linea;
        producto = new OpcionComercial(linea.id(), linea.nombre());
        cantidad = linea.cantidad();
        costo = linea.precio();
    }

    public void quitar(Linea linea) {
        lineas.remove(linea);
        if (linea.equals(lineaEnEdicion)) {
            limpiarLinea();
        }
    }

    public void guardar() {
        ejecutar(() -> {
            if (clave == null) {
                throw new ApiException(409, "Abra una operación nueva");
            }
            if (lineaEnEdicion != null) {
                throw new ApiException(400, "Aplica o cancela los cambios del artículo antes de guardar.");
            }
            if (producto != null) {
                throw new ApiException(400, "Agrega el artículo seleccionado antes de guardar.");
            }
            var operacion = registrar(clave, OpcionComercial.id(contacto));
            clave = null;
            actualizarListado();
            if (!isCompra()) {
                var responsableAnterior = responsable;
                nuevo();
                responsable = responsableAnterior;
                ultimaVenta = operacion;
                org.primefaces.PrimeFaces.current().ajax().update("edicion:puesto");
            }
        }, "Operación registrada.");
    }

    public OperacionResumen getUltimaVenta() {
        return ultimaVenta;
    }

    public void ver(UUID id) {
        ejecutar(() -> detalle = detalle(id), null);
    }

    public void procesar(UUID id) {
        ejecutar(() -> {
            confirmar(id);
            actualizarListado();
        }, "Operación procesada.");
    }

    public void cancelarBorrador(UUID id) {
        ejecutar(() -> {
            anular(id);
            actualizarListado();
        }, "Borrador anulado.");
    }

    @Override
    public void buscar() {
        super.buscar();
        detalle = null;
    }

    @Override
    public void limpiarFiltros() {
        filtroContacto = null;
        desde = null;
        hasta = null;
        super.limpiarFiltros();
    }

    private Pagina<OperacionResumen> consultar(int pagina, int tamano) {
        return listar(OpcionComercial.id(filtroContacto), limpiar(getEstado()),
            desde == null ? null : desde.atStartOfDay(ZONA).toOffsetDateTime(),
            hasta == null ? null : hasta.plusDays(1).atStartOfDay(ZONA).toOffsetDateTime(), pagina, tamano);
    }

    @Override
    protected long contar() {
        return consultar(0, 1).total();
    }

    @Override
    protected List<OperacionResumen> obtenerPagina(int pagina, int tamano) {
        return consultar(pagina, tamano).elementos();
    }

    public BigDecimal getTotal() {
        return lineas.stream().map(Linea::importe).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public List<Linea> getLineas() {
        return List.copyOf(lineas);
    }

    public OperacionDetalle getDetalle() {
        return detalle;
    }

    public OpcionComercial getContacto() {
        return contacto;
    }

    public void setContacto(OpcionComercial valor) {
        contacto = valor;
    }

    public OpcionComercial getFiltroContacto() {
        return filtroContacto;
    }

    public void setFiltroContacto(OpcionComercial valor) {
        filtroContacto = valor;
    }

    public LocalDate getDesde() {
        return desde;
    }

    public void setDesde(LocalDate valor) {
        desde = valor;
    }

    public LocalDate getHasta() {
        return hasta;
    }

    public void setHasta(LocalDate valor) {
        hasta = valor;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String valor) {
        observaciones = valor;
    }

    public String getReferencia() {
        return referencia;
    }

    public void setReferencia(String valor) {
        referencia = valor;
    }

    public OpcionComercial getProducto() {
        return producto;
    }

    public void setProducto(OpcionComercial valor) {
        producto = valor;
    }

    public BigDecimal getCantidad() {
        return cantidad;
    }

    public void setCantidad(BigDecimal valor) {
        cantidad = valor;
    }

    public BigDecimal getCosto() {
        return costo;
    }

    public void setCosto(BigDecimal valor) {
        costo = valor;
    }

    public boolean isConfirmar() {
        return confirmar;
    }

    public void setConfirmar(boolean valor) {
        confirmar = valor;
    }

}
