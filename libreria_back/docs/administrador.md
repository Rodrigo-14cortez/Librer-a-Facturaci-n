# Autenticación para un futuro despliegue

El desarrollo actual usa exclusivamente HTTP en `127.0.0.1:9080`, sin inicio de sesión. Las instrucciones de esta página quedan reservadas a una etapa futura con TLS y autorización para crear la primera cuenta. La navegación local y los CRUD admiten responsables CAJA registrados manualmente en Usuarios.

## Crear la cuenta

Con Liberty iniciado mediante `mvn liberty:dev`, abre una terminal interactiva en el proyecto y ejecuta:

```sh
./scripts/primer-admin.sh
```

El asistente solicita el nombre y correo de la persona que administrará el sistema. Pide la contraseña dos veces sin eco. Usa el mismo `PasswordService` del backend, con bcrypt de coste 12, sal aleatoria, un mínimo de 12 caracteres y un máximo de 72 bytes UTF-8.

Antes de escribir, el asistente solicita la confirmación `CREAR`. Usa las credenciales JDBC del `server.env` local y se limita a PostgreSQL `libreria` en `127.0.0.1:5432`. Dentro de una transacción, comprueba con bloqueo que todavía no existe un ADMIN activo e inserta mediante parámetros en `comercial.usuario`. PostgreSQL asigna el UUID y la fecha de creación. El programa mantiene la contraseña y el hash en memoria y jamás los imprime. Maven y Liberty no ejecutan el asistente durante el arranque.

El asistente verifica por HTTPS las páginas Compras, Ventas, Pagos y Usuarios. Solo deja las rutas y estados en `target/primer-admin-verificacion.txt`. Si la cuenta ya existe, ejecuta el modo de verificación y vuelve a ingresar la contraseña sin eco:

```sh
./scripts/primer-admin.sh --verificar
```

## Certificado HTTPS local

Liberty sirve HTTP en `127.0.0.1:9080` y HTTPS en `127.0.0.1:9443`. Para Safari usa el nombre `localhost`. El almacén PKCS#12 se guarda en `src/main/liberty/config/resources/security/key.p12`, el certificado público en `localhost.pem` del mismo directorio y la contraseña del almacén en `server.env` como `keystore_password`. Los tres archivos quedan fuera de Git. El plugin de Liberty copia los recursos al iniciar, por lo que limpiar `target` conserva la identidad TLS. [Configuración TLS predeterminada de Open Liberty](https://openliberty.io/docs/latest/reference/feature/transportSecurity-1.0.html)

Si configuras otro Mac, genera un certificado local con RSA de al menos 2048 bits, SHA-256, vigencia de 365 días, SAN `localhost` y EKU `serverAuth`. Usa el mismo secreto local en el almacén y en `server.env`. El certificado público se puede exportar con `keytool -exportcert -rfc`. [Requisitos de Apple para certificados TLS](https://support.apple.com/en-sa/103769)

En macOS, cualquier cambio de confianza requiere la autorización de la persona titular. La confianza se aplica al certificado público de Librería para TLS de `localhost` en el llavero de usuario. Se puede verificar con:

```sh
security verify-cert -c src/main/liberty/config/resources/security/localhost.pem -p ssl -s localhost
```

Para retirar la confianza, localiza el certificado por su huella en Acceso a Llaveros. [Configuración de confianza de certificados en macOS](https://support.apple.com/en-au/guide/mac-help/mchlp2824/mac)

## Entrar desde Safari

Abre [Compras](https://localhost:9443/paginas/Compras.xhtml) e ingresa el correo y la contraseña en el diálogo de inicio de sesión de Safari. El mismo acceso cubre [Ventas](https://localhost:9443/paginas/Ventas.xhtml), [Pagos](https://localhost:9443/paginas/Pagos.xhtml) y [Usuarios](https://localhost:9443/paginas/Usuarios.xhtml).

HTTP Basic se usa sobre TLS y consulta en cada petición que el usuario esté activo y tenga el rol requerido. Una cuenta ADMIN puede gestionar usuarios y asignar contraseñas desde Usuarios.
