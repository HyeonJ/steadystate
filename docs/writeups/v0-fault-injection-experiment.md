# Breaking an LLM call on purpose, and measuring whether it survives

*steadystate v0 — 2026-05*

## The gap

Wiring a circuit breaker around an LLM call is a tutorial — Spring AI + Resilience4j is documented
to death. What almost nobody shows is the part that actually matters in production:

1. **Reproducing** a non-deterministic failure so you can debug it, and
2. **Measuring** whether your retries and fallbacks actually buy you anything — and what they cost.

So I built the smallest thing that does both.

## The setup

A `/summarize` endpoint backed by an `LlmClient`. For a *reliability* experiment the model's
intelligence is irrelevant — only its failure modes are — so the default client is a deterministic
fake (no API key, no tokens). A decorator injects faults on a configurable fraction of calls, and it
is **seedable**: the same "random" failure run replays exactly. Reproducing flaky failures is the
hard part; a seed makes them deterministic on demand.

The call is wrapped with Resilience4j: `@Retry` (3 attempts, 20 ms backoff) + `@CircuitBreaker` + a
graceful fallback. Retry only retries the injected fault types; when the breaker is open it
short-circuits straight to the fallback instead of retrying a known-bad dependency.

## The experiment

300 calls, 30% of them hit an injected rate-limit (429) — modelling *transient* faults under load.
Availability and tail latency measured twice: calling the LLM directly, vs through the protected
service. `seed=42`.

| | real success | graceful degraded | hard failure | availability | p95 latency |
|---|---|---|---|---|---|
| No protection | 233 (77.7%) | 0 | 67 | 77.7% | 7 µs |
| Retry + breaker + fallback | 295 (98.3%) | 5 | 0 | 100.0% | 60.2 ms |

## What it says

- Retry recovered most transient faults: **real success 77.7% → 98.3%.**
- The few calls that exhausted their retries degraded gracefully instead of erroring:
  **hard failures 67 → 0.**
- That safety isn't free: **p95 latency 7 µs → ~60 ms** — the backoff on retried calls lands in the
  tail. On a user-facing path, that 60 ms may matter more than the last 2% of success.

The trade-off *is* the result. A reliability change that reports only the win is hiding half the
story.

## What this does NOT prove

- It's a **fake** LLM and a **single** fault type (rate limit). Malformed output, latency spikes and
  schema violations behave differently and aren't covered yet.
- 30% is a *transient* regime. At a sustained higher failure rate the breaker correctly trips into
  load-shedding and the picture inverts (almost everything degrades) — that deserves its own run.
- There is no real traffic, real cost pressure, or real SLA here. Solo work like this builds the
  *evidence and the muscle*; real scale comes from the role it is meant to open the door to.

## Next

- Add the fault types retries *can't* fix, to show where the breaker earns its keep.
- A sustained-outage experiment for the load-shedding regime.
- Swap the fake for a real provider behind the same `LlmClient` interface.

---

Reproduce: `./gradlew test --tests ReliabilityMeasurementTest -i`
