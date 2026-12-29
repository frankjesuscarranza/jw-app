#!/usr/bin/env bash
# Pone el servidor a la par con la rama main de este repositorio. Lo lanza cron cada
# pocos minutos y no hace nada si no ha cambiado lo que se despliega.
#
#   actualizar.sh           comprueba y, si hay cambios, reconstruye
#   actualizar.sh --ya      reconstruye aunque no los haya
#
# Se ejecuta desde un clon del repositorio (por defecto ~/jw-app) y despliega en
# JW_API_DIR (por defecto ~/jw-api), donde están src/ (el clon de jw-api) y .env.
# src/ no se toca: es código de otros y se actualiza a mano, mirando qué trae.
set -uo pipefail

avisar() { echo "$(date '+%F %T') $*"; }

responde() {
  for _ in $(seq 30); do
    docker exec jw-api node -e \
      "fetch('http://127.0.0.1:3000/').then(r => process.exit(r.ok ? 0 : 1), () => process.exit(1))" \
      >/dev/null 2>&1 && return 0
    sleep 2
  done
  return 1
}

# Dentro de una función: git puede cambiar este archivo mientras se ejecuta.
principal() {
  local repo destino firma estado=.desplegado fallo=.fallido
  repo=$(cd "$(dirname "$0")/.." && pwd)
  destino=${JW_API_DIR:-$HOME/jw-api}
  cd "$destino" || exit 1
  exec 9>.actualizar.lock
  flock -n 9 || exit 0

  # Sin red se queda como está y se prueba en la próxima.
  git -C "$repo" fetch -q --depth 1 origin main || { avisar "sin conexión con el repositorio"; exit 0; }
  git -C "$repo" reset -q --hard origin/main || exit 1

  # Solo cuenta lo que entra en la imagen: un cambio en la app no reconstruye nada.
  firma=$(git -C "$repo" ls-tree HEAD:servidor Dockerfile compose.yaml .dockerignore extra | sha256sum | cut -d' ' -f1)
  if [ "${1:-}" != --ya ]; then
    [ "$(cat $estado 2>/dev/null)" = "$firma" ] && exit 0
    # Lo que ya falló no se reintenta hasta pasadas seis horas, o hasta que cambie.
    [ "$(cat $fallo 2>/dev/null)" = "$firma" ] && [ -n "$(find $fallo -mmin -360)" ] && exit 0
  fi

  avisar "desplegando $(git -C "$repo" log -1 --format='%h %s')"
  rm -rf extra.nuevo && cp -r "$repo/servidor/extra" extra.nuevo || exit 1
  rm -rf extra && mv extra.nuevo extra
  cp "$repo"/servidor/{Dockerfile,compose.yaml,.dockerignore,README.md} .

  local hay_anterior=
  docker tag jw-api-api:latest jw-api-api:anterior 2>/dev/null && hay_anterior=si

  # Se construye con el servidor en marcha: si no compila, sigue el que estaba.
  if ! docker compose -p jw-api build -q; then
    echo "$firma" > $fallo
    avisar "no compila: sigue la versión anterior"
    exit 1
  fi
  if docker compose -p jw-api up -d && responde; then
    echo "$firma" > $estado
    rm -f $fallo
    avisar "listo"
  else
    echo "$firma" > $fallo
    if [ -n "$hay_anterior" ]; then
      docker tag jw-api-api:anterior jw-api-api:latest
      docker compose -p jw-api up -d --no-build
    fi
    avisar "la nueva no responde: se ha vuelto a la anterior"
    exit 1
  fi
  docker image prune -f --filter label=com.docker.compose.project=jw-api >/dev/null
}

principal "$@"
exit
