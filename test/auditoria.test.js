import assert from 'node:assert/strict';
import test from 'node:test';
import BusquedaControl from '../src/control/BusquedaControl.js';
import PaginacionControl from '../src/control/PaginacionControl.js';
import LibreriaService from '../src/control/LibreriaService.js';
import Carrito from '../src/entity/Carrito.js';

test('comparte búsquedas iguales y cancela la búsqueda anterior al cambiar el texto', async () => {
    const peticiones = [];
    const control = new BusquedaControl((texto, signal) => new Promise(resolve => peticiones.push({ texto, signal, resolve })));
    const anterior = control.buscar('cua', false);
    assert.equal(control.buscar('cua', false), anterior);
    const actual = control.buscar('cuaderno', false);
    await Promise.resolve();
    assert.equal(peticiones.length, 2);
    assert.equal(peticiones[0].signal.aborted, true);
    peticiones[1].resolve(['cuaderno']);
    peticiones[0].resolve(['anterior']);
    assert.deepEqual(await actual.resultado, ['cuaderno']);
    await anterior.resultado;
    assert.equal(control.buscar('cuaderno', false), actual);
});

test('la paginación descarta respuestas antiguas incluso cuando el transporte ignora el aborto', async () => {
    const pendientes = [];
    const cambios = [];
    const control = new PaginacionControl(criterio => new Promise(resolve => pendientes.push({ criterio, resolve })));
    control.filtros = { nombre: 'Cuaderno' };
    const anterior = control.cargar(1, estado => cambios.push(estado));
    control.filtros = { nombre: 'Pluma' };
    const reciente = control.cargar(0, estado => cambios.push(estado));
    const datos = { elementos: ['Pluma'], total: 1, tamano: 15, pagina: 0 };
    pendientes[1].resolve(datos);
    await reciente;
    pendientes[0].resolve({ elementos: ['Cuaderno'], total: 16, tamano: 15, pagina: 1 });
    await anterior;
    assert.equal(pendientes[0].criterio.signal.aborted, true);
    assert.equal(pendientes[1].criterio.nombre, 'Pluma');
    assert.deepEqual(cambios, [{ cargando: true }, { cargando: true }, { datos }]);
    assert.equal(control.pagina, 0);
});

test('recupera una página existente cuando el inventario se reduce entre consultas', async () => {
    const paginas = [];
    const cambios = [];
    const control = new PaginacionControl(({ pagina, tamano }) => {
        paginas.push(pagina);
        return { elementos: pagina === 0 ? ['Cuaderno'] : [], total: 1, tamano, pagina };
    });
    await control.cargar(2, estado => cambios.push(estado));
    assert.deepEqual(paginas, [2, 0]);
    assert.deepEqual(cambios.at(-1).datos.elementos, ['Cuaderno']);
});

test('las sugerencias de caja consultan por nombre y el inventario envía el filtro y la página', async () => {
    const solicitudes = [];
    const api = new LibreriaService(async ruta => {
        const url = new URL(ruta, 'http://localhost:5173');
        solicitudes.push(url);
        return Response.json({ datos: {
            elementos: [], total: 0, pagina: Number(url.searchParams.get('pagina')), tamano: Number(url.searchParams.get('tamano'))
        } });
    });
    await api.buscarProductos('Cuaderno', undefined, { soloNombre: true });
    await api.listarInventario({ nombre: 'Papel & lápiz', pagina: 2, tamano: 15 });
    assert.equal(solicitudes.length, 2);
    assert.equal(solicitudes[0].searchParams.get('nombre'), 'Cuaderno');
    assert.equal(solicitudes[0].searchParams.get('codigo_barras'), null);
    assert.equal(solicitudes[1].pathname, '/api/inventario');
    assert.deepEqual(Object.fromEntries(solicitudes[1].searchParams), { nombre: 'Papel & lápiz', pagina: '2', tamano: '15' });
});

test('protege los mensajes del servidor y rechaza listados con metadatos incoherentes', async () => {
    const api = new LibreriaService(async () => Response.json({ mensaje: 'SQLSTATE: interno', campos: { a: 'interno' } }, { status: 500 }));
    await assert.rejects(api.registrarVenta({}), error => error.estado === 500 && !/SQLSTATE|interno/.test(error.message) &&
        Object.keys(error.campos).length === 0);
    const incorrecta = new LibreriaService(async () => Response.json({ datos: { elementos: [], total: -1, pagina: 0, tamano: 15 } }));
    await assert.rejects(incorrecta.listarInventario({ pagina: 0, tamano: 15 }), /No se pudo verificar el listado/);
});

test('el carrito conserva el texto erróneo y la identidad de una fila al actualizarla', () => {
    const carrito = new Carrito();
    const producto = { id: 'p1', nombre: 'Cuaderno', precioVenta: 1.25 };
    const fila = carrito.agregar(producto);
    assert.equal(carrito.cambiarCantidad(producto.id, '0'), fila);
    assert.equal(carrito.invalido, true);
    assert.throws(() => carrito.agregar(producto), /Corrige primero/);
    assert.equal(fila.textoCantidad, '0');
    carrito.cambiarCantidad(producto.id, '2,5');
    assert.equal(carrito.agregar(producto), fila);
    assert.equal(carrito.total, 438n);
    assert.equal(carrito.invalido, false);
});
