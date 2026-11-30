package com.krishimitra.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krishimitra.integration.LlmClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/** Understands the farmer's (already English) message: intent, crop, symptoms, location, agents needed. */
@Component
@Slf4j
public class IntentAnalyzer {
    private static final String SYSTEM = """
            You are the intent-analysis component of AI Krishi Mitra, an agriculture assistant for farmers in India.
            Read the farmer's message (already translated to English) and return ONLY a JSON object, no prose, with keys:
            intent: one of CROP_DISEASE, CROP_MANAGEMENT, WEATHER_INFORMATION, IRRIGATION_ADVICE, MARKET_PRICE, GOVERNMENT_SCHEME, FERTILIZER_INFORMATION, GENERAL_AGRICULTURE
            crop: Paddy, Cotton, Tomato, Chilli, Maize, another crop name, or null
            symptoms: array of short strings describing what the farmer observes
            context: other relevant facts (weather, timing, practices) or null
            commodity: the crop whose market price is wanted, or null
            location: a place the farmer names (village/district), or null
            scheme: government scheme name mentioned, or null
            agentsRequired: array containing any of CROP_AGENT, WEATHER_AGENT, MARKET_AGENT, SCHEMES_AGENT
            needsClarification: boolean
            clarifyingQuestions: array of at most 2 short questions
            Rules: a farmer mentioning rain or no rain together with a crop problem needs both CROP_AGENT and WEATHER_AGENT.
            Never assume a symptom such as yellow leaves means one particular disease. For crop-problem questions set
            needsClarification=true when the affected plant part, how widespread it is, how long it has lasted or the
            growth stage are not stated, and ask about them.
            """;

    private final LlmClient llm;
    private final ObjectMapper mapper;

    public IntentAnalyzer(LlmClient llm, ObjectMapper mapper) { this.llm = llm; this.mapper = mapper; }

    public Analysis analyze(String english, List<String> history, List<String> registeredCrops) {
        if (llm.configured()) {
            try {
                StringBuilder u = new StringBuilder();
                if (!registeredCrops.isEmpty()) u.append("Farmer's registered crops: ").append(String.join(", ", registeredCrops)).append("\n");
                if (!history.isEmpty()) u.append("Recent conversation:\n").append(String.join("\n", history)).append("\n");
                u.append("Farmer's message: ").append(english);
                String raw = llm.complete(SYSTEM, u.toString(), 500);
                int s = raw.indexOf('{'), e = raw.lastIndexOf('}');
                if (s >= 0 && e > s) return mapper.readValue(raw.substring(s, e + 1), Analysis.class);
            } catch (Exception ex) {
                log.warn("LLM intent analysis failed, using rule-based fallback: {}", ex.getMessage());
            }
        }
        return RuleBasedIntentDetector.detect(english);
    }
}
