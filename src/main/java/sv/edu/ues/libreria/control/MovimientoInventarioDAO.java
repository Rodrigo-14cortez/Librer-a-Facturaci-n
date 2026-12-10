package sv.edu.ues.libreria.control;

import jakarta.ejb.LocalBean;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import sv.edu.ues.libreria.entity.MovimientoInventario;

@Stateless
@LocalBean
@TransactionAttribute(TransactionAttributeType.SUPPORTS)
public class MovimientoInventarioDAO extends DefaultDAO<MovimientoInventario, UUID> {
    public MovimientoInventarioDAO() {
        super(MovimientoInventario.class, Map.of(), Set.of(), Set.of("id"));
    }

    @TransactionAttribute(TransactionAttributeType.MANDATORY)
    public void cargarFecha(MovimientoInventario movimiento) {
        em.refresh(movimiento);
    }

    public MovimientoInventario porOrigen(String origen) {
        return em.createQuery("select m from MovimientoInventario m where m.origenClave = :origen",
            MovimientoInventario.class).setParameter("origen", origen).getSingleResultOrNull();
    }

    public java.util.List<MovimientoInventario> historial(UUID producto, int inicio, int limite) {
        String filtro = producto == null ? "" : " where m.producto.id = :producto ";
        var consulta = em.createQuery("select m from MovimientoInventario m join fetch m.producto left join fetch m.usuario"
            + filtro + " order by m.creadoEn desc, m.id", MovimientoInventario.class);
        if (producto != null) {
            consulta.setParameter("producto", producto);
        }
        return consulta.setFirstResult(inicio).setMaxResults(limite).getResultList();
    }

    public long contarHistorial(UUID producto) {
        String filtro = producto == null ? "" : " where m.producto.id = :producto";
        var consulta = em.createQuery("select count(m) from MovimientoInventario m" + filtro, Long.class);
        if (producto != null) {
            consulta.setParameter("producto", producto);
        }
        return consulta.getSingleResult();
    }
}
