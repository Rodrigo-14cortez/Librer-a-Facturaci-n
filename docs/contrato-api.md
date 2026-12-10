# Contrato REST de la caja

La implementación de referencia es el paquete `sv.edu.ues.libreria.rest` de `libreria_back`. Liberty sirve la API en `http://localhost:9080/api`. En desarrollo, la caja llama a `/api` desde `http://localhost:5173`. Vite reenvía la solicitud a `127.0.0.1:9080` y conserva las cabeceras de origen y host del navegador.

## Respuestas

Una respuesta exitosa usa `{"datos": ...}`. Los listados usan `{"datos":{"elementos":[],"total":0,"pagina":0,"tamano":20}}`. La primera página es 0 y el tamaño debe estar entre 1 y 100. Los precios e importes son números JSON decimales. Los identificadores son UUID y las marcas de tiempo usan ISO 8601. El serializador puede omitir propiedades opcionales nulas.

Los errores de aplicación usan `{"estado":409,"mensaje":"...","campos":{}}`. Liberty también devolvió HTTP 400 para un POST vacío con el formato nativo de Bean Validation, que contiene `parameterViolations` con `path` y `message`. El cliente admite ambos formatos. Una lectura de salud JDBC responde HTTP 200 con `{"datos":{"estado":"UP"}}` o HTTP 503 con `DOWN`.

## Operaciones que usa la caja

| Método y ruta bajo /api | Parámetros y datos reales |
| --- | --- |
| GET `/health/db` | Estado de la conexión JDBC. |
| GET `/productos` | Filtros `nombre`, `sku`, `codigo_barras`, `categoria_id`, `activo`, `pagina`, `tamano`. Devuelve `id`, `categoriaId`, `sku`, `codigoBarras`, `nombre`, `descripcion`, `unidadMedida`, `precioVenta`, `precioCostoReferencia`, `controlaExistencias`, `activo`, `creadoEn` y `actualizadoEn`. La caja combina tres consultas para nombre parcial, SKU exacto y código de barras exacto. |
| GET `/clientes` | Filtros `nombre`, `activo`, `pagina`, `tamano`. Devuelve `id`, `nombre`, `correo`, `telefono` y `activo`. La caja muestra el nombre. |
| GET `/usuarios` | Filtros `nombre`, `activo`, `pagina`, `tamano`. Devuelve `id`, `nombre`, `correo`, `rol` y `activo`. El responsable local se selecciona entre usuarios reales activos de Caja o Administración. |
| POST `/ventas` | Recibe `clave`, `usuarioId`, `clienteId` opcional, `confirmar`, `observaciones` opcional y `lineas`. Cada línea tiene `productoId` y `cantidad`. Devuelve HTTP 201, cabecera `Location` y un resumen en `datos`. |
| GET `/ventas/{id}` | Devuelve `resumen`, `contactoId`, `contacto`, `referencia`, `observaciones` y `lineas`. Cada línea devuelta contiene `productoId`, `producto`, `cantidad`, `precio` e `importe`. |
| POST `/ventas/{id}/pagos` | Recibe `clave`, `metodo`, `monto` y `referencia` opcional. Devuelve HTTP 201 con `id`, `ventaId`, `metodo`, `monto`, `referencia` y `fecha`. |
| GET `/ventas/{id}/pagos` | Devuelve `total`, `pagado`, `saldo`, `estadoVenta` y `pagos` paginados. El historial usa los importes agregados de esta respuesta. |
| GET `/inventario` | El listado envía `nombre`, `pagina` y `tamano`. La vista `comercial.v_existencias` identifica producto, nombre, SKU, control de stock y existencia. La interfaz muestra nombre y existencia, con acceso al historial administrativo del producto. |

El resumen de venta tiene `id`, `numeroInterno`, `fecha`, `estado` y `total`. La caja envía `confirmar: true`. `VentaService` toma el precio actual del catálogo y confirma la venta dentro de la transacción, incluido el descuento de existencias cuando corresponde. Admite una línea por producto, hasta 100 líneas y cantidades positivas de hasta tres decimales. También existe `PATCH /ventas/{id}/confirmar` para un borrador y `PATCH /ventas/{id}/anular` para su anulación. La caja emplea el alta con confirmación inmediata.

La `clave` de la venta es su UUID. Al reintentar, la caja consulta esa clave y verifica el estado `CONFIRMADA`. Si la consulta previa devuelve 404 o un error del servidor, la caja vuelve a enviar el alta con el mismo UUID. Si el alta devuelve un conflicto, vuelve a consultar el registro para verificar el resultado. Cada pago tiene su propia clave y el backend devuelve el pago previo si se repite con los mismos datos. Solo se admiten pagos de ventas confirmadas, por un importe de al menos 0,01 que no exceda el saldo. Los métodos publicados son `EFECTIVO`, `TARJETA`, `TRANSFERENCIA` y `OTRO`.

## Otras rutas auditadas

- `GET /health` indica el estado de la aplicación.
- Categorías, productos, clientes, proveedores y usuarios publican `GET` de catálogo y detalle, `POST` de alta, `PUT /{id}` y `PATCH /{id}/estado`. El filtro GET de Categorías se llama `activa`. Los demás catálogos de esta lista usan `activo`. El cuerpo del PATCH de estado contiene `activo`.
- `GET /productos/{id}/existencia` devuelve `productoId`, `controlaExistencias` y `existencia`.
- `GET /inventario` filtra por `nombre` o `categoria_id` y pagina la vista de existencias. `GET /inventario/movimientos` filtra por `producto_id` y pagina el historial. `POST /inventario/movimientos` registra entradas, salidas o ajustes. La caja delega los movimientos de venta a `VentaService`.
- `GET /ventas` admite `cliente_id`, `estado`, `desde`, `hasta` y paginación. El historial consulta `estado`, `pagina` y `tamano`. Los filtros de fecha ISO 8601 con zona horaria se verificaron en el Liberty aislado. En el servidor habitual, el registro de Liberty identificó un fallo de acceso al archivo del controlador JDBC al cargar la clase que usa el filtro de fecha. La interfaz mantiene el filtro por estado.
- Compras publica `GET /compras`, `GET /compras/{id}`, `POST /compras`, `PATCH /compras/{id}/recibir` y `PATCH /compras/{id}/anular`.

## Seguridad y verificación

Los endpoints protegidos requieren HTTP directo por loopback cuando `LIBRERIA_CONSULTA_LOCAL` ya está activo. Las escrituras de navegador se limitan a solicitudes del mismo origen según la configuración existente. `CORS_ORIGIN` autoriza `http://localhost:5173`, pero configurar CORS por sí solo no concede escrituras directas entre puertos. El proxy de Vite usa ese origen y mantiene las comprobaciones de Liberty.

Fuera del desarrollo local, el filtro exige HTTPS, autenticación HTTP Basic y los roles correspondientes. Para una interfaz autenticada se necesita acordar el mecanismo de sesión o el uso autorizado de Basic, servirla bajo HTTPS y verificar los permisos con cuentas reales. `DefaultService` centraliza las solicitudes y trata los rechazos 401 y 403. La caja local utiliza el responsable como dato de la operación.

Se comprobó el acceso JDBC real por el proxy. Un POST vacío a ventas fue rechazado antes de persistir por falta de `clave` y `lineas`.
