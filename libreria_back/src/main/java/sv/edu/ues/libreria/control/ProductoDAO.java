package sv.edu.ues.libreria.control;

import jakarta.ejb.LocalBean;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.TypedQuery;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import sv.edu.ues.libreria.entity.Producto;

@Stateless
@LocalBean
@TransactionAttribute(TransactionAttributeType.SUPPORTS)
public class ProductoDAO extends DefaultDAO<Producto, UUID> {
    public ProductoDAO() {
        super(Producto.class, Map.of("nombre", String.class, "sku", String.class,
            "codigoBarras", String.class, "categoriaId", UUID.class, "activo", Boolean.class),
            Set.of("nombre"), Set.of("nombre"));
    }

    public List<Producto> listar(String nombre, String sku, String barras, UUID categoria, Boolean activo,
                                int inicio, int limite) {
        return obtenerPagina(inicio, limite, filtros(nombre, sku, barras, categoria, activo), "nombre");
    }

    public long contar(String nombre, String sku, String barras, UUID categoria, Boolean activo) {
        return contar(filtros(nombre, sku, barras, categoria, activo));
    }

    private Map<String, Object> filtros(String nombre, String sku, String barras, UUID categoria, Boolean activo) {
        Map<String, Object> filtros = new HashMap<>();
        if (nombre != null) {
            filtros.put("nombre", nombre);
        }
        if (sku != null) {
            filtros.put("sku", sku);
        }
        if (barras != null) {
            filtros.put("codigoBarras", barras);
        }
        if (categoria != null) {
            filtros.put("categoriaId", categoria);
        }
        if (activo != null) {
            filtros.put("activo", activo);
        }
        return filtros;
    }

    public boolean duplicado(String sku, String codigo, UUID id) {
        if (sku == null && codigo == null) {
            return false;
        }
        String condicion;
        if (sku == null) {
            condicion = "p.codigoBarras = :codigo";
        } else if (codigo == null) {
            condicion = "p.sku = :sku";
        } else {
            condicion = "(p.sku = :sku or p.codigoBarras = :codigo)";
        }
        String jpql = "select count(p) from Producto p where " + condicion;
        if (id != null) {
            jpql += " and p.id <> :id";
        }
        TypedQuery<Long> consulta = em.createQuery(jpql, Long.class);
        if (sku != null) {
            consulta.setParameter("sku", sku);
        }
        if (codigo != null) {
            consulta.setParameter("codigo", codigo);
        }
        if (id != null) {
            consulta.setParameter("id", id);
        }
        return consulta.getSingleResult() > 0;
    }

    @Override
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public Producto guardar(Producto producto) {
        super.guardar(producto);
        em.refresh(producto);
        return producto;
    }

    @Override
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public Producto actualizar(Producto producto) {
        Producto administrado = super.actualizar(producto);
        em.refresh(administrado);
        return administrado;
    }
}
