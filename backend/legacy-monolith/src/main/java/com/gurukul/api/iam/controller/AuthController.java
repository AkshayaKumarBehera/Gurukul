package com.gurukul.api.iam.controller;

import com.gurukul.api.common.dto.ApiResponse;
import com.gurukul.api.iam.dto.AuthResponse;
import com.gurukul.api.iam.dto.LoginRequest;
import com.gurukul.api.iam.dto.RefreshRequest;
import com.gurukul.api.iam.dto.SignupRequest;
import com.gurukul.api.iam.dto.UserResponse;
import com.gurukul.api.iam.repository.UserRepository;
import com.gurukul.api.iam.service.AuthService;
import com.gurukul.api.common.exception.ResourceNotFoundException;
import com.gurukul.api.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Signup, login, token refresh — JWT-based; see also GET /oauth2/authorization/google")
public class AuthController {

    private final AuthService authService;
    private final UserRepository userRepository;

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a candidate or institution account")
    public ApiResponse<AuthResponse> signup(@Valid @RequestBody SignupRequest request) {
        return ApiResponse.of(authService.signup(request), "Account created");
    }

    @PostMapping("/login")
    @Operation(summary = "Log in with email + password")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.of(authService.login(request));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Exchange a refresh token for a new access/refresh pair (rotates the refresh token)")
    public ApiResponse<AuthResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return ApiResponse.of(authService.refresh(request));
    }

    @PostMapping("/logout")
    @Operation(summary = "Revoke a refresh token")
    public ApiResponse<Void> logout(@Valid @RequestBody RefreshRequest request) {
        authService.logout(request.refreshToken());
        return ApiResponse.of(null, "Logged out");
    }

    @GetMapping("/me")
    @Operation(summary = "Get the currently authenticated user")
    public ApiResponse<UserResponse> me(@AuthenticationPrincipal UserPrincipal principal) {
        var user = userRepository.findById(principal.getId())
                .orElseThrow(() -> ResourceNotFoundException.of("User", principal.getId()));
        return ApiResponse.of(UserResponse.from(user));
    }
}
