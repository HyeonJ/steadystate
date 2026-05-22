package io.steadystate.llm;

import org.springframework.stereotype.Component;

import java.util.Random;

/**
 * Decorates an {@link LlmClient} and injects faults on a configurable fraction of calls.
 * The RNG is seedable so a "non-deterministic" failure run can be replayed exactly —
 * reproducing a flaky failure is one of the genuinely hard parts of agent reliability.
 */
@Component
public class FaultInjectingLlmClient implements LlmClient {

    private final LlmClient delegate;
    private volatile double faultProbability = 0.0;
    private volatile FaultType faultType = FaultType.NONE;
    private Random random = new Random();

    public FaultInjectingLlmClient(FakeLlmClient delegate) {
        this.delegate = delegate;
    }

    @Override
    public String complete(String prompt) {
        if (faultType != FaultType.NONE && random.nextDouble() < faultProbability) {
            switch (faultType) {
                case RATE_LIMIT -> throw new LlmRateLimitException("injected 429");
                case TIMEOUT -> throw new LlmTimeoutException("injected timeout");
                default -> { /* fall through to a real call */ }
            }
        }
        return delegate.complete(prompt);
    }

    public void configure(FaultType type, double probability) {
        this.faultType = type;
        this.faultProbability = probability;
    }

    /** Reseed so the same fault sequence can be replayed. */
    public void seed(long seed) {
        this.random = new Random(seed);
    }
}
