package com.krishimitra.controller;

import com.krishimitra.agent.AgentContext;
import com.krishimitra.common.ApiResponse;
import com.krishimitra.common.BadRequestException;
import com.krishimitra.dto.Dtos.WeatherAdvisoryResponse;
import com.krishimitra.security.AuthUtil;
import com.krishimitra.service.AgentFacade;
import com.krishimitra.service.ContextBuilder;
import com.krishimitra.service.WeatherService;
import com.krishimitra.service.WeatherService.WeatherReport;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/weather")
public class WeatherController {
    private final WeatherService weather;
    private final ContextBuilder contexts;
    private final AgentFacade facade;

    public WeatherController(WeatherService weather, ContextBuilder contexts, AgentFacade facade) {
        this.weather = weather; this.contexts = contexts; this.facade = facade;
    }

    private WeatherReport report(Authentication a, String district) {
        if (district != null && !district.isBlank()) return weather.get(district, null, null);
        AgentContext.Profile p = contexts.profile(AuthUtil.farmerId(a));
        if ((p.district() == null || p.district().isBlank()) && p.lat() == null)
            throw new BadRequestException("Please add your district in your profile or enter it here.");
        return weather.get(p.district(), p.lat(), p.lon());
    }

    /** Current conditions (the report also carries the multi-day forecast). */
    @GetMapping("/current")
    public ApiResponse<WeatherReport> current(Authentication a, @RequestParam(required = false) String district) { return ApiResponse.ok(report(a, district)); }

    @GetMapping("/forecast")
    public ApiResponse<WeatherReport> forecast(Authentication a, @RequestParam(required = false) String district) { return ApiResponse.ok(report(a, district)); }

    @GetMapping("/advisory")
    public ApiResponse<WeatherAdvisoryResponse> advisory(Authentication a, @RequestParam(required = false) String district,
                                                         @RequestParam(required = false) String crop,
                                                         @RequestParam(required = false, defaultValue = "en") String language) {
        return ApiResponse.ok(facade.weatherAdvisory(AuthUtil.farmerId(a), district, crop, language));
    }
}
