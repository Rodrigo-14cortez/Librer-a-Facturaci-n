package sv.edu.ues.libreria.rest;

import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "LIBRERIA_IT_CONSULTA", matches = "true")
class LibertyConsultaIT {
    private static final URI LIBERTY = URI.create("http://127.0.0.1:9080/");
    private static final Pattern VIEW_STATE = Pattern.compile("name=\"jakarta.faces.ViewState\"[^>]*value=\"([^\"]+)\"");
    private final HttpClient cliente = HttpClient.newBuilder()
        .version(HttpClient.Version.HTTP_1_1)
        .cookieHandler(new CookieManager()).connectTimeout(Duration.ofSeconds(5)).build();

    @Test
    void healthConfirmaJpaYPostgreSqlLibreria() throws Exception {
        assertTrue(get("/api/health").contains("\"UP\""));
        assertTrue(get("/api/health/db").contains("\"UP\""));
    }

    @ParameterizedTest
    @ValueSource(strings = {"categorias", "productos"})
    void restDevuelveUnaPaginaVaciaParaUnFiltroSinCoincidencias(String recurso) throws Exception {
        String consulta = get("/api/" + recurso + "?nombre=" + filtroSinCoincidencias() + "&tamano=10")
            .replaceAll("\\s+", "");
        assertTrue(consulta.contains("\"elementos\":[]"));
        assertTrue(consulta.contains("\"total\":0"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Categorias", "Productos", "Clientes", "Proveedores", "Inventario"})
    void facesConsultaElListadoYAplicaLaBusqueda(String pagina) throws Exception {
        String ruta = "/paginas/" + pagina + ".xhtml";
        String html = get(ruta);
        assertTrue(html.contains("consulta:tabla"));
        assertFalse(html.contains("Listado no disponible"), () -> pagina + " informó un fallo en la consulta inicial");

        var estado = VIEW_STATE.matcher(html);
        assertTrue(estado.find(), "Faces debe entregar un token de estado");
        String filtro = filtroSinCoincidencias();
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
            "jakarta.faces.partial.render", "consulta"
        );
        String formulario = campos.entrySet().stream()
            .map(campo -> codificar(campo.getKey()) + "=" + codificar(campo.getValue()))
            .collect(Collectors.joining("&"));

        // El postback invoca únicamente la búsqueda de Faces.
        var buscar = solicitud(ruta)
            .header("Content-Type", "application/x-www-form-urlencoded")
            .header("Faces-Request", "partial/ajax")
            .POST(HttpRequest.BodyPublishers.ofString(formulario))
            .build();
        String respuesta = cuerpo(buscar);
        assertTrue(respuesta.contains("<partial-response"));
        assertFalse(respuesta.contains("<error>"));
        assertTrue(respuesta.contains("value=\"" + filtro + "\""),
            () -> pagina + " debe conservar el filtro enviado");
        assertTrue(respuesta.contains("No hay registros para estos filtros."),
            () -> pagina + " debe mostrar el estado vacío después de buscar");
    }

    private String get(String destino) throws Exception {
        return cuerpo(solicitud(destino).GET().build());
    }

    private static HttpRequest.Builder solicitud(String destino) {
        return HttpRequest.newBuilder(LIBERTY.resolve(destino)).timeout(Duration.ofSeconds(20));
    }

    private String cuerpo(HttpRequest solicitud) throws Exception {
        var respuesta = cliente.send(solicitud, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, respuesta.statusCode(), () -> solicitud.uri() + " devolvió HTTP " + respuesta.statusCode());
        return respuesta.body();
    }

    private static String filtroSinCoincidencias() {
        return "verificar-" + UUID.randomUUID();
    }

    private static String codificar(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8);
    }
}
