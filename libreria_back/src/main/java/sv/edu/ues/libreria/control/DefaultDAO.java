package sv.edu.ues.libreria.control;

import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.ParameterExpression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public abstract class DefaultDAO<T, ID> implements DAOInterface<T, ID> {
    @PersistenceContext(unitName = "libreriaPU")
    protected EntityManager em;

    private final Class<T> tipo;
    private final Map<String, Class<?>> filtrosPermitidos;
    private final Set<String> camposContiene;
    private final Set<String> ordenPermitido;

    protected DefaultDAO(Class<T> tipo, Map<String, Class<?>> filtrosPermitidos,
                         Set<String> camposContiene, Set<String> ordenPermitido) {
        this.tipo = tipo;
        this.filtrosPermitidos = Map.copyOf(filtrosPermitidos);
        this.camposContiene = Set.copyOf(camposContiene);
        this.ordenPermitido = Set.copyOf(ordenPermitido);
    }

    @Override
    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public T buscarPorId(ID id) {
        return em.find(tipo, id);
    }

    @TransactionAttribute(TransactionAttributeType.MANDATORY)
    public T bloquear(ID id) {
        return em.find(tipo, id, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
    }

    @Override
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public T guardar(T entidad) {
        em.persist(entidad);
        em.flush();
        return entidad;
    }

    @Override
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public T actualizar(T entidad) {
        T administrada = em.merge(entidad);
        em.flush();
        return administrada;
    }

    @Override
    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public List<T> obtenerPagina(int inicio, int limite, Map<String, ?> filtros, String orden) {
        if (inicio < 0 || limite < 1 || limite > 100 || !ordenPermitido.contains(orden)) {
            throw new IllegalArgumentException("Paginación u orden inválidos");
        }
        CriteriaBuilder builder = em.getCriteriaBuilder();
        CriteriaQuery<T> consulta = builder.createQuery(tipo);
        Root<T> raiz = consulta.from(tipo);
        consulta.select(raiz);
        if ("id".equals(orden)) {
            consulta.orderBy(builder.asc(raiz.get("id")));
        } else {
            consulta.orderBy(builder.asc(raiz.get(orden)), builder.asc(raiz.get("id")));
        }
        return aplicarFiltros(builder, consulta, raiz, filtros)
            .setFirstResult(inicio).setMaxResults(limite).getResultList();
    }

    @Override
    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public long contar(Map<String, ?> filtros) {
        CriteriaBuilder builder = em.getCriteriaBuilder();
        CriteriaQuery<Long> consulta = builder.createQuery(Long.class);
        Root<T> raiz = consulta.from(tipo);
        consulta.select(builder.count(raiz));
        return aplicarFiltros(builder, consulta, raiz, filtros).getSingleResult();
    }

    private <R> TypedQuery<R> aplicarFiltros(CriteriaBuilder builder, CriteriaQuery<R> consulta,
                                              Root<T> raiz, Map<String, ?> filtros) {
        List<Predicate> condiciones = new ArrayList<>();
        for (var filtro : filtros.entrySet()) {
            String nombre = filtro.getKey();
            Class<?> clase = filtrosPermitidos.get(nombre);
            if (clase == null || !clase.isInstance(filtro.getValue())) {
                throw new IllegalArgumentException("Filtro inválido: " + nombre);
            }
            if (camposContiene.contains(nombre)) {
                ParameterExpression<String> parametro = builder.parameter(String.class, nombre);
                condiciones.add(builder.like(builder.lower(raiz.<String>get(nombre)), parametro, '!'));
            } else {
                condiciones.add(builder.equal(raiz.get(nombre), builder.parameter(clase, nombre)));
            }
        }
        consulta.where(condiciones.toArray(Predicate[]::new));
        TypedQuery<R> resultado = em.createQuery(consulta);
        filtros.forEach((nombre, valor) -> resultado.setParameter(nombre, camposContiene.contains(nombre)
            ? "%" + Parametros.busqueda(((String) valor).toLowerCase(Locale.ROOT)) + "%" : valor));
        return resultado;
    }
}
