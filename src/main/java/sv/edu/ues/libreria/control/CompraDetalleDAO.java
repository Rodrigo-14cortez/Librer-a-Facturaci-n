package sv.edu.ues.libreria.control;

import jakarta.ejb.LocalBean;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import sv.edu.ues.libreria.entity.CompraDetalle;

@Stateless
@LocalBean
@TransactionAttribute(TransactionAttributeType.SUPPORTS)
public class CompraDetalleDAO extends DefaultDAO<CompraDetalle, UUID> {
    public CompraDetalleDAO() {
        super(CompraDetalle.class, Map.of(), Set.of(), Set.of("id"));
    }

    public java.util.List<CompraDetalle> porDocumento(UUID id) {
        return em.createQuery("""
            select d from CompraDetalle d join fetch d.producto
            where d.compra.id = :id order by d.id
            """, CompraDetalle.class).setParameter("id", id).getResultList();
    }
}

