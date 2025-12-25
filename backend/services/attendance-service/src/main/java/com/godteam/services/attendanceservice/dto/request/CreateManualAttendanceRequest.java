package com.godteam.services.attendanceservice.dto.request;

import com.godteam.services.attendanceservice.enums.AttendanceStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Request DTO for creating manual attendance entry
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateManualAttendanceRequest {
    
    @NotNull(message = "Employee ID is required")
    private Long employeeId;
    
    @NotNull(message = "Attendance date is required")
    private LocalDate attendanceDate;
    
    private LocalTime checkInTime;
    
    private LocalTime checkOutTime;
    
    // Status không bắt buộc - sẽ được tự động tính dựa trên thời gian check-in/check-out
    private AttendanceStatus status;
    
    @Size(max = 500, message = "Notes must not exceed 500 characters")
    private String notes;
    
    private Long workShiftId;
}

