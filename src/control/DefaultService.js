import DefaultError from '../entity/DefaultError.js';
import DefaultResponse from '../entity/DefaultResponse.js';

export default class DefaultService {
    constructor(fetchImpl = (...argumentos) => globalThis.fetch(...argumentos)) {
        this.fetch = fetchImpl;
    }

    async pagina(ruta, filtros, signal) {
        const { pagina = 0, tamano = 20 } = filtros;
        const { datos } = await this.solicitar(ruta, { filtros: { ...filtros, pagina, tamano }, signal });
        if (!Array.isArray(datos?.elementos) || !Number.isSafeInteger(datos.total) || datos.total < 0 ||
            datos.pagina !== pagina || datos.tamano !== tamano || datos.elementos.length > Math.min(tamano, datos.total)) {
            throw new DefaultError('No se pudo verificar el listado. Vuelve a consultar.');
        }
        return datos;
    }

    async solicitar(ruta, { metodo = 'GET', filtros = {}, datos, signal } = {}) {
        const consulta = new URLSearchParams(filtros).toString();
        const url = '/api/' + ruta + (consulta ? '?' + consulta : '');
        const headers = { Accept: 'application/json' };
        if (datos !== undefined) headers['Content-Type'] = 'application/json';
        // Mantiene el origen de la aplicación y permite integrar autenticación real posteriormente.
        const limite = new AbortController();
        const cancelar = () => limite.abort();
        if (signal?.aborted) cancelar();
        signal?.addEventListener('abort', cancelar, { once: true });
        const reloj = setTimeout(cancelar, 12000);
        try {
            signal?.throwIfAborted();
            const respuesta = await this.fetch(url, {
                method: metodo, headers, credentials: 'same-origin',
                body: datos === undefined ? undefined : JSON.stringify(datos),
                signal: limite.signal
            });
            const json = await respuesta.json().catch(() => null);
            signal?.throwIfAborted();
            if (!respuesta.ok) {
                if (respuesta.status >= 500) {
                    throw new DefaultError('La librería no pudo completar la solicitud. Inténtalo nuevamente.', {
                        estado: respuesta.status
                    });
                }
                const validaciones = [json?.classViolations, json?.parameterViolations,
                    json?.propertyViolations, json?.returnValueViolations].flatMap(lista => Array.isArray(lista) ? lista : []);
                const campos = json?.campos ?? Object.fromEntries(validaciones.map(({ path, message }) => [
                    path, message === 'must not be null' || message === 'must not be empty' ? 'Hay un dato obligatorio sin completar.' : message
                ]));
                const mensajes = {
                    401: 'Inicia sesión para continuar.',
                    403: 'Tu usuario no tiene permiso para realizar esta operación.'
                };
                const mensaje = mensajes[respuesta.status] ?? json?.mensaje ??
                    (validaciones.length ? 'Datos inválidos' : 'La librería no pudo completar la solicitud.');
                throw new DefaultError(mensaje, { estado: respuesta.status, campos });
            }
            if (!json || !Object.hasOwn(json, 'datos')) {
                throw new DefaultError('El servidor devolvió una respuesta que la caja no pudo verificar.');
            }
            return new DefaultResponse(json.datos, respuesta.status);
        } catch (error) {
            if (signal?.aborted) throw signal.reason;
            if (error instanceof DefaultError) throw error;
            throw new DefaultError('No se pudo confirmar la respuesta de la librería. Revisa la conexión.', { cause: error });
        } finally {
            clearTimeout(reloj);
            signal?.removeEventListener('abort', cancelar);
        }
    }
}
