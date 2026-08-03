package com.gurukul.comms.entity;

/**
 * No QUEUED state — every send attempt in this MVP pass is synchronous
 * inline within the Kafka listener method, so exactly one row is written per
 * attempt with the outcome already known. No retry/queue machinery yet,
 * proportionate to what's needed right now (mirrors the same
 * don't-over-build posture as {@code InternalApiKeyFilter}'s design
 * elsewhere in this codebase).
 */
public enum NotificationStatus {
    SENT,
    FAILED
}
