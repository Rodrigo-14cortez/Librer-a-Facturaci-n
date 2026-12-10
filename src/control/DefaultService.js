import DefaultError from '../entity/DefaultError.js';
import DefaultResponse from '../entity/DefaultResponse.js';

export default class DefaultService {
    constructor(fetchImpl = (...argumentos) => globalThis.fetch(...argumentos)) {
        this.fetch = fetchImpl;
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
            const respuesta = await this.fetch(url, {
                method: metodo, headers, credentials: 'same-origin',
                body: datos === undefined ? undefined : JSON.stringify(datos),
                signal: limite.signal
            });
            const json = await respuesta.json().catch(() => null);
            if (!respuesta.ok) {
                const validaciones = [json?.classViolations, json?.parameterViolations,
                    json?.propertyViolations, json?.returnValueViolations].flatMap(lista => Array.isArray(lista) ? lista : []);
                const campos = json?.campos ?? Object.fromEntries(validaciones.map(({ path, message }) => [
                    path, message === 'must not be null' || message === 'must not be empty' ? 'Hay un dato obligatorio sin completar.' : message
                ]));
                const mensaje = respuesta.status === 401
                    ? 'El servidor requiere autenticación. Inicia sesión mediante el mecanismo autorizado.'
                    : json?.mensaje || (validaciones.length ? 'Datos inválidos' : 'El servidor no pudo completar la solicitud.');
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
