# Arquitectura comercial

La referencia fue el código de GalenosSV. Se compararon su DAO genérico, los DAO concretos, CatalogoService, el modelo y la página TipoDocumento, la plantilla general, el pom y los descriptores Jakarta EE y Liberty. Se reutilizó esa organización con las entidades y reglas del esquema de la librería. [GalenosSV](https://github.com/Fernando-rtx/Galenos/tree/13e14dedfac1174ed5aa4af045e079e0af0625e2)

```text
src/
├── main/
│   ├── java/sv/edu/ues/libreria/
│   │   ├── boundary/    Filtro de autenticación Faces
│   │   ├── control/     DAO, servicios EJB y reglas comerciales
│   │   ├── entity/      Entidades JPA de comercial
│   │   ├── model/       Beans CDI de vista y paginación PrimeFaces
│   │   └── rest/        Resources, DTO y manejo centralizado de errores
│   ├── liberty/config/  server.xml, server.env.example y server.env local
│   ├── resources/META-INF/persistence.xml
│   └── webapp/
│       ├── WEB-INF/plantillas/
│       └── paginas/
└── test/java/sv/edu/ues/libreria/
database/01_esquema_inicial.sql
docs/
```

Las páginas llaman a los servicios EJB mediante inyección del contenedor. Los Resources llaman a los mismos servicios. Los DAO encapsulan las consultas y la paginación en PostgreSQL. Los DTO mantienen el contrato independiente de relaciones perezosas, hashes y detalles internos de JPA. El WAR usa Java 21, Jakarta EE 11, Open Liberty y PrimeFaces Jakarta. Las versiones están en [pom.xml](../pom.xml).

## Flujos compartidos

| Flujo | Service | Acceso a datos |
|---|---|---|
| Categorías | CategoriaService | CategoriaDAO |
| Productos y existencia por producto | ProductoService | ProductoDAO, CategoriaDAO a través de CategoriaService, InventarioService |
| Clientes y proveedores | ClienteService, ProveedorService | ClienteDAO, ProveedorDAO |
| Existencias e historial | InventarioService | ExistenciaDAO, MovimientoInventarioDAO y ProductoDAO |
| Compras | CompraService | CompraDAO, CompraDetalleDAO, ProveedorDAO e InventarioService |
| Ventas | VentaService | VentaDAO, VentaDetalleDAO, ClienteDAO e InventarioService |
| Pagos | PagoService | PagoDAO y VentaDAO |
| Administración de cuentas | UsuarioService y AutenticacionService | UsuarioDAO |

Las confirmaciones bloquean la cabecera y los productos en orden de UUID. El bloqueo del producto es compartido entre entradas, salidas, ediciones y confirmaciones para serializar el cálculo de existencia. PagoService bloquea la venta para comprobar el saldo. Las operaciones conservan las restricciones de PostgreSQL como última protección frente a concurrencia.
