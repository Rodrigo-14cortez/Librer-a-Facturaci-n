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
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "LIBRERIA_IT_CATEGORIAS", matches = "true")
class CategoriaCrudIT {
    private static final String ORIGEN = HttpPruebas.origen().toString();
    private static final String PAGINA = "/paginas/Categorias.xhtml";
    private static final String API = "/api/categorias";
    private static final Pattern ESTADO_HTML = Pattern.compile("name=\"jakarta.faces.ViewState\"[^>]*value=\"([^\"]+)\"");
    private static final Pattern ESTADO_AJAX = Pattern.compile(
        "(?s)<update id=\"[^\"]*jakarta\\.faces\\.ViewState[^\"]*\"><!\\[CDATA\\[(.*?)\\]\\]></update>");
    private static final Pattern ID = Pattern.compile("\"id\"\\s*:\\s*\"([a-f0-9-]{36})\"");

    private final HttpClient cliente = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
        .cookieHandler(new CookieManager()).connectTimeout(Duration.ofSeconds(5)).build();
    private String estadoJs;
    private final String prefijo = "IT-Cat-" + UUID.randomUUID();

    @Test
    void ejecutaCrudFacesYPersistenciaEnPostgresAislado() throws Exception {
        String idAncla = comprobarBaseAislada();
        assertTrue(get(API + "/" + idAncla).contains(prefijo + "-ancla"),
            "Liberty debe consultar la misma base aislada antes de probar escrituras");
        assertTrue(get("/api/health/db").contains("\"UP\""));
        assertEquals(403, enviar(solicitud(API).header("Content-Type", "application/json")
            .header("Origin", "http://127.0.0.1:8080")
            .POST(HttpRequest.BodyPublishers.ofString("{\"nombre\":\"Bloqueado\"}")).build()).statusCode());

        cargarPagina();
        assertTrue(nueva().contains("categoriaDialogo"));
        assertTrue(guardar("", "").contains("obligatorio"));
        String longitud = guardar("a".repeat(101), "");
        assertTrue(longitud.contains("100 caracteres"), longitud);
        String nombre = prefijo + "-primera";
        assertTrue(guardar("  " + nombre + "  ", "Descripción inicial").contains("Categoría registrada."));
        String id = primerId(get(API + "?nombre=" + nombre));
        assertTrue(get(API + "/" + id).contains("Descripción inicial"));

        nueva();
        assertTrue(guardar(nombre, "").contains("Ya existe una categoría con ese nombre"));
        post("edicion:cancelar", "edicion", "edicion:cancelar", "edicion:campos", Map.of(), ORIGEN);

        get(API + "/" + id);
        String tabla = buscar(nombre, "true");
        var editar = boton(tabla, "editar");
        assertTrue(post(editar, "consulta", editar, "edicion:dialogo consulta:mensajes", Map.of(), ORIGEN)
            .contains("Descripción inicial"));
        String modificado = prefijo + "-editada";
        assertTrue(guardar(modificado, "Descripción final").contains("Categoría actualizada."));
        assertTrue(get(API + "/" + id).contains("Descripción final"));
        cant(API + "?nombre=" + nombre, 0);

        tabla = buscar(modificado, "true");
        assertTrue(tabla.contains("¿Desactivar esta categoría?"));
        var cambiar = boton(tabla, "estadoFila");
        assertTrue(post(cambiar, "consulta", cambiar, "consulta:mensajes", Map.of(), ORIGEN)
            .contains("Categoría desactivada."));
        assertTrue(get(API + "/" + id).contains("\"activa\":false"));
        cant(API + "?nombre=" + modificado + "&activa=true", 0);
        cant(API + "?nombre=" + modificado + "&activa=false", 1);

        tabla = buscar(modificado, "false");
        assertTrue(tabla.contains("¿Activar esta categoría?"));
        cambiar = boton(tabla, "estadoFila");
        assertTrue(post(cambiar, "consulta", cambiar, "consulta:mensajes", Map.of(), ORIGEN)
            .contains("Categoría activada."));
        assertTrue(get(API + "/" + id).contains("\"activa\":true"));
        cant(API + "?nombre=" + prefijo + "&activa=true&tamano=1", 2);
        assertFalse(get(API + "?nombre=" + prefijo + "&activa=true&tamano=1&pagina=0").contains("\"elementos\":[]"));
        assertFalse(get(API + "?nombre=" + prefijo + "&activa=true&tamano=1&pagina=1").contains("\"elementos\":[]"));
        assertTrue(get(API + "?nombre=" + prefijo + "&activa=true&tamano=1&pagina=2").contains("\"elementos\":[]"));

        nueva();
        String prohibida = prefijo + "-otro-origen";
        assertTrue(post("edicion:guardar", "edicion", "edicion:guardar edicion:campos", "edicion:campos",
            Map.of("edicion:nombre", prohibida, "edicion:descripcion", ""), "http://127.0.0.1:8080")
            .contains("deshabilitadas"));
        cant(API + "?nombre=" + prohibida, 0);
    }

    private String comprobarBaseAislada() throws Exception {
        assertEquals("127.0.0.1", System.getenv("DB_HOST"));
        int puerto = Integer.parseInt(System.getenv("DB_PORT"));
        assertNotEquals(5432, puerto, "La instancia compartida queda excluida");
        try (var con = DriverManager.getConnection("jdbc:postgresql://127.0.0.1:" + puerto + "/libreria",
                System.getenv("DB_USER"), System.getenv("DB_PASSWORD"));
             var sql = con.createStatement();
             var marca = sql.executeQuery("select current_setting('libreria.integration_fixture', true)")) {
            assertTrue(marca.next());
            assertEquals("on", marca.getString(1), "Se requiere la marca del clúster de pruebas");
            try (var ps = con.prepareStatement("insert into comercial.categoria(nombre) values (?) returning id")) {
                ps.setString(1, prefijo + "-ancla");
                try (var filas = ps.executeQuery()) {
                    assertTrue(filas.next());
                    return filas.getString(1);
                }
            }
        }
    }

    private void cargarPagina() throws Exception {
        var estado = ESTADO_HTML.matcher(get(PAGINA));
        assertTrue(estado.find(), "El formulario Faces debe renderizar ViewState");
        estadoJs = estado.group(1);
    }

    private String nueva() throws Exception {
        return post("consulta:nueva", "consulta", "consulta:nueva", "edicion:dialogo consulta:mensajes", Map.of(), ORIGEN);
    }

    private String guardar(String nombre, String descripcion) throws Exception {
        return post("edicion:guardar", "edicion", "edicion:guardar edicion:campos", "edicion:campos",
            Map.of("edicion:nombre", nombre, "edicion:descripcion", descripcion), ORIGEN);
    }

    private String buscar(String nombre, String activa) throws Exception {
        return post("consulta:buscar", "consulta", "consulta:buscar consulta:filtros", "consulta",
            Map.of("consulta:nombre", nombre, "consulta:estado", activa), ORIGEN);
    }

    private String post(String fuente, String form, String ejecutar, String render, Map<String, String> extras,
                        String origen) throws Exception {
        var campos = new HashMap<>(extras);
        campos.put(form + "_SUBMIT", "1");
        campos.put(fuente, fuente);
        campos.put("jakarta.faces.source", fuente);
        campos.put("jakarta.faces.ViewState", estadoJs);
        campos.put("jakarta.faces.partial.ajax", "true");
        campos.put("jakarta.faces.partial.execute", ejecutar);
        campos.put("jakarta.faces.partial.render", render);
        String cuerpo = campos.entrySet().stream().map(e -> encode(e.getKey()) + "=" + encode(e.getValue()))
            .collect(Collectors.joining("&"));
        var respuesta = enviar(solicitud(PAGINA).header("Content-Type", "application/x-www-form-urlencoded")
            .header("Faces-Request", "partial/ajax").header("Origin", origen)
            .POST(HttpRequest.BodyPublishers.ofString(cuerpo)).build());
        assertEquals(200, respuesta.statusCode(), fuente);
        assertFalse(respuesta.body().contains("<error>"), fuente);
        var estado = ESTADO_AJAX.matcher(respuesta.body());
        if (estado.find()) {
            estadoJs = estado.group(1);
        }
        return respuesta.body();
    }

    private String get(String ruta) throws Exception {
        var respuesta = enviar(solicitud(ruta).GET().build());
        assertEquals(200, respuesta.statusCode(), ruta);
        return respuesta.body();
    }

    private void cant(String ruta, int total) throws Exception {
        assertTrue(get(ruta).contains("\"total\":" + total), ruta);
    }

    private static String boton(String html, String accion) {
        var boton = Pattern.compile("id=\"(consulta:tabla:\\d+:" + accion + ")\"").matcher(html);
        assertTrue(boton.find(), "Se esperaba la acción " + accion);
        return boton.group(1);
    }

    private static String primerId(String json) {
        var id = ID.matcher(json);
        assertTrue(id.find(), json);
        return id.group(1);
    }

    private static String encode(String texto) {
        return URLEncoder.encode(texto, StandardCharsets.UTF_8);
    }

    private static HttpRequest.Builder solicitud(String ruta) {
        return HttpRequest.newBuilder(URI.create(ORIGEN + ruta)).timeout(Duration.ofSeconds(20));
    }

    private HttpResponse<String> enviar(HttpRequest request) throws Exception {
        return cliente.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
