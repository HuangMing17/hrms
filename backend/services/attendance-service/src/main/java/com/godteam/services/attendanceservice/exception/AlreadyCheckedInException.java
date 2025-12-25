package com.godteam.services.attendanceservice.exception;

/**
 * Exception khi nhân viên đã check-in
 */
public class AlreadyCheckedInException extends RuntimeException {
    
    public AlreadyCheckedInException(String message) {
        super(message);
    }
}

