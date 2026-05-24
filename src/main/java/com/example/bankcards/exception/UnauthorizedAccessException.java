package com.example.bankcards.exception;

public class UnauthorizedAccessException extends RuntimeException {

    public UnauthorizedAccessException(String message) {
        super(message);
    }

    public UnauthorizedAccessException(Long userId, Long resourceId) {
        super(String.format("User %d does not have access to resource %d", userId, resourceId));
    }
}
