package com.krishimitra.agent;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RuleBasedIntentDetectorTest {
    @Test
    void cottonYellowAndNoRainUsesCropAndWeather() {
        Analysis a = RuleBasedIntentDetector.detect("My cotton leaves are turning yellow and there has been no rain for several days");
        assertEquals("CROP_DISEASE", a.intent());
        assertEquals("Cotton", a.crop());
        assertTrue(a.agentsRequired().contains("CROP_AGENT"));
        assertTrue(a.agentsRequired().contains("WEATHER_AGENT"));
        assertTrue(a.needsClarification());
    }

    @Test
    void marketPriceRoutesToMarketAgent() {
        Analysis a = RuleBasedIntentDetector.detect("What is the current market price of cotton?");
        assertEquals("MARKET_PRICE", a.intent());
        assertEquals("Cotton", a.commodity());
        assertTrue(a.agentsRequired().contains("MARKET_AGENT"));
    }

    @Test
    void schemeRoutesToSchemesAgent() {
        Analysis a = RuleBasedIntentDetector.detect("How can I apply for PM-KISAN?");
        assertEquals("GOVERNMENT_SCHEME", a.intent());
        assertTrue(a.agentsRequired().contains("SCHEMES_AGENT"));
    }

    @Test
    void paddyProblemWithHeavyRainUsesBothAgents() {
        Analysis a = RuleBasedIntentDetector.detect("My paddy crop is showing unusual symptoms and heavy rainfall is expected");
        assertEquals("Paddy", a.crop());
        assertTrue(a.agentsRequired().contains("CROP_AGENT") && a.agentsRequired().contains("WEATHER_AGENT"));
    }

    @Test
    void rainQuestionRoutesToWeather() {
        Analysis a = RuleBasedIntentDetector.detect("Will it rain tomorrow in my district?");
        assertEquals("WEATHER_INFORMATION", a.intent());
    }
}
