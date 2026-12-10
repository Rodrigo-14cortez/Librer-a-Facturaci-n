package sv.edu.ues.libreria.rest;

import java.util.List;

public record Pagina<T>(List<T> elementos, long total, int pagina, int tamano) implements java.io.Serializable {
}
