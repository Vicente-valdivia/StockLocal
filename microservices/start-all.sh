#!/usr/bin/env bash
# Levanta los 3 microservicios (requiere JDK 17+). Ctrl+C los detiene a todos.
cd "$(dirname "$0")"
trap 'kill 0' EXIT
./gradlew :auth-service:bootRun &
./gradlew :inventory-service:bootRun &
./gradlew :dispatch-service:bootRun &
wait
