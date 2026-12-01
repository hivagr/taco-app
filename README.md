# 🌮 taco-app

Demo taco ordering service built with **Spring Boot**, **Spring Boot Actuator** and a
**Prometheus endpoint** (`/metrics`). No database — the menu is fixed and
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
| GET    | `/metrics`           | Prometheus scrape endpoint (text format) |
| GET    | `/actuator/health`   | Health with details                |
| GET    | `/actuator/metrics`  | Metric index (JSON)                |
| GET    | `/actuator/prometheus` | Same scrape output as `/metrics` |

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

## Build & test

```bash
mvn test     # unit/integration tests (MockMvc)
mvn package  # produces target/taco-app-0.0.1-SNAPSHOT.jar
```
