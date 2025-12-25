package com.godteam.services.departmentservice.util;

import java.util.UUID;

/**
 * Utility class để generate request ID
 */
public class RequestIdGenerator {

    public static String generate() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    }
}

