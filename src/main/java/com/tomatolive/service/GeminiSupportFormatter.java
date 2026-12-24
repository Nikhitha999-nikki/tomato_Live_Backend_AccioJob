package com.tomatolive.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Service
public class GeminiSupportFormatter {
    private final String apiKey;
    private final String model;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public GeminiSupportFormatter(
            @Value("${ai.gemini-api-key:}") String apiKey,
            @Value("${ai.gemini-model:gemini-1.5-flash}") String model,
            ObjectMapper objectMapper) {
        this.apiKey = apiKey;
        this.model = model;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
    }

    public String format(String factualAnswer) {
        if (apiKey == null || apiKey.isBlank()) return factualAnswer;
        try {
            String prompt = "Rephrase only this verified backend fact; do not add, infer, "
                    + "change or invent any status, location, payment or ETA: "
                    + factualAnswer;
            String body = objectMapper.writeValueAsString(
                    java.util.Map.of("contents", java.util.List.of(
                            java.util.Map.of("parts", java.util.List.of(
                                    java.util.Map.of("text", prompt))))));
            String encodedModel = URLEncoder.encode(model, StandardCharsets.UTF_8);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://generativelanguage.googleapis.com/v1beta/models/"
                            + encodedModel + ":generateContent?key=" + apiKey))
                    .timeout(Duration.ofSeconds(5))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response =
                    httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) return factualAnswer;
            JsonNode root = objectMapper.readTree(response.body());
            JsonNode text = root.path("candidates").path(0)
                    .path("content").path("parts").path(0).path("text");
            return text.isTextual() ? text.asText() : factualAnswer;
        } catch (Exception exception) {
            return factualAnswer;
        }
    }
}
