package com.gurukul.hiring.dto;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** {@code failed} maps applicationId -> the reason it couldn't be updated (not found, illegal transition, access denied). */
public record BulkStatusUpdateResponse(List<UUID> succeeded, Map<UUID, String> failed) {
}
