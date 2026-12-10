import { elemento } from './dom.js';

export default class Busqueda {
    constructor({ campo, resultados, estado, consultar, mostrar, seleccionar, vacio, exacto }) {
        Object.assign(this, { campo, resultados, estado, consultar, mostrar, seleccionar, vacio, exacto });
        campo.addEventListener('input', () => {
            this.cancelar();
            if (campo.value.trim()) this.reloj = setTimeout(() => this.buscar(), 280);
        });
        campo.addEventListener('keydown', evento => {
            if (evento.key === 'ArrowDown') {
                evento.preventDefault();
                resultados.querySelector('button')?.focus();
            }
            if (evento.key === 'Escape') this.cancelar();
        });
        resultados.addEventListener('keydown', evento => {
            if (evento.key === 'Escape') {
                this.cancelar();
                campo.focus();
            } else if (evento.key === 'ArrowDown' || evento.key === 'ArrowUp') {
                evento.preventDefault();
                const direccion = evento.key === 'ArrowDown' ? 'nextElementSibling' : 'previousElementSibling';
                (evento.target[direccion] ?? campo).focus();
            }
        });
    }

    cancelar() {
        clearTimeout(this.reloj);
        this.peticion?.abort();
        this.resultados.replaceChildren();
        this.estado.textContent = '';
        this.resultados.removeAttribute('aria-busy');
    }

    async buscar({ activar = false, enfocar = false } = {}) {
        this.cancelar();
        const texto = this.campo.value.trim();
        if (!texto) return;
        const peticion = new AbortController();
        this.peticion = peticion;
        this.estado.textContent = 'Buscando…';
        this.resultados.setAttribute('aria-busy', 'true');
        try {
            const filas = await this.consultar(texto, peticion.signal);
            if (peticion.signal.aborted) return;
            const exacto = activar && this.exacto?.(filas, texto);
            if (exacto) {
                this.seleccionar(exacto);
                return;
            }
            this.estado.textContent = filas.length ? '' : this.vacio;
            for (const fila of filas) {
                const boton = elemento('button', { clase: 'secundario opcion', type: 'button' });
                boton.append(...this.mostrar(fila));
                boton.addEventListener('click', () => this.seleccionar(fila));
                this.resultados.append(boton);
            }
            if (enfocar) this.resultados.querySelector('button')?.focus();
        } catch (error) {
            if (!peticion.signal.aborted) this.estado.textContent = error.message;
        } finally {
            if (this.peticion === peticion) this.resultados.removeAttribute('aria-busy');
        }
    }
}
