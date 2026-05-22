package io.steadystate.web;

import io.steadystate.reliability.ResilientLlmService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/summarize")
public class SummarizeController {

    private final ResilientLlmService service;

    public SummarizeController(ResilientLlmService service) {
        this.service = service;
    }

    @PostMapping
    public Map<String, String> summarize(@RequestBody Map<String, String> body) {
        String text = body.getOrDefault("text", "");
        return Map.of("summary", service.summarize(text));
    }
}
