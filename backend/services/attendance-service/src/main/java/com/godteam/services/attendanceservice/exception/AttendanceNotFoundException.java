package com.godteam.services.attendanceservice.exception;

/**
 * Exception khi không tìm thấy Attendance
 */
public class AttendanceNotFoundException extends RuntimeException {
    
    public AttendanceNotFoundException(String message) {
        super(message);
    }
    
    public AttendanceNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}

