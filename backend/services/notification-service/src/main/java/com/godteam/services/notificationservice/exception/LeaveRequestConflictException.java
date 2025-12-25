package com.godteam.services.notificationservice.exception;

/**
 * Thrown khi Leave Service từ chối tạo đơn vì trùng lịch
 */
public class LeaveRequestConflictException extends RuntimeException {

    public LeaveRequestConflictException(String message) {
        super(message);
    }

    public LeaveRequestConflictException(String message, Throwable cause) {
        super(message, cause);
    }
}
