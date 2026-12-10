package sv.edu.ues.libreria.control;

import jakarta.ejb.LocalBean;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import sv.edu.ues.libreria.entity.Compra;

@Stateless
@LocalBean
@TransactionAttribute(TransactionAttributeType.SUPPORTS)
public class CompraDAO extends DefaultDAO<Compra, UUID> {
    public CompraDAO() {
        super(Compra.class, Map.of(), Set.of(), Set.of("id"));
    }

    @TransactionAttribute(TransactionAttributeType.MANDATORY)
    public void cargarGeneradas(Compra documento) {
        em.refresh(documento);
    }

    public java.util.List<Compra> filtrar(UUID contacto, String estado,
        java.time.OffsetDateTime desde, java.time.OffsetDateTime hasta, int inicio, int limite) {
        return FiltrosOperacion.pagina(em, Compra.class, "proveedorId", contacto, estado, desde, hasta, inicio, limite);
    }

    public long contar(UUID contacto, String estado, java.time.OffsetDateTime desde, java.time.OffsetDateTime hasta) {
        return FiltrosOperacion.contar(em, Compra.class, "proveedorId", contacto, estado, desde, hasta);
    }
}
