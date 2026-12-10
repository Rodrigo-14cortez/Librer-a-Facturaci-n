package sv.edu.ues.libreria.control;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.ParameterExpression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sv.edu.ues.libreria.entity.Categoria;
import sv.edu.ues.libreria.entity.Producto;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SuppressWarnings("unchecked")
class DefaultDAOTest {
    private final CategoriaDAO categorias = new CategoriaDAO();
    private final EntityManager em = mock(EntityManager.class);
    private final CriteriaBuilder builder = mock(CriteriaBuilder.class);

    @BeforeEach
    void preparar() {
        categorias.em = em;
    }

    @Test
    void persisteActualizaYBuscaPorIdentificador() {
        var categoria = new Categoria();
        var administrada = new Categoria();
        var id = UUID.randomUUID();
        when(em.find(Categoria.class, id)).thenReturn(categoria);
        when(em.merge(categoria)).thenReturn(administrada);

        assertSame(categoria, categorias.buscarPorId(id));
        assertSame(categoria, categorias.guardar(categoria));
        assertSame(administrada, categorias.actualizar(categoria));

        var secuencia = inOrder(em);
        secuencia.verify(em).find(Categoria.class, id);
        secuencia.verify(em).persist(categoria);
        secuencia.verify(em).flush();
        secuencia.verify(em).merge(categoria);
        secuencia.verify(em).flush();
    }

    @Test
    void categoriaUsaParametrosLiteralesYLimitaResultadosEnJpa() {
        var consulta = (CriteriaQuery<Categoria>) mock(CriteriaQuery.class);
        var raiz = (Root<Categoria>) mock(Root.class);
        var nombre = (Path<String>) mock(Path.class);
        var resultado = (TypedQuery<Categoria>) mock(TypedQuery.class, RETURNS_SELF);
        var parametro = (ParameterExpression<String>) mock(ParameterExpression.class);
        var condicion = mock(Predicate.class);
        var minusculas = (Expression<String>) mock(Expression.class);
        var orden = mock(Order.class);
        var fila = new Categoria();

        when(em.getCriteriaBuilder()).thenReturn(builder);
        when(builder.createQuery(Categoria.class)).thenReturn(consulta);
        when(consulta.from(Categoria.class)).thenReturn(raiz);
        when(raiz.<String>get("nombre")).thenReturn(nombre);
        when(builder.lower(nombre)).thenReturn(minusculas);
        when(builder.parameter(String.class, "nombre")).thenReturn(parametro);
        when(builder.like(minusculas, parametro, '!')).thenReturn(condicion);
        when(builder.asc(nombre)).thenReturn(orden);
        when(em.createQuery(consulta)).thenReturn(resultado);
        when(resultado.getResultList()).thenReturn(List.of(fila));

        assertEquals(List.of(fila), categorias.listar("A%_!B", null, 20, 10));

        verify(consulta).where(new Predicate[]{condicion});
        verify(resultado).setParameter("nombre", "%a!%!_!!b%");
        verify(resultado).setFirstResult(20);
        verify(resultado).setMaxResults(10);
    }

    @Test
    void rechazaOrdenDesconocidoYPaginacionInvalidaAntesDeConsultar() {
        assertThrows(IllegalArgumentException.class, () -> categorias.obtenerPagina(0, 20, Map.of(), "descripcion"));
        assertThrows(IllegalArgumentException.class, () -> categorias.obtenerPagina(0, 101, Map.of(), "nombre"));
        verifyNoInteractions(em);
    }

    @Test
    void rechazaFiltroNoPermitidoOTipoIncorrectoAntesDeEjecutarConsulta() {
        var consulta = (CriteriaQuery<Long>) mock(CriteriaQuery.class);
        when(em.getCriteriaBuilder()).thenReturn(builder);
        when(builder.createQuery(Long.class)).thenReturn(consulta);

        assertThrows(IllegalArgumentException.class, () -> categorias.contar(Map.of("descripcion", "texto")));
        assertThrows(IllegalArgumentException.class, () -> categorias.contar(Map.of("activa", "true")));
        verify(em, never()).createQuery(any(CriteriaQuery.class));
    }

    @Test
    void productoCuentaConFiltroUuidYOmiteDuplicidadDeIdentificadoresAusentes() {
        var productos = new ProductoDAO();
        productos.em = em;
        assertFalse(productos.duplicado(null, null, UUID.randomUUID()));
        verifyNoInteractions(em);

        var consulta = (CriteriaQuery<Long>) mock(CriteriaQuery.class);
        var raiz = (Root<Producto>) mock(Root.class);
        var id = (Path<UUID>) mock(Path.class);
        var parametro = (ParameterExpression<UUID>) mock(ParameterExpression.class);
        var condicion = mock(Predicate.class);
        var resultado = (TypedQuery<Long>) mock(TypedQuery.class, RETURNS_SELF);
        var categoriaId = UUID.randomUUID();

        when(em.getCriteriaBuilder()).thenReturn(builder);
        when(builder.createQuery(Long.class)).thenReturn(consulta);
        when(consulta.from(Producto.class)).thenReturn(raiz);
        when(raiz.<UUID>get("categoriaId")).thenReturn(id);
        when(builder.parameter(UUID.class, "categoriaId")).thenReturn(parametro);
        when(builder.equal(id, parametro)).thenReturn(condicion);
        when(em.createQuery(consulta)).thenReturn(resultado);
        when(resultado.getSingleResult()).thenReturn(2L);

        assertEquals(2, productos.contar(null, null, null, categoriaId, null));
        verify(consulta).where(new Predicate[]{condicion});
        verify(resultado).setParameter("categoriaId", categoriaId);
    }
}
