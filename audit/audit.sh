#!/usr/bin/env bash
# =============================================================================
# EP3 · IE5 — Auditoría propia de cumplimiento
#
# Revisa 5 políticas y termina con exit 1 si CUALQUIERA falla (frena el
# pipeline). Siempre ejecuta todas para mostrar el panorama completo.
#
#   P1  No hay secretos en el repositorio (ni en el historial)  → gitleaks
#   P2  No hay dependencias con vulnerabilidades CRÍTICAS        → snyk (respeta .snyk)
#   P3  La imagen no corre como root y tiene HEALTHCHECK         → Dockerfile
#   P4  Los pods corren sin root, con límites y sin :latest      → k8s/
#   P5  No se versionan llaves, certificados ni archivos .env    → git ls-files
#
# Uso local:  bash audit/audit.sh   (requiere gitleaks y snyk instalados, y SNYK_TOKEN)
# =============================================================================
set -uo pipefail

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
REPORTES="$RAIZ/audit/reportes"
mkdir -p "$REPORTES"
cd "$RAIZ" || exit 2

FALLAS=0
TABLA="| Política | Herramienta | Resultado |\n|---|---|---|\n"

resultado() {   # $1 política  $2 herramienta  $3 ok|falla  $4 detalle
  if [ "$3" = "ok" ]; then
    echo "  ✅ $1"
    TABLA+="| $1 | $2 | ✅ cumple |\n"
  else
    echo "  ❌ $1 — $4"
    TABLA+="| $1 | $2 | ❌ $4 |\n"
    FALLAS=$((FALLAS + 1))
  fi
}

requiere() {
  command -v "$1" >/dev/null 2>&1 || { echo "ERROR: falta la herramienta '$1'"; exit 2; }
}
requiere gitleaks
requiere snyk

echo "== Auditoría de cumplimiento — $(git rev-parse --short HEAD 2>/dev/null || echo local) =="

# --- P1: secretos --------------------------------------------------------------
echo "[P1] Buscando secretos con gitleaks..."
if gitleaks git . --redact --no-banner \
     --report-format json --report-path "$REPORTES/gitleaks.json" >/dev/null 2>&1; then
  resultado "P1 Sin secretos en el repo" "gitleaks" ok
else
  N=$(grep -c '"RuleID"' "$REPORTES/gitleaks.json" 2>/dev/null || echo "?")
  resultado "P1 Sin secretos en el repo" "gitleaks" falla "$N secreto(s) detectado(s)"
  grep -E '"(RuleID|File|StartLine|Commit)"' "$REPORTES/gitleaks.json" | sed 's/^/      /' || true
fi

# --- P2: CVE críticos en dependencias -------------------------------------------
echo "[P2] Buscando vulnerabilidades críticas con Snyk (respeta las excepciones de .snyk)..."
# Más estricto que el job "security": cualquier CRÍTICA no aceptada en .snyk frena,
# tenga o no actualización disponible, y frena ANTES de construir la imagen.
if snyk test --severity-threshold=critical > "$REPORTES/snyk-criticas.txt" 2>&1; then
  resultado "P2 Sin vulnerabilidades críticas no aceptadas" "snyk + .snyk" ok
else
  resultado "P2 Sin vulnerabilidades críticas no aceptadas" "snyk + .snyk" falla "crítica detectada (ver snyk-criticas.txt)"
  grep -E "✗|Finding ID|Introduced by" "$REPORTES/snyk-criticas.txt" | sed 's/^/      /' | head -40 || true
fi

# --- P3: Dockerfile --------------------------------------------------------------
echo "[P3] Revisando Dockerfile..."
USUARIO=$(grep -E '^USER ' Dockerfile | tail -1 | awk '{print $2}')
if [ -z "$USUARIO" ] || [ "$USUARIO" = "root" ] || [ "$USUARIO" = "0" ]; then
  resultado "P3 Imagen sin root y con HEALTHCHECK" "audit.sh" falla "USER ausente o root"
elif ! grep -qE '^HEALTHCHECK ' Dockerfile; then
  resultado "P3 Imagen sin root y con HEALTHCHECK" "audit.sh" falla "sin HEALTHCHECK"
elif grep -qE '^FROM [^ ]+:latest' Dockerfile; then
  resultado "P3 Imagen sin root y con HEALTHCHECK" "audit.sh" falla "imagen base :latest"
else
  resultado "P3 Imagen sin root y con HEALTHCHECK" "audit.sh" ok
fi

# --- P4: manifiestos de Kubernetes ------------------------------------------------
echo "[P4] Revisando manifiestos k8s/..."
P4=""
grep -q 'runAsNonRoot: true' k8s/deployment.yaml   || P4+="sin runAsNonRoot; "
grep -q 'limits:' k8s/deployment.yaml              || P4+="sin límites de recursos; "
grep -q 'readinessProbe:' k8s/deployment.yaml      || P4+="sin readinessProbe; "
grep -q 'allowPrivilegeEscalation: false' k8s/deployment.yaml || P4+="permite escalar privilegios; "
grep -REn 'image: *[^ ]+:latest' k8s/ monitoring/  && P4+="imagen :latest; "
if [ -z "$P4" ]; then
  resultado "P4 Pods seguros (no root, límites, probes)" "audit.sh" ok
else
  resultado "P4 Pods seguros (no root, límites, probes)" "audit.sh" falla "${P4%; }"
fi

# --- P5: archivos sensibles versionados --------------------------------------------
echo "[P5] Revisando archivos versionados..."
SENSIBLES=$(git ls-files | grep -E '\.(pem|key|p12|pfx|jks|keystore)$|(^|/)\.env$|(^|/)id_rsa' || true)
if [ -z "$SENSIBLES" ]; then
  resultado "P5 Sin llaves ni .env versionados" "audit.sh" ok
else
  resultado "P5 Sin llaves ni .env versionados" "audit.sh" falla "$(echo "$SENSIBLES" | tr '\n' ' ')"
fi

# --- Resumen ------------------------------------------------------------------------
printf "%b" "$TABLA" > "$REPORTES/resumen.md"
if [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then
  { echo "### Auditoría de cumplimiento"; printf "%b" "$TABLA"; } >> "$GITHUB_STEP_SUMMARY"
fi

echo
if [ "$FALLAS" -gt 0 ]; then
  echo "❌ Auditoría FALLIDA: $FALLAS política(s) incumplida(s). El pipeline se detiene."
  exit 1
fi
echo "✅ Auditoría aprobada: todas las políticas se cumplen."
