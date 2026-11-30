package com.krishimitra.controller;

import com.krishimitra.common.ApiResponse;
import com.krishimitra.security.AuthUtil;
import com.krishimitra.service.ContextBuilder;
import com.krishimitra.service.MarketService;
import com.krishimitra.service.MarketService.MarketReport;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/market")
public class MarketController {
    private final MarketService market;
    private final ContextBuilder contexts;

    public MarketController(MarketService market, ContextBuilder contexts) { this.market = market; this.contexts = contexts; }

    @GetMapping("/prices")
    public ApiResponse<MarketReport> prices(Authentication a, @RequestParam String commodity,
                                            @RequestParam(required = false) String state, @RequestParam(required = false) String district) {
        String st = state;
        if (st == null || st.isBlank()) st = contexts.profile(AuthUtil.farmerId(a)).state();
        return ApiResponse.ok(market.prices(commodity, st, district));
    }

    @GetMapping("/compare")
    public ApiResponse<MarketReport> compare(@RequestParam String commodity) { return ApiResponse.ok(market.compare(commodity)); }
}
