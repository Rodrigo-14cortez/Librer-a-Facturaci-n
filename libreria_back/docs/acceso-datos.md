# Acceso a datos

La estructura sigue [GalenosSV](https://github.com/Fernando-rtx/Galenos/tree/13e14dedfac1174ed5aa4af045e079e0af0625e2). Se revisaron `DefaultDAO`, `DAOInterface`, `CatalogoService`, los DAO de catálogos y consultas, las entidades y las configuraciones Maven y Jakarta EE. La aplicación de librería conserva su propio modelo SQL y sus contratos REST.

| Paquete | Responsabilidad |
| --- | --- |
| `entity` | Entidades del esquema `comercial`. |
| `control` | DAO genérico, DAO específicos, servicios y utilidades del dominio. |
| `rest` | Recursos JAX-RS, DTO, errores y filtros de la API. |
| `model` | Modelos de vista Faces para consultas y formularios. |
| `boundary` | Filtro de acceso a Faces. |

`DAOInterface<T, ID>` define `guardar`, `buscarPorId`, `obtenerPagina`, `contar` y `actualizar`. `DefaultDAO` inyecta un EntityManager de `libreriaPU`. Criteria API aplica filtros de tipo conocido que cada DAO permite y combina el criterio de orden con la clave primaria para desempatar. Las búsquedas por nombre escapan `%`, `_` y `!`. Las consultas usan parámetros y delegan el desplazamiento y límite a PostgreSQL. Los DAO concretos son EJB `@Stateless` y `@LocalBean`. Las lecturas participan en la transacción del servicio con `SUPPORTS` y las escrituras genéricas usan `REQUIRED`. No existe borrado genérico.

`CategoriaDAO` y `ProductoDAO` contienen las consultas de duplicados según la unicidad del esquema. `UsuarioDAO` consulta el correo exacto para autenticar. `ExistenciaDAO` proyecta la vista `comercial.v_existencias` a `InventarioFila` mediante SQL parametrizado y un mapeo de resultados JPA. Solo ofrece consultas.

## Mapeos comerciales

| Entidades | Relaciones y columnas |
| --- | --- |
| Categoría y producto | La FK de categoría es opcional. SKU, código de barras y costo de referencia admiten nulos. Precios con `BigDecimal` de escala 4. |
| Usuario, cliente y proveedor | Usuario contiene el hash de autenticación y queda dentro del backend. Cliente conserva la unicidad por tipo y número de identificación. |
| Venta, detalle y pago | Venta referencia a un usuario obligatorio y a un cliente opcional. Detalle y pago poseen la FK a venta. Cada detalle referencia un producto. |
| Compra y detalle | Compra referencia a un usuario obligatorio y a un proveedor opcional. Cada detalle referencia su compra y un producto. |
| Movimiento de inventario | Referencia a producto y admite referencias opcionales a usuario y detalle. El SQL impone los signos, la exclusión entre ambos detalles y la unicidad de `origen_clave`. |

Las entidades JPA usan `GenerationType.UUID` salvo compra, venta y pago, que usan la clave de su solicitud. PostgreSQL conserva `DEFAULT gen_random_uuid()` para sus inserciones directas. JPA excluye de INSERT y UPDATE los números de identidad y los totales de línea calculados. Las fechas se mapean con `OffsetDateTime`. PostgreSQL asigna las fechas de creación y el primer `actualizado_en`. Producto actualiza esta última fecha desde `@PreUpdate`.

## Configuración

`libreriaPU` usa JTA y `jdbc/libreriaDS`. `persistence.xml` enumera las once entidades y desactiva la generación de esquemas y scripts. Como en GalenosSV, `copyDependencies` instala el driver PostgreSQL en la biblioteca JDBC del servidor. Liberty lee los datos de conexión de `src/main/liberty/config/server.env` al iniciar con Maven. El WAR usa las API Jakarta EE 11 del servidor y empaqueta PrimeFaces para que el despliegue no dependa de una librería compartida.

`GET /api/health/db` abre una transacción de lectura, valida el nombre de la base y consulta las once entidades, la vista y las cuatro tablas fiscales. Los mapeos fiscales se reservan para su implementación de negocio.

El DataSource configura `stringType=unspecified` para que PostgreSQL infiera el tipo de parámetros nulos en columnas UUID. Los cambios por campo se detectan sin el seguimiento por atributo de EclipseLink. [Web Profile 11 de Open Liberty](https://openliberty.io/docs/26.0.0.8/reference/feature/webProfile-11.0.html) · [Configuración de pgJDBC](https://jdbc.postgresql.org/documentation/use/)

## Operaciones comerciales

Las once entidades existentes se conservan. Los DAO de compras y ventas consultan cabeceras paginadas y los DAO de detalle recuperan únicamente las líneas del documento elegido. Las identidades `numero_interno`, los importes `total_linea` y las fechas generadas se leen de PostgreSQL. Una compra o venta nueva persiste sus líneas junto con la cabecera mediante cascada PERSIST. Los UUID de compra, venta y pago se asignan desde su solicitud como protección contra duplicados. El esquema conserva sus defaults para otros clientes SQL.

`DefaultDAO` ofrece persistencia, actualización, búsqueda, conteo, paginación con campos permitidos y bloqueo de fila para transacciones de escritura. Los filtros de cabeceras emplean Criteria. `MovimientoInventarioDAO` consulta el historial por producto. `PagoDAO` pagina los pagos de una venta y suma sus importes en PostgreSQL. `ExistenciaDAO` accede a la vista en modo de consulta y permite filtrar por categoría a través de la relación con producto.

La política transaccional y las relaciones están detalladas en [arquitectura](arquitectura.md) y [reglas comerciales](reglas-negocio.md).
