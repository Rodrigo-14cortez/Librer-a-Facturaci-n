package sv.edu.ues.libreria.model;

import java.io.Serializable;
import java.util.UUID;

public abstract class EdicionModel<T extends Serializable> extends AccionModel<T> {
    protected UUID id;

    protected abstract void preparar(UUID id);
    protected abstract void persistir();
    protected abstract void estado(UUID id, boolean activo);

    public void nuevo() {
        ejecutar(() -> preparar(null), null);
    }

    public void editar(UUID id) {
        ejecutar(() -> preparar(id), null);
    }

    public void guardar() {
        ejecutar(() -> {
            persistir();
            actualizarListado();
        }, "Registro guardado.");
    }

    public void cambiarEstado(UUID id, boolean activo) {
        ejecutar(() -> {
            estado(id, activo);
            actualizarListado();
        }, "Estado actualizado.");
    }

    public void cancelar() {
        preparar(null);
    }

    public boolean isEditando() {
        return id != null;
    }

}
