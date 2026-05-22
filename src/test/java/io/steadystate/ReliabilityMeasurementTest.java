package io.steadystate;

import io.steadystate.llm.FaultInjectingLlmClient;
import io.steadystate.llm.FaultType;
import io.steadystate.reliability.ResilientLlmService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The headline experiment: inject a rate-limit fault on half of all calls, then measure
 * availability and tail latency WITHOUT protection vs WITH retry + circuit breaker + fallback.
 *
 * Run: ./gradlew test --tests ReliabilityMeasurementTest -i   (numbers print to console)
 */
@SpringBootTest
class ReliabilityMeasurementTest {

    private static final int N = 300;
    // 30% models transient faults (rate limits under load), where retry should recover most calls.
    // A sustained higher rate would correctly trip the breaker into load-shedding instead — a
    // separate regime worth its own experiment.
    private static final double FAULT_RATE = 0.3;
    private static final long SEED = 42L; // makes the "random" failure run reproducible

    @Autowired
    FaultInjectingLlmClient llm;

    @Autowired
    ResilientLlmService service;

    @Test
    void protectionImprovesAvailabilityUnderFaults() {
        Result baseline = run(false);
        Result guarded = run(true);

        System.out.printf("%n=== steadystate: %d calls, %.0f%% rate-limit injected ===%n", N, FAULT_RATE * 100);
        baseline.print("NO protection (raw call)");
        guarded.print("WITH retry + circuit breaker + fallback");
        System.out.printf("availability: %.1f%% -> %.1f%%   |   p95 latency: %dus -> %dus%n",
                baseline.availability() * 100, guarded.availability() * 100,
                baseline.p95Micros(), guarded.p95Micros());

        assertTrue(guarded.availability() > baseline.availability(),
                "protection should raise availability under injected faults");
    }

    private Result run(boolean guarded) {
        llm.seed(SEED);
        llm.configure(FaultType.RATE_LIMIT, FAULT_RATE);
        Result r = new Result();
        for (int i = 0; i < N; i++) {
            long start = System.nanoTime();
            try {
                String out = guarded ? service.summarize("doc " + i) : llm.complete("doc " + i);
                if (out != null && out.startsWith("[degraded]")) {
                    r.degraded++;
                } else {
                    r.ok++;
                }
            } catch (RuntimeException e) {
                r.failed++;
            }
            r.latenciesMicros.add((System.nanoTime() - start) / 1000);
        }
        return r;
    }

    private static final class Result {
        int ok;
        int degraded;
        int failed;
        final List<Long> latenciesMicros = new ArrayList<>();

        /** Available = full success OR a graceful degraded response (a hard error is not). */
        double availability() {
            int total = ok + degraded + failed;
            return total == 0 ? 0.0 : (double) (ok + degraded) / total;
        }

        long p95Micros() {
            if (latenciesMicros.isEmpty()) {
                return 0;
            }
            List<Long> sorted = new ArrayList<>(latenciesMicros);
            Collections.sort(sorted);
            int idx = (int) Math.ceil(0.95 * sorted.size()) - 1;
            idx = Math.max(0, Math.min(idx, sorted.size() - 1));
            return sorted.get(idx);
        }

        void print(String label) {
            System.out.printf("  %-44s ok=%d degraded=%d failed=%d availability=%.1f%% p95=%dus%n",
                    label, ok, degraded, failed, availability() * 100, p95Micros());
        }
    }
}
