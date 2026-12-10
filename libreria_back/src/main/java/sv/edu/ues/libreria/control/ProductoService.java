package sv.edu.ues.libreria.control;

import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;
import sv.edu.ues.libreria.rest.ExistenciaResponse;
import sv.edu.ues.libreria.rest.Pagina;
import sv.edu.ues.libreria.rest.ProductoRequest;
import sv.edu.ues.libreria.rest.ProductoResponse;
import sv.edu.ues.libreria.entity.Producto;
import sv.edu.ues.libreria.rest.ApiException;

@Stateless
public class ProductoService {
    @Inject
    ProductoDAO dao;
    @Inject
    ModoDatos modoDatos;
    @Inject
    CategoriaService categorias;
    @Inject
    InventarioService inventario;

    public Pagina<ProductoResponse> listar(String nombre, String sku, String barras, UUID categoria, Boolean activo, int pagina, int tamano) {
        return new Pagina<>(obtenerPagina(nombre, sku, barras, categoria, activo, pagina, tamano), contar(nombre, sku, barras, categoria, activo), pagina, tamano);
    }

    public List<ProductoResponse> obtenerPagina(String nombre, String sku, String barras, UUID categoria, Boolean activo, int pagina, int tamano) {
        Parametros.pagina(pagina, tamano);
        return dao.listar(nombre, sku, barras, categoria, activo, pagina * tamano, tamano).stream()
            .map(CatalogoMapper::producto).toList();
    }

    public long contar(String nombre, String sku, String barras, UUID categoria, Boolean activo) {
        return dao.contar(nombre, sku, barras, categoria, activo);
    }

    public Producto entidad(UUID id) {
        Producto p = dao.buscarPorId(id);
        if (p == null) {
            throw new ApiException(404, "Producto no encontrado");
        }
        return p;
    }

    public Producto bloquear(UUID id) {
        Producto producto = dao.bloquear(id);
        if (producto == null) {
            throw new ApiException(404, "Producto no encontrado");
        }
        return producto;
    }

    public ProductoResponse consultar(UUID id) {
        return CatalogoMapper.producto(entidad(id));
    }

    public ProductoResponse crear(@NotNull @Valid ProductoRequest r) {
        modoDatos.exigirEscrituraCatalogo("/paginas/Productos.xhtml");
        Producto p = new Producto();
        asignar(p, r);
        dao.guardar(p);
        return CatalogoMapper.producto(p);
    }

    public ProductoResponse actualizar(UUID id, @NotNull @Valid ProductoRequest r) {
        modoDatos.exigirEscrituraCatalogo("/paginas/Productos.xhtml");
        Producto p = bloquear(id);
        if (p.getControlaExistencias() != r.controlaExistencias()
            && inventario.consultar(id).existencia().signum() != 0) {
            throw new ApiException(409, "El control de existencias solo puede cambiar si la existencia es cero");
        }
        asignar(p, r);
        p = dao.actualizar(p);
        return CatalogoMapper.producto(p);
    }

    private void asignar(Producto p, ProductoRequest r) {
        String sku = Parametros.texto(r.sku());
        String barras = Parametros.texto(r.codigoBarras());
        if (dao.duplicado(sku, barras, p.getId())) {
            throw new ApiException(409, "El código interno o el código de barras ya está registrado");
        }
        p.setCategoria(r.categoriaId() == null ? null : categorias.entidad(r.categoriaId()));
        p.setSku(sku);
        p.setCodigoBarras(barras);
        p.setNombre(r.nombre().strip());
        p.setDescripcion(r.descripcion());
        p.setUnidadMedida(r.unidadMedida().strip());
        p.setPrecioVenta(r.precioVenta());
        p.setPrecioCostoReferencia(r.precioCostoReferencia());
        p.setControlaExistencias(r.controlaExistencias());
    }

    public ProductoResponse estado(UUID id, boolean activo) {
        modoDatos.exigirEscrituraCatalogo("/paginas/Productos.xhtml");
        Producto p = bloquear(id);
        p.setActivo(activo);
        p = dao.actualizar(p);
        return CatalogoMapper.producto(p);
    }

    public ExistenciaResponse existencia(UUID id) {
        entidad(id);
        ExistenciaResponse e = inventario.consultar(id);
        if (e == null) {
            throw new ApiException(404, "Existencia no encontrada");
        }
        return e;
    }
}
