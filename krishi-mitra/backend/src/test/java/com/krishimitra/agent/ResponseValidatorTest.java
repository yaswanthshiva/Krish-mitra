package com.krishimitra.agent;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ResponseValidatorTest {
    private final ResponseValidator v = new ResponseValidator();

    private AgentResult crop(String evidence) {
        return AgentResult.ok(AgentName.CROP_AGENT, "s", List.of(), null, false, false, evidence);
    }

    @Test
    void removesDosageNotFoundInEvidence() {
        var out = v.validate("Check the leaves. Spray 5 ml per litre of water every week.", List.of(crop("General drainage advice.")));
        assertFalse(out.text().contains("5 ml"));
        assertFalse(out.warnings().isEmpty());
        assertTrue(out.text().toLowerCase().contains("label"));
    }

    @Test
    void keepsDosageThatAppearsInEvidence() {
        var out = v.validate("Use 2 ml per litre as per the source.", List.of(crop("Label dose is 2 ml per litre of water.")));
        assertTrue(out.text().contains("2 ml per litre"));
        assertTrue(out.warnings().isEmpty());
    }

    @Test
    void addsDiagnosisDisclaimerForCropAnswers() {
        var out = v.validate("Yellow leaves may come from nitrogen shortage.", List.of(crop("")));
        assertTrue(out.text().contains("not a confirmed diagnosis"));
    }

    @Test
    void addsWeatherSourceAndTimestamp() {
        var w = AgentResult.ok(AgentName.WEATHER_AGENT, "s", List.of(), "2026-11-22T10:00 IST", false, false, "");
        var out = v.validate("Light rain is expected tomorrow.", List.of(w));
        assertTrue(out.text().contains("Open-Meteo"));
        assertTrue(out.text().contains("2026-11-22T10:00 IST"));
    }

    @Test
    void labelsSimulatedMarketData() {
        var m = AgentResult.ok(AgentName.MARKET_AGENT, "s", List.of(), "SIMULATED", true, false, "");
        var out = v.validate("Cotton is around 7000.", List.of(m));
        assertTrue(out.text().toLowerCase().contains("simulated"));
    }

    @Test
    void escalatesToKvkWhenNoEvidence() {
        var n = AgentResult.noEvidence(AgentName.CROP_AGENT, "none");
        var out = v.validate("I am not sure.", List.of(n));
        assertTrue(out.text().contains("Krishi Vigyan Kendra"));
    }
}
