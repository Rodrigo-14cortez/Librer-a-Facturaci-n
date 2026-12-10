# Límites y reglas pendientes

- Confirmar las devoluciones, anulaciones o correcciones sobre operaciones ya recibidas o confirmadas. El flujo actual permite anular borradores y registra ajustes manuales de inventario con motivo. Un abono comercial o una devolución de dinero requiere una regla separada.
- Confirmar si el negocio autoriza descuentos, impuestos, cambios manuales de precio y recepción parcial de compras. El esquema tiene campos de descuento e impuesto y permite registrar precios históricos. El flujo implementado utiliza el precio de catálogo y montos de descuento e impuesto iguales a cero.
- Definir requisitos de identificación fiscal por tipo de cliente y los métodos que deban exigir referencia. Se respetan las restricciones existentes y los datos fiscales opcionales.
- La pantalla Historial reúne movimientos de inventario. Compras, ventas y pagos mantienen sus propios historiales. Una bitácora transversal de edición de catálogos, administración de roles y autoría individual de cobros requiere definir cómo conservar esos eventos. La tabla `pago` carece de una llave de usuario.
- Para incorporar varios teléfonos o correos por contacto, definir el uso esperado y el criterio de principal antes de proponer una tabla de contactos. No hay cambios de estructura en esta entrega.
- La inicialización de ADMIN queda reservada a una etapa con autenticación. Para despliegue se requiere un certificado de confianza y la configuración de autenticación sin la excepción de loopback.
- La emisión/transmisión de DTE, las reglas tributarias y el frontend JavaScript quedan fuera del módulo comercial. Los esquemas y flujos fiscales existentes se conservan.
