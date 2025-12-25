package com.godteam.services.payrollservice.exception;

/**
 * Exception khi không tìm thấy Salary
 */
public class SalaryNotFoundException extends RuntimeException {
    
    public SalaryNotFoundException(String message) {
        super(message);
    }
}

