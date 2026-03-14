package org.backend.javabackend.exception;

/**
 * 资源不存在（返回 404）
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
