package com.godteam.services.attendanceservice.exception;

/**
 * Exception khi nhân viên đã check-out
 */
public class AlreadyCheckedOutException extends RuntimeException {
    
    public AlreadyCheckedOutException(String message) {
        super(message);
    }
}

