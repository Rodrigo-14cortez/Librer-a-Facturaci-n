package sv.edu.ues.libreria.control;

import jakarta.ejb.EJBException;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.persistence.PersistenceException;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.logging.Logger;
import sv.edu.ues.libreria.rest.CategoriaRequest;
import sv.edu.ues.libreria.rest.CategoriaResponse;
import sv.edu.ues.libreria.rest.Pagina;
import sv.edu.ues.libreria.entity.Categoria;
import sv.edu.ues.libreria.rest.ApiException;

@Stateless
public class CategoriaService {
    private static final Logger LOG = Logger.getLogger(CategoriaService.class.getName());
    @Inject
    CategoriaDAO dao;
    @Inject
    ModoDatos modoDatos;

    public Pagina<CategoriaResponse> listar(String nombre, Boolean activa, int pagina, int tamano) {
        return new Pagina<>(obtenerPagina(nombre, activa, pagina, tamano), contar(nombre, activa), pagina, tamano);
    }

    public List<CategoriaResponse> obtenerPagina(String nombre, Boolean activa, int pagina, int tamano) {
        Parametros.pagina(pagina, tamano);
        return dao.listar(nombre, activa, pagina * tamano, tamano).stream()
            .map(CatalogoMapper::categoria).toList();
    }

    public long contar(String nombre, Boolean activa) {
        return dao.contar(nombre, activa);
    }

    public Categoria entidad(UUID id) {
        return existente(dao.buscarPorId(id));
    }

    public CategoriaResponse consultar(UUID id) {
        return CatalogoMapper.categoria(entidad(id));
    }

    public CategoriaResponse crear(CategoriaRequest r) {
        modoDatos.exigirEscrituraCategoria();
        Categoria c = new Categoria();
        return persistir(() -> {
            asignar(c, r);
            dao.guardar(c);
            return c;
        });
    }

    public CategoriaResponse actualizar(UUID id, CategoriaRequest r) {
        modoDatos.exigirEscrituraCategoria();
        return persistir(() -> {
            Categoria c = existente(dao.buscarParaActualizar(id));
            asignar(c, r);
            return dao.actualizar(c);
        });
    }

    private void asignar(Categoria c, CategoriaRequest r) {
        String nombre = r == null || r.nombre() == null ? "" : r.nombre().strip();
        if (nombre.isEmpty()) {
            throw new ApiException(400, "El nombre de la categoría es obligatorio");
        }
        if (nombre.codePointCount(0, nombre.length()) > 100) {
            throw new ApiException(400, "El nombre de la categoría admite hasta 100 caracteres");
        }
        if (dao.duplicada(nombre, c.getId())) {
            throw new ApiException(409, "Ya existe una categoría con ese nombre");
        }
        c.setNombre(nombre);
        c.setDescripcion(r.descripcion());
    }

    public CategoriaResponse estado(UUID id, boolean activa) {
        modoDatos.exigirEscrituraCategoria();
        return persistir(() -> {
            Categoria c = existente(dao.buscarParaActualizar(id));
            c.setActiva(activa);
            return dao.actualizar(c);
        });
    }

    private Categoria existente(Categoria categoria) {
        if (categoria == null) {
            throw new ApiException(404, "Categoría no encontrada");
        }
        return categoria;
    }

    private CategoriaResponse persistir(Supplier<Categoria> operacion) {
        try {
            return CatalogoMapper.categoria(operacion.get());
        } catch (PersistenceException | EJBException ex) {
            for (Throwable causa = ex; causa != null; causa = causa.getCause()) {
                if (causa instanceof SQLException sql) {
                    String estado = sql.getSQLState();
                    if ("23505".equals(estado)) {
                        throw new ApiException(409, "Ya existe una categoría con ese nombre");
                    }
                    if ("25006".equals(estado) || "42501".equals(estado)) {
                        throw new ApiException(403, "La conexión no permite guardar categorías");
                    }
                    if (estado != null && estado.startsWith("08")) {
                        throw new ApiException(503, "Base de datos temporalmente no disponible");
                    }
                }
            }
            LOG.warning("Fallo al persistir una categoría: " + ex.getClass().getSimpleName());
            throw new ApiException(500, "No se pudo guardar la categoría. Vuelve a intentar.");
        }
    }
}
