package sv.edu.ues.libreria.control;

import java.util.List;
import java.util.Map;

public interface DAOInterface<T, ID> {
    T guardar(T entidad);
    T buscarPorId(ID id);
    List<T> obtenerPagina(int inicio, int limite, Map<String, ?> filtros, String orden);
    long contar(Map<String, ?> filtros);
    T actualizar(T entidad);
}
