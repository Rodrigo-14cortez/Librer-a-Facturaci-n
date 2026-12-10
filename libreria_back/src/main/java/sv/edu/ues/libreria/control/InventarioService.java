package sv.edu.ues.libreria.control;

import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import sv.edu.ues.libreria.entity.CompraDetalle;
import sv.edu.ues.libreria.entity.MovimientoInventario;
import sv.edu.ues.libreria.entity.Producto;
import sv.edu.ues.libreria.entity.Usuario;
import sv.edu.ues.libreria.entity.VentaDetalle;
import sv.edu.ues.libreria.rest.*;

@Stateless
public class InventarioService {
    @Inject
    ExistenciaDAO dao;
    @Inject
    MovimientoInventarioDAO movimientos;
    @Inject
    ProductoDAO productos;
    @Inject
    UsuarioEnOperacion seguridad;

    public List<InventarioFila> obtenerPagina(String nombre, int pagina, int tamano) {
        return obtenerPagina(nombre, null, pagina, tamano);
    }

    public List<InventarioFila> obtenerPagina(String nombre, UUID categoria, int pagina, int tamano) {
        Parametros.pagina(pagina, tamano);
        return dao.obtenerPagina(nombre, categoria, pagina, tamano);
    }

    public long contar(String nombre) {
        return contar(nombre, null);
    }

    public long contar(String nombre, UUID categoria) {
        return dao.contar(nombre, categoria);
    }

    public ExistenciaResponse consultar(UUID id) {
        return dao.consultar(id);
    }

    public Pagina<MovimientoResponse> historial(UUID producto, int pagina, int tamano) {
        Parametros.pagina(pagina, tamano);
        return new Pagina<>(movimientos.historial(producto, pagina * tamano, tamano).stream()
            .map(this::respuesta).toList(), movimientos.contarHistorial(producto), pagina, tamano);
    }

    public MovimientoResponse registrar(@NotNull @Valid MovimientoRequest datos) {
        Usuario usuario = seguridad.autorizar("ADMIN");
        Producto producto = productos.bloquear(datos.productoId());
        if (producto == null || !producto.getActivo() || !producto.getControlaExistencias()) {
            throw new ApiException(409, "El producto debe estar activo y controlar existencias");
        }
        BigDecimal cantidad = datos.cantidad();
        if (cantidad.signum() == 0 || (datos.tipo() != MovimientoRequest.Tipo.AJUSTE && cantidad.signum() < 0)) {
            throw new ApiException(400, "Indique una cantidad positiva para entrada o salida, o distinta de cero para ajuste");
        }
        if (datos.tipo() == MovimientoRequest.Tipo.SALIDA) {
            cantidad = cantidad.negate();
        }
        String origen = "manual:" + datos.clave();
        String motivo = datos.motivo().strip();
        MovimientoInventario anterior = movimientos.porOrigen(origen);
        if (anterior != null) {
            if (!anterior.getProducto().getId().equals(producto.getId()) || anterior.cantidad.compareTo(cantidad) != 0
                || !Objects.equals(anterior.motivo, motivo)
                || !Objects.equals(idUsuario(anterior.getUsuario()), idUsuario(usuario))) {
                throw new ApiException(409, "La clave de solicitud ya está en uso");
            }
            return respuesta(anterior);
        }
        return respuesta(guardar(producto, usuario, "AJUSTE", cantidad, origen, motivo, null, null));
    }

    @TransactionAttribute(TransactionAttributeType.MANDATORY)
    public void recibir(CompraDetalle detalle, Producto producto, Usuario usuario) {
        if (producto.getControlaExistencias()) {
            guardar(producto, usuario, "COMPRA", detalle.cantidad, "compra:" + detalle.id, null, detalle, null);
        }
    }

    @TransactionAttribute(TransactionAttributeType.MANDATORY)
    public void descontar(VentaDetalle detalle, Producto producto, Usuario usuario) {
        if (producto.getControlaExistencias()) {
            guardar(producto, usuario, "VENTA", detalle.cantidad.negate(), "venta:" + detalle.id, null, null, detalle);
        }
    }

    private MovimientoInventario guardar(Producto producto, Usuario usuario, String tipo, BigDecimal cantidad,
        String origen, String motivo, CompraDetalle compra, VentaDetalle venta) {
        if (cantidad.signum() < 0 && dao.consultar(producto.getId()).existencia().add(cantidad).signum() < 0) {
            throw new ApiException(409, "Existencia insuficiente para " + producto.getNombre());
        }
        MovimientoInventario movimiento = new MovimientoInventario();
        movimiento.producto = producto;
        movimiento.asignarUsuario(usuario);
        movimiento.tipo = tipo;
        movimiento.cantidad = cantidad;
        movimiento.origenClave = origen;
        movimiento.motivo = motivo;
        movimiento.asignarCompraDetalle(compra);
        movimiento.asignarVentaDetalle(venta);
        movimientos.guardar(movimiento);
        movimientos.cargarFecha(movimiento);
        return movimiento;
    }

    private UUID idUsuario(Usuario usuario) {
        return usuario == null ? null : usuario.id;
    }

    private MovimientoResponse respuesta(MovimientoInventario m) {
        return new MovimientoResponse(m.id, m.getProducto().getId(), m.getProducto().getNombre(), m.tipo, m.cantidad,
            m.motivo, m.getUsuario() == null ? null : m.getUsuario().id, m.getUsuario() == null ? null : m.getUsuario().nombre, m.creadoEn);
    }
}
