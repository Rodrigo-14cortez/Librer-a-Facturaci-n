import { porId, elemento } from './dom.js';
import Busqueda from './Busqueda.js';
import { contenidoDetalleVenta } from './detalleVenta.js';
import Carrito, { cantidadMilesimas, formatearDinero, formatearPrecioUnitario, importeLinea } from '../entity/Carrito.js';

export default class CajaVista {
    carrito = new Carrito();
    cliente = null;
    procesando = false;
    ultimoResultado = null;

    constructor(api, control) {
        this.api = api;
        this.control = control;
        this.busquedaProductos = new Busqueda({
            campo: porId('producto'), resultados: porId('productos'), estado: porId('producto-estado'),
            consultar: (texto, signal) => api.buscarProductos(texto, signal),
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
        porId('producto').addEventListener('input', () => { porId('producto-agregado').textContent = ''; });
        porId('responsable').addEventListener('change', () => this.actualizarResumen());
        this.busquedaClientes = new Busqueda({
            campo: porId('cliente'), resultados: porId('clientes'), estado: porId('cliente-estado'),
            consultar: (texto, signal) => api.buscarClientes(texto, signal),
            mostrar: cliente => [elemento('span', { texto: cliente.nombre })],
            seleccionar: cliente => this.elegirCliente(cliente),
            vacio: 'No encontramos clientes con ese nombre.'
        });

        porId('buscar-productos').addEventListener('submit', evento => {
            evento.preventDefault();
            this.busquedaProductos.buscar({ activar: true, enfocar: true });
        });
        porId('cliente').addEventListener('keydown', evento => {
            if (evento.key === 'Enter') {
                evento.preventDefault();
                this.busquedaClientes.buscar({ enfocar: true });
            }
        });
        porId('cliente-quitar').addEventListener('click', () => {
            this.elegirCliente(null);
            porId('cliente').focus();
        });
        porId('confirmacion').addEventListener('submit', evento => {
            evento.preventDefault();
            this.confirmar();
        });
        porId('ver-detalle').addEventListener('click', () => this.detalle());
        porId('registrar-cobro').addEventListener('click', () => this.confirmar({ aceptarImporte: true }));
        porId('omitir-cobro').addEventListener('click', () => this.confirmar({ omitirPago: true }));
        if (control.pendiente) {
            if (control.pendiente.resumen) {
                this.mostrarResultado({ resumen: control.pendiente.resumen, recuperada: true });
            } else {
                this.mostrarError('Hay una venta pendiente de verificar en esta pestaña.');
            }
        }
        this.renderizarCarrito();
        this.comprobarConexion();
        this.cargarResponsables();
    }

    async comprobarConexion() {
        try {
            const conectado = await this.api.conexion();
            porId('conexion').textContent = conectado ? 'Conectada a la librería' : 'Base de datos no disponible';
        } catch {
            porId('conexion').textContent = 'Sin conexión con la librería';
        }
    }

    async cargarResponsables() {
        const select = porId('responsable');
        const estado = porId('responsable-estado');
        try {
            const usuarios = await this.api.responsables();
            select.replaceChildren(elemento('option', { texto: 'Selecciona un responsable', value: '' }));
            for (const usuario of usuarios) select.append(elemento('option', { texto: usuario.nombre, value: usuario.id }));
            if (usuarios.length === 1) select.value = usuarios[0].id;
            if (!usuarios.length) {
                select.options[0].textContent = 'Sin responsables disponibles';
                estado.textContent = 'Primero registra un usuario de Caja en ';
                estado.append(elemento('a', { texto: 'Usuarios', href: 'http://localhost:9080/paginas/Usuarios.xhtml' }), '.');
            }
        } catch (error) {
            select.replaceChildren(elemento('option', { texto: 'Responsables no disponibles', value: '' }));
            estado.textContent = error.message;
        } finally {
            this.actualizarResumen();
        }
    }

    elegirCliente(cliente) {
        this.cliente = cliente;
        this.busquedaClientes.cancelar();
        porId('cliente').value = '';
        porId('cliente').hidden = Boolean(cliente);
        porId('cliente-elegido').hidden = !cliente;
        porId('cliente-nombre').textContent = cliente?.nombre ?? '';
        if (cliente) porId('cliente-quitar').focus();
    }

    agregar(producto) {
        if (this.control.pendiente || this.procesando) return;
        try {
            this.carrito.agregar(producto);
            this.mostrarError();
            this.busquedaProductos.cancelar();
            porId('producto').value = '';
            const cantidad = Number(this.carrito.lineas.get(producto.id).cantidad) / 1000;
            porId('producto-agregado').textContent = `${producto.nombre} agregado · Cantidad en venta: ${cantidad}`;
            this.renderizarCarrito();
            porId('producto').focus();
        } catch (error) {
            this.mostrarError(error.message);
        }
    }

    renderizarCarrito() {
        const lineas = porId('lineas');
        lineas.replaceChildren();
        for (const [id, linea] of this.carrito.lineas) {
            const fila = elemento('tr');
            const nombre = elemento('td', { texto: linea.producto.nombre });
            nombre.append(elemento('small', {
                texto: formatearPrecioUnitario(linea.producto.precioVenta) + ' por unidad', clase: 'precio-unitario'
            }));
            const cantidad = elemento('input', {
                type: 'text', inputmode: 'decimal', maxlength: 15,
                'aria-label': 'Cantidad de ' + linea.producto.nombre
            });
            cantidad.value = String(Number(linea.cantidad) / 1000);
            const importe = elemento('td', { clase: 'importe' });
            const quitar = elemento('button', {
                texto: 'Quitar', clase: 'enlace', type: 'button',
                'aria-label': 'Quitar ' + linea.producto.nombre
            });
            const actualizarImporte = () => {
                importe.textContent = linea.invalida
                    ? '—' : formatearDinero(Number(importeLinea(linea.producto, linea.cantidad)) / 100);
            };
            cantidad.addEventListener('input', () => {
                const valor = cantidadMilesimas(cantidad.value);
                linea.textoCantidad = cantidad.value;
                linea.invalida = valor === null;
                cantidad.setAttribute('aria-invalid', String(linea.invalida));
                if (valor !== null) linea.cantidad = valor;
                actualizarImporte();
                this.actualizarResumen();
            });
            if (linea.invalida) {
                cantidad.value = linea.textoCantidad;
                cantidad.setAttribute('aria-invalid', 'true');
            }
            quitar.addEventListener('click', () => {
                this.carrito.lineas.delete(id);
                porId('carrito-mensaje').textContent = linea.producto.nombre + ' retirado.';
                this.renderizarCarrito();
                porId('producto').focus();
            });
            actualizarImporte();
            const control = elemento('td');
            control.append(cantidad);
            const accion = elemento('td');
            accion.append(quitar);
            fila.append(nombre, control, importe, accion);
            lineas.append(fila);
        }
        const cuenta = this.carrito.lineas.size;
        porId('cantidad-articulos').textContent = cuenta + (cuenta === 1 ? ' producto' : ' productos');
        porId('carrito-vacio').hidden = cuenta > 0;
        porId('carrito-tabla').hidden = cuenta === 0;
        this.actualizarResumen();
    }

    actualizarResumen() {
        const pendiente = Boolean(this.control.pendiente);
        const bloquear = this.procesando || pendiente;
        const invalida = [...this.carrito.lineas.values()].some(linea => linea.invalida);
        const total = invalida ? '—' : formatearDinero(Number(this.carrito.total) / 100);
        porId('total').textContent = total;
        if (invalida) {
            this.mostrarError('Ingresa una cantidad mayor que cero, con hasta tres decimales.');
        } else if (!pendiente && !this.procesando && porId('venta-error').textContent.startsWith('Ingresa una cantidad')) {
            this.mostrarError();
        }
        porId('opciones-venta').disabled = bloquear;
        porId('producto').disabled = bloquear;
        for (const control of porId('contenido').querySelectorAll('#buscar-productos button, #productos button, #lineas input, #lineas button')) {
            control.disabled = bloquear;
        }
        const confirmar = porId('confirmar');
        confirmar.disabled = this.procesando || (!pendiente &&
            (invalida || this.carrito.lineas.size === 0 || !porId('responsable').value));
        confirmar.textContent = this.procesando
            ? 'Procesando…' : pendiente ? 'Reintentar' : 'Confirmar venta';
        porId('registrar-cobro').disabled = this.procesando;
        porId('omitir-cobro').disabled = this.procesando;
    }

    async confirmar(opciones) {
        if (this.procesando) return;
        const existe = Boolean(this.control.pendiente);
        const datos = existe ? null : {
            usuarioId: porId('responsable').value,
            clienteId: this.cliente?.id ?? null,
            metodo: porId('metodo').value === 'DESPUES' ? null : porId('metodo').value,
            lineas: this.carrito.solicitud(),
            estimado: this.carrito.total
        };
        this.procesando = true;
        this.busquedaProductos.cancelar();
        this.busquedaClientes.cancelar();
        porId('producto-agregado').textContent = '';
        this.mostrarError();
        this.actualizarResumen();
        try {
            const resultado = existe ? await this.control.procesar(opciones) : await this.control.iniciar(datos);
            if (!this.control.pendiente) {
                this.carrito.lineas.clear();
                this.elegirCliente(null);
            }
            this.mostrarResultado(resultado);
        } catch (error) {
            const campos = [...new Set(Object.values(error.campos ?? {}).filter(valor => typeof valor === 'string'))];
            this.mostrarError([error.message, ...campos].join(' '));
        } finally {
            this.procesando = false;
            this.renderizarCarrito();
            if (this.ultimoResultado && !porId('resultado').hidden && porId('venta-error').hidden) {
                porId('resultado-titulo').focus();
            }
        }
    }

    mostrarResultado(resultado) {
        const { resumen, pago, errorPago, revisarImporte, recuperada } = resultado;
        if (this.ultimoResultado?.resumen.id !== resumen.id) {
            porId('detalle').hidden = true;
            porId('detalle').replaceChildren();
            porId('ver-detalle').setAttribute('aria-expanded', 'false');
        }
        this.ultimoResultado = resultado;
        porId('resultado').hidden = false;
        porId('resultado-resumen').textContent = 'Venta n.º ' + resumen.numeroInterno + ' · Total confirmado ' + formatearDinero(resumen.total);
        porId('acciones-cobro').hidden = !revisarImporte;
        porId('registrar-cobro').textContent = 'Registrar pago de ' + formatearDinero(resumen.total);
        const estado = porId('resultado-pago');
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
        const aviso = porId('venta-error');
        aviso.textContent = mensaje;
        aviso.hidden = !mensaje;
    }

    async detalle() {
        const contenedor = porId('detalle');
        contenedor.hidden = !contenedor.hidden;
        porId('ver-detalle').setAttribute('aria-expanded', String(!contenedor.hidden));
        if (contenedor.hidden) return;
        const id = this.ultimoResultado.resumen.id;
        contenedor.textContent = 'Consultando el detalle…';
        try {
            const detalle = await this.api.detalleVenta(id);
            if (this.ultimoResultado?.resumen.id !== id) return;
            contenedor.replaceChildren(...contenidoDetalleVenta(detalle));
        } catch (error) {
            if (this.ultimoResultado?.resumen.id === id) contenedor.textContent = error.message;
        }
    }
}
