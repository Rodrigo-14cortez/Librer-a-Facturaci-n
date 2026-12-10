package sv.edu.ues.libreria.control;

import jakarta.ejb.LocalBean;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import sv.edu.ues.libreria.entity.Usuario;

@Stateless
@LocalBean
@TransactionAttribute(TransactionAttributeType.SUPPORTS)
public class UsuarioDAO extends DefaultDAO<Usuario, UUID> {
    public UsuarioDAO() {
        super(Usuario.class, Map.of("nombre", String.class, "activo", Boolean.class), Set.of("nombre"), Set.of("nombre"));
    }

    @TransactionAttribute(TransactionAttributeType.MANDATORY)
    public Usuario bloquearParaOperacion(UUID id) {
        return em.find(Usuario.class, id, jakarta.persistence.LockModeType.PESSIMISTIC_READ);
    }

    public Usuario porCorreo(String correo) {
        return em.createQuery("select u from Usuario u where u.correo = :correo", Usuario.class)
            .setParameter("correo", correo)
            .getSingleResultOrNull();
    }
}
