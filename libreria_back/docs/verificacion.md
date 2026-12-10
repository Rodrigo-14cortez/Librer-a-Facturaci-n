# Verificación del backend local · 3 de diciembre de 2026

Liberty arrancó directamente con `mvn liberty:dev` y quedó vinculado a `127.0.0.1:9080`. El proceso no escuchó en 9443 ni en el puerto de depuración 7777. La instancia habitual cargó su `server.env` y conectó con PostgreSQL `libreria` en `127.0.0.1:5432`.

| Comprobación | Resultado final |
|---|---|
| `mvn clean verify` | BUILD SUCCESS. 42 pruebas unitarias aprobadas, 0 fallos. |
| PostgreSQL aislado | 19 pruebas Failsafe aprobadas, 0 fallos. ComercialIT, CategoriaCrudIT, LibertyConsultaIT y LibertyIT. |
| Chromium con PostgreSQL aislado | Las diez páginas respondieron HTTP 200 sin autenticación ni redirección. Se comprobaron altas, edición y cambios de estado de los catálogos y Usuarios, la entrada de inventario, el registro y recepción de la compra, la venta, el pago parcial y el historial filtrado. |
| PostgreSQL habitual | Ocho pruebas de lectura aprobadas. `/api/health` y `/api/health/db` devolvieron HTTP 200 con `UP`. Las diez tablas XHTML y los listados REST devolvieron HTTP 200 sin login. |
| Seguridad local | Se comprobó el rechazo de una solicitud con cabeceras de proxy, de escrituras de otro origen y de un responsable desactivado. |

Las escrituras de prueba se realizaron en el clúster aislado con comprobación previa de la marca y de una categoría de control. La instancia habitual se verificó con lecturas. El listado de Usuarios de la base habitual devolvió cero registros. La primera compra o venta manual requiere registrar en Usuarios un responsable activo, que puede ser CAJA. La FK obligatoria permanece vigente.

## Redirecciones retiradas

- Se retiró de `AccesoFacesFilter` la redirección desde HTTP hacia HTTPS para Compras, Ventas, Pagos, Usuarios e Historial.
- Se retiró de Inventario el enlace que enviaba a HTTPS para operar movimientos.
- Se fijó el endpoint de desarrollo en HTTP 9080 y se deshabilitó el listener HTTPS. `web.xml` carecía de restricciones `CONFIDENTIAL` y no requirió cambios.
- Los filtros conservan el modo autenticado para el futuro despliegue. El llavero de macOS y los archivos previos de certificado quedaron fuera de esta intervención.

## Archivos modificados

Los nombres bajo cada ruta son relativos a ese directorio.

| Directorio | Archivos |
|---|---|
| Raíz | `.env`, `.env.example`, `pom.xml`, `README.md` |
| `docs/` | `administrador.md`, `modulos-pendientes.md`, `pruebas.md`, `reglas-negocio.md`, `verificacion.md`, `xhtml.md` |
| `src/main/liberty/config/` | `server.xml`, `server.env`, `server.env.example` |
| `src/main/java/sv/edu/ues/libreria/boundary/` | `AccesoFacesFilter.java` |
| `src/main/java/sv/edu/ues/libreria/control/` | `CompraService.java`, `ConsultaLocal.java`, `InventarioService.java`, `ModoDatos.java`, `PagoService.java`, `UsuarioEnOperacion.java`, `UsuarioService.java`, `VentaService.java` |
| `src/main/java/sv/edu/ues/libreria/entity/` | `Compra.java`, `Venta.java` |
| `src/main/java/sv/edu/ues/libreria/model/` | `CompraModel.java`, `OperacionModel.java`, `VentaModel.java` |
| `src/main/java/sv/edu/ues/libreria/rest/` | `AutenticacionFilter.java`, `ClienteResource.java`, `CompraRequest.java`, `CompraResource.java`, `InventarioResource.java`, `PagoResource.java`, `ProveedorResource.java`, `UsuarioResource.java`, `VentaRequest.java`, `VentaResource.java` |
| `src/main/webapp/` | `WEB-INF/plantillas/operacion.xhtml`, `paginas/Inventario.xhtml` |
| `src/test/java/sv/edu/ues/libreria/boundary/` | `AccesoFacesFilterTest.java` |
| `src/test/java/sv/edu/ues/libreria/control/` | `ModoDatosTest.java` |
| `src/test/java/sv/edu/ues/libreria/rest/` | `AutenticacionFilterTest.java`, `CategoriaCrudIT.java`, `ComercialIT.java`, `LibertyIT.java` |

Se eliminaron `src/main/java/sv/edu/ues/libreria/model/Navegacion.java` y `src/main/java/sv/edu/ues/libreria/rest/RequiereAutenticacion.java`. El primero generaba el enlace HTTPS local. La segunda marcaba la excepción que requería login aun en desarrollo. Los permisos del modo autenticado siguen declarados con `@RolesAllowed`.

[Cómo repetir las pruebas](pruebas.md) · [Arquitectura](arquitectura.md) · [Pendientes de negocio](modulos-pendientes.md)
