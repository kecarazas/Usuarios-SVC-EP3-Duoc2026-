# 07 · Decisiones basadas en datos (IE4)

> ⚠️ **Este documento lo escribimos nosotros.** La letra de la EP3 prohíbe usar IA para las
> justificaciones. Abajo queda solo la estructura con las preguntas que hay que responder.
> Borren las líneas en cursiva al completar.

## 1. Mapa del pipeline

```mermaid
flowchart LR
    A[push / PR] --> B[build-test<br/>JUnit + Cucumber + JaCoCo]
    B --> Q[calidad<br/>SonarCloud quality gate]
    B --> AU[auditoria<br/>gitleaks + snyk + políticas]
    Q --> C[docker-build]
    AU --> C
    C --> D[security<br/>Snyk deps + code + container]
    D -->|main| E[deploy<br/>Compose simulado EP2]
    E --> F[deploy-eks<br/>aprobación + kubectl apply<br/>rollback automático]
    F --> M[metricas<br/>Pushgateway]
    F --> K[(EKS: usuarios-svc<br/>+ Prometheus + Grafana)]
    M --> K
    classDef ep3 fill:#e0f2fe,stroke:#0369a1
    class Q,AU,F,M,K ep3
```

*En celeste, los bloques nuevos de EP3. Expliquen con sus palabras qué agrega cada bloque al pipeline de EP2.*

## 2. Por qué cada herramienta

| Herramienta | Para qué la usamos | Por qué esta y no otra |
|---|---|---|
| Prometheus | | *¿Por qué Prometheus y no CloudWatch? (costo, AWS Academy, portabilidad…)* |
| Grafana | | |
| Pushgateway | | *¿Por qué hace falta si Prometheus ya hace scraping?* |
| AWS EKS | | *¿Por qué EKS y no GKE/AKS/OKE?* |
| SonarCloud | | |
| gitleaks + snyk + políticas (auditoría propia) | | *¿Qué cubre que Snyk y Sonar no cubren?* |
| Environment con revisores | | |

## 3. Panel → decisión → acción

*Mínimo 3 ejemplos REALES de nuestro proyecto, con captura del panel (docs/evidencias/).*

| Panel / alerta | Qué vimos (dato concreto) | Qué decidimos | Qué hicimos (commit / PR) |
|---|---|---|---|
| Tasa de errores 5xx | *ej: subió a X% el día …* | | |
| CPU / memoria por pod | | *¿subir/bajar requests, límites o réplicas del HPA?* | |
| Tiempo de despliegue | | | |
| Cobertura de pruebas | | | |

## 4. Umbrales elegidos

*Expliquen por qué 5% de 5xx, 80% de CPU y 90% de memoria (monitoring/prometheus/alertas.yml),
y qué harían si se cumplen.*

## 5. Declaración de uso de IA

*Declaren con honestidad en qué partes usaron IA (por ejemplo: generar configuración,
revisar YAML) y en cuáles no (este documento).*
