export default class DefaultError extends Error {
    constructor(mensaje, { estado = 0, campos = {}, cause } = {}) {
        super(mensaje, { cause });
        this.name = 'DefaultError';
        this.estado = estado;
        this.campos = campos;
    }
}
