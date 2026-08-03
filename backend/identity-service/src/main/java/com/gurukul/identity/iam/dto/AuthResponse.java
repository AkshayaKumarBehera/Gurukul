package com.gurukul.identity.iam.dto;

public record AuthResponse(String accessToken, String refreshToken, UserResponse user) {
}
