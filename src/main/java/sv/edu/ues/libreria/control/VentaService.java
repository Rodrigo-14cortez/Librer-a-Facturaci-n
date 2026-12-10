package sv.edu.ues.libreria.control;

import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import sv.edu.ues.libreria.entity.Venta;
import sv.edu.ues.libreria.entity.VentaDetalle;
import sv.edu.ues.libreria.entity.Producto;
import sv.edu.ues.libreria.entity.Usuario;
import sv.edu.ues.libreria.rest.*;

@Stateless
public class VentaService {
    @Inject
    VentaDAO dao;
    @Inject
    VentaDetalleDAO detalles;
    @Inject
    ClienteDAO contactos;
    @Inject
    ProductoService productos;
    @Inject
    InventarioService inventario;
    @Inject
    UsuarioEnOperacion seguridad;

    public OperacionResumen consultar(UUID id) {
        return resumen(existente(dao.buscarPorId(id)));
    }

    public Pagina<OperacionResumen> listar(UUID contacto, String estado, OffsetDateTime desde,
        OffsetDateTime hasta, int pagina, int tamano) {
        Parametros.pagina(pagina, tamano);
        if (desde != null && hasta != null && !desde.isBefore(hasta)) {
            throw new ApiException(400, "El intervalo de fechas es inválido");
        }
        if (estado != null && !java.util.Set.of("BORRADOR", "CONFIRMADA", "ANULADA").contains(estado)) {
            throw new ApiException(400, "Estado inválido");
        }
        return new Pagina<>(dao.filtrar(contacto, estado, desde, hasta, pagina * tamano, tamano).stream()
            .map(this::resumen).toList(), dao.contar(contacto, estado, desde, hasta), pagina, tamano);
    }

    public OperacionDetalle detalle(UUID id) {
        var orden = existente(dao.buscarPorId(id));
        return new OperacionDetalle(resumen(orden), orden.getCliente() == null ? null : orden.getCliente().id,
            orden.getCliente() == null ? null : orden.getCliente().nombreRazonSocial,
            null, orden.observaciones,
            detalles.porDocumento(id).stream().map(linea -> new OperacionDetalle.Linea(linea.getProducto().getId(),
                linea.nombreProducto, linea.cantidad, linea.precioUnitario, linea.totalLinea)).toList());
    }

    public OperacionResumen registrar(@NotNull @Valid VentaRequest datos) {
        Usuario usuario = seguridad.responsable(datos.usuarioId(), "ADMIN", "CAJA");
        if (dao.buscarPorId(datos.clave()) != null) {
            throw new ApiException(409, "La operación con esa clave ya fue registrada");
        }
        var orden = new Venta();
        orden.id = datos.clave();
        orden.usuario = usuario;
        orden.observaciones = Parametros.texto(datos.observaciones());
        if (datos.clienteId() != null) {
            orden.asignarCliente(contactos.bloquear(datos.clienteId()));
            if (orden.getCliente() == null || !orden.getCliente().activo) {
                throw new ApiException(409, "El cliente debe existir y estar activo");
            }
        }
        var catalogo = new LinkedHashMap<UUID, Producto>();
        for (var id : Importes.productos(datos.lineas(), VentaRequest.Linea::productoId)) {
            var producto = productos.bloquear(id);
            if (!producto.getActivo()) {
                throw new ApiException(409, "El producto " + producto.getNombre() + " está inactivo");
            }
            catalogo.put(id, producto);
        }
        for (var item : datos.lineas()) {
            var producto = catalogo.get(item.productoId());
            var linea = new VentaDetalle();
            linea.venta = orden;
            linea.producto = producto;
            linea.cantidad = item.cantidad();
            linea.precioUnitario = producto.getPrecioVenta();
            linea.nombreProducto = producto.getNombre();
            orden.detalles.add(linea);
            orden.total = orden.total.add(Importes.linea(linea.cantidad, linea.precioUnitario));
        }
        orden.total = Importes.total(orden.total);
        orden.subtotal = orden.total;
        dao.guardar(orden);
        if (datos.confirmar()) {
            aplicarConfirmacion(orden, orden.detalles, catalogo, usuario);
        }
        dao.cargarGeneradas(orden);
        return resumen(orden);
    }

    public OperacionResumen confirmar(UUID id) {
        Usuario usuario = seguridad.autorizar("ADMIN", "CAJA");
        var orden = existente(dao.bloquear(id));
        if (!"CONFIRMADA".equals(orden.estado)) {
            cerrar(orden, usuario == null ? seguridad.responsableLocal(orden.getUsuario().id) : usuario);
        }
        return resumen(orden);
    }

    public OperacionResumen anularBorrador(UUID id) {
        seguridad.autorizar("ADMIN", "CAJA");
        var orden = existente(dao.bloquear(id));
        if (!"ANULADA".equals(orden.estado)) {
            exigirBorrador(orden);
            orden.estado = "ANULADA";
            dao.actualizar(orden);
        }
        return resumen(orden);
    }

    private void cerrar(Venta orden, Usuario usuario) {
        exigirBorrador(orden);
        var lineas = detalles.porDocumento(orden.id);
        if (lineas.isEmpty()) {
            throw new ApiException(409, "No se puede procesar una operación sin productos");
        }
        var catalogo = new LinkedHashMap<UUID, Producto>();
        for (var id : lineas.stream().map(l -> l.getProducto().getId()).distinct().sorted().toList()) {
            Producto producto = productos.bloquear(id);
            if (!producto.getActivo()) {
                throw new ApiException(409, "El producto " + producto.getNombre() + " está inactivo");
            }
            catalogo.put(id, producto);
        }
        aplicarConfirmacion(orden, lineas, catalogo, usuario);
    }

    private void aplicarConfirmacion(Venta orden, List<VentaDetalle> lineas, Map<UUID, Producto> catalogo, Usuario usuario) {
        for (var linea : lineas) {
            inventario.descontar(linea, catalogo.get(linea.getProducto().getId()), usuario);
        }
        orden.estado = "CONFIRMADA";
        orden.confirmadaEn = OffsetDateTime.now(java.time.ZoneOffset.UTC);
        dao.actualizar(orden);
    }

    private void exigirBorrador(Venta orden) {
        if (!"BORRADOR".equals(orden.estado)) {
            throw new ApiException(409, "La operación debe estar en borrador");
        }
    }

    private Venta existente(Venta entidad) {
        if (entidad == null) {
            throw new ApiException(404, "Operación no encontrada");
        }
        return entidad;
    }

    private OperacionResumen resumen(Venta entidad) {
        return new OperacionResumen(entidad.id, entidad.numeroInterno, entidad.fecha, entidad.estado, entidad.total);
    }
}
