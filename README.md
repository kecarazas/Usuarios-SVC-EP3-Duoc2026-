# Usuarios — Microservicio con pipeline CI/CD (EP2 + EP3 DOY0101)

![CI-CD](https://github.com/kecarazas/Usuarios-SVC-EP3-Duoc2026-/actions/workflows/pipeline.yml/badge.svg)

Microservicio **Usuarios** del caso **caso10 — CargoClick** (logística / courier), con un
pipeline CI/CD en **GitHub Actions** que construye, prueba, analiza la seguridad, despliega
y orquesta el servicio de forma automática y trazable.

| | |
|---|---|
| Stack | Spring Boot 3.5 · Java 21 · Maven · Spring Data JPA · H2 (PostgreSQL en perfiles dev/prod) · Spring Security · springdoc-openapi · Actuator |
| Calidad | JUnit 5 + MockMvc · Cucumber (BDD) · JaCoCo (cobertura de líneas 100%, bloqueante) |
| Seguridad | Dependabot · Snyk Open Source · Snyk Code · Snyk Container (bloqueante) |
| Entrega | Docker multi-stage · GitHub Container Registry · Docker Compose (2 réplicas + nginx) |
| Observabilidad (EP3) | Micrometer + Prometheus · Pushgateway · Grafana (dashboard como código) · logs JSON |
| Nube (EP3) | AWS EKS · Amazon ECR · HPA · rollback automático |
| Cumplimiento (EP3) | SonarCloud quality gate · branch protection · auditoría propia (gitleaks + Snyk + políticas) · calidad de código (Spotless, Checkstyle, PMD, SpotBugs, PIT) · Trivy · ZAP |

**Integrantes:** Nicolás Tapia · Kevin Carazas — ver [reparto del trabajo](#7-reparto-del-trabajo-y-reflexiones)

---

## Contenido

- [1. El microservicio](#1-el-microservicio)
- [2. Flujo de trabajo y ramificación](#2-flujo-de-trabajo-y-ramificación)
  - [2.1 Modelo de ramificación](#21-modelo-de-ramificación)
  - [2.2 Ramas del proyecto](#22-ramas-del-proyecto)
  - [2.3 Convención de commits](#23-convención-de-commits)
  - [2.4 Flujo de merge y revisión](#24-flujo-de-merge-y-revisión)
  - [2.5 Cómo se aplicó durante el semestre](#25-cómo-se-aplicó-durante-el-semestre)
- [3. Pipeline, contenedores y pruebas](#3-pipeline-contenedores-y-pruebas)
  - [3.1 Pipeline CI/CD](#31-pipeline-cicd)
  - [3.2 Contenedor optimizado](#32-contenedor-optimizado)
  - [3.3 Pruebas automatizadas](#33-pruebas-automatizadas)
- [4. Calidad y seguridad](#4-calidad-y-seguridad)
  - [4.1 Seguridad, bloqueo y escalabilidad](#41-seguridad-bloqueo-y-escalabilidad)
  - [4.2 Calidad de código](#42-calidad-de-código)
  - [4.3 Seguridad de la aplicación y perfiles](#43-seguridad-de-la-aplicación-y-perfiles)
  - [4.4 Cumplimiento](#44-cumplimiento)
  - [4.5 Freno automático](#45-freno-automático)
  - [4.6 Pruebas de carga y análisis dinámico](#46-pruebas-de-carga-y-análisis-dinámico)
- [5. Despliegue, orquestación y monitoreo](#5-despliegue-orquestación-y-monitoreo)
  - [5.1 Despliegue automático y trazabilidad](#51-despliegue-automático-y-trazabilidad)
  - [5.2 Orquestación con Docker Compose](#52-orquestación-con-docker-compose)
  - [5.3 Kubernetes en la nube](#53-kubernetes-en-la-nube)
  - [5.4 Monitoreo](#54-monitoreo)
  - [5.5 Dashboard](#55-dashboard)
  - [5.6 Evidencias de operación](#56-evidencias-de-operación)
- [6. Configuración en GitHub y AWS](#6-configuración-en-github-y-aws)
  - [6.1 Configuración base](#61-configuración-base)
  - [6.2 Secrets, variables y entornos](#62-secrets-variables-y-entornos)
- [7. Reparto del trabajo y reflexiones](#7-reparto-del-trabajo-y-reflexiones)
  - [7.1 Reparto del trabajo](#71-reparto-del-trabajo)
  - [7.2 Conclusiones y reflexiones individuales](#72-conclusiones-y-reflexiones-individuales)
- [8. Problemas conocidos](#8-problemas-conocidos)
- [9. Checklist de verificación](#9-checklist-de-verificación)

---

## 1. El microservicio

Administra los datos y la lógica del dominio de Usuarios del caso caso10. Su base de datos es
una **H2 en memoria** (una base por microservicio, aislamiento de datos por dominio).

| Método | Ruta | Descripción |
|--------|------|-------------|
| GET | `/api/usuarios` | Lista todos los usuarios |
| GET | `/api/usuarios/{id}` | Obtiene un usuario por id |
| POST | `/api/usuarios` | Crea un usuario (`nombre` obligatorio) |
| PUT | `/api/usuarios/{id}` | Actualiza un usuario |
| DELETE | `/api/usuarios/{id}` | Elimina un usuario |
| GET | `/actuator/health` | Estado del servicio (usado por healthchecks y deploy) |
| GET | `/actuator/info` | Versión y **commit** desplegado (trazabilidad) |

### Cómo ejecutarlo

```bash
# Local (Java 21 + Maven)
mvn spring-boot:run                 # http://localhost:8080

# Con Docker Compose (2 réplicas + balanceador)
docker compose up -d --build --wait
curl http://localhost:8080/actuator/health
docker compose down
```

---

## 2. Flujo de trabajo y ramificación

> **Etapa 1 de la pauta:** estructura de ramas, flujo de trabajo mediante Pull Requests y documentación del propósito de cada rama.

### 2.1 Modelo de ramificación

Usamos **GitFlow**. El proyecto se desarrolla durante todo el semestre y cada entrega (EP1, EP2 y EP3) es un punto estable. La rama `develop` junta el trabajo de los dos integrantes sin tocar `main`, y si aparece un error en producción se corrige en una rama `hotfix/*` sin detener lo que se está desarrollando.

`main` queda solo para versiones estables y `develop` para el código que todavía se integra y se prueba. Así sabemos qué se hizo en cada etapa del proyecto, que es lo que piden las rúbricas del curso.

```mermaid
flowchart LR
    F["feature/*"] -->|"PR + 1 aprobación"| D[develop]
    D -->|"PR + checks de CI"| M[main]
    H["hotfix/*"] -->|"PR urgente"| M
    M -.->|"sincronizar"| D
```

### 2.2 Ramas del proyecto

| Rama | Propósito | Se crea desde | Se fusiona en | Reglas |
|---|---|---|---|---|
| `main` | Versión estable. Cada merge dispara el pipeline completo y el despliegue a EKS (con aprobación del entorno `produccion`). | — | — | Solo por PR, con checks de CI en verde y 1 aprobación. |
| `develop` | Integración: aquí se juntan las funcionalidades terminadas antes de pasar a `main`. | `main` | `main` (PR de release) | Solo por PR y 1 aprobación. |
| `feature/<nombre>` | Una funcionalidad o tarea concreta (por ejemplo `feature/historial-semestre`). | `develop` | `develop` | Se borra después de fusionar. |
| `hotfix/<nombre>` | Corrección urgente de algo que ya está en `main`. | `main` | `main`, y luego `develop` para que no se desincronicen | Se borra después de fusionar. |
| `dependabot/*` | Las crea Dependabot, una por cada actualización de dependencias. | `main` | `main` | Pasan por el pipeline como cualquier PR. |
| `demo/*` | Demostración de los gates de seguridad (ver [4.5](#45-freno-automático)). | `main` | No se fusionan | El PR se cierra como evidencia. |

Nombres en minúsculas y con guiones: `feature/pagina-presentacion`, `hotfix/titulo-pagina`.

### 2.3 Convención de commits

Formato: `tipo(alcance): descripción corta`, en minúsculas y sin tildes.

| Tipo | Para qué | Ejemplo |
|---|---|---|
| `feat` | Nueva funcionalidad | `feat(ui): agregar pie de pagina` |
| `fix` | Corrección de un error | `fix(home): corregir titulo` |
| `docs` | Documentación | `docs: agregar changelog` |
| `chore` | Tareas varias y mantenimiento | `chore(ci): agregar workflow hola mundo` |
| `build` | Dependencias, Maven, Docker | `build: actualizar Spring Boot a 3.5.16` |
| `test` | Pruebas | `test: validaciones y endpoint de salud` |
| `ci` | Pipeline y workflows | `ci: pipeline CI/CD con Snyk y deploy` |

### 2.4 Flujo de merge y revisión

1. Todo cambio entra por **Pull Request**. No hay push directo a `main` ni a `develop`.
2. El autor abre el PR y asigna a su compañero como revisor.
3. El revisor comenta, aprueba o pide cambios. **Nunca se fusiona un PR sin revisión** (mínimo 1 aprobación).
4. Antes de abrir el PR se confirma que `mvn verify` pasa y se revisa el diff.
5. En los PR hacia `main` el pipeline debe quedar en verde (pruebas, SonarCloud, auditoría y Snyk).
6. Se fusiona con *merge commit* y se borra la rama.
7. Si hubo un `hotfix`, se hace un PR de `main` a `develop` para mantenerlas alineadas.

### 2.5 Cómo se aplicó durante el semestre

El trabajo se hizo en tres repositorios, uno por evaluación. Este repositorio reúne el historial de los tres, por eso los commits abarcan todo el semestre.

| Evaluación | Repositorio | Ramas y PRs |
|---|---|---|
| EP1 (septiembre) | [Usuarios-SVC-EP1-Duoc2026](https://github.com/kecarazas/Usuarios-SVC-EP1-Duoc2026) | `develop`, `feature/pagina-presentacion` (PR #1), `feature/changelog` (PR #2), `hotfix/titulo-pagina` (PR #3) y PR #4 de `develop` a `main`. |
| EP2 (noviembre) | [Usuarios-SVC-EP2-Duoc2026-](https://github.com/kecarazas/Usuarios-SVC-EP2-Duoc2026-) | PR #1 a #17: `feature/ep2-pipeline`, `feature/test`, `feature/dependabot`, `feature/Compose-balanceador`, `feature/workflows` y `feature/readme`. |
| EP3 (este repo) | [Usuarios-SVC-EP3-Duoc2026-](https://github.com/kecarazas/Usuarios-SVC-EP3-Duoc2026-) | `fix/pipeline-base` (PR #14 a #17), `mejoras-calidad` (PR #22) y `feature/historial-semestre`, que incorpora el historial de EP1 y EP2 con `git merge --allow-unrelated-histories` y crea `develop`. |

Para ver el historial completo:

```bash
git log --oneline --graph --all
git shortlog -sn --all
```

---

## 3. Pipeline, contenedores y pruebas

### 3.1 Pipeline CI/CD

Archivo: [`.github/workflows/pipeline.yml`](.github/workflows/pipeline.yml). Se ejecuta en cada
**push** y **Pull Request** a `main` (y manualmente con *Run workflow*).

```mermaid
flowchart LR
    A[push / PR] --> B["IE2 · build-test<br/>mvn verify<br/>JUnit + Cucumber + JaCoCo"]
    B --> C["IE1 · docker-build<br/>imagen multi-stage<br/>tag sha-xxxxxxx"]
    C --> D["IE3 · security<br/>Snyk deps + code + container"]
    D -->|solo main| E["IE4 · deploy<br/>GHCR + Docker Compose<br/>verificación post-deploy"]
    B -. falla .-> X[(pipeline detenido)]
    D -. hallazgo alto/crítico .-> X
```

| Etapa | Qué hace | Si falla… |
|-------|----------|-----------|
| `build-test` | Compila, corre pruebas unitarias, BDD y verifica cobertura. Publica reportes. | No se construye imagen |
| `docker-build` | Construye la imagen, verifica que no corra como root y tenga HEALTHCHECK, la guarda como artefacto. | No se escanea ni despliega |
| `security` | Snyk analiza dependencias, código e imagen. Publica alertas en *Security*. | **No se despliega** |
| `deploy` | Publica la imagen en GHCR, levanta Compose, verifica salud y versión, crea tag git y registra el despliegue. | Queda registrado como fallido |

La imagen que se despliega es **la misma** que se probó y escaneó (se pasa entre jobs como
artefacto), no se reconstruye.

### 3.2 Contenedor optimizado

[`Dockerfile`](Dockerfile) multi-stage:

| Decisión | Por qué |
|----------|---------|
| Etapa `build` con `maven:3.9-eclipse-temurin-21` | Compila; se descarta al final, no llega a la imagen final. |
| Etapa final `eclipse-temurin:21-jre-alpine` | Solo JRE sobre Alpine: imagen mucho más liviana y con menos superficie de ataque. |
| `COPY pom.xml` antes que `src` + caché de `~/.m2` | Las dependencias se reutilizan entre builds; compilar es más rápido. |
| Usuario `app` (no root) | Si el proceso es comprometido no tiene privilegios de root. |
| `HEALTHCHECK` contra `/actuator/health` | Docker sabe si el servicio realmente responde, no solo si el proceso existe. |
| `-XX:MaxRAMPercentage=75` | La JVM respeta el límite de memoria del contenedor. |
| `exec java …` | Java es PID 1 y recibe `SIGTERM` para apagarse limpio. |
| Labels OCI `revision` / `version` | La imagen lleva el commit y versión que la generó. |

El job `docker-build` falla si la imagen corre como root o no tiene HEALTHCHECK, y muestra el
tamaño final en el resumen de la ejecución.

### 3.3 Pruebas automatizadas

```bash
mvn verify   # unitarias + Cucumber + JaCoCo check
```

| Suite | Casos críticos cubiertos |
|-------|--------------------------|
| `UsuarioServiceTest` | Listar, buscar, crear, actualizar y eliminar (existente / inexistente). |
| `UsuarioControllerTest` | Códigos HTTP 200/201/204/404; **validación**: nombre vacío, sin nombre, JSON malformado → 400. |
| `HealthEndpointTest` | `/actuator/health` responde `UP`; liveness/readiness; endpoints sensibles (`/actuator/env`) **no** expuestos. |
| Cucumber `usuarios.feature` | Ciclo de vida completo contra la API real (crear → consultar → actualizar → eliminar → 404). |

- **Cobertura:** JaCoCo exige **100% de líneas**; si baja, `mvn verify` falla y el pipeline se detiene.
- **Evidencia:** resumen de pruebas y cobertura en cada ejecución (pestaña *Actions*) y artefacto
  `reportes-pruebas-<sha>` con los reportes HTML de JaCoCo y Surefire.

---

## 4. Calidad y seguridad

### 4.1 Seguridad, bloqueo y escalabilidad

#### Herramientas

1. **Dependabot** ([`.github/dependabot.yml`](.github/dependabot.yml)) revisa semanalmente
   dependencias **Maven**, imágenes **Docker**, **Docker Compose** y **GitHub Actions**, y abre
   un PR por cada actualización. Ese PR pasa por el pipeline completo antes de poder fusionarse.
2. **Snyk** en el job `security`:
   - `snyk test` → vulnerabilidades en dependencias (SCA).
   - `snyk code test` → análisis estático del código (SAST).
   - `snyk container test` → vulnerabilidades de la imagen (SO base + librerías).

#### Política de bloqueo

| Regla | Efecto |
|-------|--------|
| Hallazgo de severidad **alta o crítica** en código o imagen | El paso devuelve error → el pipeline se detiene → **no hay deploy**. |
| Dependencia con vulnerabilidad **alta o crítica que tiene parche disponible** | Igual: bloquea. Se corrige aceptando el PR de Dependabot o subiendo la versión. |
| Falta el secret `SNYK_TOKEN` | Bloquea: no se despliega sin análisis de seguridad. |
| Pruebas fallidas o cobertura < 100% | Bloquea antes de llegar a seguridad. |

**Alertas:** los hallazgos se publican en formato SARIF en **Security → Code scanning** y como
artefacto `reportes-seguridad-<sha>`, aunque el pipeline haya fallado.

**Bloqueo de merges:** `main` tiene *branch protection* con los checks `IE2 · Build y pruebas`,
`IE1 · Build imagen Docker` e `IE3 · Seguridad (Snyk)` como obligatorios, por lo que un PR con
fallos no puede fusionarse.

#### Escalabilidad (parámetros)

| Parámetro | Valor | Dónde |
|-----------|-------|-------|
| Réplicas del servicio | 2 | `docker-compose.yml` → `deploy.replicas` |
| Límite CPU / memoria por réplica | 0.50 CPU / 512 MB | `deploy.resources.limits` |
| Reserva CPU / memoria por réplica | 0.25 CPU / 256 MB | `deploy.resources.reservations` |
| Heap de la JVM | 75% del límite del contenedor | `JAVA_OPTS` |
| Balanceador | nginx, round-robin, reintenta en otra réplica si una falla | `nginx/nginx.conf` |
| Escalar en caliente | `docker compose up -d --scale usuarios-svc=4` | — |

### 4.2 Calidad de código

Las herramientas viven en el perfil Maven `calidad` (no activo por defecto: ni `mvn verify`, ni el Dockerfile, ni Snyk las ven). Las reglas están en `config/` y se calibraron ejecutándolas sobre este código.

| Herramienta | Qué revisa | Comando local | Reglas |
|---|---|---|---|
| Spotless | Formato: sin tabs, sin espacios al final, salto de línea final | `mvn -Pcalidad spotless:check` (`spotless:apply` corrige) | `pom.xml` |
| Checkstyle | Convenciones de nombres, imports sin usar, código redundante | `mvn -Pcalidad checkstyle:check` | `config/checkstyle/checkstyle.xml` |
| PMD | Buenas prácticas, errores probables, diseño, rendimiento, seguridad | `mvn -Pcalidad pmd:check` | `config/pmd/ruleset.xml` |
| SpotBugs | Bugs potenciales en el bytecode | `mvn -Pcalidad test-compile spotbugs:check` | `config/spotbugs/exclude.xml` |
| PIT | Mutación: ¿los tests detectan cambios en el código? (umbral 70 %) | `mvn -Pcalidad test-compile org.pitest:pitest-maven:mutationCoverage` | `pom.xml` |
| OpenRewrite | Refactors sugeridos (solo informa, uso local opcional) | `mvn -Pcalidad rewrite:dryRun` | `pom.xml` |
| Spring Cloud Contract | Contratos de la API (`src/test/resources/contracts`) | `mvn -Pcontrato test` | `UsuarioContractBase` |

Workflow `.github/workflows/calidad-codigo.yml` (independiente de `pipeline.yml`: no bloquea el despliegue):

| Etapa | Jobs | Política |
|---|---|---|
| 1 | Spotless · Checkstyle · PMD · SpotBugs (en paralelo) | Bloqueante: si alguno falla, no siguen las etapas 2 y 3 |
| 2 | Contratos · Mutación (PIT) | Informativa mientras se calibra el umbral |
| 3 | Trivy (imagen) · OWASP ZAP (DAST) · Gatling · JMeter | Informativa; reportes como artefactos |

Decisiones:
- Las actions de terceros que ejecutan código con acceso al repo (Trivy y ZAP) están fijadas por SHA de commit, no por etiqueta, porque en marzo de 2026 se envenenaron las etiquetas de `trivy-action`. Se usa la v0.35.0, la versión que Aqua publicó como segura.
- Trivy revisa solo paquetes del sistema operativo (`vuln-type: os`): las librerías Java ya las cubre Snyk, con sus excepciones documentadas en `.snyk`.
- El `Dockerfile` ejecuta `apk upgrade` para parchar el sistema base y reducir hallazgos de Trivy.

### 4.3 Seguridad de la aplicación y perfiles

| Elemento | Qué hace | Archivo |
|---|---|---|
| Spring Security | Agrega cabeceras de seguridad (`X-Content-Type-Options`, `X-Frame-Options`, `Cache-Control`). La API queda abierta a propósito (sin login): corre detrás del cluster y la autenticación de usuarios está fuera del alcance; CSRF desactivado porque no usa sesiones | `SecurityConfig` |
| CORS | Solo los orígenes de `cors.allowed-origins` pueden llamar a `/api/**` desde un navegador | `WebConfig` |
| Errores uniformes | Validación → 400 con detalle por campo; JSON malformado o id inválido → 400; error inesperado → 500 sin filtrar el mensaje interno (`application/problem+json`) | `GlobalExceptionHandler` |
| Perfil `dev` | PostgreSQL local (`docker compose -f docker-compose.dev.yml up -d` y `mvn spring-boot:run -Dspring-boot.run.profiles=dev`) | `application-dev.yml` |
| Perfil `prod` | PostgreSQL por variables de entorno `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` (obligatorias); Hibernate solo valida el esquema | `application-prod.yml` |
| Perfil `k8s` / por defecto | H2 en memoria; es lo que usan el pipeline y el cluster | `application.yml` |

Nuevos tests: `GlobalExceptionHandlerTest`, `SecurityConfigTest`, `WebConfigTest` y `UsuarioRepositoryTest` (persistencia real contra H2). La cobertura sigue exigiéndose al 100 % (JaCoCo).

### 4.4 Cumplimiento

| Política | Herramienta | Verificación |
|---|---|---|
| El código nuevo no baja la calidad ni agrega vulnerabilidades | SonarCloud (job `calidad`) | `sonar.qualitygate.wait=true`: si el Quality Gate queda rojo, el job falla |
| No hay secretos en el repo ni en el historial | gitleaks (`audit/audit.sh`, P1) | Job `auditoria` falla y publica `gitleaks.json` |
| No hay dependencias con vulnerabilidades críticas no aceptadas | Snyk (`audit/audit.sh`, P2, respeta `.snyk`) + Snyk (job `security`) | Job `auditoria` / `security` falla |
| Las excepciones de vulnerabilidades tienen motivo y vencimiento | `.snyk` (`expires: 2026-12-31`) | Al vencer, Snyk vuelve a reportar el hallazgo y el job falla |
| La imagen no corre como root y tiene HEALTHCHECK | `audit/audit.sh` (P3) + job `docker-build` | Job falla si no se cumple |
| Los pods corren sin root, con límites y probes, sin `:latest` | `audit/audit.sh` (P4) | Job `auditoria` falla |
| No se versionan llaves ni `.env` | `audit/audit.sh` (P5) | Job `auditoria` falla |
| Producción solo con aprobación humana | Environment `produccion` con revisores | `deploy-eks` queda en *Waiting* hasta aprobar |

### 4.5 Freno automático

`docker-build` necesita `build-test`, `calidad` **y** `auditoria`; `security` necesita
`docker-build`; los deploys necesitan `security`. Si un gate falla, todo lo posterior queda
**skipped** y el PR no se puede fusionar.

| Demostración | Rama | Qué falla |
|---|---|---|
| Secreto filtrado | `demo/freno-secreto` | `auditoria` (P1 gitleaks + P5 .pem) |
| Dependencia con CVE crítico | `demo/freno-cve` | `auditoria` (P2 Snyk) y `security` (Snyk) |
| Producción protegida | `main` | `deploy-eks` espera aprobación |

Las ramas demo **no se fusionan**: el PR queda cerrado como evidencia.

### 4.6 Pruebas de carga y análisis dinámico

| Prueba | Cómo se ejecuta | Qué valida |
|---|---|---|
| Gatling (`src/gatling/java`) | App en `localhost:8080` y `mvn -Pcarga gatling:test` | Ciclo health → listar → crear → obtener → eliminar; 30 usuarios; falla si hay requests erróneos o el p95 supera 1 s |
| JMeter (`src/test/jmeter/usuarios.jmx`) | App en `localhost:8080` y `jmeter -n -t src/test/jmeter/usuarios.jmx -l results.jtl` | Mismo ciclo con 5 usuarios × 5 iteraciones y aserciones de código HTTP |
| OWASP ZAP baseline | Job `dast` del workflow | Escaneo pasivo de la API en ejecución (cabeceras, cookies, divulgación de información) |

---

## 5. Despliegue, orquestación y monitoreo

### 5.1 Despliegue automático y trazabilidad

El job `deploy` corre **solo en `main`** y **solo si** `build-test`, `docker-build` y `security`
terminaron bien. El entorno cloud simulado es el runner de GitHub con Docker Compose.

1. Carga la imagen ya probada y escaneada.
2. La publica en **GitHub Container Registry**: `ghcr.io/kecarazas/usuarios-svc` con las etiquetas
   `sha-<commit>`, `v1.0.<n>` y `latest`.
3. Ejecuta `docker compose up --wait` (espera a que todas las réplicas estén *healthy*).
4. **Verificación post-deploy:** `/actuator/health` = UP, `/actuator/info` debe contener el SHA del
   commit, smoke test crear/consultar usuario y al menos 2 réplicas en ejecución.
5. Crea el tag git `v1.0.<n>` sobre el commit desplegado.
6. Guarda `despliegue.json` (versión, commit, imagen, autor, enlace a la ejecución, fecha, resultado),
   el estado de Compose, logs y consumo de recursos como artefacto `deploy-logs-v1.0.<n>`.

#### Cómo se rastrea un despliegue

```
tag git v1.0.42 ──► commit a1b2c3d ──► ejecución de Actions #42
       │                                     │
       └── imagen ghcr.io/…:v1.0.42 = :sha-a1b2c3d (label org.opencontainers.image.revision)
                                             │
       /actuator/info en el contenedor ──► {"app":{"version":"v1.0.42","commit":"a1b2c3d…"}}
```

Además, cada despliegue queda en la pestaña **Deployments** del repositorio (entorno
`produccion-simulada`).

#### Cómo se garantiza la calidad

- Nada llega a `main` sin PR con checks en verde (branch protection).
- Nada se despliega sin pruebas, cobertura, imagen verificada y análisis de seguridad aprobados.
- Lo que se despliega es exactamente lo que se probó (misma imagen, mismo SHA).
- Tras desplegar se verifica salud, versión y funcionamiento real.

### 5.2 Orquestación con Docker Compose

[`docker-compose.yml`](docker-compose.yml):

- `usuarios-svc`: **2 réplicas**, límites y reservas de CPU/memoria, healthcheck cada 15 s,
  `restart: unless-stopped` (se recupera solo si cae). No publica puertos.
- `lb` (nginx): único punto de entrada en el puerto 8080; solo arranca cuando las réplicas están
  *healthy* (`depends_on: condition: service_healthy`) y reparte carga entre ellas.

```mermaid
flowchart LR
    U[Cliente] -->|:8080| LB[nginx lb]
    LB --> R1[usuarios-svc réplica 1]
    LB --> R2[usuarios-svc réplica 2]
```

### 5.3 Kubernetes en la nube

- Manifiestos en [`k8s/`](k8s/) (namespace, deployment, service, HPA) y observabilidad en
  [`monitoring/`](monitoring/) (Prometheus, Pushgateway, Grafana), **en el mismo cluster**.
- El job `deploy-eks` publica la imagen en ECR, ejecuta `kubectl apply`, espera el rollout
  y, si falla, hace `kubectl rollout undo` automáticamente. Nunca se aplica a mano.
- Verificación post-deploy: `/actuator/health` UP, `/actuator/info` con el SHA del commit y
  `/actuator/prometheus` respondiendo.

### 5.4 Monitoreo

Las cuatro señales se recolectan en todos los micros del caso (Prometheus descubre cualquier pod
con la anotación `prometheus.io/scrape: "true"`):

| Señal | Fuente | Dónde se ve |
|---|---|---|
| Uso | cAdvisor (CPU/memoria por contenedor) + `http_server_requests` | Grafana: "CPU por pod", "Memoria por pod", "Peticiones por segundo" |
| Errores | `http_server_requests_seconds_count{status=~"5.."}` | Grafana: "Tasa de errores 5xx" · alerta `UsuariosSvcErrores5xxAltos` |
| Disponibilidad | `up` + probes readiness/liveness | Grafana: "Réplicas respondiendo" · alerta `UsuariosSvcSinReplicas` |
| Logs | JSON con `requestId` + `logback_events_total` | `kubectl logs -n caso10 -l app=usuarios-svc` · panel "Eventos por nivel" |

Configuración versionada: [`application.yml`](src/main/resources/application.yml),
[`logback-spring.xml`](src/main/resources/logback-spring.xml),
[`monitoring/prometheus/`](monitoring/prometheus/).

### 5.5 Dashboard

Dashboard como código: [`monitoring/grafana/dashboards/usuarios-svc.json`](monitoring/grafana/dashboards/usuarios-svc.json).

| Métrica | Origen |
|---|---|
| CPU / memoria | cAdvisor (cgroup del contenedor) |
| Errores registrados (5xx) | Micrometer en la app |
| Cobertura de pruebas | JaCoCo → job `metricas` → Pushgateway |
| Tiempo de despliegue | Duración del job `deploy-eks` → Pushgateway |

### 5.6 Evidencias de operación

#### Tiempos del pipeline

Se obtienen con `scripts/tiempos-pipeline.sh 3` (requiere `gh auth login` y `jq`) y se pegan aquí. El total incluye la espera de aprobación del entorno `produccion`, por eso puede ser mayor que la suma de los jobs.

| Ejecución | Fecha | Job | Duración |
|---|---|---|---|
| _(pegar la salida del script)_ | | | |

#### Justificación del HPA (`k8s/hpa.yaml`)

- **Mínimo 2 réplicas:** una sola réplica es un punto único de falla; con 2, el servicio sigue atendiendo mientras Kubernetes reemplaza un pod caído o durante un `RollingUpdate` (`maxUnavailable: 0`).
- **Máximo 5:** acota el costo en AWS Academy y el uso de los nodos del lab.
- **Umbral 70 % de CPU:** el porcentaje se mide sobre `requests.cpu` (250 m), o sea que escala al pasar de ~175 m por pod. Deja margen para absorber el pico mientras arrancan los pods nuevos, porque la JVM tarda en calentar (`startupProbe` de hasta 150 s); con 90 % los pods ya estarían saturados antes de que los nuevos queden listos. El límite (500 m) da otro colchón antes del throttling.
- **Requisito:** `metrics-server` instalado en el cluster; sin él el HPA muestra `<unknown>`.

#### Evidencia de auto-healing

Se ejecuta `scripts/demo-autohealing.sh` (borra un pod y espera a que el Deployment lo recree) y se pega la salida:

```text
(pegar la salida de scripts/demo-autohealing.sh)
```

---

## 6. Configuración en GitHub y AWS

### 6.1 Configuración base

1. **Settings → Actions → General → Workflow permissions:** *Read and write permissions*.
2. **Settings → Secrets and variables → Actions:** crear `SNYK_TOKEN` (de
   app.snyk.io → Account settings → Auth Token). Crear el mismo secret en la sección
   **Dependabot** para que los PR de Dependabot también se analicen.
3. En Snyk: **Settings → Snyk Code → Enable** (para `snyk code test`).
4. **Settings → Branches → Add rule** para `main`: *Require status checks to pass* con los tres
   checks de CI.

### 6.2 Secrets, variables y entornos

| Dónde | Nombre | Valor |
|---|---|---|
| Secrets → Actions | `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, `AWS_SESSION_TOKEN` | AWS Academy → AWS Details (se renuevan en cada sesión del lab) |
| Secrets → Actions | `SONAR_TOKEN` | sonarcloud.io → My Account → Security |
| Secrets → Actions | `GRAFANA_ADMIN_PASSWORD` | Contraseña de admin de Grafana |
| Variables → Actions | `EKS_CLUSTER_NAME` | Nombre del cluster EKS |
| Environments | `produccion` | Required reviewers: los integrantes |
| Branches | Regla para `main` | PR obligatorio + checks: build-test, calidad, auditoria, docker-build, security |

---

## 7. Reparto del trabajo y reflexiones

### 7.1 Reparto del trabajo

El trabajo se dividió por commits; cada integrante es autor de los suyos, lo que se puede
verificar en el historial del repositorio (`git log` o la pestaña *Commits*).

| # | Commit | Autor | Indicador |
|---|--------|-------|-----------|
| 1 | `build:` Actuator y endpoints de salud (`pom.xml`, `application.yml`) | Nicolás Tapia | IE1 · IE4 |
| 2 | `build(docker):` imagen optimizada y metadatos de trazabilidad (`Dockerfile`) | Kevin Carazas | IE1 · IE4 |
| 3 | `test:` validaciones y endpoint de salud (`src/test/`) | Nicolás Tapia | IE2 |
| 4 | `chore:` Dependabot (`.github/dependabot.yml`) | Kevin Carazas | IE3 |
| 5 | `feat(orquestacion):` Compose con réplicas, límites y nginx (`docker-compose.yml`, `nginx/`) | Nicolás Tapia | IE3 · IE5 |
| 6 | `ci:` pipeline CI/CD con Snyk y deploy (`.github/workflows/pipeline.yml`) | Kevin Carazas | IE1 · IE2 · IE3 · IE4 |
| 7 | `docs:` README | Ambos | Todos |

**Nicolás Tapia — servicio, calidad y orquestación.** Habilitó los endpoints de salud de los que
dependen el HEALTHCHECK, Compose y la verificación post-deploy; escribió las pruebas de casos
críticos (validaciones 400, salud, endpoints no expuestos) y diseñó la orquestación con 2 réplicas,
límites de recursos, healthchecks y balanceador nginx.

**Kevin Carazas — contenedor, seguridad y automatización.** Optimizó la imagen Docker y le agregó
los metadatos de commit y versión; configuró Dependabot y construyó el pipeline de GitHub Actions:
etapas encadenadas, análisis Snyk con bloqueo, publicación en GHCR y despliegue trazable.

Los dos trabajos se integran en el pipeline: el job `deploy` (Kevin Carazas) levanta la orquestación
de Compose (Nicolás Tapia) y la valida con los endpoints de salud (Nicolás Tapia).

### 7.2 Conclusiones y reflexiones individuales

#### Reflexión — Nicolás Tapia

En esta etapa aprendí que un servicio puede estar arriba y aun así no saber qué le pasa por dentro.
Al instrumentarlo con métricas de Prometheus y logs JSON con requestId, empecé a responder preguntas concretas: cuántas peticiones fallan, en qué endpoint y en qué pod.
También me quedó claro que los detalles importan es el .snyk no funcionaba porque lo había guardado sin el punto.
En Kubernetes, configurar probes, límites y un UID numérico me mostró que desplegar bien es mucho más que tener la imagen.

#### Reflexión — Kevin Carazas

Pasar del despliegue simulado con Docker Compose a un cluster real en EKS me mostró que el pipeline no solo construye y prueba, sino que también debe conectarse a la nube con credenciales que tienen una fecha de vencimiento. Además, tiene que saber recuperarse cuando algo sale mal. Por eso decidí agregar un rollback automático y una verificación después del despliegue. Lo que más me ayudó fue entender las tres vías de cumplimiento como capas que se apoyan entre sí, SonarCloud revisa la calidad del código, la protección de ramas obliga a pasar por una solicitud de fusión con revisión, y la auditoría propia detecta secretos y vulnerabilidades antes de construir la imagen. Ver el pipeline en rojo por una llave incorrecta, con el despliegue saltado y el merge bloqueado, me convenció de que un gate solo vale si se demuestra que realmente frena. Lo más difícil fue ordenar los jobs y sus permisos para que nada llegara a producción sin aprobación.

---

## 8. Problemas conocidos

| Problema | Impacto | Qué hacer |
|---|---|---|
| Las excepciones de `.snyk` vencen el **31-12-2026** | Desde el 1-1-2027 Snyk vuelve a reportar esos hallazgos y los jobs `security` / `auditoria` fallan | Actualizar la dependencia afectada o renovar la excepción con un nuevo motivo y vencimiento |
| Credenciales de AWS Academy caducan con la sesión del lab | `deploy-eks` falla con `ExpiredToken` | Renovar `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY` y `AWS_SESSION_TOKEN` en los secrets |
| `SONAR_TOKEN` ausente o vencido | El job `calidad` falla | Regenerarlo en sonarcloud.io y actualizar el secret |
| La consola H2 está habilitada en la configuración por defecto | Si el servicio se expusiera a Internet, sería una superficie de ataque | Aceptable en el lab (el servicio es ClusterIP); en `dev` y `prod` está deshabilitada |
| Los jobs de contratos, mutación, Trivy, ZAP y carga son informativos | Un fallo ahí no frena el despliegue | Quitar `continue-on-error` cuando sus umbrales estén calibrados |
| El perfil `prod` no está conectado a ninguna base en Kubernetes | El cluster sigue usando H2 en memoria (los datos se pierden al reiniciar un pod) | Provisionar PostgreSQL y definir las variables `DB_*` si se necesita persistencia real |

---

## 9. Checklist de verificación

- [ ] `mvn verify` en verde (tests + JaCoCo al 100 %)
- [ ] `mvn -Pcalidad spotless:check checkstyle:check pmd:check` sin hallazgos
- [ ] `mvn -Pcalidad test-compile spotbugs:check` sin hallazgos
- [ ] `mvn -Pcontrato test` en verde
- [ ] Workflow `Calidad de código usuarios-svc` en verde en la última ejecución sobre `main`
- [ ] `pipeline.yml` en verde y `deploy-eks` aprobado
- [ ] `kubectl -n caso10 get pods` → 2 réplicas `Running` y `kubectl -n caso10 get hpa` con métricas (no `<unknown>`)
- [ ] Tabla de tiempos y salida del auto-healing pegadas en la sección 5.6