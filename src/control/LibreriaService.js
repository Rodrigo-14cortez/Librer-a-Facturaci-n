import DefaultService from './DefaultService.js';

export default class LibreriaService extends DefaultService {
    async buscarProductos(texto, signal, { soloNombre = false } = {}) {
        const consultas = texto ? [
            { codigo_barras: texto }, { sku: texto }, { nombre: texto }
        ] : [{}];
        const filtros = soloNombre && texto ? [{ nombre: texto }] : consultas;
        const paginas = await Promise.all(filtros.map(criterio => this.pagina('productos', {
            ...criterio, activo: true, tamano: 12
        }, signal)));
        const vistos = new Set();
        return paginas.flatMap(({ elementos }) => elementos).filter(producto => {
            if (vistos.has(producto.id)) return false;
            vistos.add(producto.id);
            return true;
        }).slice(0, 12);
    }

    async buscarClientes(nombre, signal) {
        return (await this.pagina('clientes', { nombre, activo: true, tamano: 12 }, signal)).elementos;
    }

    async responsables() {
        const { elementos, total } = await this.pagina('usuarios', { activo: true, tamano: 100 });
        const filas = [...elementos];
        for (let pagina = 1; pagina * 100 < total; pagina++) {
            const siguiente = await this.pagina('usuarios', { activo: true, tamano: 100, pagina });
            filas.push(...siguiente.elementos);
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
        return this.pagina('ventas', filtros, signal);
    }

    listarInventario({ nombre, pagina, tamano, signal }) {
        const filtros = { pagina, tamano };
        if (nombre) filtros.nombre = nombre;
        return this.pagina('inventario', filtros, signal);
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
