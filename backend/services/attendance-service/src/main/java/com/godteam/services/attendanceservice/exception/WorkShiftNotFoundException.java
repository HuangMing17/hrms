package com.godteam.services.attendanceservice.exception;

/**
 * Exception khi không tìm thấy WorkShift
 */
public class WorkShiftNotFoundException extends RuntimeException {
    
    public WorkShiftNotFoundException(String message) {
        super(message);
    }
}

