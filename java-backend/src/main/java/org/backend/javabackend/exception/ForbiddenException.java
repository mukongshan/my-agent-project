package org.backend.javabackend.exception;

/**
 * 无权限（返回 403）
 */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
