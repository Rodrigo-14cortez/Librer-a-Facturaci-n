package sv.edu.ues.libreria.control;

import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.UUID;
import sv.edu.ues.libreria.entity.Compra;
import sv.edu.ues.libreria.entity.CompraDetalle;
import sv.edu.ues.libreria.entity.Producto;
import sv.edu.ues.libreria.entity.Usuario;
import sv.edu.ues.libreria.rest.*;

@Stateless
public class CompraService {
    @Inject
    CompraDAO dao;
    @Inject
    CompraDetalleDAO detalles;
    @Inject
    ProveedorDAO contactos;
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
        if (estado != null && !java.util.Set.of("BORRADOR", "RECIBIDA", "ANULADA").contains(estado)) {
            throw new ApiException(400, "Estado inválido");
        }
        return new Pagina<>(dao.filtrar(contacto, estado, desde, hasta, pagina * tamano, tamano).stream()
            .map(this::resumen).toList(), dao.contar(contacto, estado, desde, hasta), pagina, tamano);
    }

    public OperacionDetalle detalle(UUID id) {
        var orden = existente(dao.buscarPorId(id));
        return new OperacionDetalle(resumen(orden), orden.getProveedor() == null ? null : orden.getProveedor().id,
            orden.getProveedor() == null ? null : orden.getProveedor().nombre,
            orden.referenciaDocumento, orden.observaciones,
            detalles.porDocumento(id).stream().map(linea -> new OperacionDetalle.Linea(linea.getProducto().getId(),
                linea.getProducto().getNombre(), linea.cantidad, linea.costoUnitario, linea.totalLinea)).toList());
    }

    public OperacionResumen registrar(@NotNull @Valid CompraRequest datos) {
        Usuario usuario = seguridad.responsable(datos.usuarioId(), "ADMIN");
        if (dao.buscarPorId(datos.clave()) != null) {
            throw new ApiException(409, "La operación con esa clave ya fue registrada");
        }
        var orden = new Compra();
        orden.id = datos.clave();
        orden.usuario = usuario;
        orden.observaciones = Parametros.texto(datos.observaciones());
        orden.referenciaDocumento = Parametros.texto(datos.referenciaDocumento());
        if (datos.proveedorId() != null) {
            orden.asignarProveedor(contactos.bloquear(datos.proveedorId()));
            if (orden.getProveedor() == null || !orden.getProveedor().activo) {
                throw new ApiException(409, "El proveedor debe existir y estar activo");
            }
        }
        var catalogo = new LinkedHashMap<UUID, Producto>();
        for (var id : Importes.productos(datos.lineas(), CompraRequest.Linea::productoId)) {
            var producto = productos.bloquear(id);
            if (!producto.getActivo()) {
                throw new ApiException(409, "El producto " + producto.getNombre() + " está inactivo");
            }
            catalogo.put(id, producto);
        }
        for (var item : datos.lineas()) {
            var producto = catalogo.get(item.productoId());
            var linea = new CompraDetalle();
            linea.compra = orden;
            linea.producto = producto;
            linea.cantidad = item.cantidad();
            linea.costoUnitario = item.costoUnitario();
            orden.detalles.add(linea);
            orden.total = orden.total.add(Importes.linea(linea.cantidad, linea.costoUnitario));
        }
        orden.total = Importes.total(orden.total);
        dao.guardar(orden);
        dao.cargarGeneradas(orden);
        return resumen(orden);
    }

    public OperacionResumen recibir(UUID id) {
        Usuario usuario = seguridad.autorizar("ADMIN");
        var orden = existente(dao.bloquear(id));
        if (!"RECIBIDA".equals(orden.estado)) {
            cerrar(orden, usuario == null ? seguridad.responsableLocal(orden.getUsuario().id) : usuario);
        }
        return resumen(orden);
    }

    public OperacionResumen anularBorrador(UUID id) {
        seguridad.autorizar("ADMIN");
        var orden = existente(dao.bloquear(id));
        if (!"ANULADA".equals(orden.estado)) {
            exigirBorrador(orden);
            orden.estado = "ANULADA";
            dao.actualizar(orden);
        }
        return resumen(orden);
    }

    private void cerrar(Compra orden, Usuario usuario) {
        exigirBorrador(orden);
        var lineas = detalles.porDocumento(orden.id);
        if (lineas.isEmpty()) {
            throw new ApiException(409, "No se puede procesar una operación sin productos");
        }
        var catalogo = new LinkedHashMap<UUID, Producto>();
        for (var id : lineas.stream().map(l -> l.getProducto().getId()).distinct().sorted().toList()) {
            catalogo.put(id, productos.bloquear(id));
        }
        for (var linea : lineas) {
            inventario.recibir(linea, catalogo.get(linea.getProducto().getId()), usuario);
        }
        orden.estado = "RECIBIDA";
        dao.actualizar(orden);
    }

    private void exigirBorrador(Compra orden) {
        if (!"BORRADOR".equals(orden.estado)) {
            throw new ApiException(409, "La operación debe estar en borrador");
        }
    }

    private Compra existente(Compra entidad) {
        if (entidad == null) {
            throw new ApiException(404, "Operación no encontrada");
        }
        return entidad;
    }

    private OperacionResumen resumen(Compra entidad) {
        return new OperacionResumen(entidad.id, entidad.numeroInterno, entidad.fecha, entidad.estado, entidad.total);
    }
}
