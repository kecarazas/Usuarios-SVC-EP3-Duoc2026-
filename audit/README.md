# audit/ — Auditoría propia (IE5)

Script `audit.sh` que el pipeline ejecuta en cada push y PR. Falla (exit 1) si encuentra
secretos, CVE críticos o una política incumplida.
