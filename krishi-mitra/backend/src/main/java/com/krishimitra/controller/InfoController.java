package com.krishimitra.controller;

import com.krishimitra.common.ApiResponse;
import com.krishimitra.dto.Dtos.*;
import com.krishimitra.repository.AdvisoryRepository;
import com.krishimitra.repository.GovernmentSchemeRepository;
import com.krishimitra.security.AuthUtil;
import com.krishimitra.service.IngestionService;
import com.krishimitra.common.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Scheme catalogue, advisory history and knowledge-base ingestion. */
@RestController
@RequestMapping("/api")
public class InfoController {
    private final GovernmentSchemeRepository schemes;
    private final AdvisoryRepository advisories;
    private final IngestionService ingestion;
    private final String adminKey;

    public InfoController(GovernmentSchemeRepository schemes, AdvisoryRepository advisories, IngestionService ingestion,
                          @Value("${krishi.admin.api-key:}") String adminKey) {
        this.schemes = schemes; this.advisories = advisories; this.ingestion = ingestion; this.adminKey = adminKey;
    }

    @GetMapping("/schemes")
    public ApiResponse<List<SchemeDto>> schemes(@RequestParam(required = false) String query) {
        String q = query == null ? "" : query.toLowerCase(Locale.ROOT).trim();
        return ApiResponse.ok(schemes.findAll().stream()
                .filter(s -> q.isEmpty() || (s.getName() + " " + s.getDescription()).toLowerCase(Locale.ROOT).contains(q))
                .map(s -> new SchemeDto(s.getId(), s.getName(), s.getDescription(), s.getEligibility(), s.getDocuments(), s.getApplicationProcess(), s.getOfficialUrl())).toList());
    }

    @GetMapping("/advisories")
    public ApiResponse<List<AdvisoryDto>> advisories(Authentication a) {
        return ApiResponse.ok(advisories.findTop10ByFarmerIdOrderByCreatedAtDesc(AuthUtil.farmerId(a)).stream()
                .map(x -> new AdvisoryDto(x.getId(), x.getTitle(), x.getBody(), x.getSource(), x.getCrop(), x.getCreatedAt())).toList());
    }

    /** Add a trusted document (text already extracted from an ICAR / KVK / government PDF) to the RAG index. */
    @PostMapping("/knowledge/ingest")
    public ApiResponse<Map<String, Object>> ingest(@RequestHeader(value = "X-Admin-Key", required = false) String key,
                                                   @RequestBody Map<String, String> body) {
        // Anyone who can write to the knowledge base can change what farmers are told, so this needs an admin key.
        if (adminKey.isBlank() || key == null || !MessageDigest.isEqual(adminKey.getBytes(StandardCharsets.UTF_8), key.getBytes(StandardCharsets.UTF_8)))
            throw new BadRequestException("Knowledge ingestion requires the admin key (ADMIN_API_KEY).");
        LocalDate date = body.get("publicationDate") == null || body.get("publicationDate").isBlank() ? null : LocalDate.parse(body.get("publicationDate"));
        Long id = ingestion.ingest(body.get("title"), body.get("sourceOrg"), body.get("crop"), body.get("category"),
                body.get("reference"), body.get("sourceUrl"), date, body.get("text"));
        return ApiResponse.ok(Map.of("id", id));
    }
}
