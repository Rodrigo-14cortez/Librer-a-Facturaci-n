import ListadoVista from './ListadoVista.js';
import { elemento, porId } from './dom.js';

const unidades = new Intl.NumberFormat('es-SV', { maximumFractionDigits: 3 });

export default class InventarioVista extends ListadoVista {
    constructor(api) {
        super({
            id: 'inventario', nombre: 'productos',
            consultar: filtros => api.listarInventario(filtros),
            fila: producto => {
                const fila = elemento('tr');
                const existencia = producto.controlaExistencias === false ? 'Sin control de stock' :
                    Number.isFinite(producto.existencia) ? unidades.format(producto.existencia) : 'Sin datos';
                fila.append(
                    elemento('th', { texto: producto.nombre, scope: 'row' }),
                    elemento('td', { texto: existencia, clase: 'importe' })
                );
                const historial = new URL(porId('administracion-historial').href);
                historial.searchParams.set('producto', producto.productoId);
                const accion = elemento('td');
                accion.append(elemento('a', { href: historial.href, clase: 'accion-tabla', texto: 'Ver movimientos',
                    'aria-label': `Ver movimientos de ${producto.nombre}` }));
                fila.append(accion);
                return fila;
            },
            sinRegistros: ({ nombre }) => nombre ? 'No hay productos con ese nombre.' : 'Todavía no hay productos en inventario.'
        });
    }
}
