# Servicios

Los recursos REST y los modelos Faces reutilizan los mismos EJB `@Stateless`. Los servicios validan datos y estados, controlan las transacciones JTA y preparan los DTO. Los DAO consultan y persisten entidades. Las restricciones de PostgreSQL y los bloqueos transaccionales protegen operaciones que compiten por los mismos datos.

| Servicio | Operaciones |
|---|---|
| CategoriaService | Búsqueda, paginación, alta, edición y cambio de estado. |
| ProductoService | Catálogo completo, categoría opcional y existencia. |
| ClienteService y ProveedorService | Consulta, registro, edición y cambio de estado. |
| InventarioService | Consulta de la vista, movimientos y trazabilidad. |
| CompraService | Registro del borrador, detalle, filtros, recepción y anulación del borrador. |
| VentaService | Registro, consulta, confirmación, anulación del borrador y precio histórico. |
| PagoService | Registro, paginación de pagos y saldo de venta. |
| UsuarioService | Gestión de información, contraseña, rol y estado. |
| AutenticacionService y PasswordService | HTTP Basic con TLS y verificación bcrypt. |
| DatabaseHealthService | Disponibilidad del DataSource y acceso a los esquemas. |

Las listas REST mantienen `pagina=0`, `tamano=20` y un máximo de 100 filas. Los métodos y permisos se detallan en el README. [API vigente](../README.md#endpoints-implementados) · [Reglas comerciales](reglas-negocio.md)
