package sv.edu.ues.libreria.control;

import jakarta.ejb.LocalBean;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import sv.edu.ues.libreria.entity.VentaDetalle;

@Stateless
@LocalBean
@TransactionAttribute(TransactionAttributeType.SUPPORTS)
public class VentaDetalleDAO extends DefaultDAO<VentaDetalle, UUID> {
    public VentaDetalleDAO() {
        super(VentaDetalle.class, Map.of(), Set.of(), Set.of("id"));
    }

    public java.util.List<VentaDetalle> porDocumento(UUID id) {
        return em.createQuery("""
            select d from VentaDetalle d join fetch d.producto
            where d.venta.id = :id order by d.id
            """, VentaDetalle.class).setParameter("id", id).getResultList();
    }
}

