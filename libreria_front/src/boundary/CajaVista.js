import { referencias, elemento } from './dom.js';
import Busqueda from './Busqueda.js';
import CarritoVista from './CarritoVista.js';
import { contenidoDetalleVenta } from './detalleVenta.js';
import { formatearDinero, formatearPrecioUnitario } from '../entity/Carrito.js';

export default class CajaVista {
    procesando = false;
    ultimoResultado = null;

    constructor(api, control) {
        this.dom = referencias(
            'carrito-mensaje', 'producto', 'productos', 'producto-estado', 'producto-agregado', 'responsable',
            'ir-resumen', 'resumen-venta', 'cliente', 'clientes', 'cliente-estado', 'buscar-productos',
            'cliente-quitar', 'confirmacion', 'ver-detalle', 'registrar-cobro', 'omitir-cobro',
            'responsable-estado', 'administracion-usuarios', 'cliente-elegido', 'cliente-nombre', 'total', 'total-compacto',
            'salto-resumen', 'etiqueta-total', 'opciones-venta', 'campos-producto', 'confirmar', 'metodo',
            'resultado', 'venta-error', 'resultado-titulo', 'detalle', 'resultado-resumen', 'acciones-cobro',
            'resultado-pago'
        );
        this.api = api;
        this.control = control;
        this.carrito = control.carrito;
        this.carritoVista = new CarritoVista({
            cambiarCantidad: (id, texto) => {
                this.carritoVista.mostrar(this.carrito.cambiarCantidad(id, texto));
                this.actualizarResumen();
            },
            quitarProducto: (id, nombre) => {
                this.carrito.lineas.delete(id);
                this.dom.carritoMensaje.textContent = nombre + ' retirado.';
                const destino = this.carritoVista.retirar(id) ?? this.dom.producto;
                this.actualizarResumen();
                destino.focus();
            }
        });
        this.busquedaProductos = new Busqueda({
            campo: this.dom.producto, resultados: this.dom.productos, estado: this.dom.productoEstado,
            consultar: (texto, signal, exacta) => api.buscarProductos(texto, signal, { soloNombre: !exacta }),
            mostrar: producto => {
                const nombre = elemento('span', { texto: producto.nombre });
                const datos = [producto.codigoBarras, producto.sku].filter(Boolean).join(' · ');
                if (datos) nombre.append(elemento('small', { texto: datos }));
                const accion = elemento('span', { clase: 'opcion-accion' });
                accion.append(
                    elemento('span', { texto: formatearPrecioUnitario(producto.precioVenta), clase: 'precio' }),
                    elemento('span', { texto: 'Agregar', clase: 'opcion-agregar' })
                );
                return [nombre, accion];
            },
            seleccionar: producto => this.agregar(producto),
            vacio: 'No encontramos productos con esa búsqueda.',
            exacto: (filas, texto) => filas.find(p => p.codigoBarras === texto) ?? filas.find(p => p.sku === texto)
        });
        this.dom.producto.addEventListener('input', () => { this.dom.productoAgregado.textContent = ''; });
        this.dom.responsable.addEventListener('change', () => this.actualizarResumen());
        this.dom.irResumen.addEventListener('click', evento => {
            evento.preventDefault();
            this.dom.resumenVenta.focus();
        });
        this.busquedaClientes = new Busqueda({
            campo: this.dom.cliente, resultados: this.dom.clientes, estado: this.dom.clienteEstado,
            consultar: (texto, signal) => api.buscarClientes(texto, signal),
            mostrar: cliente => [elemento('span', { texto: cliente.nombre })],
            seleccionar: cliente => this.elegirCliente(cliente),
            vacio: 'No encontramos clientes con ese nombre.'
        });

        this.dom.buscarProductos.addEventListener('submit', evento => {
            evento.preventDefault();
            this.busquedaProductos.buscar({ activar: true, enfocar: true });
        });
        this.dom.cliente.addEventListener('keydown', evento => {
            if (evento.key === 'Enter') {
                evento.preventDefault();
                this.busquedaClientes.buscar({ enfocar: true });
            }
        });
        this.dom.clienteQuitar.addEventListener('click', () => {
            this.elegirCliente(null);
            this.dom.cliente.focus();
        });
        this.dom.confirmacion.addEventListener('submit', evento => {
            evento.preventDefault();
            this.confirmar();
        });
        this.dom.verDetalle.addEventListener('click', () => this.detalle());
        this.dom.registrarCobro.addEventListener('click', () => this.confirmar({ aceptarImporte: true }));
        this.dom.omitirCobro.addEventListener('click', () => this.confirmar({ omitirPago: true }));
        if (control.pendiente) {
            if (control.pendiente.resumen) {
                this.mostrarResultado({ resumen: control.pendiente.resumen, recuperada: true });
            } else {
                this.mostrarError('Hay una venta pendiente de verificar en esta pestaña.');
            }
        }
        this.actualizarResumen();
        this.cargarResponsables();
    }

    pausarBusquedas() {
        this.busquedaProductos.cancelar();
        this.busquedaClientes.cancelar();
    }

    async cargarResponsables() {
        const select = this.dom.responsable;
        const estado = this.dom.responsableEstado;
        try {
            const usuarios = await this.api.responsables();
            select.replaceChildren(elemento('option', { texto: 'Selecciona un responsable', value: '' }));
            for (const usuario of usuarios) select.append(elemento('option', { texto: usuario.nombre, value: usuario.id }));
            if (usuarios.length === 1) select.value = usuarios[0].id;
            if (!usuarios.length) {
                select.options[0].textContent = 'Sin responsables disponibles';
                estado.textContent = 'Primero registra un usuario de Caja en ';
                estado.append(elemento('a', { texto: 'Usuarios', href: this.dom.administracionUsuarios.href }), '.');
            }
        } catch (error) {
            select.replaceChildren(elemento('option', { texto: 'Responsables no disponibles', value: '' }));
            estado.textContent = error.message;
        } finally {
            this.actualizarResumen();
        }
    }

    elegirCliente(cliente) {
        this.control.cliente = cliente;
        this.busquedaClientes.cancelar();
        this.dom.cliente.value = '';
        this.dom.cliente.hidden = Boolean(cliente);
        this.dom.clienteElegido.hidden = !cliente;
        this.dom.clienteNombre.textContent = cliente?.nombre ?? '';
        if (cliente) this.dom.clienteQuitar.focus();
    }

    agregar(producto) {
        if (this.control.pendiente || this.procesando) return;
        try {
            const linea = this.carrito.agregar(producto);
            this.mostrarError();
            this.busquedaProductos.cancelar();
            this.dom.producto.value = '';
            this.dom.productoAgregado.textContent = `${producto.nombre} agregado · Cantidad en venta: ${linea.textoCantidad}`;
            this.carritoVista.mostrar(linea);
            this.actualizarResumen();
            this.dom.producto.focus();
        } catch (error) {
            this.mostrarError(error.message);
        }
    }

    actualizarResumen() {
        const { pendiente } = this.control;
        const bloquear = this.procesando || Boolean(pendiente);
        const invalida = this.carrito.invalido;
        const total = pendiente?.resumen ? formatearDinero(pendiente.resumen.total) :
            invalida ? '—' : formatearDinero(Number(this.carrito.total) / 100);
        this.dom.total.textContent = total;
        this.dom.totalCompacto.textContent = total;
        this.dom.saltoResumen.hidden = this.carrito.lineas.size === 0 || bloquear;
        this.dom.etiquetaTotal.textContent = pendiente?.resumen ? 'Total confirmado' : 'Total estimado';
        this.dom.opcionesVenta.disabled = bloquear;
        this.dom.camposProducto.disabled = bloquear;
        this.carritoVista.bloquear(bloquear);
        const confirmar = this.dom.confirmar;
        confirmar.disabled = this.procesando || (!pendiente &&
            (invalida || this.carrito.lineas.size === 0 || !this.dom.responsable.value));
        confirmar.textContent = this.procesando
            ? 'Procesando…' : pendiente ? 'Reintentar' : 'Confirmar venta';
        this.dom.registrarCobro.disabled = this.procesando;
        this.dom.omitirCobro.disabled = this.procesando;
    }

    async confirmar(opciones) {
        if (this.procesando) return;
        this.procesando = true;
        this.pausarBusquedas();
        this.dom.productoAgregado.textContent = '';
        this.mostrarError();
        this.actualizarResumen();
        try {
            const resultado = await this.control.confirmar({
                usuarioId: this.dom.responsable.value, formaPago: this.dom.metodo.value
            }, opciones);
            if (!this.control.pendiente) {
                this.carrito.lineas.clear();
                this.carritoVista.limpiar();
                this.elegirCliente(null);
            }
            this.mostrarResultado(resultado);
        } catch (error) {
            const campos = [...new Set(Object.values(error.campos ?? {}).filter(valor => typeof valor === 'string'))];
            this.mostrarError([error.message, ...campos].join(' '));
        } finally {
            this.procesando = false;
            this.actualizarResumen();
            if (this.ultimoResultado && !this.dom.resultado.hidden && this.dom.ventaError.hidden) {
                this.dom.resultadoTitulo.focus();
            }
        }
    }

    mostrarResultado(resultado) {
        const { resumen, pago, errorPago, revisarImporte, recuperada } = resultado;
        if (this.ultimoResultado?.resumen.id !== resumen.id) {
            this.consultaDetalle?.abort();
            this.consultaDetalle = null;
            this.dom.detalle.hidden = true;
            this.dom.detalle.replaceChildren();
            this.dom.verDetalle.setAttribute('aria-expanded', 'false');
        }
        this.ultimoResultado = resultado;
        this.dom.resultado.hidden = false;
        this.dom.resultadoResumen.textContent = 'Venta n.º ' + resumen.numeroInterno + ' · Total confirmado ' + formatearDinero(resumen.total);
        this.dom.accionesCobro.hidden = !revisarImporte;
        this.dom.registrarCobro.textContent = 'Registrar pago de ' + formatearDinero(resumen.total);
        const estado = this.dom.resultadoPago;
        estado.classList.toggle('error', Boolean(errorPago));
        if (pago) {
            estado.textContent = 'Pago registrado por ' + formatearDinero(pago.monto) + '.';
        } else if (revisarImporte) {
            estado.textContent = 'El total cambió al confirmar la venta. Revisa el importe antes de registrar el pago.';
        } else if (errorPago) {
            estado.textContent = 'No se pudo confirmar el pago. ' + errorPago.message + ' Usa Reintentar para verificarlo.';
        } else if (recuperada) {
            estado.textContent = 'Usa Reintentar para continuar el registro del pago pendiente.';
        } else {
            estado.textContent = resumen.total > 0 ? 'El pago quedó para después.' : 'Esta venta no requiere cobro.';
        }
    }

    mostrarError(mensaje = '') {
        const aviso = this.dom.ventaError;
        aviso.textContent = mensaje;
        aviso.hidden = !mensaje;
    }

    async detalle() {
        const contenedor = this.dom.detalle;
        contenedor.hidden = !contenedor.hidden;
        this.dom.verDetalle.setAttribute('aria-expanded', String(!contenedor.hidden));
        if (contenedor.hidden || this.consultaDetalle) return;
        const id = this.ultimoResultado.resumen.id;
        const consulta = new AbortController();
        this.consultaDetalle = consulta;
        contenedor.textContent = 'Consultando el detalle…';
        try {
            const detalle = await this.api.detalleVenta(id, consulta.signal);
            if (consulta.signal.aborted) return;
            contenedor.replaceChildren(...contenidoDetalleVenta(detalle));
        } catch (error) {
            if (consulta.signal.aborted) return;
            this.consultaDetalle = null;
            contenedor.textContent = error.message;
        }
    }
}
