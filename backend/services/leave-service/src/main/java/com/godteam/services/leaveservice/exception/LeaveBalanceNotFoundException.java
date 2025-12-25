package com.godteam.services.leaveservice.exception;

/**
 * Exception khi không tìm thấy LeaveBalance
 */
public class LeaveBalanceNotFoundException extends RuntimeException {
    
    public LeaveBalanceNotFoundException(String message) {
        super(message);
    }
}

