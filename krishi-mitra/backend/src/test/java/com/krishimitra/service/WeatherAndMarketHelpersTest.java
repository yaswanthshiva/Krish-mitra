package com.krishimitra.service;

import com.krishimitra.service.WeatherService.DayForecast;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WeatherAndMarketHelpersTest {
    @Test
    void weatherFlagsUseRainThresholds() {
        var w = WeatherService.warnings(List.of(
                new DayForecast("2026-11-22", 30.0, 22.0, 2.0, 20),
                new DayForecast("2026-11-23", 29.0, 22.0, 20.0, 80),
                new DayForecast("2026-11-24", 41.0, 25.0, 70.0, 90)));
        assertEquals(3, w.size());
        assertTrue(w.get(0).contains("moderate"));
        assertTrue(w.stream().anyMatch(s -> s.contains("heavy")));
        assertTrue(w.stream().anyMatch(s -> s.contains("hot")));
    }

    @Test
    void marketDatesSortChronologically() {
        assertTrue(MarketService.sortableDate("05/11/2026").compareTo(MarketService.sortableDate("28/10/2026")) > 0);
    }

    @Test
    void glossaryUnderstandsTeluguAndHindiCropNames() {
        assertEquals("COTTON", Glossary.canonicalCrop("నా పత్తి ఆకులు"));
        assertEquals("PADDY", Glossary.canonicalCrop("धान की फसल"));
        assertEquals("CHILLI", Glossary.canonicalCrop("green chillies"));
        assertNull(Glossary.canonicalCrop("sugarcane"));
    }
}
