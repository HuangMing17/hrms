package com.godteam.services.auditservice.util;

import java.util.UUID;

public class RequestIdGenerator {
    public static String generate() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    }
}
