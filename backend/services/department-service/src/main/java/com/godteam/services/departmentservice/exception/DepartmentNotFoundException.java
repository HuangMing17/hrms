package com.godteam.services.departmentservice.exception;

/**
 * Exception khi không tìm thấy Department
 */
public class DepartmentNotFoundException extends RuntimeException {
    
    public DepartmentNotFoundException(String message) {
        super(message);
    }
    
    public DepartmentNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}

