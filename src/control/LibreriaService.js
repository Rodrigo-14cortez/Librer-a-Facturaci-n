import DefaultService from './DefaultService.js';

export default class LibreriaService extends DefaultService {
    async buscarProductos(texto, signal) {
        const consultas = texto ? [
            { codigo_barras: texto }, { sku: texto }, { nombre: texto }
        ] : [{}];
        const paginas = await Promise.all(consultas.map(filtros => this.solicitar('productos', {
            filtros: { ...filtros, activo: true, tamano: 12 }, signal
        })));
        const vistos = new Set();
        return paginas.flatMap(({ datos }) => datos.elementos).filter(producto => {
            if (vistos.has(producto.id)) return false;
            vistos.add(producto.id);
            return true;
        }).slice(0, 12);
    }

    async buscarClientes(nombre, signal) {
        return (await this.solicitar('clientes', { filtros: { nombre, activo: true, tamano: 12 }, signal })).datos.elementos;
    }

    async responsables() {
        const respuesta = await this.solicitar('usuarios', { filtros: { activo: true, tamano: 100 } });
        const { elementos, total } = respuesta.datos;
        const filas = [...elementos];
        for (let pagina = 1; pagina * 100 < total; pagina++) {
            const siguiente = await this.solicitar('usuarios', { filtros: { activo: true, tamano: 100, pagina } });
            filas.push(...siguiente.datos.elementos);
        }
        return filas.filter(usuario => ['ADMIN', 'CAJA'].includes(usuario.rol));
    }

    async conexion() {
        return (await this.solicitar('health/db')).datos.estado === 'UP';
    }

    async registrarVenta(datos) {
        return (await this.solicitar('ventas', { metodo: 'POST', datos })).datos;
    }

    async listarVentas({ estado, pagina, tamano, signal }) {
        const filtros = { pagina, tamano };
        if (estado) filtros.estado = estado;
        return (await this.solicitar('ventas', { filtros, signal })).datos;
    }

    async detalleVenta(id, signal) {
        return (await this.solicitar('ventas/' + encodeURIComponent(id), { signal })).datos;
    }

    async saldoVenta(id, signal) {
        return (await this.solicitar('ventas/' + encodeURIComponent(id) + '/pagos', {
            filtros: { tamano: 1 }, signal
        })).datos;
    }

    async registrarPago(id, datos) {
        return (await this.solicitar('ventas/' + encodeURIComponent(id) + '/pagos', { metodo: 'POST', datos })).datos;
    }
}
