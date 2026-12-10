import './estilos/tokens.css';
import './estilos/base.css';
import './estilos/caja.css';
import LibreriaService from './control/LibreriaService.js';
import CajaControl from './control/CajaControl.js';
import CajaVista from './boundary/CajaVista.js';
import VentasVista from './boundary/VentasVista.js';
import { porId } from './boundary/dom.js';

const api = new LibreriaService();
let ventas;
const secciones = new Map([['caja', 'Caja'], ['ventas', 'Ventas'], ['comprobantes', 'Comprobantes']]);

function mostrarSeccion(enfocar) {
    const ruta = location.hash.slice(1);
    const activa = secciones.has(ruta) ? ruta : 'caja';
    for (const seccion of secciones.keys()) {
        porId('panel-' + seccion).hidden = seccion !== activa;
        const enlace = document.querySelector(`.navegacion a[href="#${seccion}"]`);
        if (seccion === activa) enlace.setAttribute('aria-current', 'page');
        else enlace.removeAttribute('aria-current');
    }
    document.title = secciones.get(activa) + ' · Librería';
    if (enfocar) porId(activa + '-titulo').focus();
    if (activa === 'ventas' && !ventas) {
        ventas = new VentasVista(api);
        ventas.cargar();
    }
}

window.addEventListener('hashchange', () => mostrarSeccion(true));
document.querySelector('.saltar').addEventListener('click', evento => {
    evento.preventDefault();
    porId('contenido').focus();
});
mostrarSeccion(false);
try {
    new CajaVista(api, new CajaControl(api));
} catch {
    const aviso = porId('venta-error');
    aviso.textContent = 'La caja no pudo recuperar el estado de la pestaña. Verifica las ventas recientes antes de continuar.';
    aviso.hidden = false;
    porId('conexion').textContent = 'Caja no disponible';
}
