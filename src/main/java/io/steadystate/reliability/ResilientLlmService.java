package io.steadystate.reliability;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.steadystate.llm.FaultInjectingLlmClient;
import org.springframework.stereotype.Service;

/**
 * Wraps the (fault-prone) LLM call with retry + circuit breaker + a graceful fallback.
 *
 * The fallback is attached to {@code @Retry} (the outer aspect) so retries happen first
 * and the degraded response is returned only after they are exhausted — or immediately
 * once the circuit breaker is open.
 */
@Service
public class ResilientLlmService {

    private final FaultInjectingLlmClient llm;

    public ResilientLlmService(FaultInjectingLlmClient llm) {
        this.llm = llm;
    }

    @CircuitBreaker(name = "llm")
    @Retry(name = "llm", fallbackMethod = "degraded")
    public String summarize(String text) {
        return llm.complete("Summarize: " + text);
    }

    @SuppressWarnings("unused")
    private String degraded(String text, Throwable t) {
        return "[degraded] summary temporarily unavailable";
    }
}
