package sv.edu.ues.libreria.entity;

import jakarta.persistence.Column;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MapeosTest {
    private static final List<Class<?>> COMERCIALES = List.of(Usuario.class, Categoria.class,
        Producto.class, Cliente.class, Proveedor.class, Venta.class, VentaDetalle.class, Pago.class,
        Compra.class, CompraDetalle.class, MovimientoInventario.class);

    @Test
    void entidadesComercialesIdentificanSuEsquema() {
        for (var tipo : COMERCIALES) {
            assertEquals("comercial", tipo.getAnnotation(Table.class).schema());
        }
    }

    @Test
    void mapeosComercialesCoincidenConLasColumnasDelSql() throws Exception {
        String ddl = Files.readString(Path.of("database", "01_esquema_inicial.sql"));
        var columnasSql = Pattern.compile("(?m)^ {4}([a-z_]+) (?:UUID|VARCHAR|TEXT|BOOLEAN|TIMESTAMPTZ|BIGINT|NUMERIC)\\b");

        for (var tipo : COMERCIALES) {
            var tabla = tipo.getAnnotation(Table.class);
            var bloque = Pattern.compile("(?ms)^CREATE TABLE IF NOT EXISTS comercial\\."
                + tabla.name() + " \\(\\R(.*?)^\\);").matcher(ddl);
            assertTrue(bloque.find(), tabla.name());
            var esperadas = new HashSet<String>();
            columnasSql.matcher(bloque.group(1)).results().forEach(columna -> esperadas.add(columna.group(1)));

            var mapeadas = new HashSet<String>();
            for (var campo : tipo.getDeclaredFields()) {
                if (Modifier.isStatic(campo.getModifiers()) || campo.isAnnotationPresent(OneToMany.class)) {
                    continue;
                }
                var relacion = campo.getAnnotation(JoinColumn.class);
                var columna = campo.getAnnotation(Column.class);
                if (relacion != null) {
                    mapeadas.add(relacion.name());
                } else {
                    mapeadas.add(columna == null || columna.name().isEmpty() ? campo.getName() : columna.name());
                }
            }
            assertEquals(esperadas, mapeadas, tabla.name());
        }
    }

    @Test
    void columnasIdentityCalculadasYFechasInicialesNoSeEscriben() throws Exception {
        for (var tipo : List.of(Venta.class, Compra.class)) {
            verificarGenerada(tipo, "numeroInterno", Long.class);
        }
        for (var tipo : List.of(VentaDetalle.class, CompraDetalle.class)) {
            verificarGenerada(tipo, "totalLinea", BigDecimal.class);
        }
        verificarGenerada(Producto.class, "creadoEn", OffsetDateTime.class);
        assertFalse(Producto.class.getDeclaredField("actualizadoEn").getAnnotation(Column.class).insertable());
        assertEquals("venta", Venta.class.getDeclaredField("detalles").getAnnotation(OneToMany.class).mappedBy());
        assertEquals("compra", Compra.class.getDeclaredField("detalles").getAnnotation(OneToMany.class).mappedBy());
    }

    private void verificarGenerada(Class<?> tipo, String nombre, Class<?> campo) throws Exception {
        var atributo = tipo.getDeclaredField(nombre);
        var columna = atributo.getAnnotation(Column.class);
        assertEquals(campo, atributo.getType());
        assertFalse(columna.insertable());
        assertFalse(columna.updatable());
    }
}
