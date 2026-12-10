package sv.edu.ues.libreria.rest;

import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.DriverManager;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "LIBRERIA_IT_MODO", matches = "lectura|escritura")
class LibertyIT {
    private static final String CATEGORIAS = "/api/categorias";
    private static final String PRODUCTOS = "/api/productos";
    private static final List<String> PAGINAS = List.of("Categorias", "Productos", "Inventario", "Clientes", "Proveedores");
    private static final Pattern VIEW_STATE = Pattern.compile("name=\"jakarta.faces.ViewState\"[^>]*value=\"([^\"]+)\"");
    private static final Pattern ID = Pattern.compile("\"id\"\\s*:\\s*\"([a-f0-9-]{36})\"");

    private static HttpClient client;
    private static boolean escritura;
    private static URI http;

    @BeforeAll
    static void conectar() throws Exception {
        escritura = "escritura".equals(System.getenv("LIBRERIA_IT_MODO"));
        assertEquals("127.0.0.1", System.getenv("DB_HOST"), "La integración requiere PostgreSQL aislado en loopback");
        assertNotEquals("5432", System.getenv("DB_PORT"), "Usa un puerto dedicado a la integración");
        String jdbc = "jdbc:postgresql://127.0.0.1:" + Integer.parseInt(System.getenv("DB_PORT"))
            + "/libreria?readOnly=true&readOnlyMode=always";
        try (var conexion = DriverManager.getConnection(jdbc, System.getenv("DB_USER"), System.getenv("DB_PASSWORD"));
             var statement = conexion.createStatement();
             var resultado = statement.executeQuery("select current_setting('libreria.integration_fixture', true)")) {
            assertTrue(resultado.next());
            assertEquals("on", resultado.getString(1), "La integración requiere la marca del clúster temporal");
        }

        client = HttpClient.newBuilder().cookieHandler(new CookieManager())
            .connectTimeout(Duration.ofSeconds(5)).build();
        http = URI.create("http://localhost:9080");
    }

    @Test
    void datasourceJpaYSaludOperanContraPostgres() throws Exception {
        assertTrue(esperar(200, enviar("/api/health", "GET", null)).contains("\"comercial\""));
        assertTrue(esperar(200, enviar("/api/health/db", "GET", null)).contains("\"UP\""));
    }

    @Test
    void bloqueaPeticionesDeProxySinImpedirElAccesoDirecto() throws Exception {
        esperar(200, get(PRODUCTOS));
        esperar(200, get("/paginas/Compras.xhtml"));
        var proxy = solicitud("/api/compras").header("X-Forwarded-Host", "localhost").GET().build();
        esperar(403, client.send(proxy, HttpResponse.BodyHandlers.ofString()));
    }

    @Test
    void renderizaLasCincoVistasYNavegacion() throws Exception {
        for (String pagina : PAGINAS) {
            String html = esperar(200, get("/paginas/" + pagina + ".xhtml"));
            for (String enlace : PAGINAS) {
                assertTrue(html.contains("/paginas/" + enlace + ".xhtml"), enlace);
            }
            assertTrue(html.contains("contenido-principal"));
            assertTrue(html.contains("consulta:limpiar"));
            assertTrue(html.contains("consulta:buscar"));
            assertFalse(html.contains("Listado no disponible"));
            assertFalse(html.contains("password_hash"));
        }
    }

    @Test
    void verificaModoYFlujoCompletoDeCatalogo() throws Exception {
        if (!escritura) {
            for (String ruta : List.of(CATEGORIAS, PRODUCTOS)) {
                String lista = esperar(200, get(ruta + "?nombre=ausente&tamano=10"));
                assertTrue(lista.contains("\"elementos\":[]"));
                assertTrue(lista.contains("\"total\":0"));
            }
            return;
        }

        comprobarQueLibertyUsaLaBaseAislada();
        String clave = "IT-" + UUID.randomUUID();
        String nombreCategoria = clave + "-Categoria";
        String nombreProducto = clave + "-Producto";
        String categoria = id(esperar(201, enviar(CATEGORIAS, "POST",
            "{\"nombre\":\"" + nombreCategoria + "\",\"descripcion\":\"Ficha\"}")));
        esperar(409, enviar(CATEGORIAS, "POST", "{\"nombre\":\"" + nombreCategoria + "\"}"));
        esperar(400, enviar(CATEGORIAS, "POST", "{\"nombre\":\" \"}"));
        String creado = esperar(201, enviar(PRODUCTOS, "POST", producto(nombreProducto, categoria)));
        String producto = id(creado);
        assertTrue(creado.contains("\"creadoEn\":\""));
        assertTrue(creado.contains("\"actualizadoEn\":\""));
        assertTrue(creado.contains("\"categoriaId\":\"" + categoria + "\""));
        assertTrue(creado.contains("12.3456"));
        String filtrado = esperar(200, get(PRODUCTOS + "?categoria_id=" + categoria + "&tamano=1"));
        assertTrue(filtrado.contains(nombreProducto));
        String segunda = esperar(200, get(PRODUCTOS + "?categoria_id=" + categoria + "&pagina=1&tamano=1"));
        assertTrue(segunda.contains("\"elementos\":[]"));
        String existencia = esperar(200, get(PRODUCTOS + "/" + producto + "/existencia"));
        assertTrue(Pattern.compile("\"existencia\":0(?:\\.0+)?[,}]").matcher(existencia).find(), existencia);
        String inventario = buscarFaces("/paginas/Inventario.xhtml", nombreProducto);
        assertTrue(inventario.contains(nombreProducto));
        assertFalse(inventario.contains("Listado no disponible"));
        String desactivado = esperar(200, enviar(PRODUCTOS + "/" + producto + "/estado", "PATCH",
            "{\"activo\":false}"));
        assertTrue(desactivado.contains("\"activo\":false"), desactivado);
        assertTrue(esperar(200, get(PRODUCTOS + "/" + producto)).contains("\"activo\":false"));
        assertTrue(esperar(200, enviar(CATEGORIAS + "/" + categoria, "PUT",
            "{\"nombre\":\"" + nombreCategoria + "\",\"descripcion\":\"Actualizada\"}")).contains("Actualizada"));
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "LIBRERIA_IT_MODO", matches = "escritura")
    void categoriasRestComparteValidacionYPersistencia() throws Exception {
        assertTrue(escritura, "Esta prueba requiere el entorno aislado de escritura");
        comprobarQueLibertyUsaLaBaseAislada();
        String nombre = "REST-Cat-" + UUID.randomUUID();
        String json = "{\"nombre\":\"" + nombre + "\"}";
        esperar(400, enviar(CATEGORIAS, "POST", "{\"nombre\":\"  \"}"));
        esperar(400, enviar(CATEGORIAS, "POST", "{\"nombre\":\"" + "a".repeat(101) + "\"}"));
        String id = id(esperar(201, enviar(CATEGORIAS, "POST", json)));
        esperar(409, enviar(CATEGORIAS, "POST", json));
        esperar(404, enviar(CATEGORIAS + "/" + UUID.randomUUID(), "PUT", json));
        String ruta = CATEGORIAS + "/" + id;
        String editada = nombre + "-editada";
        assertTrue(esperar(200, enviar(ruta, "PUT", "{\"nombre\":\"" + editada + "\"}"))
            .contains(editada));
        assertTrue(esperar(200, enviar(ruta + "/estado", "PATCH", "{\"activo\":false}"))
            .contains("\"activa\":false"));
        esperar(200, enviar(ruta + "/estado", "PATCH", "{\"activo\":true}"));
        assertTrue(esperar(200, get(ruta)).contains("\"activa\":true"));
    }

    private void comprobarQueLibertyUsaLaBaseAislada() throws Exception {
        String puerto = System.getenv("DB_PORT");
        try (var con = DriverManager.getConnection("jdbc:postgresql://127.0.0.1:" + puerto
                + "/libreria?readOnly=true&readOnlyMode=always",
                System.getenv("DB_USER"), System.getenv("DB_PASSWORD"));
             var sql = con.createStatement();
             var ancla = sql.executeQuery("""
                 select id, nombre from comercial.categoria
                 where nombre like 'IT-Cat-%-ancla' order by nombre limit 1
                 """)) {
            assertTrue(ancla.next(), "Ejecuta primero CategoriaCrudIT en el mismo clúster aislado");
            assertTrue(esperar(200, get(CATEGORIAS + "/" + ancla.getString(1))).contains(ancla.getString(2)),
                "Liberty debe consultar la base aislada antes de escribir");
        }
    }

    @Test
    void presentaEstadoVacioTrasEnviarFiltroFaces() throws Exception {
        String parcial = buscarFaces("/paginas/Categorias.xhtml", "sin coincidencia " + UUID.randomUUID());
        assertTrue(parcial.contains("No hay registros"), parcial);
    }

    private static String buscarFaces(String ruta, String filtro) throws Exception {
        String html = esperar(200, get(ruta));
        var estado = VIEW_STATE.matcher(html);
        assertTrue(estado.find(), "Faces entrega un token de estado");

        var campos = Map.of(
            "consulta", "consulta",
            "consulta_SUBMIT", "1",
            "consulta:buscar", "consulta:buscar",
            "consulta:nombre", filtro,
            "consulta:estado", "",
            "jakarta.faces.ViewState", estado.group(1),
            "jakarta.faces.partial.ajax", "true",
            "jakarta.faces.source", "consulta:buscar",
            "jakarta.faces.partial.execute", "consulta:buscar consulta:filtros",
            "jakarta.faces.partial.render", "consulta");
        String formulario = campos.entrySet().stream()
            .map(c -> codificar(c.getKey()) + "=" + codificar(c.getValue()))
            .collect(Collectors.joining("&"));
        var request = solicitud(ruta)
            .header("Content-Type", "application/x-www-form-urlencoded")
            .header("Faces-Request", "partial/ajax")
            .POST(HttpRequest.BodyPublishers.ofString(formulario)).build();
        String parcial = esperar(200, client.send(request, HttpResponse.BodyHandlers.ofString()));
        assertTrue(parcial.contains("<partial-response"), parcial);
        assertFalse(parcial.contains("<error>"));
        return parcial;
    }

    private static String codificar(String texto) {
        return URLEncoder.encode(texto, StandardCharsets.UTF_8);
    }

    private static String producto(String nombre, String categoria) {
        String id = categoria == null ? "null" : "\"" + categoria + "\"";
        return """
            {"categoriaId":%s,"nombre":"%s","unidadMedida":"UNIDAD","precioVenta":12.3456,"controlaExistencias":true}
            """.formatted(id, nombre);
    }

    private static String id(String json) {
        var coincidencia = ID.matcher(json);
        assertTrue(coincidencia.find(), json);
        return coincidencia.group(1);
    }

    private static String esperar(int esperado, HttpResponse<String> respuesta) {
        assertEquals(esperado, respuesta.statusCode(), () -> respuesta.uri() + ": "
            + respuesta.body().substring(0, Math.min(500, respuesta.body().length())));
        return respuesta.body();
    }

    private static HttpResponse<String> get(String ruta) throws Exception {
        return enviar(ruta, "GET", null);
    }

    private static HttpResponse<String> enviar(String ruta, String metodo, String json) throws Exception {
        var request = solicitud(ruta);
        if (json != null) {
            request.header("Content-Type", "application/json");
        }
        return client.send(request.method(metodo, json == null ? HttpRequest.BodyPublishers.noBody()
            : HttpRequest.BodyPublishers.ofString(json)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private static HttpRequest.Builder solicitud(String ruta) {
        return HttpRequest.newBuilder(http.resolve(ruta)).timeout(Duration.ofSeconds(20));
    }
}
