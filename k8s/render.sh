#!/usr/bin/env bash
# EP3 · IE2 — Genera los manifiestos finales en k8s/output/ reemplazando
# ${IMAGE}, ${APP_VERSION} y ${GIT_SHA}. Lo usa el pipeline (job deploy-eks).
# Uso local (solo para revisar, no para desplegar a mano):
#   IMAGE=usuarios-svc:local APP_VERSION=local GIT_SHA=local ./k8s/render.sh
set -euo pipefail

: "${IMAGE:?Falta la variable IMAGE}"
APP_VERSION="${APP_VERSION:-local}"
GIT_SHA="${GIT_SHA:-local}"

DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
OUT="$DIR/output"
rm -rf "$OUT" && mkdir -p "$OUT"

for f in namespace deployment service hpa; do
  sed -e "s#\${IMAGE}#${IMAGE}#g" \
      -e "s#\${APP_VERSION}#${APP_VERSION}#g" \
      -e "s#\${GIT_SHA}#${GIT_SHA}#g" \
      "$DIR/$f.yaml" > "$OUT/$f.yaml"
done

if grep -n '\${' "$OUT"/*.yaml; then
  echo "ERROR: quedaron variables sin reemplazar" >&2
  exit 1
fi
echo "Manifiestos generados en $OUT con imagen $IMAGE"
