# monitoring/ — Observabilidad en el cluster (IE1 · IE2 · IE3)

Prometheus, Pushgateway y Grafana se despliegan en el namespace `monitoring` del mismo cluster
que la app, con `kubectl apply -k monitoring/` desde el pipeline.
