package com.gurukul.core.controller;

import com.gurukul.common.dto.ApiResponse;
import com.gurukul.core.dto.CampusResponse;
import com.gurukul.core.service.CampusService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/campuses")
@RequiredArgsConstructor
@Tag(name = "Campuses", description = "Campuses belonging to an institution")
public class CampusController {

    private final CampusService campusService;

    @GetMapping("/{id}")
    @Operation(summary = "Get campus by id", description = "Public — hiring/talent/search read campus details through this, not the database directly.")
    public ApiResponse<CampusResponse> get(@PathVariable UUID id) {
        return ApiResponse.of(campusService.get(id));
    }
}
