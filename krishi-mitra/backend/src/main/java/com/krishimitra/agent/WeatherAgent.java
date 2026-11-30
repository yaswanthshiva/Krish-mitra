package com.krishimitra.agent;

import com.krishimitra.common.ExternalServiceException;
import com.krishimitra.dto.Dtos.SourceRef;
import com.krishimitra.service.Glossary;
import com.krishimitra.service.RetrievalService;
import com.krishimitra.service.RetrievalService.Hit;
import com.krishimitra.service.WeatherService;
import com.krishimitra.service.WeatherService.DayForecast;
import com.krishimitra.service.WeatherService.WeatherReport;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Weather Intelligence Agent: live forecast + crop-specific weather guidance from the knowledge base. */
@Component
public class WeatherAgent implements Agent {
    private final WeatherService weather;
    private final RetrievalService retrieval;

    public WeatherAgent(WeatherService weather, RetrievalService retrieval) { this.weather = weather; this.retrieval = retrieval; }

    @Override public AgentName name() { return AgentName.WEATHER_AGENT; }

    @Override
    public AgentResult execute(AgentContext ctx) {
        boolean hasPlace = ctx.district() != null && !ctx.district().isBlank();
        if (!hasPlace && (ctx.lat() == null || ctx.lon() == null))
            return AgentResult.needsInfo(name(), "I need your district or village to fetch local weather. Please tell me or add it to your profile.");
        try {
            return build(weather.get(ctx.district(), ctx.lat(), ctx.lon()), ctx);
        } catch (ExternalServiceException e) {
            return AgentResult.unavailable(name(), e.getMessage());
        }
    }

    /** Turns an already-fetched report into agent output (also used by the advisory endpoint to avoid a second API call). */
    public AgentResult build(WeatherReport r, AgentContext ctx) {
        String crop = Glossary.canonicalCrop(ctx.analysis() == null ? null : ctx.analysis().crop());
        String q = (ctx.analysis() != null && ctx.analysis().intent().equals("IRRIGATION_ADVICE")) ? "irrigation water scheduling" : "heavy rain drainage field precautions";
        List<Hit> hits = retrieval.search(q, crop, Set.of("IRRIGATION", "WEATHER", "MANAGEMENT"), 2);

        StringBuilder s = new StringBuilder(describe(r));
        StringBuilder evidence = new StringBuilder();
        List<SourceRef> sources = new ArrayList<>(List.of(new SourceRef("Open-Meteo weather forecast", "Open-Meteo", "open-meteo.com", "https://open-meteo.com")));
        if (!hits.isEmpty()) {
            s.append("\nRelated guidance from the knowledge base: ");
            for (Hit h : hits) {
                s.append(h.chunk().text()).append(' ');
                evidence.append(h.chunk().text()).append("\n");
                sources.add(new SourceRef(h.chunk().title(), h.chunk().org(), h.chunk().reference(), h.chunk().url()));
            }
        }
        return AgentResult.ok(name(), s.toString().trim(), sources, r.observedAt(), false, r.stale(), evidence.toString());
    }

    static String describe(WeatherReport r) {
        StringBuilder s = new StringBuilder();
        s.append("Weather for ").append(r.location()).append(" (source: ").append(r.source()).append(", observed ").append(r.observedAt()).append(")");
        if (r.stale()) s.append(" [SAVED COPY: live service was unavailable]");
        s.append(": ");
        if (r.temperatureC() != null) s.append(String.format(Locale.ROOT, "%.0f°C now", r.temperatureC()));
        if (r.humidity() != null) s.append(", humidity ").append(r.humidity()).append("%");
        s.append(". Forecast: ");
        for (DayForecast d : r.days()) {
            s.append(d.date()).append(" rain ").append(d.rainMm() == null ? "n/a" : Math.round(d.rainMm()) + " mm");
            if (d.rainProbability() != null) s.append(" (").append(d.rainProbability()).append("% chance)");
            s.append("; ");
        }
        if (!r.warnings().isEmpty()) s.append("Flags: ").append(String.join("; ", r.warnings())).append(". ");
        s.append(r.note());
        return s.toString();
    }
}
