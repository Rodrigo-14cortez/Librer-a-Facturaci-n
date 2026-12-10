import { referencias, elemento } from './dom.js';
import { contenidoDetalleVenta } from './detalleVenta.js';
import { formatearDinero } from '../entity/Carrito.js';
import ListadoVista from './ListadoVista.js';

const estados = { CONFIRMADA: 'Confirmada', BORRADOR: 'Borrador', ANULADA: 'Anulada' };
const fechaHora = new Intl.DateTimeFormat('es-SV', { dateStyle: 'short', timeStyle: 'short' });

export default class VentasVista {
    constructor(api) {
        this.dom = referencias(
            'cerrar-detalle-historial', 'detalle-historial-articulos', 'detalle-historial-pagos',
            'detalle-historial', 'detalle-historial-titulo'
        );
        this.api = api;
        this.listado = new ListadoVista({
            id: 'ventas', nombre: 'ventas',
            consultar: filtros => api.listarVentas(filtros),
            fila: venta => this.fila(venta),
            sinRegistros: ({ estado }) => estado ? 'No hay ventas con ese estado.' : 'Todavía no hay ventas registradas.',
            antesDeConsultar: () => this.cerrarDetalle()
        });
        this.dom.cerrarDetalleHistorial.addEventListener('click', () => this.cerrarDetalle(true));
    }

    cargar() {
        return this.listado.cargar();
    }

    fila(venta) {
        const fila = elemento('tr');
        const fecha = new Date(venta.fecha ?? NaN);
        fila.append(
            elemento('th', { texto: `N.º ${venta.numeroInterno}`, scope: 'row' }),
            elemento('td', { texto: Number.isNaN(fecha.getTime()) ? 'Sin fecha' : fechaHora.format(fecha) }),
            elemento('td', { texto: estados[venta.estado] ?? venta.estado }),
            elemento('td', { texto: formatearDinero(venta.total), clase: 'importe' })
        );
        const accion = elemento('td');
        const boton = elemento('button', {
            type: 'button', clase: 'enlace', texto: 'Ver detalle',
            'aria-label': `Ver detalle de venta n.º ${venta.numeroInterno}`
        });
        boton.addEventListener('click', () => this.abrirDetalle(venta, boton));
        accion.append(boton);
        fila.append(accion);
        return fila;
    }

    async abrirDetalle(venta, boton) {
        this.consultaDetalle?.abort();
        const consulta = new AbortController();
        this.consultaDetalle = consulta;
        this.botonDetalle = boton;
        const articulos = this.dom.detalleHistorialArticulos;
        const pagos = this.dom.detalleHistorialPagos;
        this.dom.detalleHistorial.hidden = false;
        const titulo = this.dom.detalleHistorialTitulo;
        titulo.textContent = `Venta n.º ${venta.numeroInterno}`;
        articulos.textContent = 'Consultando artículos…';
        pagos.textContent = 'Consultando pagos…';
        titulo.focus();

        const [detalle, saldo] = await Promise.allSettled([
            this.api.detalleVenta(venta.id, consulta.signal), this.api.saldoVenta(venta.id, consulta.signal)
        ]);
        if (consulta.signal.aborted) return;
        if (detalle.status === 'fulfilled' && Array.isArray(detalle.value?.lineas)) {
            articulos.replaceChildren(...contenidoDetalleVenta(detalle.value));
        } else {
            articulos.replaceChildren(elemento('p', {
                clase: 'error', texto: 'No se pudieron consultar los artículos. ' +
                    (detalle.reason?.message ?? 'La respuesta de la librería está incompleta.')
            }));
        }
        if (saldo.status === 'fulfilled' && [saldo.value?.total, saldo.value?.pagado, saldo.value?.saldo].every(Number.isFinite)) {
            const totales = elemento('dl', { clase: 'totales saldo-venta' });
            for (const [etiqueta, valor] of [['Total', saldo.value.total], ['Pagado', saldo.value.pagado], ['Saldo', saldo.value.saldo]]) {
                const importe = elemento('div');
                importe.append(elemento('dt', { texto: etiqueta }), elemento('dd', { texto: formatearDinero(valor) }));
                totales.append(importe);
            }
            pagos.replaceChildren(totales);
        } else {
            pagos.replaceChildren(elemento('p', {
                clase: 'error', texto: 'No se pudo consultar el saldo de la venta. ' +
                    (saldo.reason?.message ?? 'La respuesta de la librería está incompleta.')
            }));
        }
    }

    cerrarDetalle(devolverFoco = false) {
        this.consultaDetalle?.abort();
        this.dom.detalleHistorial.hidden = true;
        if (devolverFoco) this.botonDetalle?.focus();
    }
}
