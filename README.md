# 🌮 taco-app

Demo taco ordering service built with **Spring Boot**, **Spring Boot Actuator** and a
**Prometheus endpoint** (`/actuator/prometheus`). No database — the menu is fixed and
orders live in memory, so the app is stateless from a persistence point of view.

## What's inside

- REST API to place and list taco orders (in-memory)
- Simple web GUI at `http://localhost:8080` (menu, cart, live order list)
- Spring Boot Actuator with `health`, `info`, `metrics` and `prometheus` endpoints
- Custom business metrics via Micrometer
- Java 21 (virtual threads enabled), Maven, Spring Boot 3.5.16

## Run it

### Devcontainer (VS Code or Zed)

The devcontainer image is defined in `.devcontainer/Dockerfile` — Java 21 and Maven are
baked into the image, so it works the same in every editor:

- **VS Code**: open the folder → **"Dev Containers: Reopen in Container"**
- **Zed** (v0.218+): open the folder → accept the "Open in Container" prompt, or
  command palette → **"Project: Open Remote"** → dev container

On container start the app **starts automatically** in the background
(`postStartCommand`). Logs: `tail -f /tmp/taco-app.log`.

To run it manually with visible logs: **VS Code**: `Cmd+Shift+B`, **Zed**: task
`taco-app: run` (`task: spawn` → select it). Stop with `Ctrl+C`.

> Zed does not rebuild the container when you edit `devcontainer.json` — after config
> changes run `docker rm -f <container>` and reopen the project in the container.

### Plain Docker (no local Java needed)

```bash
docker run --rm -p 8080:8080 -v "$PWD":/app -w /app \
  maven:3.9-eclipse-temurin-21 \
  mvn spring-boot:run
```

### Local toolchain

```bash
mvn spring-boot:run
```

## Endpoints

| Method | Path                 | Description                        |
|--------|----------------------|------------------------------------|
| GET    | `/`                  | Web GUI                            |
| GET    | `/api/menu`          | The taco menu                      |
| POST   | `/api/orders`        | Place an order                     |
| GET    | `/api/orders`        | List all orders (newest first)     |
| GET    | `/api/orders/{id}`   | Get a single order                 |
| GET    | `/actuator/health`   | Health with details                |
| GET    | `/actuator/metrics`  | Metric index                       |
| GET    | `/actuator/prometheus` | Prometheus scrape endpoint       |

Example — place an order:

```bash
curl -X POST http://localhost:8080/api/orders \
  -H 'Content-Type: application/json' \
  -d '{"customerName":"Hidde","items":[{"tacoId":"birria","quantity":2},{"tacoId":"veggie","quantity":1}]}'
```

## Metrics

Orders flip from `PREPARING` to `READY` after a random simulated kitchen delay
(configurable via `taco.preparation.min-millis` / `max-millis`), which makes the
gauges and timers move while you demo.

| Metric                              | Type     | Meaning                                   |
|-------------------------------------|----------|-------------------------------------------|
| `taco_orders_placed_total`          | counter  | Total orders placed                       |
| `taco_orders_ready_total`           | counter  | Orders finished by the kitchen            |
| `taco_orders_active`                | gauge    | Orders currently being prepared           |
| `taco_orders_preparation_seconds_*` | timer    | Placement → ready time (histogram buckets)|
| `taco_orders_value_*`               | summary  | Order totals, `_sum` = revenue in EUR     |

Every metric carries an `application="taco-app"` tag.

Useful PromQL:

```promql
rate(taco_orders_placed_total[5m])
taco_orders_active
rate(taco_orders_value_sum[5m])                                # revenue per second (EUR)
histogram_quantile(0.95, rate(taco_orders_preparation_seconds_bucket[5m]))
```

## Scrape it with Prometheus

A ready-to-use scrape config is included (`prometheus.yml`):

```bash
docker run --rm -p 9090:9090 \
  -v "$PWD/prometheus.yml":/etc/prometheus/prometheus.yml \
  prom/prometheus
```

Open http://localhost:9090, check **Status → Targets**, and run the PromQL above.
On Linux, add `--add-host=host.docker.internal:host-gateway` to the Prometheus run.

## CI/CD — Gitea Actions workflow

`.gitea/workflows/build-and-push.yaml` builds and pushes the container image to the
**Gitea OCI registry** (same pattern as the `helm-charts` repo pushing its chart):

- **Trigger**: push a git tag `v*` (e.g. `v1.0.0`)
- **Steps**: run the Maven tests (via the Dockerfile `test` stage) → build → push
- **Image**: `gitea-http.gitea.svc.cluster.local:3000/admin/taco-app:<version>`
  (from the host: `gitea.localhost/admin/taco-app:<version>`)

Release:

```bash
git tag v1.0.0
git push origin v1.0.0
```

Watch the run at http://gitea.localhost/admin/taco-app/actions.

> **Why tests run via `docker build --target test`?** The Gitea runner uses
> Docker-in-Docker: the job container's workspace is not mounted inside the DinD
> daemon, so `docker run -v "$PWD":/app` sees an empty directory. `docker build`
> streams the build context instead, so a dedicated `test` stage in the Dockerfile
> is the reliable way to gate the pipeline on a green test run.

### Deploying the image (kind)

1. Kind nodes need to be able to pull from the plain-http registry — already applied
   to the running cluster; after a cluster recreation run:
   ```bash
   make patch-kind-gitea-registry   # from the kargo root (tooling/gitea/patch-nodes-gitea-registry.sh)
   ```
2. The registry requires authentication — create a pull secret in the target namespace:
   ```bash
   kubectl -n <namespace> create secret docker-registry gitea-registry \
     --docker-server=gitea-http.gitea.svc.cluster.local:3000 \
     --docker-username=admin --docker-password=admin123
   ```
3. Reference it in the (optimus-apps chart) values:
   ```yaml
   imagePullSecrets: [gitea-registry]
   image:
     repository: gitea-http.gitea.svc.cluster.local:3000/admin/taco-app
     tag: "1.0.0"
   ```

## Build & test

```bash
mvn test     # unit/integration tests (MockMvc)
mvn package  # produces target/taco-app-0.0.1-SNAPSHOT.jar
```
