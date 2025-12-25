package com.godteam.services.attendanceservice.util;

import java.util.UUID;

/**
 * Utility class để generate request ID
 */
public class RequestIdGenerator {

    /**
     * Generate unique request ID
     */
    public static String generate() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    }
}
