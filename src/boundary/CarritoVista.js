import { elemento, porId } from './dom.js';
import { formatearDinero, formatearPrecioUnitario, importeLinea } from '../entity/Carrito.js';

const mensajeCantidad = 'Ingresa una cantidad mayor que cero, con hasta tres decimales.';

export default class CarritoVista {
    filas = new Map();
    bloqueado = false;

    constructor({ cambiarCantidad, quitarProducto }) {
        this.lista = porId('lineas');
        this.vacio = porId('carrito-vacio');
        this.cuenta = porId('cantidad-articulos');
        this.cambiarCantidad = cambiarCantidad;
        this.quitarProducto = quitarProducto;
    }

    mostrar(linea) {
        const { id, nombre, precioVenta } = linea.producto;
        let fila = this.filas.get(id);
        if (!fila) {
            const producto = elemento('div', { clase: 'linea-producto' });
            producto.append(elemento('strong', { texto: nombre }), elemento('small', {
                texto: formatearPrecioUnitario(precioVenta) + ' por unidad', clase: 'precio-unitario'
            }));
            const cantidad = elemento('input', {
                type: 'text', inputmode: 'decimal', maxlength: 15, 'aria-label': `Cantidad de ${nombre}`,
                'aria-describedby': `cantidad-error-${id}`
            });
            const campo = elemento('label', { clase: 'linea-cantidad campo', texto: 'Cantidad' });
            const mensaje = elemento('small', { clase: 'error-campo', id: `cantidad-error-${id}` });
            mensaje.hidden = true;
            campo.append(cantidad);
            const importe = elemento('div', { clase: 'linea-importe' });
            const moneda = elemento('strong', { clase: 'importe' });
            importe.append(elemento('span', { texto: 'Importe' }), moneda);
            const quitar = elemento('button', {
                texto: 'Quitar', clase: 'enlace linea-quitar', type: 'button', 'aria-label': `Quitar ${nombre}`
            });
            const nodo = elemento('li', { clase: 'linea-carrito' });
            nodo.append(producto, campo, importe, quitar, mensaje);
            fila = { nodo, cantidad, moneda, quitar, mensaje };
            cantidad.disabled = this.bloqueado;
            quitar.disabled = this.bloqueado;
            cantidad.addEventListener('input', () => this.cambiarCantidad(id, cantidad.value));
            quitar.addEventListener('click', () => this.quitarProducto(id, nombre));
            this.filas.set(id, fila);
            this.lista.append(nodo);
            this.actualizarCuenta();
        }
        if (fila.cantidad.value !== linea.textoCantidad) fila.cantidad.value = linea.textoCantidad;
        fila.cantidad.setAttribute('aria-invalid', String(Boolean(linea.invalida)));
        fila.mensaje.hidden = !linea.invalida;
        fila.mensaje.textContent = linea.invalida ? mensajeCantidad : '';
        fila.moneda.textContent = linea.invalida ? '—' : formatearDinero(Number(importeLinea(linea.producto, linea.cantidad)) / 100);
    }

    retirar(id) {
        const fila = this.filas.get(id);
        const foco = fila.nodo.nextElementSibling ?? fila.nodo.previousElementSibling;
        fila.nodo.remove();
        this.filas.delete(id);
        this.actualizarCuenta();
        return foco?.querySelector('button');
    }

    limpiar() {
        this.lista.replaceChildren();
        this.filas.clear();
        this.actualizarCuenta();
    }

    bloquear(bloqueado) {
        if (this.bloqueado === bloqueado) return;
        this.bloqueado = bloqueado;
        for (const { cantidad, quitar } of this.filas.values()) {
            cantidad.disabled = bloqueado;
            quitar.disabled = bloqueado;
        }
    }

    actualizarCuenta() {
        const cuenta = this.filas.size;
        this.cuenta.textContent = cuenta + (cuenta === 1 ? ' producto' : ' productos');
        this.vacio.hidden = cuenta > 0;
        this.lista.hidden = cuenta === 0;
    }
}
