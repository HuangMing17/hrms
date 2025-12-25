package com.godteam.services.payrollservice.exception;

/**
 * Exception khi không tìm thấy Payroll
 */
public class PayrollNotFoundException extends RuntimeException {
    
    public PayrollNotFoundException(String message) {
        super(message);
    }
    
    public PayrollNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}

