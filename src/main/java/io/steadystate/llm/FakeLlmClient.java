package io.steadystate.llm;

import org.springframework.stereotype.Component;

/** Deterministic stand-in for a real LLM. No network, no API key, no token cost. */
@Component
public class FakeLlmClient implements LlmClient {
    @Override
    public String complete(String prompt) {
        return "summary#" + Integer.toHexString(prompt.hashCode());
    }
}
