package org.backend.javabackend.util;

import java.util.UUID;

/**
 * ID 生成（会话等，无工单）
 */
public final class IdGenerator {

    private IdGenerator() {
    }

    public static String generateUserId() {
        String suffix = String.valueOf(System.currentTimeMillis()).substring(7);
        String random = UUID.randomUUID().toString().substring(0, 4).replace("-", "");
        return "U" + suffix + random.toUpperCase();
    }

    public static String generateSessionId() {
        return "sess_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }
}
