package com.krishimitra.service;

import com.krishimitra.agent.*;
import com.krishimitra.common.LanguageUtil;
import com.krishimitra.dto.Dtos.*;
import com.krishimitra.entity.AgriculturalAdvisory;
import com.krishimitra.repository.AdvisoryRepository;
import com.krishimitra.repository.FarmerRepository;
import com.krishimitra.service.TranslationService.Translated;
import com.krishimitra.service.WeatherService.WeatherReport;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Runs one specialist agent directly (for the /api/agents/* endpoints and feature pages) and localises its output. */
@Service
public class AgentFacade {
    private final Map<AgentName, Agent> agents = new EnumMap<>(AgentName.class);
    private final ContextBuilder contextBuilder;
    private final TranslationService translation;
    private final ResponseValidator validator;
    private final WeatherService weatherService;
    private final WeatherAgent weatherAgent;
    private final AdvisoryRepository advisories;
    private final FarmerRepository farmers;

    public AgentFacade(List<Agent> list, ContextBuilder contextBuilder, TranslationService translation, ResponseValidator validator,
                       WeatherService weatherService, WeatherAgent weatherAgent, AdvisoryRepository advisories, FarmerRepository farmers) {
        list.forEach(a -> agents.put(a.name(), a));
        this.contextBuilder = contextBuilder; this.translation = translation; this.validator = validator;
        this.weatherService = weatherService; this.weatherAgent = weatherAgent; this.advisories = advisories; this.farmers = farmers;
    }

    public AgentResult run(Long farmerId, AgentName name, Analysis analysis, String query) {
        AgentContext ctx = AgentContext.from(contextBuilder.profile(farmerId), query, analysis, List.of());
        try {
            return agents.get(name).execute(ctx);
        } catch (RuntimeException e) {
            return AgentResult.unavailable(name, "This service could not be completed right now.");
        }
    }

    /** Best-effort conversion of a farmer's text to English (returns the original text if translation fails). */
    public String toEnglish(String text, String lang) {
        Translated t = translation.translate(text, lang, "en");
        return t.ok() ? t.text() : text;
    }

    public AgentResponse respond(AgentResult r, String lang) {
        String english = validator.validate(r.summary(), List.of(r)).text();
        Translated t = translation.translate(english, "en", lang);
        return new AgentResponse(r.agent().name(), r.status().name(), t.ok() ? t.text() : english, english, r.sources(),
                r.dataTimestamp(), r.simulated(), t.ok());
    }

    public WeatherAdvisoryResponse weatherAdvisory(Long farmerId, String district, String crop, String lang) {
        AgentContext.Profile p = contextBuilder.profile(farmerId);
        boolean named = district != null && !district.isBlank();
        Analysis a = new Analysis("WEATHER_INFORMATION", crop, List.of(), null, null, named ? district : null, null, List.of(), false, List.of());
        AgentContext ctx = AgentContext.from(p, "weather advisory", a, List.of());
        if ((ctx.district() == null || ctx.district().isBlank()) && ctx.lat() == null)
            throw new com.krishimitra.common.BadRequestException("Please enter your district to see the weather.");
        WeatherReport report = weatherService.get(ctx.district(), ctx.lat(), ctx.lon());
        AgentResult r = weatherAgent.build(report, ctx);
        String english = validator.validate(r.summary(), List.of(r)).text();
        Translated t = translation.translate(english, "en", LanguageUtil.normalize(lang));
        saveAdvisory(farmerId, report, crop, english);
        return new WeatherAdvisoryResponse(report, t.ok() ? t.text() : english, english, r.sources(), t.ok());
    }

    private void saveAdvisory(Long farmerId, WeatherReport r, String crop, String body) {
        try {
            String title = "Weather advisory: " + r.location();
            var last = advisories.findFirstByFarmerIdAndTitleOrderByCreatedAtDesc(farmerId, title);
            if (last.isPresent() && Duration.between(last.get().getCreatedAt(), Instant.now()).toHours() < 3) return;
            AgriculturalAdvisory adv = new AgriculturalAdvisory();
            adv.setFarmer(farmers.getReferenceById(farmerId)); adv.setCrop(crop); adv.setTitle(title);
            adv.setBody(body.length() > 3000 ? body.substring(0, 3000) : body); adv.setSource("Open-Meteo");
            advisories.save(adv);
        } catch (Exception ignored) { /* advisory history is a convenience only */ }
    }
}
