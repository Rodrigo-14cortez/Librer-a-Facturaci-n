package sv.edu.ues.libreria.control;

import jakarta.ejb.LocalBean;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import sv.edu.ues.libreria.entity.Proveedor;

@Stateless
@LocalBean
@TransactionAttribute(TransactionAttributeType.SUPPORTS)
public class ProveedorDAO extends DefaultDAO<Proveedor, UUID> {
    public ProveedorDAO() {
        super(Proveedor.class, Map.of("nombre", String.class, "activo", Boolean.class), Set.of("nombre"), Set.of("nombre"));
    }
}
