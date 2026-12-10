package sv.edu.ues.libreria.control;

import jakarta.ejb.LocalBean;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import sv.edu.ues.libreria.rest.ExistenciaResponse;
import sv.edu.ues.libreria.rest.InventarioFila;

@Stateless
@LocalBean
@TransactionAttribute(TransactionAttributeType.SUPPORTS)
public class ExistenciaDAO {
    private static final String FILAS = """
        SELECT producto_id, sku, nombre, controla_existencias, existencia
        FROM comercial.v_existencias v
        """;
    private static final String FILTROS = """
        WHERE (cast(?1 as text) IS NULL OR lower(v.nombre) LIKE ?1 ESCAPE '!')
          AND (cast(?2 as uuid) IS NULL OR EXISTS (
            SELECT 1 FROM comercial.producto p WHERE p.id = v.producto_id AND p.categoria_id = cast(?2 as uuid)))
        """;

    @PersistenceContext(unitName = "libreriaPU")
    EntityManager em;

    public ExistenciaResponse consultar(UUID id) {
        var fila = (InventarioFila) em.createNativeQuery(FILAS + " WHERE producto_id = ?1", "InventarioFila")
            .setParameter(1, id).getSingleResultOrNull();
        return fila == null ? null : new ExistenciaResponse(id, fila.controlaExistencias(), fila.existencia());
    }

    @SuppressWarnings("unchecked")
    public List<InventarioFila> obtenerPagina(String nombre, UUID categoria, int pagina, int tamano) {
        var consulta = em.createNativeQuery(FILAS + FILTROS + " ORDER BY v.nombre, v.producto_id", "InventarioFila");
        vincular(consulta, nombre, categoria);
        return consulta.setFirstResult(pagina * tamano).setMaxResults(tamano).getResultList();
    }

    public long contar(String nombre, UUID categoria) {
        var consulta = em.createNativeQuery("SELECT count(*) FROM comercial.v_existencias v " + FILTROS);
        vincular(consulta, nombre, categoria);
        return ((Number) consulta.getSingleResult()).longValue();
    }

    private void vincular(Query consulta, String nombre, UUID categoria) {
        consulta.setParameter(1, nombre == null ? null : "%" + Parametros.busqueda(nombre.toLowerCase(Locale.ROOT)) + "%");
        consulta.setParameter(2, categoria);
    }
}
