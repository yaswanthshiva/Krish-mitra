package com.krishimitra.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.krishimitra.common.ExternalServiceException;
import com.krishimitra.common.HttpSupport;
import com.krishimitra.common.LanguageUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Sarvam AI: speech-to-text (Saarika), translation (Mayura) and text-to-speech (Bulbul) for Indian languages.
 * Endpoint shapes follow Sarvam's public docs; re-check them against https://docs.sarvam.ai if a call fails.
 */
@Component
@Slf4j
public class SarvamClient {
    public record SttResult(String transcript, String language) {}

    private final RestClient http;
    private final String key, sttModel, translateModel, translateMode, ttsModel, speaker;

    public SarvamClient(@Value("${krishi.sarvam.base-url}") String baseUrl,
                        @Value("${krishi.sarvam.api-key:}") String key,
                        @Value("${krishi.sarvam.stt-model}") String sttModel,
                        @Value("${krishi.sarvam.translate-model}") String translateModel,
                        @Value("${krishi.sarvam.translate-mode}") String translateMode,
                        @Value("${krishi.sarvam.tts-model}") String ttsModel,
                        @Value("${krishi.sarvam.tts-speaker}") String speaker) {
        this.http = HttpSupport.client(baseUrl, Duration.ofSeconds(40));
        this.key = key; this.sttModel = sttModel; this.translateModel = translateModel;
        this.translateMode = translateMode; this.ttsModel = ttsModel; this.speaker = speaker;
    }

    public boolean configured() { return !key.isBlank(); }

    /** @param languageHint te | hi | en | null (null = let Sarvam auto-detect) */
    public SttResult speechToText(byte[] audio, String filename, String languageHint) {
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("file", new ByteArrayResource(audio) { @Override public String getFilename() { return filename; } });
        form.add("model", sttModel);
        form.add("language_code", languageHint == null ? "unknown" : LanguageUtil.sarvamCode(languageHint));
        JsonNode n = call("speech-to-text", () -> http.post().uri("/speech-to-text")
                .header("api-subscription-key", key).contentType(MediaType.MULTIPART_FORM_DATA)
                .body(form).retrieve().body(JsonNode.class));
        String text = n == null ? "" : n.path("transcript").asText("");
        String lang = n == null ? null : n.path("language_code").asText(null);
        return new SttResult(text.trim(), lang == null || lang.equals("null") ? languageHint : LanguageUtil.normalize(lang));
    }

    public String translate(String text, String from, String to) {
        List<String> parts = new ArrayList<>();
        for (String chunk : LanguageUtil.chunk(text, 900)) {
            Map<String, Object> body = Map.of("input", chunk,
                    "source_language_code", LanguageUtil.sarvamCode(from),
                    "target_language_code", LanguageUtil.sarvamCode(to),
                    "model", translateModel, "mode", translateMode, "enable_preprocessing", true);
            JsonNode n = call("translate", () -> http.post().uri("/translate")
                    .header("api-subscription-key", key).contentType(MediaType.APPLICATION_JSON)
                    .body(body).retrieve().body(JsonNode.class));
            String t = n == null ? "" : n.path("translated_text").asText("");
            if (t.isBlank()) throw new ExternalServiceException("Sarvam", "Translation returned nothing.");
            parts.add(t);
        }
        return String.join(" ", parts);
    }

    /** Returns base64 WAV clips, one per text chunk, to be played in order. */
    public List<String> textToSpeech(String text, String lang) {
        List<String> audios = new ArrayList<>();
        for (String chunk : LanguageUtil.chunk(text, 450)) {
            Map<String, Object> body = Map.of("text", chunk, "target_language_code", LanguageUtil.sarvamCode(lang),
                    "speaker", speaker, "model", ttsModel, "enable_preprocessing", true);
            JsonNode n = call("text-to-speech", () -> http.post().uri("/text-to-speech")
                    .header("api-subscription-key", key).contentType(MediaType.APPLICATION_JSON)
                    .body(body).retrieve().body(JsonNode.class));
            if (n == null || !n.path("audios").isArray() || n.path("audios").isEmpty())
                throw new ExternalServiceException("Sarvam", "Speech synthesis returned no audio.");
            n.path("audios").forEach(a -> audios.add(a.asText()));
        }
        return audios;
    }

    private <T> T call(String op, Supplier<T> s) {
        if (!configured()) throw new ExternalServiceException("Sarvam", "Voice service is not configured (SARVAM_API_KEY missing).");
        try {
            return s.get();
        } catch (RestClientResponseException e) {
            log.warn("Sarvam {} failed: HTTP {}", op, e.getStatusCode().value());
            throw new ExternalServiceException("Sarvam", "Voice service error during " + op + " (HTTP " + e.getStatusCode().value() + ").");
        } catch (RestClientException e) {
            throw new ExternalServiceException("Sarvam", "Voice service is unreachable.");
        }
    }
}
