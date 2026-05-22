package io.steadystate.llm;

/** Models a call that exceeded its time budget. */
public class LlmTimeoutException extends RuntimeException {
    public LlmTimeoutException(String message) {
        super(message);
    }
}
