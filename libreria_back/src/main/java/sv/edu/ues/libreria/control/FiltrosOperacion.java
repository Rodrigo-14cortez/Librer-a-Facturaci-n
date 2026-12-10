package sv.edu.ues.libreria.control;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

final class FiltrosOperacion {
    private FiltrosOperacion() {
    }

    static <T> List<T> pagina(EntityManager em, Class<T> tipo, String campoContacto, UUID contacto, String estado,
        OffsetDateTime desde, OffsetDateTime hasta, int inicio, int limite) {
        var cb = em.getCriteriaBuilder();
        var consulta = cb.createQuery(tipo);
        var raiz = consulta.from(tipo);
        consulta.select(raiz).where(condiciones(cb, raiz, campoContacto, contacto, estado, desde, hasta))
            .orderBy(cb.desc(raiz.get("fecha")), cb.asc(raiz.get("id")));
        return em.createQuery(consulta).setFirstResult(inicio).setMaxResults(limite).getResultList();
    }

    static <T> long contar(EntityManager em, Class<T> tipo, String campoContacto, UUID contacto, String estado,
        OffsetDateTime desde, OffsetDateTime hasta) {
        var cb = em.getCriteriaBuilder();
        var consulta = cb.createQuery(Long.class);
        var raiz = consulta.from(tipo);
        consulta.select(cb.count(raiz)).where(condiciones(cb, raiz, campoContacto, contacto, estado, desde, hasta));
        return em.createQuery(consulta).getSingleResult();
    }

    private static Predicate[] condiciones(CriteriaBuilder cb, Root<?> raiz, String campoContacto, UUID contacto,
        String estado, OffsetDateTime desde, OffsetDateTime hasta) {
        List<Predicate> condiciones = new ArrayList<>();
        if (contacto != null) {
            condiciones.add(cb.equal(raiz.<UUID>get(campoContacto), contacto));
        }
        if (estado != null) {
            condiciones.add(cb.equal(raiz.<String>get("estado"), estado));
        }
        if (desde != null) {
            condiciones.add(cb.greaterThanOrEqualTo(raiz.<OffsetDateTime>get("fecha"), desde));
        }
        if (hasta != null) {
            condiciones.add(cb.lessThan(raiz.<OffsetDateTime>get("fecha"), hasta));
        }
        return condiciones.toArray(Predicate[]::new);
    }
}
