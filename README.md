# steadystate

> Break your LLM calls on purpose, then measure how well they survive.

Most LLM tooling *observes* failures. `steadystate` *causes* them — injecting rate limits,
timeouts and other faults into an LLM call, then measuring **availability and latency with and
without** resilience (retry + circuit breaker + fallback).

Named after the *steady-state hypothesis* from chaos engineering: define what "healthy" looks
like, inject turbulence, and verify the system holds.

## Why

Wiring a circuit breaker is a tutorial. The hard, still-unsolved part of agent reliability is
**reproducing non-deterministic failures and proving graceful degradation under them.** This is a
small, runnable demonstration of exactly that — no API key, no token cost.

## Quickstart

```bash
./gradlew test --tests ReliabilityMeasurementTest -i
```

Example output (real run, seed=42):

```
=== steadystate: 300 calls, 30% rate-limit injected ===
  NO protection (raw call)                     ok=233 degraded=0 failed=67 availability=77.7%  p95=7us
  WITH retry + circuit breaker + fallback      ok=295 degraded=5 failed=0  availability=100.0% p95=60183us
  availability: 77.7% -> 100.0%   |   p95 latency: 7us -> 60183us
```

The trade-off is the point: protection lifts real success (77.7% -> 98.3%) and turns the rest into
graceful degradation instead of hard errors (availability -> 100%) — at the cost of tail latency
from retries (p95 7us -> ~60ms). Surfacing that trade-off, not hiding it, is the job.

Run the service:

```bash
./gradlew bootRun
curl -X POST localhost:8080/summarize -H "Content-Type: application/json" -d "{\"text\":\"hello world\"}"
```

## Design

- `LlmClient` — a one-method abstraction (swap the fake for Spring AI / OpenAI later).
- `FakeLlmClient` — deterministic, offline stand-in.
- `FaultInjectingLlmClient` — injects faults on a configurable fraction of calls; **seedable** so a
  "random" failure run can be replayed exactly.
- `ResilientLlmService` — `@Retry` + `@CircuitBreaker` + graceful fallback (Resilience4j).
- `ReliabilityMeasurementTest` — the experiment that produces the numbers.

## Roadmap

- [ ] More fault types: malformed/partial output, latency spikes, schema violations
- [ ] Real provider behind `LlmClient` (Spring AI) as an optional profile
- [ ] Export metrics to Prometheus/Grafana (`/actuator/prometheus` is already enabled)
- [ ] Language-agnostic: the experiment design is the asset — port it beyond the JVM

## Stack

Java 21 · Spring Boot 3.4 · Resilience4j 2 · Micrometer
