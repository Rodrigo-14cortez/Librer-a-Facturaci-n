# Librería · Caja

Frontend independiente de caja y consulta de ventas en HTML, CSS y módulos JavaScript con Vite. Usa el API del backend existente. La estructura Boundary–Control–Entity sigue la separación entre interfaz, transporte y datos de [GalenoSVFE](https://github.com/Fernando-rtx/GalenoSVFE).

## Ejecutar en desarrollo

Con Open Liberty disponible en `http://localhost:9080` y Node 22.12 o posterior, ejecuta en esta carpeta:

```sh
npm ci
npm run dev
```

Abre [la caja en localhost:5173](http://localhost:5173/). Vite escucha localmente y reenvía `/api` al puerto 9080. Usa el nombre `localhost` para que coincida con el origen configurado en Liberty.

El backend local exige un responsable activo para confirmar una venta. Si aún no existe un usuario de Caja, la interfaz ofrece un enlace a Usuarios del backend. Los artículos, precios y clientes provienen de sus datos reales.

## Operación

1. Busca por nombre, código interno o código de barras. Enter agrega una coincidencia de código exacta. Usa **Agregar**, las flechas o Tab para elegir otros resultados.
2. Ajusta la cantidad, selecciona la forma de pago y agrega un cliente si corresponde.
3. Confirma. La API fija el total y actualiza las existencias en su transacción. Si el total cambió, la caja pide revisar el nuevo importe antes de registrar el pago.
4. Consulta el detalle de la venta confirmada. El registro comercial de un pago describe el método empleado. El procesamiento de tarjetas o transferencias queda a cargo del medio de cobro correspondiente.

Cuando una solicitud queda incierta, la caja conserva los identificadores de la operación en la sesión de la pestaña. Usa **Reintentar** en esa pestaña para recuperar el resultado. Si se cerró, consulta **Ventas** antes de repetir la operación.

En **Ventas** puedes filtrar por estado, recorrer páginas y consultar los artículos y el saldo registrado. En **Inventario**, busca por nombre y consulta las existencias por páginas. **Gestión** abre los formularios administrativos de Liberty. **Comprobantes** indica los datos necesarios para avanzar con la facturación electrónica.

## Estructura y comprobación

- `src/boundary` renderiza la caja, los buscadores, ventas e inventario.
- `src/control` contiene el transporte Fetch, las rutas REST y la coordinación de búsquedas, paginación, ventas y pagos.
- `src/entity` contiene el carrito y los objetos de respuesta y error.
- `src/estilos` organiza los tokens, controles, distribución, tablas, caja y puntos de quiebre.
- `npm test` ejecuta pruebas con dobles de la API. `npm run build` genera los recursos estáticos en `dist/`.

La [auditoría de Programación para Internet](docs/auditoria-pena-libreria.md) detalla la verificación de código, navegación y tamaños de pantalla, así como el alcance de las consultas reales.

Vite abre Gestión en `http://localhost:9080` durante el desarrollo. En una compilación, Gestión usa el origen de la aplicación o el valor público de `VITE_ADMIN_ORIGIN`. Configura este valor al compilar cuando las páginas administrativas se sirvan desde otro origen.

El resultado del sprint es comercial. La impresión, el inicio de sesión del frontend y la emisión DTE quedan para etapas posteriores. El despliegue de `dist/` deberá definir el origen HTTPS, el acceso a `/api` y la autenticación real. Consulta el [contrato REST](docs/contrato-api.md) y las [fuentes de Hacienda](docs/fiscal/README.md).
