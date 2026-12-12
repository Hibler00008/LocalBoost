package com.localboost.assistant;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/assistant")
public class AssistantController {
    private final GeminiService gemini;

    public AssistantController(GeminiService gemini) { this.gemini = gemini; }

    public record Question(@NotBlank @Size(max = 4000) String message) {}
    public record Answer(String reply) {}

    @PostMapping
    public Answer ask(@Valid @RequestBody Question question) {
        return new Answer(gemini.reply(question.message().trim()));
    }
}
