package com.gurukul.identity.iam.dto;

import com.gurukul.identity.iam.entity.User;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public record UserResponse(UUID id, String fullName, String email, Set<String> roles, String status, UUID institutionId) {

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRoles().stream().map(Enum::name).collect(Collectors.toSet()),
                user.getStatus().name(),
                user.getInstitutionId());
    }
}
