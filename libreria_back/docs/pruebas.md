# Pruebas

`mvn clean verify` compila con Java 21, ejecuta JUnit y Mockito y crea el WAR. Los informes están en `target/surefire-reports`, `target/failsafe-reports` y `target/site/jacoco/index.html`.

## Lecturas con la conexión habitual

Inicia Liberty con `mvn liberty:dev`. La suite de consulta usa salud, listados REST y búsquedas Faces sin guardar.

```sh
LIBRERIA_IT_CONSULTA=true mvn -Dit.test=LibertyConsultaIT failsafe:integration-test failsafe:verify
```

## Escrituras en PostgreSQL aislado

1. Usa el clúster de pruebas aislado, el esquema de referencia y un puerto dedicado distinto de 5432. La base aislada lleva la marca `libreria.integration_fixture=on`.
2. Inicia la única instancia Liberty en 9080 con el archivo de conexión aislada mediante `mvn -DserverEnvFile=/ruta/al/server.env-aislado liberty:dev`.
3. Proporciona a Maven las variables JDBC del clúster aislado. Ejecuta primero CategoriaCrudIT, que crea la categoría de control solo tras comprobar la marca aislada. Las demás suites verifican esa categoría por HTTP antes de cualquier escritura.

```sh
LIBRERIA_IT_CATEGORIAS=true mvn -Dit.test=CategoriaCrudIT failsafe:integration-test failsafe:verify
LIBRERIA_IT_MODO=escritura mvn -Dit.test=ComercialIT,LibertyIT failsafe:integration-test failsafe:verify
```

Las pruebas HTTP no requieren un administrador. Registran los responsables CAJA de prueba únicamente en el clúster aislado. Cubren alta, edición, estado, paginación, claves foráneas, concurrencia e idempotencia de existencias, ventas y cobros. Las pruebas unitarias de los filtros cubren localización, origen y exigencia de autenticación cuando se deshabilita el acceso de desarrollo.

Usa los objetivos de Failsafe con Liberty activo para evitar el redespliegue del WAR durante las peticiones. Al terminar, detén Liberty, limpia los artefactos y vuelve a iniciarlo con el `server.env` habitual.

Si mantienes el servidor habitual en funcionamiento, arranca la instancia de pruebas con un directorio de servidor y una conexión JDBC aislados. Usa otro puerto HTTP de loopback y agrega `-Dlibreria.it.puerto=<puerto>` a los comandos de Failsafe. El valor predeterminado sigue siendo 9080. Las comprobaciones de la marca del clúster y la categoría de control siguen aplicando.
