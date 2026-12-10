# Librería · backend comercial

Desarrollo local con Java 21, Jakarta EE 11, Open Liberty, Faces 4.1, PrimeFaces Jakarta, CDI, EJB Lite, JPA y JTA. Maven empaqueta el backend y las pantallas XHTML en el mismo WAR. Los modelos Faces y los recursos REST reutilizan los mismos servicios, que acceden a PostgreSQL por los DAO. [Árbol y arquitectura de GalenosSV](docs/arquitectura.md) · [Diseño y capturas](docs/interfaz.md)

## Iniciar

1. Completa `DB_USER` y `DB_PASSWORD` en `src/main/liberty/config/server.env` con el rol PostgreSQL de la base existente. La plantilla es `server.env.example`. El archivo con credenciales queda excluido de Git.
2. Desde el proyecto, ejecuta `mvn liberty:dev`.
3. Abre [http://localhost:9080](http://localhost:9080).

Open Liberty lee `server.env` al iniciar. El servidor de desarrollo escucha en HTTP `127.0.0.1:9080`. La base es `libreria` en `127.0.0.1:5432`, con `jdbc/libreriaDS` y la unidad JTA `libreriaPU`. Se conservan las 15 tablas, la vista `comercial.v_existencias` y el SQL de referencia. La generación de esquema JPA está desactivada.

Comprueba el arranque en [salud de la aplicación](http://localhost:9080/api/health) y [salud JDBC](http://localhost:9080/api/health/db).

## Pantallas y API

| Pantalla | Operaciones | REST comercial |
|---|---|---|
| [Categorías](http://localhost:9080/paginas/Categorias.xhtml) | Alta, edición, estado, filtros y paginación | `GET, POST /api/categorias`, `GET, PUT /api/categorias/{id}`, `PATCH /api/categorias/{id}/estado` |
| [Productos](http://localhost:9080/paginas/Productos.xhtml) | Alta, edición, estado, filtros y existencia. Barras opcionales | `GET, POST /api/productos`, `GET, PUT /api/productos/{id}`, `PATCH /api/productos/{id}/estado`, `GET /api/productos/{id}/existencia` |
| [Clientes](http://localhost:9080/paginas/Clientes.xhtml) y [Proveedores](http://localhost:9080/paginas/Proveedores.xhtml) | Alta, edición, estado y búsqueda | `GET, POST /api/clientes` y `/api/proveedores`, `GET, PUT /{id}`, `PATCH /{id}/estado` |
| [Inventario](http://localhost:9080/paginas/Inventario.xhtml) | Existencias, entradas, salidas y ajustes con motivo | `GET /api/inventario`, `GET, POST /api/inventario/movimientos` |
| [Compras](http://localhost:9080/paginas/Compras.xhtml) | Borrador, detalle, recepción y anulación de borrador | `GET, POST /api/compras`, `GET /api/compras/{id}`, `PATCH /api/compras/{id}/recibir` y `/anular` |
| [Ventas](http://localhost:9080/paginas/Ventas.xhtml) | Registro, detalle, confirmación, anulación de borrador y precio histórico | `GET, POST /api/ventas`, `GET /api/ventas/{id}`, `PATCH /api/ventas/{id}/confirmar` y `/anular` |
| [Pagos](http://localhost:9080/paginas/Pagos.xhtml) | Cobros parciales y saldo de una venta confirmada | `GET, POST /api/ventas/{id}/pagos` |
| [Usuarios](http://localhost:9080/paginas/Usuarios.xhtml) | Registro manual, edición, roles, estado y hash de contraseña | `GET, POST /api/usuarios`, `GET, PUT /api/usuarios/{id}`, `PATCH /api/usuarios/{id}/estado` |
| [Historial](http://localhost:9080/paginas/Historial.xhtml) | Trazabilidad de movimientos y filtro por producto | `GET /api/inventario/movimientos` |

Las compras y ventas requieren seleccionar un responsable activo porque `comercial.compra.usuario_id` y `comercial.venta.usuario_id` son obligatorios. Si la lista está vacía, registra manualmente tu usuario con rol CAJA en **Usuarios** y selecciónalo en el formulario. El campo REST equivalente es `usuarioId` en los POST de compras y ventas. El responsable se guarda como dato comercial y no se abre una sesión. Un movimiento manual permite omitir usuario según su tabla, y los cobros se relacionan con la venta confirmada.

La API usa DTO, JSON y respuestas paginadas con `pagina=0` y `tamano=20` por defecto. Los servicios comparten validaciones, transacciones y reglas de idempotencia entre REST y XHTML. Las operaciones inválidas devuelven un error de dominio, incluido conflicto 409 para duplicados, stock insuficiente o cobros por encima del saldo.

## Límite de desarrollo

**El inicio de sesión está deshabilitado temporalmente solo para una conexión HTTP directa por loopback.** Se conserva la opción existente `LIBRERIA_CONSULTA_LOCAL=true` del archivo de desarrollo. Las solicitudes proxificadas y las escrituras de un origen ajeno se rechazan. La configuración se destina exclusivamente a este Mac.

**Comprobación obligatoria antes de desplegar fuera del equipo:** deshabilita `LIBRERIA_CONSULTA_LOCAL`, configura un listener TLS y un certificado de confianza, y establece cuentas reales con los roles autorizados. Verifica desde otro equipo que el entorno de desarrollo rechaza la conexión. Verifica en el entorno de despliegue que HTTP rechaza rutas protegidas, que las rutas HTTPS anónimas devuelven 401, que un rol insuficiente devuelve 403 y que un usuario autorizado completa una operación de prueba. Los filtros de autenticación, la comprobación de roles y bcrypt están conservados. [Autenticación para el futuro despliegue](docs/administrador.md)

## Pruebas

```sh
mvn clean verify
```

Las pruebas de escritura requieren PostgreSQL aislado. Consultan una marca JDBC del clúster y un registro identificable por HTTP antes de escribir. [Cómo ejecutar la integración](docs/pruebas.md) · [Resultados de verificación](docs/verificacion.md)

Los módulos comerciales de la tabla están disponibles. Queda por definir la corrección de operaciones ya confirmadas, devoluciones, descuentos, impuestos y la auditoría transversal. [Reglas de negocio](docs/reglas-negocio.md) · [Módulos pendientes](docs/modulos-pendientes.md)
