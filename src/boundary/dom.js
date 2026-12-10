export const porId = id => document.getElementById(id);

export function referencias(...ids) {
    return Object.fromEntries(ids.map(id => [id.replace(/-([a-z])/g, (_, letra) => letra.toUpperCase()), porId(id)]));
}

export function elemento(etiqueta, { texto, clase, ...atributos } = {}) {
    const nodo = document.createElement(etiqueta);
    if (texto !== undefined) nodo.textContent = texto;
    if (clase) nodo.className = clase;
    for (const [nombre, valor] of Object.entries(atributos)) nodo.setAttribute(nombre, valor);
    return nodo;
}
