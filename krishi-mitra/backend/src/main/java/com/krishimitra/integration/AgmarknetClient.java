package com.krishimitra.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.krishimitra.common.ExternalServiceException;
import com.krishimitra.common.HttpSupport;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/** Daily mandi prices published on data.gov.in (AGMARKNET dataset). Needs a free data.gov.in API key. */
@Component
@Slf4j
public class AgmarknetClient {
    public record Row(String state, String district, String market, String commodity, String variety,
                      String reportedDate, Double min, Double max, Double modal) {}

    private final RestClient http = HttpSupport.client(null, Duration.ofSeconds(20));
    private final String apiKey;
    private final String resource;

    public AgmarknetClient(@Value("${krishi.datagov.api-key:}") String apiKey,
                           @Value("${krishi.datagov.agmarknet-resource}") String resource) {
        this.apiKey = apiKey; this.resource = resource;
    }

    public boolean configured() { return !apiKey.isBlank(); }

    public List<Row> fetch(String commodity, String state, String district, int limit) {
        if (!configured()) throw new ExternalServiceException("AGMARKNET", "Market data API key is not configured (DATAGOV_API_KEY).");
        UriComponentsBuilder b = UriComponentsBuilder.fromUriString("https://api.data.gov.in/resource/" + resource)
                .queryParam("api-key", apiKey).queryParam("format", "json").queryParam("limit", limit)
                .queryParam("filters[commodity]", commodity);
        if (state != null && !state.isBlank()) b.queryParam("filters[state]", state);
        if (district != null && !district.isBlank()) b.queryParam("filters[district]", district);
        URI uri = b.build().encode().toUri();
        try {
            JsonNode n = http.get().uri(uri).retrieve().body(JsonNode.class);
            List<Row> rows = new ArrayList<>();
            if (n != null) for (JsonNode r : n.path("records")) {
                rows.add(new Row(r.path("state").asText(""), r.path("district").asText(""), r.path("market").asText(""),
                        r.path("commodity").asText(""), r.path("variety").asText(""), r.path("arrival_date").asText(""),
                        num(r, "min_price"), num(r, "max_price"), num(r, "modal_price")));
            }
            return rows;
        } catch (RestClientResponseException e) {
            log.warn("AGMARKNET HTTP {}", e.getStatusCode().value());
            throw new ExternalServiceException("AGMARKNET", "Market price service error (HTTP " + e.getStatusCode().value() + ").");
        } catch (RestClientException e) {
            throw new ExternalServiceException("AGMARKNET", "Market price service is unreachable.");
        }
    }

    private static Double num(JsonNode r, String f) {
        try { return Double.valueOf(r.path(f).asText("").trim()); } catch (NumberFormatException e) { return null; }
    }
}
