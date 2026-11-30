package com.krishimitra.agent;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/** The orchestrator's structured understanding of a farmer query. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Analysis(String intent, String crop, List<String> symptoms, String context, String commodity,
                       String location, String scheme, List<String> agentsRequired, boolean needsClarification,
                       List<String> clarifyingQuestions) {
    public static final List<String> INTENTS = List.of("CROP_DISEASE", "CROP_MANAGEMENT", "WEATHER_INFORMATION",
            "IRRIGATION_ADVICE", "MARKET_PRICE", "GOVERNMENT_SCHEME", "FERTILIZER_INFORMATION", "GENERAL_AGRICULTURE");

    public Analysis {
        if (intent == null || !INTENTS.contains(intent)) intent = "GENERAL_AGRICULTURE";
        symptoms = symptoms == null ? List.of() : symptoms;
        agentsRequired = agentsRequired == null ? List.of() : agentsRequired;
        clarifyingQuestions = clarifyingQuestions == null ? List.of() : clarifyingQuestions;
        if (crop != null && (crop.isBlank() || crop.equalsIgnoreCase("null"))) crop = null;
        if (location != null && (location.isBlank() || location.equalsIgnoreCase("null"))) location = null;
        if (commodity != null && (commodity.isBlank() || commodity.equalsIgnoreCase("null"))) commodity = null;
    }
}
