# Reglas comerciales

| Módulo | Reglas aplicadas |
|---|---|
| Categorías | Nombre obligatorio, único según PostgreSQL. Los cambios de estado conservan los productos relacionados. |
| Productos | Nombre y unidad obligatorios. Precio no negativo y hasta cuatro decimales. Categoría, SKU y código de barras opcionales. SKU y barras son únicos cuando se informan. El cambio de control de inventario exige existencia cero. |
| Clientes | El nombre o razón social es obligatorio. El correo se valida si se informa. La unicidad corresponde a la pareja de tipo y número de identificación cuando ambos se informan. |
| Proveedores | El nombre es obligatorio. El NIT y NRC son opcionales. El esquema admite el mismo NIT en más de un proveedor. |
| Inventario | La existencia se obtiene de `comercial.v_existencias`. Una salida no puede dejar saldo negativo. Entradas, salidas y ajustes manuales se registran como `AJUSTE` con signo y motivo obligatorio. El stock de artículos que no se controlan queda fuera de los movimientos nuevos. |
| Compras | Se guardan como `BORRADOR`. Recibir genera entradas y cambia a `RECIBIDA` en la misma transacción. Se puede anular un borrador. Se requiere un usuario responsable. El proveedor es opcional; si se elige, debe estar activo al registrar. |
| Ventas | Admiten consumidor sin individualizar y requieren un usuario responsable. Se guarda el nombre y el precio de catálogo de cada artículo al registrar. Se puede confirmar al guardar o después. Una venta confirmada queda fija. Cambiar el catálogo conserva el detalle histórico. La venta comercial se registra sin descuentos ni cálculos tributarios. |
| Pagos | Solo para ventas confirmadas. Se admiten pagos parciales o combinados con los métodos del SQL. Cada pago es positivo y el saldo nunca se sobrepasa. La referencia es opcional. |
| Usuarios | Con autenticación activa, ADMIN administra cuentas y CAJA opera ventas y pagos. En desarrollo local, la selección de un CAJA conserva la relación de compra y venta sin iniciar sesión. Para desactivar la propia cuenta de un administrador o modificar su rol interviene otro administrador. La contraseña usa bcrypt con el mínimo de 12 caracteres y el máximo de 72 bytes del servicio existente. |

Importes en `BigDecimal`. El total es la suma de los importes de línea a dos decimales, con el mismo redondeo que la expresión del esquema para importes positivos. El formulario muestra un total estimado y el servicio calcula el importe final. Los filtros por día en las pantallas de compras y ventas toman la fecha de El Salvador. El filtro REST acepta fechas ISO 8601 con offset y el extremo `hasta` es exclusivo.

Las compras y ventas reutilizan el UUID de la solicitud como identificador de la operación. Una repetición de la creación puede recibir 409 y conserva la operación original. Las confirmaciones repetidas conservan el resultado previo. Cada detalle puede producir un solo movimiento gracias a `origen_clave`. Regenerar deliberadamente una clave representa una operación nueva. Los pagos y ajustes devuelven el registro anterior si coincide la clave y el contenido.

Las once entidades comerciales conservan sus claves foráneas. Las copias de nombre y precio en `venta_detalle` son datos históricos del acto comercial. `pago` tiene cardinalidad N:1 con venta. Proveedor y cliente tienen atributos de contacto atómicos. Un segundo teléfono o correo quedaría pendiente de una decisión de normalización y no se agrega en esta fase.

Consulta [reglas pendientes](modulos-pendientes.md).

## Claves y normalización

`usuario.correo` y `categoria.nombre` son claves candidatas por su restricción UNIQUE y nulabilidad. SKU y barras identifican un producto cuando existen. Tipo y número identifican a un cliente cuando ambos están informados. `numero_interno` identifica una cabecera de compra o venta. `origen_clave` identifica un movimiento. Cada registro comercial conserva además su UUID.

Los campos del catálogo son atómicos y cada línea de un documento ocupa una fila propia, de acuerdo con primera forma normal. Los atributos de los contactos y documentos dependen de su identificador completo. Los detalles siguen referenciando producto y cabecera, y las descripciones históricas de venta dependen de la línea original. El catálogo conserva el precio vigente. Los totales almacenados y generados se tratan como valores derivados bajo control transaccional para preservar coherencia con las líneas. No se detectó una modificación de esquema necesaria para las operaciones implementadas.
