#!/usr/bin/env bash
# Tabla Markdown con la duración de las últimas ejecuciones EXITOSAS de pipeline.yml,
# lista para pegar en el README (sección "Tiempos del pipeline").
# Requiere GitHub CLI autenticado (gh auth login) y jq.
#   Uso: scripts/tiempos-pipeline.sh [N_EJECUCIONES]   (por defecto 3)
set -euo pipefail

N="${1:-3}"
REPO="$(gh repo view --json nameWithOwner -q .nameWithOwner)"

dur() { # segundos -> "Xm YYs"
  printf '%dm %02ds' "$(($1 / 60))" "$(($1 % 60))"
}

echo "| Ejecución | Fecha | Job | Duración |"
echo "|---|---|---|---|"

total_acum=0
cuenta=0
while read -r id fecha; do
  gh api "repos/${REPO}/actions/runs/${id}/jobs" --paginate \
    --jq '.jobs[] | select(.conclusion=="success") | [.name, (((.completed_at|fromdate) - (.started_at|fromdate)) | tostring)] | @tsv' |
  while IFS=$'\t' read -r nombre seg; do
    echo "| #${id} | ${fecha} | ${nombre} | $(dur "$seg") |"
  done
  inicio="$(gh api "repos/${REPO}/actions/runs/${id}" --jq '.run_started_at')"
  fin="$(gh api "repos/${REPO}/actions/runs/${id}" --jq '.updated_at')"
  seg_total="$(jq -n --arg a "$inicio" --arg b "$fin" '(($b|fromdate) - ($a|fromdate))')"
  echo "| #${id} | ${fecha} | **TOTAL (incluye la espera de aprobación)** | **$(dur "$seg_total")** |"
  total_acum=$((total_acum + seg_total))
  cuenta=$((cuenta + 1))
done < <(gh run list --workflow pipeline.yml --branch main --status success --limit "$N" \
           --json databaseId,createdAt --jq '.[] | "\(.databaseId) \(.createdAt[0:10])"')

if [ "$cuenta" -gt 0 ]; then
  echo
  echo "Promedio del total sobre ${cuenta} ejecuciones: $(dur "$((total_acum / cuenta))")"
fi
