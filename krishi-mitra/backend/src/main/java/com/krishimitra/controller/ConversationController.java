package com.krishimitra.controller;

import com.krishimitra.common.ApiResponse;
import com.krishimitra.dto.Dtos.*;
import com.krishimitra.security.AuthUtil;
import com.krishimitra.service.ConversationService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/conversations")
public class ConversationController {
    private final ConversationService service;
    public ConversationController(ConversationService service) { this.service = service; }

    @GetMapping public ApiResponse<List<ConversationSummary>> list(Authentication a) { return ApiResponse.ok(service.list(AuthUtil.farmerId(a))); }
    @GetMapping("/{id}") public ApiResponse<ConversationDetail> get(Authentication a, @PathVariable Long id) { return ApiResponse.ok(service.get(AuthUtil.farmerId(a), id)); }
    @DeleteMapping("/{id}") public ApiResponse<Void> delete(Authentication a, @PathVariable Long id) { service.delete(AuthUtil.farmerId(a), id); return ApiResponse.ok(null); }
}
