window.LibreriaUI = (() => {
    let temporizador;
    let solicitudes = 0;
    let busqueda;
    const indicador = () => document.getElementById("operacion-en-curso");
    const dialogos = new WeakMap();
    const dimensiones = typeof ResizeObserver === "function" ? new ResizeObserver(entradas => {
        for (const {target} of entradas) {
            const dialogo = dialogos.get(target);
            if (dialogo?.isVisible()) {
                dialogo.resetPosition();
            }
        }
    }) : null;

    document.addEventListener("input", (e) => {
        const campo = e.target.closest("[data-busqueda]");
        if (!campo) {
            return;
        }
        clearTimeout(busqueda);
        busqueda = setTimeout(() => {
            const boton = campo.form?.querySelector("[data-boton-buscar]");
            if (campo.isConnected && campo.validity.valid && boton && !boton.disabled) {
                boton.click();
            }
        }, 360);
    });

    document.addEventListener("click", (e) => {
        if (e.target.closest("[data-boton-buscar], [data-limpiar-filtros]")) {
            clearTimeout(busqueda);
        }
    }, true);

    return {
        vigilarDialogo(dialogo) {
            const elemento = dialogo.jq[0];
            if (!dimensiones || dialogos.has(elemento)) {
                return;
            }
            dialogos.set(elemento, dialogo);
            dimensiones.observe(elemento);
            dialogo.addDestroyListener(() => {
                dimensiones.unobserve(elemento);
                dialogos.delete(elemento);
            });
        },
        iniciar() {
            if (solicitudes++ === 0) {
                indicador().textContent = "Procesando…";
                temporizador = setTimeout(() => { indicador().hidden = false; }, 250);
            }
        },
        terminar() {
            document.querySelectorAll("details .ui-message-error").forEach((mensaje) => {
                mensaje.closest("details").open = true;
            });
            solicitudes = Math.max(0, solicitudes - 1);
            if (solicitudes === 0) {
                clearTimeout(temporizador);
                if (indicador().textContent === "Procesando…") indicador().hidden = true;
            }
        },
        error() {
            clearTimeout(temporizador);
            indicador().textContent = "No se pudo completar la solicitud. Inténtalo de nuevo.";
            indicador().hidden = false;
        }
    };
})();
