# Rediseño de las pantallas comerciales

El menú lateral conserva la identidad verde y agrupa el trabajo por operaciones, catálogo y gestión. Las diez pantallas comparten jerarquía de botones, campos, tablas paginadas, estados con texto, confirmaciones y navegación por teclado. Toda la interfaz sigue renderizándose con Facelets y PrimeFaces en el mismo WAR de Liberty.

## Cambios de interacción

| Pantalla | Cambio |
|---|---|
| Categorías | Diálogo enfocado en el nombre, descripción visible y activación o desactivación con confirmación. |
| Productos | Búsqueda por nombre prioritaria con 360 ms de espera, categoría a la vista, códigos en filtros adicionales y descripción en la tabla. Código de barras y código interno siguen siendo opcionales. |
| Clientes y proveedores | Contacto primero. Identificación y datos fiscales se agrupan en una sección desplegable. El correo inválido se señala junto al campo. |
| Inventario | Existencia disponible separada de los datos del producto, detalle con unidad y estado, y acceso visible a registrar movimientos. |
| Compras | Editor de artículos con revisión de cantidades y costos, subtotal y total. La recepción sigue siendo una acción sobre la compra registrada. |
| Ventas | El editor está visible al abrir la página. Permite agregar y editar líneas y confirmar con el total a la vista. La última venta confirmada ofrece acceso a su cobro. Al comenzar otra venta en la misma vista se conserva el responsable seleccionado. |
| Pagos | Selector por número y fecha de las ventas recientes, saldo, total y cobros previos. Desde Ventas se puede abrir directamente un cobro concreto, incluso de una venta anterior al listado reciente. |
| Usuarios | Roles legibles, estado y edición con el formulario compartido de catálogo. |
| Historial | Fechas en horario de El Salvador y movimientos con etiquetas legibles. |

Se eliminó el clic **Nueva venta** del flujo inicial. Después de confirmar, **Registrar pago** abre la venta ya seleccionada. Los filtros por nombre actualizan solo los resultados, mantienen el foco y también admiten Enter. El código de barras, el código interno y los demás filtros siguen disponibles en Productos.

## Estilos

Los archivos están en `src/main/webapp/resources/estilos/`.

- `tokens-v2.css` define color, tipografía de sistema, separación, radios, tamaños y sombras. Los umbrales de media queries figuran documentados junto a los tokens.
- `base.css`, `layout.css`, `components.css`, `forms-v2.css` y `tables.css` se comparten. Los estilos se acotan a las clases de la aplicación.
- `productos.css`, `inventario.css`, `operaciones.css`, `ventas.css` y `pagos.css` cargan desde sus páginas. Compras y Ventas reutilizan el editor Facelets; cada pantalla decide si se muestra en un diálogo o directamente en la página.
- `resources/scripts/interfaz-v2.js` coordina el estado AJAX, la búsqueda diferida y el centrado de los diálogos. El filtrado y la paginación siguen ejecutándose en el backend.
- Los nombres de los recursos de los diálogos incluyen su versión. Al actualizar estos recursos, cambia el sufijo y su referencia en la plantilla general para que el navegador solicite las nuevas URLs.

## Capturas

| Pantalla | Antes | Después | Tablet |
|---|---|---|---|
| Productos | [Antes](capturas/productos-antes.png) | [Después](capturas/productos-despues.png) | [Tablet](capturas/productos-tablet.png) |
| Ventas | [Antes](capturas/ventas-antes.png) | [Después](capturas/ventas-despues.png) | [Tablet](capturas/ventas-tablet.png) |

[Formulario de producto](capturas/producto-dialogo.png) · [Venta con artículos en la base aislada](capturas/venta-con-articulos.png)

## Accesibilidad y límites

Contraste medido de los pares principales: texto sobre fondo 14,2:1; texto secundario sobre superficie 5,97:1; botón primario 6,77:1; foco sobre superficie 5,54:1; borde de controles sobre superficie 3,28:1. Los estados de éxito, error y advertencia tienen etiquetas, con contraste de texto de al menos 6,6:1 en los pares verificados.

La prueba incluye teclado, pantallas de distintos anchos y zoom del 200 % en WebKit. La revisión cubre los controles y recorridos indicados. Siguen vigentes las políticas documentadas de descuentos, impuestos, anulaciones posteriores a confirmación y facturación DTE. El cobro se lleva a cabo después de confirmar la venta, mediante el flujo existente de Pagos.

## Peso de los recursos

El WAR pasó de 4 442 176 a 4 461 440 bytes, un aumento aproximado de 19 KiB. La interfaz pasó de una hoja administrativa a estilos organizados por alcance. En total, sus archivos propios de CSS y JavaScript suman 20 879 bytes sin comprimir. Cada pantalla recibe el núcleo compartido y solo los estilos específicos que utiliza. Las fuentes son del sistema y se reutilizan los iconos de PrimeFaces.

## Verificación

- `mvn clean verify` aprobó 42 pruebas unitarias. Failsafe aprobó 19 pruebas de integración en PostgreSQL aislado. Chrome verificó altas, cambios de estado, edición, validación junto al campo, paginación y cobro, además de un doble clic de confirmación de venta sin duplicación.
- Chromium recorrió las diez pantallas a 1 440, 768, 640 y 390 píxeles de ancho. Se comprobaron el enlace para saltar al contenido, el foco, la apertura del diálogo, el filtro diferido y su limpieza.
- WebKit nativo de macOS renderizó las diez páginas con zoom real al 100 % y 200 %, sin desbordamiento horizontal de página. La automatización remota de la aplicación Safari no estaba habilitada.
- Se corrigieron la posición de los iconos de selección, los cortes en las etiquetas de estado y los mensajes junto al campo correspondiente. El arranque limpio resolvió el redespliegue transitorio que se produjo al compilar y recargar Liberty simultáneamente.
- Las escrituras emplearon la instancia aislada. La base habitual recibió consultas y aprobó ocho pruebas de lectura; salud y salud JDBC devolvieron HTTP 200. Las capturas comparativas de las vistas vacías se tomaron con esa conexión.
