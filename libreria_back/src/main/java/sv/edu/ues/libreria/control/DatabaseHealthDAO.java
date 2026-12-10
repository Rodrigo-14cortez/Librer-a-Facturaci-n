package sv.edu.ues.libreria.control;

import jakarta.ejb.LocalBean;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;

@Stateless
@LocalBean
@TransactionAttribute(TransactionAttributeType.MANDATORY)
public class DatabaseHealthDAO {
    @PersistenceContext(unitName = "libreriaPU")
    EntityManager em;

    public void comprobar() {
        em.createNativeQuery("SET TRANSACTION READ ONLY").executeUpdate();
        if (!"libreria".equals(em.createNativeQuery("SELECT current_database()").getSingleResult())) {
            throw new IllegalStateException("Base de datos no esperada");
        }
        for (var entidad : em.getMetamodel().getEntities()) {
            em.createQuery("select e from " + entidad.getName() + " e", entidad.getJavaType())
                .setMaxResults(1).getResultList();
        }
        em.createNativeQuery("SELECT producto_id, existencia FROM comercial.v_existencias LIMIT 1").getResultList();
        for (String tabla : List.of("emisor", "dte", "dte_evento", "intento_transmision")) {
            em.createNativeQuery("SELECT id FROM fiscal." + tabla + " LIMIT 1").getResultList();
        }
    }
}
