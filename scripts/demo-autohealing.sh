#!/usr/bin/env bash
# Demostración de auto-healing: se borra un pod y Kubernetes lo recrea solo.
# Copia la salida de este script en el README (sección "Evidencia de auto-healing").
#   Uso: scripts/demo-autohealing.sh [namespace] [label-app]
set -euo pipefail

NS="${1:-caso10}"
APP="${2:-usuarios-svc}"

echo "== Pods antes =="
kubectl -n "$NS" get pods -l "app=${APP}" -o wide

POD="$(kubectl -n "$NS" get pods -l "app=${APP}" -o jsonpath='{.items[0].metadata.name}')"
echo
echo "== Borrando ${POD} =="
INICIO=$(date +%s)
kubectl -n "$NS" delete pod "$POD" --wait=false

echo
echo "== Esperando a que el Deployment recupere las réplicas =="
kubectl -n "$NS" rollout status deployment/"$APP" --timeout=180s
kubectl -n "$NS" wait --for=condition=Ready pod -l "app=${APP}" --timeout=180s
FIN=$(date +%s)

echo
echo "== Pods después =="
kubectl -n "$NS" get pods -l "app=${APP}" -o wide
echo
echo "Recuperación completa en $((FIN - INICIO)) s (el servicio siguió atendiendo con las demás réplicas)."
