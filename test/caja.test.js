import assert from 'node:assert/strict';
import test from 'node:test';
import CajaControl from '../src/control/CajaControl.js';
import LibreriaService from '../src/control/LibreriaService.js';
import DefaultError from '../src/entity/DefaultError.js';
import Carrito, { cantidadMilesimas, importeLinea } from '../src/entity/Carrito.js';

const datos = {
    usuarioId: 'responsable',
    clienteId: null,
    metodo: 'EFECTIVO',
    lineas: [{ productoId: 'producto', cantidad: 2 }],
    estimado: 250n
};

function almacen() {
    const mapa = new Map();
    return {
        getItem: key => mapa.get(key),
        setItem: (key, valor) => mapa.set(key, valor),
        removeItem: key => mapa.delete(key)
    };
}
function secuencia() {
    let clave = 0;
    return () => 'clave-' + ++clave;
}
const venta = (id, total = 2.5) => ({ id, estado: 'CONFIRMADA', total, numeroInterno: 7 });
const pago = (ventaId, datos) => ({ id: datos.clave, ventaId, metodo: datos.metodo, monto: datos.monto });

test('carrito agrupa escaneos y usa tres decimales y redondeo por línea', () => {
    const carrito = new Carrito();
    const producto = { id: 'lapiz', precioVenta: 1.235 };
    carrito.agregar(producto);
    carrito.agregar(producto);
    assert.deepEqual(carrito.solicitud(), [{ productoId: 'lapiz', cantidad: 2 }]);
    assert.equal(carrito.total, 247n);
    assert.equal(importeLinea(producto, cantidadMilesimas('0,5')), 62n);
    for (const invalida of ['0', '2.0001', '-1', '1e2', '', '100000000000']) {
        assert.equal(cantidadMilesimas(invalida), null);
    }
});

test('doble envío comparte la venta y registra el cobro con el total autorizado', async () => {
    const solicitudes = [];
    const api = {
        async registrarVenta(solicitud) { solicitudes.push(solicitud); return venta(solicitud.clave); },
        async registrarPago(id, solicitud) { solicitudes.push(solicitud); return pago(id, solicitud); }
    };
    const caja = new CajaControl(api, almacen(), secuencia());
    const promesa = caja.iniciar(datos);
    assert.equal(promesa, caja.iniciar(datos));
    const resultado = await promesa;
    assert.equal(solicitudes.length, 2);
    assert.deepEqual(solicitudes[0], {
        clave: 'clave-1', usuarioId: 'responsable', clienteId: null, confirmar: true,
        lineas: [{ productoId: 'producto', cantidad: 2 }]
    });
    assert.equal(resultado.pago.monto, 2.5);
    assert.equal(caja.pendiente, null);
});

test('una venta con respuesta perdida se recupera mediante GET por su clave', async () => {
    const api = {
        async registrarVenta() { throw new DefaultError('Conexión interrumpida'); },
        async detalleVenta(id) { return { resumen: venta(id) }; }
    };
    const caja = new CajaControl(api, almacen(), secuencia());
    const resultado = await caja.iniciar({ ...datos, metodo: null });
    assert.equal(resultado.resumen.id, 'clave-1');
});

test('un rechazo de stock libera el carrito al confirmar que no existe una venta', async () => {
    const api = {
        async registrarVenta() { throw new DefaultError('Existencia insuficiente', { estado: 409 }); },
        async detalleVenta() { throw new DefaultError('Operación no encontrada', { estado: 404 }); }
    };
    const caja = new CajaControl(api, almacen(), secuencia());
    await assert.rejects(caja.iniciar(datos), /Existencia insuficiente/);
    assert.equal(caja.pendiente, null);
});

test('la clave de una venta incierta se conserva al recargar', async () => {
    const memoria = almacen();
    const solicitudes = [];
    const api = {
        async registrarVenta(solicitud) {
            solicitudes.push(solicitud);
            if (solicitudes.length === 1) throw new DefaultError('Tiempo agotado');
            return venta(solicitud.clave);
        },
        async detalleVenta() { throw new DefaultError('Operación no encontrada', { estado: 404 }); }
    };
    await assert.rejects(new CajaControl(api, memoria, secuencia()).iniciar({ ...datos, metodo: null }), /Reintentar/);
    const caja = new CajaControl(api, memoria, () => 'otra-clave');
    await caja.procesar();
    assert.deepEqual(solicitudes.map(s => s.clave), ['clave-1', 'clave-1']);
});

test('si el precio cambió, el cobro espera aprobación del importe autorizado', async () => {
    const envios = [];
    const api = {
        async registrarVenta(solicitud) { return venta(solicitud.clave, 3.25); },
        async registrarPago(id, solicitud) { envios.push(solicitud); return pago(id, solicitud); }
    };
    const caja = new CajaControl(api, almacen(), secuencia());
    assert.equal((await caja.iniciar(datos)).revisarImporte, true);
    assert.equal(envios.length, 0);
    const resultado = await caja.procesar({ aceptarImporte: true });
    assert.equal(resultado.pago.monto, 3.25);
    assert.equal(envios.length, 1);
});

test('un error de pago no crea otra venta y el reintento mantiene su clave', async () => {
    let altas = 0;
    const claves = [];
    const memoria = almacen();
    const api = {
        async registrarVenta(solicitud) { altas++; return venta(solicitud.clave); },
        async registrarPago(id, solicitud) {
            claves.push(solicitud.clave);
            if (claves.length === 1) throw new DefaultError('No hay respuesta');
            return pago(id, solicitud);
        }
    };
    assert.match((await new CajaControl(api, memoria, secuencia()).iniciar(datos)).errorPago.message, /No hay respuesta/);
    const resultado = await new CajaControl(api, memoria, () => 'otra-clave').procesar();
    assert.equal(altas, 1);
    assert.deepEqual(claves, ['clave-2', 'clave-2']);
    assert.equal(resultado.pago.ventaId, 'clave-1');
});

test('reintenta el alta con el mismo UUID si Liberty falla al consultar la operación incierta', async () => {
    const claves = [];
    const api = {
        async registrarVenta(solicitud) {
            claves.push(solicitud.clave);
            if (claves.length === 1) throw new DefaultError('Tiempo agotado');
            return venta(solicitud.clave);
        },
        async detalleVenta() { throw new DefaultError('Servicio no disponible', { estado: 500 }); }
    };
    const caja = new CajaControl(api, almacen(), secuencia());
    await assert.rejects(caja.iniciar({ ...datos, metodo: null }), /todavía no se pudo verificar/);
    assert.equal((await caja.procesar()).resumen.id, 'clave-1');
    assert.deepEqual(claves, ['clave-1', 'clave-1']);
});

test('búsqueda combina filtros reales y elimina duplicados', async () => {
    const consultas = [];
    const api = new LibreriaService(async url => {
        const destino = new URL(url, 'http://localhost:5173');
        consultas.push(destino);
        const id = destino.searchParams.has('nombre') ? 'producto-2' : 'producto-1';
        return Response.json({ datos: { elementos: [{ id }], total: 1, pagina: 0, tamano: 12 } });
    });
    assert.deepEqual((await api.buscarProductos('123')).map(p => p.id), ['producto-1', 'producto-2']);
    assert.deepEqual(consultas.map(url => url.searchParams.get('codigo_barras') ?? url.searchParams.get('sku')
        ?? url.searchParams.get('nombre')), ['123', '123', '123']);
    assert(consultas.every(url => url.pathname === '/api/productos' && url.searchParams.get('activo') === 'true'));
});

test('el transporte conserva errores del backend y exige el sobre de datos', async () => {
    const api = new LibreriaService(async () => Response.json({
        estado: 400, mensaje: 'Datos inválidos', campos: { cantidad: 'Debe ser mayor que cero' }
    }, { status: 400 }));
    await assert.rejects(api.registrarVenta({}), error => error.estado === 400 && error.campos.cantidad.includes('cero'));
    const incorrecta = new LibreriaService(async () => Response.json({ estado: 'UP' }));
    await assert.rejects(incorrecta.conexion(), /no pudo verificar/);
});

test('el transporte reconoce la validación nativa de Liberty', async () => {
    const api = new LibreriaService(async () => Response.json({
        parameterViolations: [{ path: 'registrar.arg0.clave', message: 'must not be null', value: 'omitido' }]
    }, { status: 400 }));
    await assert.rejects(api.registrarVenta({}), error =>
        error.message === 'Datos inválidos' && error.campos['registrar.arg0.clave'] === 'Hay un dato obligatorio sin completar.');
});
