package com.godteam.services.leaveservice.exception;

/**
 * Exception khi không tìm thấy LeaveRequest
 */
public class LeaveRequestNotFoundException extends RuntimeException {
    
    public LeaveRequestNotFoundException(String message) {
        super(message);
    }
    
    public LeaveRequestNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}

