package com.gurukul.identity.iam.controller;

import com.gurukul.common.dto.ApiResponse;
import com.gurukul.common.exception.ResourceNotFoundException;
import com.gurukul.common.security.UserPrincipal;
import com.gurukul.identity.iam.dto.AuthResponse;
import com.gurukul.identity.iam.dto.LoginRequest;
import com.gurukul.identity.iam.dto.RefreshRequest;
import com.gurukul.identity.iam.dto.SignupRequest;
import com.gurukul.identity.iam.dto.UserResponse;
import com.gurukul.identity.iam.repository.UserRepository;
import com.gurukul.identity.iam.service.AuthService;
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

    /**
     * Always reads live from this service's own database — the frontend's
     * AuthBootstrap calls this on every page load, which is also what makes
     * the institution-admin signup saga's eventual-consistency gap self-heal
     * quickly (see InstitutionLinkedConsumer): this endpoint reflects the
     * link the moment it lands, even though the JWT issued at signup time
     * might not yet carry the institutionId claim.
     */
    @GetMapping("/me")
    @Operation(summary = "Get the currently authenticated user")
    public ApiResponse<UserResponse> me(@AuthenticationPrincipal UserPrincipal principal) {
        var user = userRepository.findById(principal.getId())
                .orElseThrow(() -> ResourceNotFoundException.of("User", principal.getId()));
        return ApiResponse.of(UserResponse.from(user));
    }
}
