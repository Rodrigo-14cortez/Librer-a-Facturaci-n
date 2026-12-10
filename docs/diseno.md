# Decisiones y pendientes

Se leyó íntegramente database/01_esquema_inicial.sql; se conserva como referencia, nunca se ejecuta desde Maven ni el servidor. Contiene 15 tablas y una vista.

Los mapeos comerciales, las columnas generadas y la proyección de existencias se documentan en [acceso a datos](acceso-datos.md). Los nombres JSON siguen el contrato REST previo. El mapeo fiscal de JSONB queda pendiente junto con la implementación del módulo.

Ventas: confirmar dentro de una transacción tras bloquear productos en orden estable; conservar nombre_producto y precio_unitario en detalles, registrar pagos y movimientos negativos con origen_clave estable. La unicidad de origen_clave cubre movimientos, pero no sustituye una clave de idempotencia de solicitud de venta; el esquema no la incluye. Debe decidirse el contrato antes de implementar. Estados BORRADOR/CONFIRMADA/ANULADA son comerciales, distintos del estado_interno fiscal. No modificar ni eliminar movimientos históricos: compensar con movimientos nuevos.

Compras: BORRADOR/RECIBIDA/ANULADA; recibir una única vez bajo bloqueo y crear movimientos positivos. Inventario: cantidad != 0; no asociar a la vez venta_detalle_id y compra_detalle_id; respetar signos del SQL, usuario y motivo en ajustes. Definir política de negativos, devoluciones y anulaciones. Cantidades NUMERIC(14,3), importes NUMERIC(14,2), precios NUMERIC(14,4); acordar redondeo antes de programar cálculos.

Fiscal: contrato sin implementación. Adaptadores separados para JSON Schema, firma externa, transporte y almacenamiento de respuestas. Credenciales y claves privadas fuera de repositorio y esquema comercial. Verificar documentos oficiales vigentes antes de implementar; no se generan sellos ni comprobantes.

REST y Faces comparten la autenticación Basic con bcrypt y cuentas activas. Las reglas de acceso y las comprobaciones ejecutadas se describen en [páginas XHTML](xhtml.md), [servicios](services.md) y [verificación](verificacion.md).
