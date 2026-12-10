package sv.edu.ues.libreria.rest;

import java.net.URI;

final class HttpPruebas {
    private HttpPruebas() {
    }

    static URI origen() {
        int puerto = Integer.getInteger("libreria.it.puerto", 9080);
        return URI.create("http://127.0.0.1:" + puerto);
    }
}
