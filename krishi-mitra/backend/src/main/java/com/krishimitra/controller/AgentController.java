package com.krishimitra.controller;

import com.krishimitra.agent.AgentName;
import com.krishimitra.agent.Analysis;
import com.krishimitra.common.ApiResponse;
import com.krishimitra.common.LanguageUtil;
import com.krishimitra.dto.Dtos.*;
import com.krishimitra.security.AuthUtil;
import com.krishimitra.service.AgentFacade;
import com.krishimitra.service.ChatService;
import com.krishimitra.service.CropService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/agents")
public class AgentController {
    private final ChatService chat;
    private final AgentFacade facade;
    private final CropService crops;

    public AgentController(ChatService chat, AgentFacade facade, CropService crops) { this.chat = chat; this.facade = facade; this.crops = crops; }

    /** Full multi-agent pipeline for a text query (same engine the voice assistant uses). */
    @PostMapping("/orchestrate")
    public ApiResponse<ChatResponse> orchestrate(Authentication a, @Valid @RequestBody ChatRequest r) {
        return ApiResponse.ok(chat.chat(AuthUtil.farmerId(a), r));
    }

    @PostMapping("/crop/analyze")
    public ApiResponse<CropAnalysisResponse> crop(Authentication a, @Valid @RequestBody CropAnalyzeRequest r) {
        return ApiResponse.ok(crops.analyze(AuthUtil.farmerId(a), r, null));
    }

    @PostMapping("/weather/advisory")
    public ApiResponse<WeatherAdvisoryResponse> weather(Authentication a, @RequestBody WeatherQuery q) {
        return ApiResponse.ok(facade.weatherAdvisory(AuthUtil.farmerId(a), q.district(), q.crop(), q.language()));
    }

    @PostMapping("/market/prices")
    public ApiResponse<AgentResponse> market(Authentication a, @Valid @RequestBody MarketQuery q) {
        Analysis an = new Analysis("MARKET_PRICE", q.commodity(), List.of(), null, q.commodity(), q.district(), null, List.of("MARKET_AGENT"), false, List.of());
        var r = facade.run(AuthUtil.farmerId(a), AgentName.MARKET_AGENT, an, "market price of " + q.commodity());
        return ApiResponse.ok(facade.respond(r, LanguageUtil.normalize(q.language())));
    }

    @PostMapping("/schemes/search")
    public ApiResponse<AgentResponse> schemes(Authentication a, @Valid @RequestBody SchemeQuery q) {
        String lang = LanguageUtil.normalize(q.language());
        String english = lang.equals("en") ? q.query() : facade.toEnglish(q.query(), lang);
        Analysis an = new Analysis("GOVERNMENT_SCHEME", null, List.of(), null, null, null, null, List.of("SCHEMES_AGENT"), false, List.of());
        var r = facade.run(AuthUtil.farmerId(a), AgentName.SCHEMES_AGENT, an, english);
        return ApiResponse.ok(facade.respond(r, lang));
    }
}
