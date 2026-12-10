package sv.edu.ues.libreria.control;

import jakarta.ejb.LocalBean;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import sv.edu.ues.libreria.entity.Cliente;

@Stateless
@LocalBean
@TransactionAttribute(TransactionAttributeType.SUPPORTS)
public class ClienteDAO extends DefaultDAO<Cliente, UUID> {
    public ClienteDAO() {
        super(Cliente.class, Map.of("nombreRazonSocial", String.class, "activo", Boolean.class), Set.of("nombreRazonSocial"), Set.of("nombreRazonSocial"));
    }
}
