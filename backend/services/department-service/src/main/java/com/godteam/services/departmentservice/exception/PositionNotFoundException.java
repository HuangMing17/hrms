package com.godteam.services.departmentservice.exception;

/**
 * Exception khi không tìm thấy Position
 */
public class PositionNotFoundException extends RuntimeException {
    
    public PositionNotFoundException(String message) {
        super(message);
    }
    
    public PositionNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}

