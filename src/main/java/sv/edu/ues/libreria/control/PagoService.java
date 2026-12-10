package sv.edu.ues.libreria.control;

import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.Objects;
import java.util.UUID;
import sv.edu.ues.libreria.entity.Pago;
import sv.edu.ues.libreria.rest.*;

@Stateless
public class PagoService {
    @Inject
    PagoDAO dao;
    @Inject
    VentaDAO ventas;
    @Inject
    UsuarioEnOperacion seguridad;

    public EstadoPagos consultar(UUID ventaId, int pagina, int tamano) {
        Parametros.pagina(pagina, tamano);
        var venta = ventas.buscarPorId(ventaId);
        if (venta == null) {
            throw new ApiException(404, "Venta no encontrada");
        }
        var pagos = new Pagina<>(dao.porVenta(ventaId, pagina * tamano, tamano).stream().map(this::respuesta).toList(),
            dao.contarPorVenta(ventaId), pagina, tamano);
        var pagado = dao.total(ventaId);
        return new EstadoPagos(venta.total, pagado, venta.total.subtract(pagado), venta.estado, pagos);
    }

    public PagoResponse registrar(UUID ventaId, @NotNull @Valid PagoRequest datos) {
        seguridad.autorizar("ADMIN", "CAJA");
        var venta = ventas.bloquear(ventaId);
        if (venta == null) {
            throw new ApiException(404, "Venta no encontrada");
        }
        if (!"CONFIRMADA".equals(venta.estado)) {
            throw new ApiException(409, "Solo se admiten pagos de ventas confirmadas");
        }
        String referencia = Parametros.texto(datos.referencia());
        var anterior = dao.buscarPorId(datos.clave());
        if (anterior != null) {
            if (!anterior.getVenta().id.equals(ventaId) || !anterior.metodo.equals(datos.metodo().name())
                || anterior.monto.compareTo(datos.monto()) != 0 || !Objects.equals(anterior.referencia, referencia)) {
                throw new ApiException(409, "La clave de pago ya está en uso");
            }
            return respuesta(anterior);
        }
        if (dao.total(ventaId).add(datos.monto()).compareTo(venta.total) > 0) {
            throw new ApiException(409, "El importe supera el saldo pendiente de la venta");
        }
        var pago = new Pago();
        pago.id = datos.clave();
        pago.venta = venta;
        pago.metodo = datos.metodo().name();
        pago.monto = datos.monto();
        pago.referencia = referencia;
        dao.guardar(pago);
        dao.cargarFecha(pago);
        return respuesta(pago);
    }

    private PagoResponse respuesta(Pago pago) {
        return new PagoResponse(pago.id, pago.getVenta().id, pago.metodo, pago.monto, pago.referencia, pago.fecha);
    }
}
