package com.krishimitra.agent;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Last gate before text reaches the farmer. Deterministic code, not another LLM call:
 *  - removes dosage statements that are not present in retrieved evidence,
 *  - guarantees source + timestamp for weather / market data,
 *  - labels simulated or saved-copy data,
 *  - adds the "possible cause, not a confirmed diagnosis" and "consult KVK" safeguards.
 */
@Component
public class ResponseValidator {
    public record Outcome(String text, List<String> warnings) {}

    private static final Pattern DOSE = Pattern.compile(
            "(?i)\\b\\d+(?:\\.\\d+)?\\s*(?:ml|g|gm|kg|l|litres?|liters?)\\b[^.\\n]*?\\b(?:per|in|/)\\s*(?:acre|hectare|ha|litres?|liters?|l|tank|pump)\\b"
                    + "|\\b\\d+(?:\\.\\d+)?\\s*(?:ml|g|gm|kg)\\s*/\\s*(?:acre|ha|l|litre)\\b");
    private static final Pattern QTY = Pattern.compile("(?i)\\d+(?:\\.\\d+)?\\s*(?:ml|g|gm|kg|l|litres?|liters?)\\b");

    public Outcome validate(String answer, List<AgentResult> results) {
        List<String> warnings = new ArrayList<>();
        String evidence = norm(results.stream().map(AgentResult::evidence).reduce("", (x, y) -> x + " " + y));

        // 1) strip unsupported dosages
        StringBuilder kept = new StringBuilder();
        boolean removed = false;
        for (String sentence : (answer == null ? "" : answer).split("(?<=[.!?])\\s+")) {
            if (DOSE.matcher(sentence).find() && !dosesSupported(sentence, evidence)) { removed = true; continue; }
            kept.append(sentence).append(' ');
        }
        String text = kept.toString().trim();
        if (removed) {
            warnings.add("A dosage that was not backed by a source was removed.");
            text += " For any pesticide or fertiliser quantity, please follow the product label or ask your agriculture officer or Krishi Vigyan Kendra.";
        }

        String lower = text.toLowerCase();
        boolean cropOk = false, anyUseful = false;
        for (AgentResult r : results) {
            if (r.status() == AgentResult.Status.OK) anyUseful = true;
            switch (r.agent()) {
                case WEATHER_AGENT -> {
                    if (r.status() == AgentResult.Status.OK) {
                        if (!lower.contains("open-meteo")) text += " Weather data source: Open-Meteo, observed " + r.dataTimestamp() + ".";
                        if (r.stale()) text += " This is older saved weather data because the live weather service was not available.";
                    }
                }
                case MARKET_AGENT -> {
                    if (r.status() == AgentResult.Status.OK) {
                        if (r.simulated()) text += " Important: these prices are simulated demo data, not real market prices.";
                        else if (!lower.contains("agmarknet")) text += " Price source: AGMARKNET, report date " + r.dataTimestamp() + ".";
                        if (r.stale() && !r.simulated()) text += " These are saved reports because the live price service was not available.";
                    }
                }
                case CROP_AGENT -> {
                    if (r.status() == AgentResult.Status.OK) cropOk = true;
                }
                default -> { }
            }
        }
        if (cropOk && !lower.contains("not a confirmed") && !lower.contains("confirm with"))
            text += " This is only a possible explanation, not a confirmed diagnosis. Please confirm with your local agriculture officer or Krishi Vigyan Kendra before treatment.";
        boolean noEvidence = results.stream().anyMatch(r -> r.status() == AgentResult.Status.NO_EVIDENCE);
        if (noEvidence && !lower.contains("krishi vigyan") && !lower.contains("kvk") && !text.contains("Krishi Vigyan"))
            text += " I could not find reliable guidance for part of this in my knowledge base, so please consult your nearest Krishi Vigyan Kendra or agriculture officer.";
        if (!anyUseful && text.isBlank())
            text = "I could not get reliable information for this right now. Please try again in a little while, or contact your nearest Krishi Vigyan Kendra or agriculture officer.";
        return new Outcome(text.trim(), warnings);
    }

    private static boolean dosesSupported(String sentence, String normEvidence) {
        Matcher m = QTY.matcher(sentence);
        boolean any = false;
        while (m.find()) {
            any = true;
            String q = norm(m.group());
            if (!Pattern.compile("(?<![\\d.])" + Pattern.quote(q)).matcher(normEvidence).find()) return false;
        }
        return any;
    }

    private static String norm(String s) { return s == null ? "" : s.toLowerCase().replaceAll("\\s+", ""); }
}
