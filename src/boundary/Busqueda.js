import { elemento } from './dom.js';
import BusquedaControl from '../control/BusquedaControl.js';

export default class Busqueda {
    constructor({ campo, resultados, estado, consultar, mostrar, seleccionar, vacio, exacto }) {
        Object.assign(this, { campo, resultados, estado, mostrar, seleccionar, vacio, exacto });
        this.control = new BusquedaControl(consultar);
        this.eventos = new AbortController();
        const acciones = { signal: this.eventos.signal };
        campo.addEventListener('input', evento => {
            this.cancelar();
            if (!evento.isComposing && campo.value.trim().length >= 2) {
                this.reloj = setTimeout(() => this.buscar(), 280);
            }
        }, acciones);
        campo.addEventListener('keydown', evento => {
            if (evento.isComposing) return;
            if (evento.key === 'ArrowDown') {
                evento.preventDefault();
                resultados.firstElementChild?.focus();
            }
            if (evento.key === 'Escape') this.cancelar();
        }, acciones);
        resultados.addEventListener('keydown', evento => {
            if (evento.key === 'Escape') {
                this.cancelar();
                campo.focus();
            } else if (evento.key === 'ArrowDown' || evento.key === 'ArrowUp') {
                evento.preventDefault();
                const direccion = evento.key === 'ArrowDown' ? 'nextElementSibling' : 'previousElementSibling';
                (evento.target[direccion] ?? campo).focus();
            }
        }, acciones);
    }

    cancelar() {
        clearTimeout(this.reloj);
        this.control.cancelar();
        this.filas = null;
        this.resultados.replaceChildren();
        this.estado.textContent = '';
        this.resultados.removeAttribute('aria-busy');
    }

    desmontar() {
        this.eventos.abort();
        this.cancelar();
    }

    async buscar({ activar = false, enfocar = false } = {}) {
        clearTimeout(this.reloj);
        const texto = this.campo.value.trim();
        if (!texto) return;
        const consulta = this.control.buscar(texto, activar && Boolean(this.exacto));
        if (!this.filas) this.estado.textContent = 'Buscando…';
        this.resultados.setAttribute('aria-busy', 'true');
        try {
            const filas = await consulta.resultado;
            if (consulta.signal.aborted) return;
            const exacto = activar && this.exacto?.(filas, texto);
            if (exacto) {
                this.seleccionar(exacto);
                return;
            }
            this.estado.textContent = filas.length ? '' : this.vacio;
            if (this.filas !== filas) {
                this.filas = filas;
                this.resultados.replaceChildren(...filas.map(fila => {
                    const boton = elemento('button', { clase: 'secundario opcion', type: 'button' });
                    boton.append(...this.mostrar(fila));
                    boton.addEventListener('click', () => this.seleccionar(fila));
                    return boton;
                }));
            }
            if (enfocar) this.resultados.firstElementChild?.focus();
        } catch (error) {
            if (!consulta.signal.aborted) this.estado.textContent = error.message;
        } finally {
            if (!consulta.signal.aborted) this.resultados.removeAttribute('aria-busy');
        }
    }
}
