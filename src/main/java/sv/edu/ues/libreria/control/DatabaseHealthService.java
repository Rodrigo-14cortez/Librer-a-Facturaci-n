package sv.edu.ues.libreria.control;

import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.inject.Inject;

@Stateless
public class DatabaseHealthService {
    @Inject
    DatabaseHealthDAO dao;

    @TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
    public void comprobar() {
        dao.comprobar();
    }
}
