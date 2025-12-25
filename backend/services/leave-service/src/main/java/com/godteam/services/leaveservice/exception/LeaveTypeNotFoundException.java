package com.godteam.services.leaveservice.exception;

/**
 * Exception khi không tìm thấy LeaveType
 */
public class LeaveTypeNotFoundException extends RuntimeException {
    
    public LeaveTypeNotFoundException(String message) {
        super(message);
    }
}

