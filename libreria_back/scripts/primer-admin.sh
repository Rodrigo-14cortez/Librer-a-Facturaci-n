#!/bin/sh
set -eu

cd "$(dirname "$0")/.."
if [ ! -t 0 ] || [ ! -t 1 ]; then
    printf '%s\n' 'Abre una terminal interactiva para ingresar la contraseña de forma privada.'
    exit 1
fi
mvn -q compile dependency:build-classpath -Dmdep.outputFile=target/primer-admin-classpath.txt
exec java -cp "target/classes:$(cat target/primer-admin-classpath.txt)" scripts/PrimerAdministrador.java "$@"
