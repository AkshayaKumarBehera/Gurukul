package com.gurukul.api.iam.dto;

public record AuthResponse(String accessToken, String refreshToken, UserResponse user) {
}
