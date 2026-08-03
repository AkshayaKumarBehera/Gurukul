package com.gurukul.hiring.dto;

import java.util.UUID;

/** {@code recruiterId} is a plain user id — nullable to support unassigning. */
public record AssignRecruiterRequest(UUID recruiterId) {
}
