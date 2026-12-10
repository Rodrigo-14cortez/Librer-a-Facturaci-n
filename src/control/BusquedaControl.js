export default class BusquedaControl {
    constructor(consultar) {
        this.consultar = consultar;
    }

    buscar(texto, modo) {
        if (this.actual?.texto === texto && this.actual.modo === modo) return this.actual;
        this.cancelar();
        const abortador = new AbortController();
        const consulta = { texto, modo, abortador, signal: abortador.signal };
        this.actual = consulta;
        consulta.resultado = Promise.resolve()
            .then(() => this.consultar(texto, consulta.signal, modo))
            .catch(error => {
                if (this.actual === consulta) this.actual = null;
                throw error;
            });
        return consulta;
    }

    cancelar() {
        this.actual?.abortador.abort();
        this.actual = null;
    }
}
