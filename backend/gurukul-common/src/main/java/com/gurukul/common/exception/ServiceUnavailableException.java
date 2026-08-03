package com.gurukul.common.exception;

/**
 * Thrown when a synchronous internal call to another service (e.g.
 * hiring-service calling core-service to look up an institution, or
 * talent-service's get-or-create) times out or can't connect — distinct
 * from {@link ResourceNotFoundException}, which means the remote service
 * answered and said "no such thing," not "couldn't ask."
 */
public class ServiceUnavailableException extends RuntimeException {
    public ServiceUnavailableException(String message) {
        super(message);
    }

    public ServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
