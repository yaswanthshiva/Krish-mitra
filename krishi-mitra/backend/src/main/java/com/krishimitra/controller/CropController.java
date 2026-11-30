package com.krishimitra.controller;

import com.krishimitra.common.ApiResponse;
import com.krishimitra.dto.Dtos.*;
import com.krishimitra.security.AuthUtil;
import com.krishimitra.service.CropService;
import com.krishimitra.service.Glossary;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/crops")
public class CropController {
    private final CropService crops;
    public CropController(CropService crops) { this.crops = crops; }

    /** Crops the knowledge base currently supports. */
    @GetMapping
    public ApiResponse<List<Map<String, String>>> supported() {
        return ApiResponse.ok(Glossary.SUPPORTED_CROPS.stream().map(c -> Map.of("code", c, "name", Glossary.display(c))).toList());
    }

    @PostMapping("/analyze")
    public ApiResponse<CropAnalysisResponse> analyze(Authentication a, @Valid @RequestBody CropAnalyzeRequest r) {
        return ApiResponse.ok(crops.analyze(AuthUtil.farmerId(a), r, null));
    }

    @PostMapping(value = "/upload-image", consumes = "multipart/form-data")
    public ApiResponse<CropAnalysisResponse> upload(Authentication a, @RequestParam("image") MultipartFile image,
                                                    @RequestParam("crop") String crop,
                                                    @RequestParam(value = "growthStage", required = false) String stage,
                                                    @RequestParam(value = "description", required = false) String description,
                                                    @RequestParam(value = "language", required = false) String language) {
        return ApiResponse.ok(crops.analyzeImage(AuthUtil.farmerId(a), image, crop, stage, description, language));
    }
}
