package com.localboost.assistant;

import com.fasterxml.jackson.databind.JsonNode;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class GeminiService {
    private final RestClient client;
    private final String apiKey;
    private final String model;

    @org.springframework.beans.factory.annotation.Autowired
    public GeminiService(RestClient.Builder builder,
                         @Value("${app.gemini.api-key}") String apiKey,
                         @Value("${app.gemini.model}") String model) {
        this(createClient(builder), apiKey, model);
    }

    GeminiService(RestClient client, String apiKey, String model) {
        this.client = client;
        this.apiKey = apiKey;
        this.model = model;
    }

    private static RestClient createClient(RestClient.Builder builder) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10)).build());
        factory.setReadTimeout(Duration.ofSeconds(45));
        return builder.baseUrl("https://generativelanguage.googleapis.com/v1beta")
                .requestFactory(factory).build();
    }

    public String reply(String message) {
        if (apiKey.isBlank() || !model.matches("[a-zA-Z0-9._-]+")) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "The AI assistant is not configured yet.");
        }
        var request = Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", """
                        You are LocalBoost's assistant. Help local businesses and influencers draft campaign
                        descriptions, proposals, and promotional ideas. LocalBoost supports profiles, campaigns,
                        applications, and messaging between accepted collaborators. Keep answers concise.
                        You cannot access accounts, campaigns, private messages, or perform actions.
                        Each question is independent; do not claim to remember previous messages.
                        """))),
                "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", message)))),
                "generationConfig", Map.of("maxOutputTokens", 1024));
        try {
            JsonNode response = client.post().uri("/models/{model}:generateContent", model)
                    .header("x-goog-api-key", apiKey)
                    .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                    .body(request).retrieve().body(JsonNode.class);
            StringBuilder reply = new StringBuilder();
            if (response != null) {
                for (JsonNode part : response.path("candidates").path(0).path("content").path("parts")) {
                    if (!part.path("thought").asBoolean(false) && part.hasNonNull("text")) {
                        reply.append(part.path("text").asText());
                    }
                }
            }
            if (reply.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "The AI assistant could not answer this question. Try rephrasing it.");
            }
            return reply.toString();
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 429) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                        "The AI assistant is busy. Please try again later.");
            }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "The AI assistant is temporarily unavailable.");
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Could not reach the AI assistant. Please try again.");
        }
    }
}
