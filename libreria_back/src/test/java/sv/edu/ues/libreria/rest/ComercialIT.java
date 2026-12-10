package sv.edu.ues.libreria.rest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.DriverManager;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "LIBRERIA_IT_MODO", matches = "escritura")
class ComercialIT {
    private static final URI HTTP = HttpPruebas.origen();
    private static HttpClient cliente;

    @BeforeAll
    static void comprobarInstanciaAislada() throws Exception {
        assertEquals("127.0.0.1", System.getenv("DB_HOST"));
        int puerto = Integer.parseInt(System.getenv("DB_PORT"));
        assertNotEquals(5432, puerto);
        cliente = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

        try (var conexion = DriverManager.getConnection("jdbc:postgresql://127.0.0.1:" + puerto
            + "/libreria?readOnly=true&readOnlyMode=always", System.getenv("DB_USER"), System.getenv("DB_PASSWORD"));
             var sql = conexion.createStatement();
             var datos = sql.executeQuery("""
                 select id, nombre, current_setting('libreria.integration_fixture', true) as marca
                   from comercial.categoria where nombre like 'IT-Cat-%-ancla' order by nombre limit 1
                 """)) {
            assertTrue(datos.next(), "Se requiere la categoría de control de CategoriaCrudIT");
            assertEquals("on", datos.getString("marca"));
            assertTrue(enviar(200, "GET", "/api/categorias/" + datos.getString("id"), null)
                .contains(datos.getString("nombre")), "Liberty debe servir la misma base aislada");
        }
    }

    @Test
    void catalogosValidanRelacionesFiltranYPaginan() throws Exception {
        String nombre = "IT-Comercial-" + UUID.randomUUID();
        String categoria = crear("/api/categorias", "{\"nombre\":\"" + nombre + "\"}");
        String producto = crear("/api/productos", producto(nombre, categoria));
        assertTrue(get("/api/productos?categoria_id=" + categoria + "&tamano=1").contains(producto));
        assertTrue(get("/api/productos?categoria_id=" + categoria + "&tamano=1&pagina=1").contains("[]"));
        assertTrue(get("/api/inventario?categoria_id=" + categoria).contains(producto));
        assertFalse(get("/api/inventario?categoria_id=" + UUID.randomUUID()).contains(producto));
        String ruta = "/api/productos/" + producto;
        assertTrue(cambiar("PUT", ruta, producto(nombre + "-edición", categoria)).contains("-edición"));
        assertTrue(cambiar("PATCH", ruta + "/estado", "{\"activo\":false}").contains("\"activo\":false"));
        cambiar("PATCH", ruta + "/estado", "{\"activo\":true}");
        assertTrue(get(ruta + "/existencia").contains("\"existencia\":0"));
        String clienteDatos = "{\"nombre\":\"" + nombre + "\",\"tipoIdentificacion\":\"PRUEBA\","
            + "\"numeroIdentificacion\":\"" + UUID.randomUUID() + "\"}";
        String cliente = crear("/api/clientes", clienteDatos);
        enviar(409, "POST", "/api/clientes", clienteDatos);
        enviar(400, "POST", "/api/clientes", "{\"nombre\":\"Cliente\",\"correo\":\"invalido\"}");
        assertTrue(get("/api/clientes?nombre=" + nombre).contains(cliente));
        assertTrue(cambiar("PUT", "/api/clientes/" + cliente, "{\"nombre\":\"Nombre actualizado\"}").contains("actualizado"));
        cambiar("PATCH", "/api/clientes/" + cliente + "/estado", "{\"activo\":false}");

        String proveedor = crear("/api/proveedores", "{\"nombre\":\"" + nombre + "\"}");
        assertTrue(get("/api/proveedores?nombre=" + nombre).contains(proveedor));
        cambiar("PUT", "/api/proveedores/" + proveedor, "{\"nombre\":\"Proveedor actualizado\",\"nit\":\"ABC\"}");
        cambiar("PATCH", "/api/proveedores/" + proveedor + "/estado", "{\"activo\":false}");
        assertTrue(get("/api/proveedores/" + proveedor).contains("\"activo\":false"));
    }

    @Test
    void compraVentaPagosYReintentosConservanExistenciasYPrecios() throws Exception {
        String producto = crear("/api/productos", producto("IT Stock " + UUID.randomUUID(), null));
        String proveedor = crear("/api/proveedores", "{\"nombre\":\"IT Compra " + UUID.randomUUID() + "\"}");
        String usuario = responsable();
        String compra = crear("/api/compras", """
            {"clave":"%s","proveedorId":"%s","usuarioId":"%s","lineas":[{"productoId":"%s","cantidad":12,"costoUnitario":1.1250}]}
            """.formatted(UUID.randomUUID(), proveedor, usuario, producto));
        assertTrue(get("/api/compras?estado=BORRADOR&proveedor_id=" + proveedor).contains(compra));
        assertTrue(get("/api/compras?desde=2000-01-01T00:00:00Z&hasta=2099-01-01T00:00:00Z").contains(compra));
        assertFalse(get("/api/compras?hasta=2000-01-01T00:00:00Z").contains(compra));
        cambiar("PATCH", "/api/compras/" + compra + "/recibir", null);
        cambiar("PATCH", "/api/compras/" + compra + "/recibir", null);
        assertTrue(get("/api/compras/" + compra).contains("13.50"));
        assertStock(producto, "12");
        String movimiento = """
            {"clave":"%s","productoId":"%s","tipo":"SALIDA","cantidad":2,"motivo":"Salida de prueba"}
            """.formatted(UUID.randomUUID(), producto);
        String registrado = crear("/api/inventario/movimientos", movimiento);
        assertEquals(registrado, crear("/api/inventario/movimientos", movimiento));
        assertStock(producto, "10");
        assertTrue(get("/api/inventario/movimientos?producto_id=" + producto).contains("Salida de prueba"));

        String datos = venta(usuario, producto, 3, true);
        enviar(400, "POST", "/api/ventas", datos.replace("\"" + usuario + "\"", "null"));
        String venta = id(enviar(201, "POST", "/api/ventas", datos));
        enviar(409, "POST", "/api/ventas", datos);
        enviar(200, "PATCH", "/api/ventas/" + venta + "/confirmar", null);
        assertStock(producto, "7");
        cambiar("PUT", "/api/productos/" + producto, producto("Producto con precio nuevo", null).replace("3.125", "9.25"));
        String detalle = get("/api/ventas/" + venta);
        assertTrue(detalle.contains("3.125") && detalle.contains("9.38"), detalle);
        assertTrue(get("/api/ventas?estado=CONFIRMADA").contains(venta));
        assertTrue(get("/api/ventas?desde=2000-01-01T00:00:00-06:00&hasta=2099-01-01T00:00:00-06:00").contains(venta));
        assertFalse(get("/api/ventas?hasta=2000-01-01T00:00:00-06:00").contains(venta));
        assertTrue(enviar(404, "GET", "/api/ventas/" + UUID.randomUUID(), null).contains("Operación no encontrada"));

        String pagos = "/api/ventas/" + venta + "/pagos";
        String pago = "{\"clave\":\"" + UUID.randomUUID() + "\",\"metodo\":\"EFECTIVO\",\"monto\":3.25}";
        String pagoId = id(enviar(201, "POST", pagos, pago));
        assertEquals(pagoId, id(enviar(201, "POST", pagos, pago)));
        enviar(409, "POST", pagos, pago.replace(pagoId, UUID.randomUUID().toString()).replace("3.25", "10"));
        assertTrue(get(pagos).contains("\"saldo\":6.13"));
        var primero = cliente.sendAsync(solicitud("POST", pagos,
            pago.replace(pagoId, UUID.randomUUID().toString()).replace("3.25", "4.00")),
            HttpResponse.BodyHandlers.ofString());
        var segundo = cliente.sendAsync(solicitud("POST", pagos,
            pago.replace(pagoId, UUID.randomUUID().toString()).replace("3.25", "4.00")),
            HttpResponse.BodyHandlers.ofString());
        assertEquals(List.of(201, 409), List.of(primero.get(30, TimeUnit.SECONDS).statusCode(),
            segundo.get(30, TimeUnit.SECONDS).statusCode()).stream().sorted().toList());
        assertTrue(get(pagos).contains("\"saldo\":2.13"));
        enviar(409, "PATCH", "/api/ventas/" + venta + "/anular", null);
    }

    @Test
    void concurrenciaYFalloParcialNoDejanMovimientosHuerfanos() throws Exception {
        String conStock = crear("/api/productos", producto("IT Con stock " + UUID.randomUUID(), null));
        String sinStock = crear("/api/productos", producto("IT Sin stock " + UUID.randomUUID(), null));
        crear("/api/inventario/movimientos", """
            {"clave":"%s","productoId":"%s","tipo":"ENTRADA","cantidad":5,"motivo":"Prueba de concurrencia"}
            """.formatted(UUID.randomUUID(), conStock));
        UUID clave = UUID.randomUUID();
        String usuario = responsable();
        String dosLineas = """
            {"clave":"%s","usuarioId":"%s","confirmar":true,"lineas":[{"productoId":"%s","cantidad":2},{"productoId":"%s","cantidad":1}]}
            """.formatted(clave, usuario, conStock, sinStock);
        enviar(409, "POST", "/api/ventas", dosLineas);
        enviar(404, "GET", "/api/ventas/" + clave, null);
        assertStock(conStock, "5");

        var primero = cliente.sendAsync(solicitud("POST", "/api/ventas", venta(usuario, conStock, 4, true)),
            HttpResponse.BodyHandlers.ofString());
        var segundo = cliente.sendAsync(solicitud("POST", "/api/ventas", venta(usuario, conStock, 4, true)),
            HttpResponse.BodyHandlers.ofString());
        assertEquals(List.of(201, 409), List.of(primero.get(30, TimeUnit.SECONDS).statusCode(),
            segundo.get(30, TimeUnit.SECONDS).statusCode()).stream().sorted().toList());
        assertStock(conStock, "1");
    }

    @Test
    void confirmarUnBorradorDescuentaUnaSolaVez() throws Exception {
        String producto = crear("/api/productos", producto("IT Borrador " + UUID.randomUUID(), null));
        crear("/api/inventario/movimientos", """
            {"clave":"%s","productoId":"%s","tipo":"ENTRADA","cantidad":8,"motivo":"Prueba de borrador"}
            """.formatted(UUID.randomUUID(), producto));
        String venta = crear("/api/ventas", venta(responsable(), producto, 2, false));
        assertStock(producto, "8");
        String confirmar = "/api/ventas/" + venta + "/confirmar";
        enviar(200, "PATCH", confirmar, null);
        enviar(200, "PATCH", confirmar, null);
        assertStock(producto, "6");
        assertTrue(get("/api/ventas/" + venta).contains("CONFIRMADA"));
    }

    @Test
    void usuariosYPaginasFuncionanSinLogin() throws Exception {
        String usuario = responsable();
        cambiar("PATCH", "/api/usuarios/" + usuario + "/estado", "{\"activo\":false}");
        assertTrue(get("/api/usuarios/" + usuario).contains("\"activo\":false"));
        cambiar("PUT", "/api/usuarios/" + usuario, """
            {"nombre":"Cuenta editada","correo":"%s@example.invalid","rol":"CAJA"}
            """.formatted(UUID.randomUUID()));
        String producto = crear("/api/productos", producto("IT Responsable " + UUID.randomUUID(), null));
        enviar(409, "POST", "/api/ventas", venta(usuario, producto, 1, false));

        for (String pagina : List.of("Compras", "Ventas", "Pagos", "Usuarios", "Historial")) {
            String html = get("/paginas/" + pagina + ".xhtml");
            assertTrue(html.contains("consulta:tabla"), pagina);
            assertFalse(html.contains("Listado no disponible") || html.contains("password_hash"), pagina);
        }
    }

    private static String responsable() throws Exception {
        String json = enviar(201, "POST", "/api/usuarios", """
            {"nombre":"Responsable de pruebas","correo":"%s@example.invalid","rol":"CAJA","contrasena":"%s"}
            """.formatted(UUID.randomUUID(), UUID.randomUUID()));
        assertFalse(json.contains("contrasena") || json.contains("password") || json.contains("$2"));
        return id(json);
    }

    private static void assertStock(String producto, String cantidad) throws Exception {
        String stock = get("/api/productos/" + producto + "/existencia");
        assertTrue(Pattern.compile("\"existencia\":" + cantidad + "(?:\\.0+)?[,}]").matcher(stock).find(), stock);
    }

    private static String producto(String nombre, String categoria) {
        return """
            {"nombre":"%s","categoriaId":%s,"unidadMedida":"UNIDAD","precioVenta":3.125,"controlaExistencias":true}
            """.formatted(nombre, categoria == null ? "null" : "\"" + categoria + "\"");
    }

    private static String venta(String usuario, String producto, int cantidad, boolean confirmar) {
        return """
            {"clave":"%s","usuarioId":"%s","confirmar":%s,"lineas":[{"productoId":"%s","cantidad":%s}]}
            """.formatted(UUID.randomUUID(), usuario, confirmar, producto, cantidad);
    }

    private static String crear(String ruta, String datos) throws Exception {
        return id(enviar(201, "POST", ruta, datos));
    }

    private static String cambiar(String metodo, String ruta, String datos) throws Exception {
        return enviar(200, metodo, ruta, datos);
    }

    private static String get(String ruta) throws Exception {
        return enviar(200, "GET", ruta, null);
    }

    private static String id(String json) {
        var id = Pattern.compile("\"id\"\\s*:\\s*\"([a-f0-9-]{36})\"").matcher(json);
        assertTrue(id.find(), "La respuesta debe incluir el UUID del registro");
        return id.group(1);
    }

    private static String enviar(int estado, String metodo, String ruta, String datos) throws Exception {
        var respuesta = cliente.send(solicitud(metodo, ruta, datos), HttpResponse.BodyHandlers.ofString());
        assertEquals(estado, respuesta.statusCode(), () -> metodo + " " + ruta + " "
            + respuesta.body().substring(0, Math.min(350, respuesta.body().length())));
        return respuesta.body();
    }

    private static HttpRequest solicitud(String metodo, String ruta, String datos) {
        var solicitud = HttpRequest.newBuilder(HTTP.resolve(ruta)).timeout(Duration.ofSeconds(25));
        if (datos != null) {
            solicitud.header("Content-Type", "application/json");
        }
        return solicitud.method(metodo, datos == null ? HttpRequest.BodyPublishers.noBody()
            : HttpRequest.BodyPublishers.ofString(datos)).build();
    }
}
