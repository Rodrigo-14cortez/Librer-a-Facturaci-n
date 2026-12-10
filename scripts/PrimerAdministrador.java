import java.io.Console;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.cert.CertificateFactory;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import sv.edu.ues.libreria.control.PasswordService;

class PrimerAdministrador {
    private static final Path CONFIG = Path.of("src/main/liberty/config");
    private static final Path INFORME = Path.of("target/primer-admin-verificacion.txt");
    private static final URI LIBERTY = URI.create("https://localhost:9443/");

    public static void main(String[] args) throws Exception {
        Console consola = System.console();
        if (consola == null) {
            throw new IllegalStateException("Ejecuta el asistente en una terminal interactiva.");
        }
        boolean soloVerificar = args.length == 1 && "--verificar".equals(args[0]);
        if (args.length != 0 && !soloVerificar) {
            throw new IllegalArgumentException("Uso: scripts/primer-admin.sh [--verificar]");
        }
        String nombre = soloVerificar ? null : requerido(consola.readLine("Nombre del administrador: "), 120);
        String correo = requerido(consola.readLine("Correo del administrador: "), 180);
        if (!correo.matches("[^@:\\s]+@[^@:\\s]+\\.[^@:\\s]+")) {
            throw new IllegalArgumentException("Usa una dirección de correo válida.");
        }
        char[] clave = consola.readPassword("Contraseña (la terminal no la muestra): ");
        char[] repetir = null;
        try {
            if (clave == null) {
                return;
            }
            Files.deleteIfExists(INFORME);
            if (!soloVerificar) {
                repetir = consola.readPassword("Repite la contraseña: ");
                if (!Arrays.equals(clave, repetir)) {
                    throw new IllegalArgumentException("Las contraseñas no coinciden.");
                }
                String hash = new PasswordService().generar(clave);
                String confirmacion = consola.readLine(
                    "Se creará %s como ADMIN en libreria. Escribe CREAR para confirmar: ", correo);
                if (!"CREAR".equals(confirmacion)) {
                    consola.printf("Operación cancelada.%n");
                    return;
                }
                crear(nombre, correo, hash);
                consola.printf("Cuenta ADMIN creada.%n");
            }
            verificar(correo, clave, consola);
        } catch (SQLException ex) {
            throw new IOException("PostgreSQL rechazó la operación. Código SQLSTATE " + ex.getSQLState());
        } finally {
            if (clave != null) {
                Arrays.fill(clave, '\0');
            }
            if (repetir != null) {
                Arrays.fill(repetir, '\0');
            }
        }
    }

    private static String requerido(String valor, int maximo) {
        if (valor == null || valor.isBlank() || valor.strip().codePointCount(0, valor.strip().length()) > maximo) {
            throw new IllegalArgumentException("Completa el campo con hasta " + maximo + " caracteres.");
        }
        return valor.strip();
    }

    private static void crear(String nombre, String correo, String hash) throws Exception {
        var datos = new HashMap<String, String>();
        for (String linea : Files.readAllLines(CONFIG.resolve("server.env"))) {
            int separador = linea.indexOf('=');
            if (separador > 0 && !linea.startsWith("#")) {
                datos.put(linea.substring(0, separador), linea.substring(separador + 1));
            }
        }
        if (!"127.0.0.1".equals(datos.get("DB_HOST")) || !"5432".equals(datos.get("DB_PORT"))
            || !"libreria".equals(datos.get("DB_NAME"))) {
            throw new IllegalStateException("El asistente está reservado a libreria en 127.0.0.1:5432.");
        }

        Class.forName("org.postgresql.Driver");
        try (var conexion = DriverManager.getConnection("jdbc:postgresql://127.0.0.1:5432/libreria",
                datos.get("DB_USER"), datos.get("DB_PASSWORD"))) {
            conexion.setAutoCommit(false);
            try (var sql = conexion.createStatement()) {
                sql.execute("SET LOCAL lock_timeout = '5s'");
                sql.execute("LOCK TABLE comercial.usuario IN SHARE ROW EXCLUSIVE MODE");
                try (var existe = sql.executeQuery("""
                    SELECT EXISTS (SELECT 1 FROM comercial.usuario WHERE activo AND rol = 'ADMIN')
                    """)) {
                    if (existe.next() && existe.getBoolean(1)) {
                        throw new IllegalStateException("Ya existe una cuenta ADMIN activa. Usa la pantalla Usuarios.");
                    }
                }
            }
            try (var insertar = conexion.prepareStatement("""
                INSERT INTO comercial.usuario (nombre, correo, password_hash, rol, activo)
                VALUES (?, ?, ?, 'ADMIN', TRUE)
                """)) {
                insertar.setString(1, nombre);
                insertar.setString(2, correo);
                insertar.setString(3, hash);
                insertar.executeUpdate();
            }
            conexion.commit();
        }
    }

    private static void verificar(String correo, char[] clave, Console consola) throws Exception {
        var certificados = KeyStore.getInstance(KeyStore.getDefaultType());
        certificados.load(null);
        try (var pem = Files.newInputStream(CONFIG.resolve("resources/security/localhost.pem"))) {
            certificados.setCertificateEntry("libreria-local",
                CertificateFactory.getInstance("X.509").generateCertificate(pem));
        }
        var confianza = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        confianza.init(certificados);
        var tls = SSLContext.getInstance("TLS");
        tls.init(null, confianza.getTrustManagers(), null);
        var cliente = HttpClient.newBuilder().sslContext(tls).connectTimeout(Duration.ofSeconds(5)).build();

        char[] usuarioYClave = new char[correo.length() + 1 + clave.length];
        correo.getChars(0, correo.length(), usuarioYClave, 0);
        usuarioYClave[correo.length()] = ':';
        System.arraycopy(clave, 0, usuarioYClave, correo.length() + 1, clave.length);
        var credencial = StandardCharsets.UTF_8.encode(java.nio.CharBuffer.wrap(usuarioYClave));
        Arrays.fill(usuarioYClave, '\0');
        var bytes = new byte[credencial.remaining()];
        credencial.get(bytes);
        String autorizacion;
        try {
            autorizacion = "Basic " + Base64.getEncoder().encodeToString(bytes);
        } finally {
            Arrays.fill(bytes, (byte) 0);
            if (credencial.hasArray()) {
                Arrays.fill(credencial.array(), (byte) 0);
            }
        }

        var resultados = new ArrayList<String>();
        for (String pagina : new String[]{"Compras", "Ventas", "Pagos", "Usuarios"}) {
            var solicitud = HttpRequest.newBuilder(LIBERTY.resolve("paginas/" + pagina + ".xhtml"))
                .header("Authorization", autorizacion).timeout(Duration.ofSeconds(10)).GET().build();
            var respuesta = cliente.send(solicitud, HttpResponse.BodyHandlers.ofString());
            boolean correcto = respuesta.statusCode() == 200
                && respuesta.body().contains("consulta:tabla")
                && !respuesta.body().contains("Listado no disponible");
            String resultado = "%s: HTTP %d%s".formatted(pagina, respuesta.statusCode(),
                correcto ? ", XHTML y consulta correctos" : ", acceso pendiente");
            consola.printf("%s%n", resultado);
            resultados.add(resultado);
        }
        Files.write(INFORME, resultados, StandardCharsets.UTF_8);
        if (resultados.stream().anyMatch(resultado -> resultado.endsWith("acceso pendiente"))) {
            throw new IOException("Al menos una página no pudo completar la consulta.");
        }
    }
}
