package com.krishimitra.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.krishimitra.common.ExternalServiceException;
import com.krishimitra.common.HttpSupport;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * LLM client supporting Groq (OpenAI-compatible Chat Completions) and Anthropic Messages API.
 * API keys never leave the server.
 */
@Component
@Slf4j
public class LlmClient {
    private final RestClient http;
    private final String apiKey;
    private final String model;
    private final String visionModel;
    private final boolean useGroq;
    private final String providerLabel;

    public LlmClient(@Value("${krishi.anthropic.base-url}") String anthropicBaseUrl,
                     @Value("${krishi.anthropic.api-key:}") String anthropicApiKey,
                     @Value("${krishi.anthropic.model}") String anthropicModel,
                     @Value("${krishi.groq.base-url:https://api.groq.com/openai}") String groqBaseUrl,
                     @Value("${krishi.groq.api-key:}") String groqApiKey,
                     @Value("${krishi.groq.model:openai/gpt-oss-120b}") String groqModel,
                     @Value("${krishi.groq.vision-model:qwen/qwen3.8-27b}") String groqVisionModel) {
        if (groqApiKey != null && !groqApiKey.isBlank()) {
            this.useGroq = true;
            this.apiKey = groqApiKey.trim();
            this.model = groqModel;
            this.visionModel = groqVisionModel;
            this.providerLabel = "Groq";
            this.http = HttpSupport.client(groqBaseUrl, Duration.ofSeconds(45));
        } else if (anthropicApiKey != null && anthropicApiKey.trim().startsWith("gsk_")) {
            // Auto-route Groq keys placed in ANTHROPIC_API_KEY to Groq's OpenAI-compatible endpoint.
            this.useGroq = true;
            this.apiKey = anthropicApiKey.trim();
            this.model = (anthropicModel == null || anthropicModel.isBlank() || anthropicModel.startsWith("claude"))
                    ? groqModel : anthropicModel;
            this.visionModel = groqVisionModel;
            this.providerLabel = "Groq";
            this.http = HttpSupport.client(groqBaseUrl, Duration.ofSeconds(45));
        } else {
            this.useGroq = false;
            this.apiKey = anthropicApiKey == null ? "" : anthropicApiKey.trim();
            this.model = anthropicModel;
            this.visionModel = anthropicModel;
            this.providerLabel = "Claude";
            this.http = HttpSupport.client(anthropicBaseUrl, Duration.ofSeconds(45));
        }
        log.info("LLM provider initialized: {} (model={}, visionModel={})", providerLabel, model, visionModel);
    }

    public boolean configured() { return !apiKey.isBlank(); }

    public String complete(String system, String user, int maxTokens) {
        if (useGroq) {
            return callGroq(model, system, user, maxTokens);
        }
        return callAnthropic(Map.of("model", model, "max_tokens", maxTokens, "system", system,
                "messages", List.of(Map.of("role", "user", "content", user))));
    }

    public String completeWithImage(String system, String user, byte[] image, String mediaType, int maxTokens) {
        String encoded = Base64.getEncoder().encodeToString(image);
        if (useGroq) {
            String dataUri = "data:" + mediaType + ";base64," + encoded;
            List<Map<String, Object>> content = List.of(
                    Map.of("type", "text", "text", user),
                    Map.of("type", "image_url", "image_url", Map.of("url", dataUri))
            );
            return callGroq(visionModel, system, content, maxTokens);
        }
        Map<String, Object> img = Map.of("type", "image", "source",
                Map.of("type", "base64", "media_type", mediaType, "data", encoded));
        Map<String, Object> txt = Map.of("type", "text", "text", user);
        return callAnthropic(Map.of("model", model, "max_tokens", maxTokens, "system", system,
                "messages", List.of(Map.of("role", "user", "content", List.of(img, txt)))));
    }

    private String callGroq(String targetModel, String system, Object userContent, int maxTokens) {
        if (!configured()) throw new ExternalServiceException(providerLabel, "AI service is not configured (GROQ_API_KEY missing).");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", targetModel);
        body.put("max_tokens", Math.max(maxTokens, 512));
        if (targetModel.startsWith("openai/gpt-oss")) {
            body.put("reasoning_effort", "low");
        }
        body.put("messages", List.of(
                Map.of("role", "system", "content", system),
                Map.of("role", "user", "content", userContent)
        ));
        try {
            JsonNode n = http.post().uri("/v1/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(JsonNode.class);
            String text = n == null ? "" : n.path("choices").path(0).path("message").path("content").asText("");
            if (text.isBlank()) throw new ExternalServiceException(providerLabel, "AI service returned an empty answer.");
            return text.trim();
        } catch (RestClientResponseException e) {
            log.warn("Groq HTTP {}: {}", e.getStatusCode().value(), e.getResponseBodyAsString());
            throw new ExternalServiceException(providerLabel, "AI service error (HTTP " + e.getStatusCode().value() + ").");
        } catch (RestClientException e) {
            throw new ExternalServiceException(providerLabel, "AI service is unreachable.");
        }
    }

    private String callAnthropic(Map<String, Object> body) {
        if (!configured()) throw new ExternalServiceException(providerLabel, "AI service is not configured (ANTHROPIC_API_KEY missing).");
        try {
            JsonNode n = http.post().uri("/v1/messages")
                    .header("x-api-key", apiKey).header("anthropic-version", "2023-06-01")
                    .contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(JsonNode.class);
            StringBuilder sb = new StringBuilder();
            if (n != null) for (JsonNode c : n.path("content")) if ("text".equals(c.path("type").asText())) sb.append(c.path("text").asText());
            if (sb.isEmpty()) throw new ExternalServiceException(providerLabel, "AI service returned an empty answer.");
            return sb.toString().trim();
        } catch (RestClientResponseException e) {
            log.warn("Claude HTTP {}", e.getStatusCode().value());
            throw new ExternalServiceException(providerLabel, "AI service error (HTTP " + e.getStatusCode().value() + ").");
        } catch (RestClientException e) {
            throw new ExternalServiceException(providerLabel, "AI service is unreachable.");
        }
    }
}
