package com.gurukul.identity.iam.controller;

import com.gurukul.common.dto.ApiResponse;
import com.gurukul.common.dto.PageResponse;
import com.gurukul.identity.iam.dto.UserResponse;
import com.gurukul.identity.iam.repository.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Platform-wide user directory — the Admin Portal's user-management surface. */
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "Users (Admin)", description = "Platform-wide user directory — PLATFORM_OPS only")
public class UserAdminController {

    private final UserRepository userRepository;

    @GetMapping
    @PreAuthorize("hasRole('PLATFORM_OPS')")
    @Operation(summary = "List every user on the platform, across all roles/institutions")
    public ApiResponse<PageResponse<UserResponse>> list(Pageable pageable) {
        return ApiResponse.of(PageResponse.from(userRepository.findAllByDeletedAtIsNull(pageable).map(UserResponse::from)));
    }
}
