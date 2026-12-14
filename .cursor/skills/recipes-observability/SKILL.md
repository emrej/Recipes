---
name: recipes-observability
description: >-
  Keeps Recipes metrics, tracing, logging, and actuator exposure on the
  existing Micrometer, Prometheus, and OpenTelemetry setup. Use when changing
  actuator, metrics, tracing, logs, profiles, or health, and when the user
  mentions actuator, Prometheus, metrics, tracing, logging, or health.
---

# Recipes observability

Configuration lives in `src/main/resources/application.yaml`, with `application-dev.yaml` and `application-prod.yaml`. The base file is the production-safe default. Profile files only loosen or add.

## Actuator

Base exposure is `health`, `info`, and `prometheus`. `/actuator/env` and `/actuator/heapdump` stay unmapped.

- `health.show-details` is `never` in the base file. Probes are enabled (`/actuator/health/liveness` and `/actuator/health/readiness`).
- Dev may add `metrics`, `loggers`, and `mappings`, and may show health details.
- Prod does not widen exposure and does not show health details.
- H2 console is enabled only in the dev profile.

`ActuatorEndpointsTest` locks the base profile: health is UP without `$.components`, Prometheus is scraped, and unexposed endpoints are 404. Update that test when exposure changes.

## Metrics

- Common tag `application` is `${spring.application.name}` (`Recipes`).
- HTTP SLO histograms for `http.server.requests` are already set (50ms through 2s). Do not add a second histogram for the same metric.
- OTLP metric export stays disabled. Prometheus is the scrape path.
- Time a service operation with `@Timed(value = "recipe.<action>", description = "...")`. `recipe.search` is the existing timer and appears as `recipe_search_seconds_count`. `@Timed` needs `spring-boot-starter-aspectj` on the classpath.
- Observations for annotations are enabled (`management.observations.annotations.enabled`).

## Tracing and logs

- Sampling probability is `0.1` in the base file and `1.0` in dev.
- MDC keys stay `trace.id` and `span.id` so ECS log correlation keeps working.
- Prod console format is `ecs`, with `logging.structured.ecs.service.environment: production`.
- Hibernate SQL bind logging stays `WARN` in the base file. Slow-query logging is 50ms in dev and prod.
- Service mutation logs are `info` with the recipe id. Client errors are `warn` as `{method} {uri} -> {status} ({detail})`. Unexpected errors are `error` with `errorId` and the stack trace. See `recipes-api` for what may appear in the HTTP body.

## Checklist

- [ ] Base profile still hides env, heapdump, and health component details
- [ ] Prometheus scrape still includes `http_server_requests_seconds_bucket` and `application="Recipes"`
- [ ] New timers use the `recipe.<action>` name and a description
- [ ] OTLP metrics export remains off
- [ ] Prod logs stay ECS with `trace.id` and `span.id`
