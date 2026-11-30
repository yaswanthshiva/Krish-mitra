package com.krishimitra.agent;

import java.util.List;

/** Everything an agent may use: the English query, the analysis, the farmer's location and conversation memory. */
public record AgentContext(Long farmerId, String query, Analysis analysis, String district, String state,
                           Double lat, Double lon, List<String> registeredCrops, List<String> history) {

    public record Profile(Long farmerId, String district, String state, Double lat, Double lon, List<String> registeredCrops) {}

    public static AgentContext from(Profile p, String query, Analysis a, List<String> history) {
        boolean named = a != null && a.location() != null;
        return new AgentContext(p.farmerId(), query, a, named ? a.location() : p.district(), named ? null : p.state(),
                named ? null : p.lat(), named ? null : p.lon(), p.registeredCrops(), history == null ? List.of() : history);
    }
}
