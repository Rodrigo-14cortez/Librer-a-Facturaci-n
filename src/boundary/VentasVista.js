import { porId, elemento } from './dom.js';
import { contenidoDetalleVenta } from './detalleVenta.js';
import { formatearDinero } from '../entity/Carrito.js';

const tamano = 15;
const estados = { CONFIRMADA: 'Confirmada', BORRADOR: 'Borrador', ANULADA: 'Anulada' };
const fechaHora = new Intl.DateTimeFormat('es-SV', { dateStyle: 'short', timeStyle: 'short' });

export default class VentasVista {
    pagina = 0;
    estado = '';

    constructor(api) {
        this.api = api;
        porId('filtro-ventas').addEventListener('submit', evento => {
            evento.preventDefault();
            this.estado = porId('estado-ventas').value;
            this.cargar();
        });
        porId('ventas-anterior').addEventListener('click', () => this.cargar(this.pagina - 1));
        porId('ventas-siguiente').addEventListener('click', () => this.cargar(this.pagina + 1));
        porId('cerrar-detalle-historial').addEventListener('click', () => this.cerrarDetalle(true));
    }

    async cargar(pagina = 0) {
        this.consulta?.abort();
        this.cerrarDetalle();
        const consulta = new AbortController();
        this.consulta = consulta;
        const aviso = porId('estado-historial');
        const tabla = porId('tabla-ventas');
        const paginas = porId('paginas-ventas');
        const enfocarAviso = paginas.contains(document.activeElement);
        if (enfocarAviso) {
            aviso.setAttribute('tabindex', '-1');
            aviso.focus();
        }
        tabla.hidden = true;
        paginas.hidden = true;
        aviso.classList.remove('error');
        aviso.textContent = 'Consultando ventas…';
        try {
            const datos = await this.api.listarVentas({ estado: this.estado, pagina, tamano, signal: consulta.signal });
            if (consulta.signal.aborted) return;
            if (!datos.elementos.length && datos.total > 0 && pagina > 0) return this.cargar();
            this.pagina = datos.pagina;
            porId('ventas-listado').replaceChildren(...datos.elementos.map(venta => this.fila(venta)));
            if (!datos.elementos.length) {
                aviso.textContent = this.estado ? 'No hay ventas con ese estado.' : 'Todavía no hay ventas registradas.';
                return;
            }
            const desde = datos.pagina * datos.tamano + 1;
            const hasta = desde + datos.elementos.length - 1;
            aviso.textContent = `${desde}–${hasta} de ${datos.total} ventas`;
            tabla.hidden = false;
            paginas.hidden = datos.total <= datos.tamano;
            porId('ventas-anterior').disabled = datos.pagina === 0;
            porId('ventas-siguiente').disabled = hasta >= datos.total;
        } catch (error) {
            if (consulta.signal.aborted) return;
            aviso.classList.add('error');
            aviso.textContent = 'No se pudieron consultar las ventas. ' + error.message;
        }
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
        const articulos = porId('detalle-historial-articulos');
        const pagos = porId('detalle-historial-pagos');
        porId('detalle-historial').hidden = false;
        const titulo = porId('detalle-historial-titulo');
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
        porId('detalle-historial').hidden = true;
        if (devolverFoco) this.botonDetalle?.focus();
    }
}
