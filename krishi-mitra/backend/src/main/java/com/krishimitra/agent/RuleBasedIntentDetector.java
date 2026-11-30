package com.krishimitra.agent;

import com.krishimitra.service.Glossary;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Keyword fallback used when the LLM is unavailable, so routing never completely fails. */
public final class RuleBasedIntentDetector {
    private RuleBasedIntentDetector() {}

    private static boolean has(String t, String... words) { for (String w : words) if (t.contains(w)) return true; return false; }

    public static Analysis detect(String english) {
        String t = english == null ? "" : english.toLowerCase(Locale.ROOT);
        String crop = Glossary.display(Glossary.canonicalCrop(t));
        boolean weather = has(t, "rain", "weather", "temperature", "forecast", "humid", "storm", "cyclone", "heat");
        boolean market = has(t, "price", "mandi", "market", "rate of", "sell", "msp");
        boolean scheme = has(t, "scheme", "subsid", "pm-kisan", "pm kisan", "pmkisan", "insurance", "kisan credit", "loan", "soil health card", "yojana");
        boolean irrigation = has(t, "irrigat", "watering", "how much water");
        boolean fertilizer = has(t, "fertili", "urea", "dap", "npk", "manure", "nutrient");
        boolean problem = has(t, "yellow", "spot", "pest", "disease", "wilt", "curl", "insect", "dying", "fungus", "worm", "blight", "rot", "dry", "unusual", "symptom", "attack");

        String intent;
        if (scheme) intent = "GOVERNMENT_SCHEME";
        else if (market) intent = "MARKET_PRICE";
        else if (problem) intent = "CROP_DISEASE";
        else if (irrigation) intent = "IRRIGATION_ADVICE";
        else if (fertilizer) intent = "FERTILIZER_INFORMATION";
        else if (weather) intent = "WEATHER_INFORMATION";
        else intent = "GENERAL_AGRICULTURE";

        List<String> agents = new ArrayList<>(MasterOrchestrator.agentsForIntent(intent).stream().map(Enum::name).toList());
        if (weather && !agents.contains("WEATHER_AGENT")) agents.add("WEATHER_AGENT");
        List<String> symptoms = new ArrayList<>();
        for (String s : List.of("yellow", "spot", "curl", "wilt", "rot", "dry", "worm", "insect", "blight"))
            if (t.contains(s)) symptoms.add(s);
        boolean clarify = intent.equals("CROP_DISEASE");
        return new Analysis(intent, crop, symptoms, null, market ? crop : null, null, null, agents, clarify,
                clarify ? List.of("Which part of the plant is affected, and for how many days?") : List.of());
    }
}
