package sv.edu.ues.libreria.control;

import jakarta.ejb.LocalBean;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import sv.edu.ues.libreria.entity.Pago;

@Stateless
@LocalBean
@TransactionAttribute(TransactionAttributeType.SUPPORTS)
public class PagoDAO extends DefaultDAO<Pago, UUID> {
    public PagoDAO() {
        super(Pago.class, Map.of(), Set.of(), Set.of("id"));
    }

    public java.math.BigDecimal total(UUID venta) {
        var importe = em.createQuery("select sum(p.monto) from Pago p where p.venta.id = :venta", java.math.BigDecimal.class)
            .setParameter("venta", venta).getSingleResult();
        return importe == null ? java.math.BigDecimal.ZERO : importe;
    }

    public java.util.List<Pago> porVenta(UUID venta, int inicio, int limite) {
        return em.createQuery("select p from Pago p where p.venta.id = :venta order by p.fecha desc, p.id", Pago.class)
            .setParameter("venta", venta).setFirstResult(inicio).setMaxResults(limite).getResultList();
    }

    public long contarPorVenta(UUID venta) {
        return em.createQuery("select count(p) from Pago p where p.venta.id = :venta", Long.class)
            .setParameter("venta", venta).getSingleResult();
    }

    @TransactionAttribute(TransactionAttributeType.MANDATORY)
    public void cargarFecha(Pago pago) {
        em.refresh(pago);
    }

}
