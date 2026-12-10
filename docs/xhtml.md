# Administración con Jakarta Faces

Las diez páginas se despliegan en el mismo WAR. Comparten el menú lateral de `WEB-INF/plantillas/general.xhtml`. La plantilla `operacion.xhtml` comparte la tabla y los formularios de compras y ventas. La referencia interna fue TipoDocumento y su modelo de vista. [GalenosSV](https://github.com/Fernando-rtx/Galenos/tree/13e14dedfac1174ed5aa4af045e079e0af0625e2)

| Pantalla | Modelo |
|---|---|
| Categorias.xhtml | CategoriaModel |
| Productos.xhtml | ProductoModel |
| Clientes.xhtml | ClienteModel |
| Proveedores.xhtml | ProveedorModel |
| Inventario.xhtml | InventarioModel |
| Compras.xhtml | CompraModel |
| Ventas.xhtml | VentaModel |
| Pagos.xhtml | PagoModel |
| Usuarios.xhtml | UsuarioModel |
| Historial.xhtml | HistorialModel |

El FacesServlet atiende `*.xhtml`. La configuración de Faces usa español de El Salvador. Los beans CDI `@Named` y `@ViewScoped` conservan filtros, formularios y selección. PrimeFaces Jakarta 15.0.20 usa paginación lazy, mensajes, cuadros de diálogo y postbacks AJAX. JPA y HTTP quedan fuera de los modelos de vista. [Rutas y roles](../README.md#pantallas-comerciales)

En Compras y Ventas, el usuario selecciona uno o más productos y agrega las líneas antes de guardar. Las compras se reciben desde el listado. Ventas ofrece el enlace Pagos en cada venta confirmada. Inventario permite consultar existencia, registrar movimientos y abrir su historial desde el acceso HTTP local. Compras y Ventas seleccionan un responsable activo en el formulario.
