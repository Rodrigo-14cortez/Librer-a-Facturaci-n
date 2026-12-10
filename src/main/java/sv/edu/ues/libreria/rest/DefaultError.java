package sv.edu.ues.libreria.rest;

import java.util.Map;

public record DefaultError(int estado, String mensaje, Map<String, String> campos) {
}
