import DefaultError from '../entity/DefaultError.js';
import Carrito, { centavos } from '../entity/Carrito.js';

const claveLocal = 'libreria.caja.pendiente.v1';

export default class CajaControl {
    carrito = new Carrito();
    cliente = null;

    constructor(api, almacenamiento = globalThis.sessionStorage, uuid = () => crypto.randomUUID()) {
        this.api = api;
        this.almacenamiento = almacenamiento;
        this.uuid = uuid;
        this.pendiente = JSON.parse(this.almacenamiento.getItem(claveLocal) ?? 'null');
    }

    guardar() {
        this.almacenamiento.setItem(claveLocal, JSON.stringify(this.pendiente));
    }

    limpiar() {
        this.almacenamiento.removeItem(claveLocal);
        this.pendiente = null;
    }

    confirmar({ usuarioId, formaPago }, opciones) {
        if (this.pendiente) return this.procesar(opciones);
        if (!usuarioId || !formaPago || this.carrito.invalido || !this.carrito.lineas.size) {
            throw new DefaultError('Revisa los artículos y completa los datos de la venta.');
        }
        return this.iniciar({
            usuarioId, clienteId: this.cliente?.id ?? null,
            metodo: formaPago === 'DESPUES' ? null : formaPago,
            lineas: this.carrito.solicitud(), estimado: this.carrito.total
        });
    }

    iniciar({ usuarioId, clienteId, metodo, lineas, estimado }) {
        if (!this.pendiente) {
            this.pendiente = {
                venta: { clave: this.uuid(), usuarioId, clienteId, confirmar: true, lineas },
                metodo,
                estimado: String(estimado)
            };
            try {
                this.guardar();
            } catch (error) {
                this.pendiente = null;
                throw new DefaultError('No se pudo preparar el registro en esta pestaña.', { cause: error });
            }
        }
        return this.procesar();
    }

    procesar({ aceptarImporte = false, omitirPago = false } = {}) {
        if (this.enCurso) return this.enCurso;
        this.enCurso = this.#registrar({ aceptarImporte, omitirPago }).finally(() => {
            this.enCurso = null;
        });
        return this.enCurso;
    }

    async #registrar({ aceptarImporte, omitirPago }) {
        const pendiente = this.pendiente;
        if (!pendiente) throw new DefaultError('No hay una venta pendiente.');
        if (!pendiente.resumen) {
            const reintento = Boolean(pendiente.enviada);
            pendiente.enviada = true;
            this.guardar();
            pendiente.resumen = await this.#confirmar(pendiente.venta, reintento);
            this.guardar();
        }

        const { resumen, metodo } = pendiente;
        if (!metodo || centavos(resumen.total) === 0n || (omitirPago && !pendiente.pago)) {
            this.limpiar();
            return { resumen };
        }

        if (!pendiente.pago) {
            if (String(centavos(resumen.total)) !== pendiente.estimado && !aceptarImporte) {
                return { resumen, revisarImporte: true };
            }
            pendiente.pago = { clave: this.uuid(), metodo, monto: resumen.total };
            this.guardar();
        }

        try {
            const pago = await this.api.registrarPago(resumen.id, pendiente.pago);
            if (!pago || pago.id !== pendiente.pago.clave || pago.ventaId !== resumen.id ||
                pago.metodo !== pendiente.pago.metodo || centavos(pago.monto) !== centavos(resumen.total)) {
                throw new DefaultError('No se pudo verificar el pago recibido.');
            }
            this.limpiar();
            return { resumen, pago };
        } catch (error) {
            return { resumen, errorPago: error };
        }
    }

    async #confirmar(venta, reintento) {
        let resumen;
        if (reintento) {
            try {
                resumen = (await this.api.detalleVenta(venta.clave)).resumen;
            } catch (error) {
                const errorServidor = error.estado >= 500;
                if (error.estado !== 404 && !errorServidor) {
                    throw new DefaultError('No se pudo verificar la venta pendiente. Usa Reintentar.', { cause: error });
                }
                // El alta conserva su UUID aun si falla la consulta previa. La clave primaria protege el reintento.
            }
        }

        try {
            resumen ??= await this.api.registrarVenta(venta);
        } catch (error) {
            if (!reintento && error.estado && error.estado < 500 && error.estado !== 409) {
                this.limpiar();
                throw error;
            }
            try {
                resumen = (await this.api.detalleVenta(venta.clave)).resumen;
            } catch (consulta) {
                if (!reintento && error.estado === 409 && consulta.estado === 404) {
                    this.limpiar();
                    throw error;
                }
                throw new DefaultError('La venta todavía no se pudo verificar. Usa Reintentar para conservar la misma clave.', { cause: error });
            }
        }
        if (resumen?.id !== venta.clave || resumen.estado !== 'CONFIRMADA' ||
            !Number.isFinite(resumen.total) || resumen.total < 0) {
            throw new DefaultError('La respuesta no confirma esta venta. Usa Reintentar para verificarla.');
        }
        return resumen;
    }
}
