const TAMANO = 15;

export default class PaginacionControl {
    pagina = 0;
    filtros = {};

    constructor(consultar) {
        this.consultar = consultar;
    }

    async cargar(pagina, actualizar) {
        this.cancelar();
        const consulta = new AbortController();
        this.consulta = consulta;
        const { signal } = consulta;
        actualizar({ cargando: true });
        try {
            const leer = numero => this.consultar({ ...this.filtros, pagina: numero, tamano: TAMANO, signal });
            let datos = await leer(pagina);
            if (!signal.aborted && pagina > 0 && !datos.elementos.length && datos.total > 0) {
                const ultima = Math.ceil(datos.total / TAMANO) - 1;
                datos = await leer(Math.min(pagina - 1, ultima));
            }
            if (signal.aborted) return;
            this.pagina = datos.pagina;
            actualizar({ datos });
        } catch (error) {
            if (!signal.aborted) actualizar({ error });
        }
    }

    cancelar() {
        this.consulta?.abort();
    }
}
