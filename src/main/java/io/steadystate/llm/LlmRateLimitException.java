package io.steadystate.llm;

/** Models a provider 429 (rate limit). */
public class LlmRateLimitException extends RuntimeException {
    public LlmRateLimitException(String message) {
        super(message);
    }
}
