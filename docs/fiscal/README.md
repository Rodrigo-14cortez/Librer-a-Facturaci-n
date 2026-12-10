# Fuentes oficiales para el futuro módulo fiscal

El portal de Facturación Electrónica de El Salvador publica las cuatro referencias siguientes. Se conserva cada archivo en su formato original. [Información técnica y funcional del Ministerio de Hacienda](https://factura.gob.sv/informacion-tecnica-y-funcional/).

| Publicación | Fecha en el portal | Copia local |
| --- | --- | --- |
| [Normativa de Cumplimiento de los Documentos Tributarios Electrónicos, versión 2.0](https://factura.gob.sv/download/6-normativa-de-cumplimiento-de-los-documentos-tributarios-electronicos-contiene-los-lineamientos-generales-para-la-implementacion-de-facturacion-electronica/) | 25 de mayo de 2026 | [PDF](fuentes/normativa-dte.pdf) |
| [Manual Funcional del Sistema de Transmisión, versión 2.0](https://factura.gob.sv/download/3-manual-funcional-del-sistema-de-transmision-amplia-la-aplicacion-de-las-estructuras-de-los-dte-y-los-eventos-asi-como-contiene-las-pruebas-minimas-requeridas/) | 25 de mayo de 2026 | [PDF](fuentes/manual-funcional.pdf) |
| [Manual Tecnológico para la Integración del Sistema de Transmisión, versión 2.0](https://factura.gob.sv/download/1-normativa-de-cumplimiento-de-los-dte-desarrolla-las-disposiciones-de-los-dte-contenidas-en-el-codigo-tributario-que-son-de-estricto-cumplimiento/) | 25 de mayo de 2026 | [PDF](fuentes/manual-tecnologico.pdf) |
| [JSON Schemas y eventos](https://factura.gob.sv/download/3-json-schemas-anexo-al-manual-tecnico-para-la-integracion-tecnologica-del-sistema-de-transmision-contiene-los-json-schemas-por-cada-tipo-de-dte-y-cada-tipo-de-evento-para-su-desarrollo-informatic/) | 11 de agosto de 2026 | [ZIP](fuentes/json-schemas-2026-08-11.zip) |

Se verificaron las portadas de los tres PDF y la integridad del ZIP. El ZIP agrupa archivos por versión de cada esquema. La fecha del paquete se debe distinguir de la versión de cada tipo de DTE o evento.

## Alcance futuro

1. Identificar qué tipos de DTE necesita la librería y contrastar la normativa vigente, el manual funcional y los catálogos oficiales.
2. Derivar los datos comerciales del detalle confirmado de la venta. Mantener la validación del esquema, firma, transmisión y custodia de credenciales en el backend.
3. Registrar los estados y resultados fiscales por separado de la operación comercial. Validar los escenarios de pruebas, contingencia e invalidación que correspondan con material oficial vigente antes de integrar el servicio.

Este sprint muestra el resultado de una venta comercial. Las fuentes se incluyen como documentación, fuera del directorio de recursos de la aplicación.

## SHA-256 de las copias

```text
89b275140f8090d9641925ad3c66951e91318d357cda6d42a7451529ab840abf  normativa-dte.pdf
48db018059138c9ed1bae70a736740f46eb0698e986fd768a4b20ea0cfbd9910  manual-funcional.pdf
fb98db437c6867db00149ce52ce0147a9e1c7a8f80ecd05325cf2ebc7cf7cbbb  manual-tecnologico.pdf
8587a7d679b22f875d1fb37be7a218c6b9ca499caa80a646e6894a4d6116ab64  json-schemas-2026-08-11.zip
```
