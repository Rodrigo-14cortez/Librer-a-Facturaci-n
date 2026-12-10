import './estilos/tokens.css';
import './estilos/base.css';
import './estilos/layout.css';
import './estilos/componentes.css';
import './estilos/tablas.css';
import './estilos/caja.css';
import './estilos/responsive.css';
import LibreriaService from './control/LibreriaService.js';
import CajaControl from './control/CajaControl.js';
import CajaVista from './boundary/CajaVista.js';
import VentasVista from './boundary/VentasVista.js';
import InventarioVista from './boundary/InventarioVista.js';
import { porId } from './boundary/dom.js';

const api = new LibreriaService();
let caja;
let activa;
const iniciadas = new Set();
const secciones = new Map([...document.querySelectorAll('.navegacion a')].map(enlace => {
    const ruta = enlace.hash.slice(1);
    return [ruta, { enlace, panel: porId('panel-' + ruta), titulo: porId(ruta + '-titulo') }];
}));

const origenAdministrativo = import.meta.env.VITE_ADMIN_ORIGIN ||
    (import.meta.env.DEV ? 'http://localhost:9080' : location.origin);
for (const enlace of document.querySelectorAll('[data-administracion]')) {
    enlace.href = new URL(enlace.getAttribute('href'), origenAdministrativo);
}

function mostrarSeccion(enfocar) {
    const ruta = location.hash.slice(1);
    const siguiente = secciones.has(ruta) ? ruta : 'caja';
    if (activa === siguiente) return;
    if (activa === 'caja') caja?.pausarBusquedas();
    activa = siguiente;
    for (const [seccion, { enlace, panel }] of secciones) {
        panel.hidden = seccion !== activa;
        if (seccion === activa) enlace.setAttribute('aria-current', 'page');
        else enlace.removeAttribute('aria-current');
    }
    const { titulo } = secciones.get(activa);
    document.title = titulo.textContent + ' · Librería';
    if (enfocar) titulo.focus();
    if (iniciadas.has(activa)) return;
    iniciadas.add(activa);
    if (activa === 'caja') iniciarCaja();
    if (activa === 'ventas') new VentasVista(api).cargar();
    if (activa === 'inventario') new InventarioVista(api).cargar();
}

window.addEventListener('hashchange', () => mostrarSeccion(true));
document.querySelector('.saltar').addEventListener('click', evento => {
    evento.preventDefault();
    porId('contenido').focus();
});
mostrarSeccion(false);
const conexion = porId('conexion');
api.conexion().then(conectada => {
    conexion.textContent = conectada ? 'Conectada a la librería' : 'Base de datos no disponible';
}).catch(() => {
    conexion.textContent = 'Sin conexión con la librería';
});

function iniciarCaja() {
    try {
        caja = new CajaVista(api, new CajaControl(api));
    } catch {
        const aviso = porId('venta-error');
        aviso.textContent = 'La caja no pudo recuperar el estado de la pestaña. Verifica las ventas recientes antes de continuar.';
        aviso.hidden = false;
    }
}
