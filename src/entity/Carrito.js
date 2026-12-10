import DefaultError from './DefaultError.js';

const maximo = 99999999999999n;
const moneda = new Intl.NumberFormat('es-SV', { style: 'currency', currency: 'USD' });
const precioUnitario = new Intl.NumberFormat('es-SV', { style: 'currency', currency: 'USD', maximumFractionDigits: 4 });

export function cantidadMilesimas(valor) {
    const partes = String(valor).trim().replace(',', '.').match(/^(\d{1,11})(?:\.(\d{1,3}))?$/);
    if (!partes) return null;
    const total = BigInt(partes[1] + (partes[2] ?? '').padEnd(3, '0'));
    return total > 0n && total <= maximo ? total : null;
}

export function formatearDinero(valor) {
    return moneda.format(valor);
}

export function formatearPrecioUnitario(valor) {
    return precioUnitario.format(valor);
}

export function centavos(valor) {
    const decimal = Number(valor);
    return BigInt(Math.round(decimal * 100));
}

export function importeLinea(producto, cantidad) {
    const precio = BigInt(Math.round(Number(producto.precioVenta) * 10000));
    return (precio * cantidad + 50000n) / 100000n;
}

export default class Carrito {
    lineas = new Map();

    agregar(producto) {
        const anterior = this.lineas.get(producto.id);
        if (anterior?.invalida) throw new DefaultError('Corrige primero la cantidad de ' + producto.nombre + '.');
        if (!anterior && this.lineas.size >= 100) {
            throw new DefaultError('Agrega hasta 100 productos distintos por venta.');
        }
        const cantidad = (anterior?.cantidad ?? 0n) + 1000n;
        if (cantidad > maximo) throw new DefaultError('La cantidad supera el máximo permitido.');
        const linea = anterior ?? { producto };
        linea.cantidad = cantidad;
        linea.textoCantidad = String(Number(cantidad) / 1000);
        this.lineas.set(producto.id, linea);
        return linea;
    }

    cambiarCantidad(id, texto) {
        const linea = this.lineas.get(id);
        const cantidad = cantidadMilesimas(texto);
        linea.textoCantidad = texto;
        linea.invalida = cantidad === null;
        if (cantidad !== null) linea.cantidad = cantidad;
        return linea;
    }

    get invalido() {
        return [...this.lineas.values()].some(linea => linea.invalida);
    }

    get total() {
        return [...this.lineas.values()].reduce((total, { producto, cantidad }) =>
            total + importeLinea(producto, cantidad), 0n);
    }

    solicitud() {
        return [...this.lineas.values()].map(({ producto, cantidad }) => ({
            productoId: producto.id,
            cantidad: Number(cantidad) / 1000
        }));
    }
}
