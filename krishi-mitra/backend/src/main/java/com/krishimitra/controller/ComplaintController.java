package com.krishimitra.controller;

import com.krishimitra.common.ApiResponse;
import com.krishimitra.dto.Dtos.*;
import com.krishimitra.entity.FarmerComplaint;
import com.krishimitra.repository.ComplaintRepository;
import com.krishimitra.repository.FarmerRepository;
import com.krishimitra.security.AuthUtil;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/complaints")
public class ComplaintController {
    private final ComplaintRepository repo;
    private final FarmerRepository farmers;
    public ComplaintController(ComplaintRepository repo, FarmerRepository farmers) { this.repo = repo; this.farmers = farmers; }

    private static ComplaintDto dto(FarmerComplaint c) { return new ComplaintDto(c.getId(), c.getSubject(), c.getDescription(), c.getStatus(), c.getCreatedAt()); }

    @PostMapping
    public ResponseEntity<ApiResponse<ComplaintDto>> create(Authentication a, @Valid @RequestBody ComplaintRequest r) {
        FarmerComplaint c = new FarmerComplaint();
        c.setFarmer(farmers.getReferenceById(AuthUtil.farmerId(a)));
        c.setSubject(r.subject().trim()); c.setDescription(r.description().trim());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(dto(repo.save(c))));
    }

    @GetMapping
    public ApiResponse<List<ComplaintDto>> list(Authentication a) {
        return ApiResponse.ok(repo.findByFarmerIdOrderByCreatedAtDesc(AuthUtil.farmerId(a)).stream().map(ComplaintController::dto).toList());
    }
}
