import { elemento } from './dom.js';
import { formatearDinero, formatearPrecioUnitario } from '../entity/Carrito.js';

export function contenidoDetalleVenta(detalle) {
    const cliente = elemento('p', {
        texto: detalle.contacto ? `Cliente: ${detalle.contacto}` : 'Sin cliente asociado.'
    });
    const tabla = elemento('table');
    const cabecera = tabla.createTHead().insertRow();
    for (const texto of ['Producto', 'Cantidad', 'Precio registrado', 'Importe']) {
        cabecera.append(elemento('th', { texto, scope: 'col' }));
    }
    const contenido = tabla.createTBody();
    for (const linea of detalle.lineas) {
        const fila = contenido.insertRow();
        for (const texto of [linea.producto, linea.cantidad, formatearPrecioUnitario(linea.precio), formatearDinero(linea.importe)]) {
            fila.append(elemento('td', { texto }));
        }
    }
    return [cliente, tabla];
}
