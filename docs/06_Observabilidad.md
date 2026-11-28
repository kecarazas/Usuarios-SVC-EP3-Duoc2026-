# 06 · Observabilidad y despliegue en Kubernetes (EP3)

## Dónde corre y quién lo despliega

| Qué | Dónde | Quién lo aplica |
|---|---|---|
| `usuarios-svc` (Deployment, Service, HPA) | EKS, namespace `caso10` | Job `deploy-eks` del pipeline (`k8s/render.sh` + `kubectl apply`) |
| Prometheus, Pushgateway, Grafana | Mismo cluster, namespace `monitoring` | Job `deploy-eks` (`kubectl apply -k monitoring/`) |
| Imagen | Amazon ECR `usuarios-svc:sha-<commit>` y `:v1.0.<n>` | Job `deploy-eks` (es la misma imagen que se probó y escaneó) |
| Métricas del pipeline | Pushgateway → Prometheus | Job `metricas` |

Nada de esto se aplica a mano: si se borra el cluster, un nuevo push a `main` lo deja igual.

## Las 4 señales (IE1)

| Señal | Métrica / fuente | Cómo se verifica |
|---|---|---|
| **Uso** | `container_cpu_usage_seconds_total`, `container_memory_working_set_bytes` (cAdvisor) y `http_server_requests_seconds_count` (tráfico) | Paneles "CPU por pod", "Memoria por pod", "Peticiones por segundo" |
| **Errores** | `http_server_requests_seconds_count{status=~"5.."}` | Panel "Tasa de errores 5xx" + alerta `UsuariosSvcErrores5xxAltos` |
| **Disponibilidad** | `up{app="usuarios-svc"}` + probes readiness/liveness | Paneles "Réplicas respondiendo" y "Disponibilidad 24 h" + alerta `UsuariosSvcSinReplicas` |
| **Logs** | Logs JSON con `requestId` (perfil `k8s`) + `logback_events_total` | `kubectl logs -n caso10 -l app=usuarios-svc` y panel "Eventos por nivel" |

**Todos los micros:** Prometheus descubre cualquier pod con la anotación
`prometheus.io/scrape: "true"`. Para sumar otro microservicio del caso basta con agregar
Actuator + `micrometer-registry-prometheus` y las mismas anotaciones en su Deployment.

## Las 4 métricas del dashboard (IE3)

Dashboard **"usuarios-svc · EP3 Observabilidad"** (carpeta *Caso10 CargoClick*), versionado en
`monitoring/grafana/dashboards/usuarios-svc.json`.

| # | Métrica | Consulta (PromQL) | Origen |
|---|---|---|---|
| 1 | CPU / memoria | `rate(container_cpu_usage_seconds_total{namespace="caso10"}[5m])`, `container_memory_working_set_bytes` | cAdvisor (cgroup) |
| 2 | Errores registrados | % de respuestas 5xx sobre el total | Micrometer |
| 3 | Cobertura de pruebas | `ci_cobertura_lineas_porcentaje` | JaCoCo → job `metricas` → Pushgateway |
| 4 | Tiempo de despliegue | `ci_deploy_duracion_segundos` | Job `deploy-eks` → job `metricas` → Pushgateway |

## Cómo verlo

```bash
aws eks update-kubeconfig --region us-east-1 --name <nombre-del-cluster>

kubectl -n monitoring port-forward svc/grafana 3000:3000        # http://localhost:3000  (admin / GRAFANA_ADMIN_PASSWORD)
kubectl -n monitoring port-forward svc/prometheus 9090:9090     # http://localhost:9090/targets y /alerts
kubectl -n caso10 port-forward svc/usuarios-svc 8080:8080       # http://localhost:8080/actuator/prometheus

kubectl -n caso10 logs -l app=usuarios-svc --tail=50            # logs JSON
kubectl -n caso10 logs -l app=usuarios-svc --tail=200 | jq 'select(.level=="ERROR")'
```

## Provocar errores para la demo

El endpoint `GET /api/diagnostico/error` responde 500 a propósito cuando
`APP_FALLAS_ENABLED=true` (está encendido en `k8s/deployment.yaml`; en local está apagado y
responde 404).

```bash
for i in $(seq 1 200); do curl -s -o /dev/null http://localhost:8080/api/diagnostico/error; curl -s -o /dev/null http://localhost:8080/api/usuarios; done
```

En 2–3 minutos el panel de 5xx sube y la alerta `UsuariosSvcErrores5xxAltos` pasa a *Firing*
en Prometheus → Alerts.
