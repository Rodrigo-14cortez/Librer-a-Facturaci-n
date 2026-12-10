import PaginacionControl from '../control/PaginacionControl.js';
import { porId } from './dom.js';

export default class ListadoVista {
    constructor({ id, consultar, fila, sinRegistros, nombre, antesDeConsultar }) {
        this.control = new PaginacionControl(consultar);
        this.fila = fila;
        this.sinRegistros = sinRegistros;
        this.nombre = nombre;
        this.antesDeConsultar = antesDeConsultar;
        this.formulario = porId(`filtro-${id}`);
        this.aviso = porId(`estado-${id}-listado`);
        this.tabla = porId(`tabla-${id}`);
        this.filas = porId(`${id}-listado`);
        this.paginas = porId(`paginas-${id}`);
        this.anterior = porId(`${id}-anterior`);
        this.siguiente = porId(`${id}-siguiente`);
        this.eventos = new AbortController();
        const opciones = { signal: this.eventos.signal };
        this.formulario.addEventListener('submit', evento => {
            evento.preventDefault();
            this.control.filtros = Object.fromEntries([...new FormData(this.formulario)].map(([clave, valor]) => [clave, valor.trim()]));
            this.cargar();
        }, opciones);
        this.anterior.addEventListener('click', () => this.cargar(this.control.pagina - 1), opciones);
        this.siguiente.addEventListener('click', () => this.cargar(this.control.pagina + 1), opciones);
    }

    cargar(pagina = 0) {
        this.antesDeConsultar?.();
        if (this.paginas.contains(document.activeElement)) this.aviso.focus();
        return this.control.cargar(pagina, estado => this.actualizar(estado));
    }

    actualizar({ cargando, datos, error }) {
        if (cargando) {
            this.aviso.classList.remove('error');
            this.aviso.textContent = `Consultando ${this.nombre}…`;
            this.tabla.hidden = true;
            this.paginas.hidden = true;
        } else if (error) {
            this.aviso.classList.add('error');
            this.aviso.textContent = `No se pudieron consultar ${this.nombre}. ${error.message}`;
        } else {
            this.filas.replaceChildren(...datos.elementos.map(this.fila));
            if (!datos.elementos.length) {
                this.aviso.textContent = this.sinRegistros(this.control.filtros);
                return;
            }
            const desde = datos.pagina * datos.tamano + 1;
            const hasta = desde + datos.elementos.length - 1;
            this.aviso.textContent = `${desde}–${hasta} de ${datos.total} ${this.nombre}`;
            this.tabla.hidden = false;
            this.paginas.hidden = datos.total <= datos.tamano;
            this.anterior.disabled = datos.pagina === 0;
            this.siguiente.disabled = hasta >= datos.total;
        }
    }

    desmontar() {
        this.eventos.abort();
        this.control.cancelar();
    }
}
