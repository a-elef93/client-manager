#!/bin/sh
set -eu
cd "$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
if [ ! -f target/client-license-manager.jar ]; then
  printf '%s\n' 'Build first with: mvn clean verify' >&2
  exit 1
fi
if [ -n "${JAVA_HOME:-}" ]; then
  exec "$JAVA_HOME/bin/java" -jar target/client-license-manager.jar "$@"
fi
exec java -jar target/client-license-manager.jar "$@"
