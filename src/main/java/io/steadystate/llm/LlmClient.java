package io.steadystate.llm;

/** A minimal LLM call abstraction. Swap the fake for a real provider (Spring AI, OpenAI, ...) later. */
public interface LlmClient {
    String complete(String prompt);
}
