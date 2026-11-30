package com.krishimitra.controller;

import com.krishimitra.common.ApiResponse;
import com.krishimitra.dto.Dtos.*;
import com.krishimitra.security.AuthUtil;
import com.krishimitra.service.FarmerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/farmers")
public class FarmerController {
    private final FarmerService service;
    public FarmerController(FarmerService service) { this.service = service; }

    @GetMapping("/profile")
    public ApiResponse<FarmerDto> profile(Authentication a) { return ApiResponse.ok(service.profile(AuthUtil.farmerId(a))); }
    @PutMapping("/profile")
    public ApiResponse<FarmerDto> update(Authentication a, @Valid @RequestBody ProfileUpdate u) { return ApiResponse.ok(service.update(AuthUtil.farmerId(a), u)); }
    @GetMapping("/farms")
    public ApiResponse<List<FarmDto>> farms(Authentication a) { return ApiResponse.ok(service.farms(AuthUtil.farmerId(a))); }
    @PostMapping("/farms")
    public ResponseEntity<ApiResponse<FarmDto>> addFarm(Authentication a, @Valid @RequestBody FarmRequest r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(service.addFarm(AuthUtil.farmerId(a), r)));
    }
    @PostMapping("/farms/{farmId}/crops")
    public ResponseEntity<ApiResponse<FarmDto>> addCrop(Authentication a, @PathVariable Long farmId, @Valid @RequestBody CropRequest r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(service.addCrop(AuthUtil.farmerId(a), farmId, r)));
    }
}
