package sv.edu.ues.libreria.control;

import jakarta.ejb.LocalBean;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.LockModeType;
import jakarta.persistence.TypedQuery;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import sv.edu.ues.libreria.entity.Categoria;

@Stateless
@LocalBean
@TransactionAttribute(TransactionAttributeType.SUPPORTS)
public class CategoriaDAO extends DefaultDAO<Categoria, UUID> {
    public CategoriaDAO() {
        super(Categoria.class, Map.of("nombre", String.class, "activa", Boolean.class),
            Set.of("nombre"), Set.of("nombre"));
    }

    public List<Categoria> listar(String nombre, Boolean activa, int inicio, int limite) {
        return obtenerPagina(inicio, limite, filtros(nombre, activa), "nombre");
    }

    public long contar(String nombre, Boolean activa) {
        return contar(filtros(nombre, activa));
    }

    private Map<String, Object> filtros(String nombre, Boolean activa) {
        Map<String, Object> filtros = new HashMap<>();
        if (nombre != null) {
            filtros.put("nombre", nombre);
        }
        if (activa != null) {
            filtros.put("activa", activa);
        }
        return filtros;
    }

    public boolean duplicada(String nombre, UUID id) {
        String jpql = "select count(c) from Categoria c where c.nombre = :nombre";
        if (id != null) {
            jpql += " and c.id <> :id";
        }
        TypedQuery<Long> consulta = em.createQuery(jpql, Long.class).setParameter("nombre", nombre);
        if (id != null) {
            consulta.setParameter("id", id);
        }
        return consulta.getSingleResult() > 0;
    }

    @TransactionAttribute(TransactionAttributeType.MANDATORY)
    public Categoria buscarParaActualizar(UUID id) {
        return em.find(Categoria.class, id, LockModeType.PESSIMISTIC_WRITE);
    }
}
