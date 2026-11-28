# k8s/ — Manifiestos de Kubernetes (IE2)

Manifiestos versionados del microservicio `usuarios-svc`. Los aplica **solo el pipeline**
(job `deploy-eks`), nunca a mano.

| Archivo | Qué crea |
|---|---|
| `namespace.yaml` | Namespace `caso10` |
| `deployment.yaml` | Deployment `usuarios-svc` (probes, recursos, anotaciones de scraping) |
| `service.yaml` | Service ClusterIP `usuarios-svc:8080` |
| `hpa.yaml` | Autoescalado por CPU (requiere metrics-server) |
| `render.sh` | Reemplaza las variables y deja los YAML finales en `output/` |

`render.sh` genera `k8s/output/` (ignorado por git) reemplazando `${IMAGE}`, `${APP_VERSION}`
y `${GIT_SHA}`; el pipeline aplica esa carpeta con `kubectl apply -f k8s/output/`.
