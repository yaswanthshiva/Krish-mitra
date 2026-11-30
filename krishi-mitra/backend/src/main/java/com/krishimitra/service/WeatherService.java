package com.krishimitra.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krishimitra.common.ExternalServiceException;
import com.krishimitra.common.HttpSupport;
import com.krishimitra.entity.WeatherRecord;
import com.krishimitra.repository.WeatherRecordRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Weather from Open-Meteo (free, key-less, model-based forecast). It is NOT an official IMD product, and the
 * warnings below are simple threshold flags derived from the forecast. Official warnings: https://mausam.imd.gov.in
 */
@Service
@Slf4j
public class WeatherService {
    public record DayForecast(String date, Double tMax, Double tMin, Double rainMm, Integer rainProbability) {}
    public record WeatherReport(String location, Double latitude, Double longitude, Double temperatureC, Integer humidity,
                                Double precipitationMm, List<DayForecast> days, List<String> warnings, String source,
                                String observedAt, String fetchedAt, boolean stale, String note) {}
    private record Geo(String name, double lat, double lon) {}

    static final String NOTE = "Forecast comes from Open-Meteo, not from IMD. For official warnings see mausam.imd.gov.in.";

    private final RestClient http = HttpSupport.client(null, Duration.ofSeconds(15));
    private final WeatherRecordRepository repo;
    private final ObjectMapper mapper;

    public WeatherService(WeatherRecordRepository repo, ObjectMapper mapper) { this.repo = repo; this.mapper = mapper; }

    public WeatherReport get(String place, Double lat, Double lon) {
        boolean coords = lat != null && lon != null;
        if (!coords && (place == null || place.isBlank()))
            throw new ExternalServiceException("Weather", "Please tell me your district or village.");
        String key = coords ? String.format(Locale.ROOT, "%.2f,%.2f", lat, lon) : "place:" + place.trim().toLowerCase(Locale.ROOT);
        try {
            Geo g = coords ? new Geo(place == null || place.isBlank() ? "Your farm" : place, lat, lon) : geocode(place.trim());
            WeatherReport r = forecast(g);
            try {
                WeatherRecord rec = new WeatherRecord();
                rec.setLocationKey(key); rec.setSource("Open-Meteo"); rec.setPayload(mapper.writeValueAsString(r));
                repo.save(rec);
            } catch (Exception e) { log.debug("Could not cache weather: {}", e.getMessage()); }
            return r;
        } catch (ExternalServiceException e) {
            Optional<WeatherRecord> last = repo.findFirstByLocationKeyOrderByCreatedAtDesc(key);
            if (last.isPresent()) {
                try {
                    WeatherReport o = mapper.readValue(last.get().getPayload(), WeatherReport.class);
                    return new WeatherReport(o.location(), o.latitude(), o.longitude(), o.temperatureC(), o.humidity(),
                            o.precipitationMm(), o.days(), o.warnings(), o.source(), o.observedAt(), o.fetchedAt(), true,
                            "Live weather service unavailable; showing last saved data. " + NOTE);
                } catch (Exception ignored) { /* fall through */ }
            }
            throw e;
        }
    }

    private Geo geocode(String place) {
        URI uri = UriComponentsBuilder.fromUriString("https://geocoding-api.open-meteo.com/v1/search")
                .queryParam("name", place).queryParam("count", 1).queryParam("language", "en")
                .queryParam("format", "json").queryParam("country_code", "IN").build().encode().toUri();
        try {
            JsonNode n = http.get().uri(uri).retrieve().body(JsonNode.class);
            JsonNode r = n == null ? null : n.path("results").path(0);
            if (r == null || r.isMissingNode() || r.isNull())
                throw new ExternalServiceException("Weather", "I could not find '" + place + "'. Please say your district name.");
            return new Geo(r.path("name").asText(place), r.path("latitude").asDouble(), r.path("longitude").asDouble());
        } catch (RestClientException e) {
            throw new ExternalServiceException("Weather", "Weather location service is unreachable.");
        }
    }

    private WeatherReport forecast(Geo g) {
        URI uri = UriComponentsBuilder.fromUriString("https://api.open-meteo.com/v1/forecast")
                .queryParam("latitude", g.lat()).queryParam("longitude", g.lon())
                .queryParam("current", "temperature_2m,relative_humidity_2m,precipitation")
                .queryParam("daily", "temperature_2m_max,temperature_2m_min,precipitation_sum,precipitation_probability_max")
                .queryParam("timezone", "Asia/Kolkata").queryParam("forecast_days", 5).build().encode().toUri();
        try {
            JsonNode n = http.get().uri(uri).retrieve().body(JsonNode.class);
            if (n == null || n.path("current").isMissingNode()) throw new ExternalServiceException("Weather", "Weather service returned no data.");
            JsonNode c = n.path("current"), d = n.path("daily");
            List<DayForecast> days = new ArrayList<>();
            for (int i = 0; i < d.path("time").size(); i++) {
                days.add(new DayForecast(d.path("time").get(i).asText(), dbl(d, "temperature_2m_max", i), dbl(d, "temperature_2m_min", i),
                        dbl(d, "precipitation_sum", i), d.path("precipitation_probability_max").has(i) && !d.path("precipitation_probability_max").get(i).isNull()
                                ? d.path("precipitation_probability_max").get(i).asInt() : null));
            }
            return new WeatherReport(g.name(), g.lat(), g.lon(),
                    c.path("temperature_2m").isNull() ? null : c.path("temperature_2m").asDouble(),
                    c.path("relative_humidity_2m").isNull() ? null : c.path("relative_humidity_2m").asInt(),
                    c.path("precipitation").isNull() ? null : c.path("precipitation").asDouble(),
                    days, warnings(days), "Open-Meteo", c.path("time").asText() + " IST", Instant.now().toString(), false, NOTE);
        } catch (RestClientException e) {
            throw new ExternalServiceException("Weather", "Weather service is unreachable.");
        }
    }

    private static Double dbl(JsonNode d, String f, int i) {
        JsonNode x = d.path(f).get(i);
        return x == null || x.isNull() ? null : x.asDouble();
    }

    /** Threshold flags from the forecast (IMD 24h rainfall classes: moderate 15.6-64.4 mm, heavy 64.5+ mm). */
    static List<String> warnings(List<DayForecast> days) {
        List<String> w = new ArrayList<>();
        for (DayForecast d : days) {
            if (d.rainMm() != null && d.rainMm() >= 64.5) w.add(d.date() + ": heavy rain forecast (" + Math.round(d.rainMm()) + " mm)");
            else if (d.rainMm() != null && d.rainMm() >= 15.6) w.add(d.date() + ": moderate rain forecast (" + Math.round(d.rainMm()) + " mm)");
            if (d.tMax() != null && d.tMax() >= 40) w.add(d.date() + ": very hot day forecast (" + Math.round(d.tMax()) + " °C)");
        }
        return w;
    }
}
