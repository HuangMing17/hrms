package com.godteam.services.leaveservice.dto.employee;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO gửi sang Employee Service để cập nhật trạng thái nhân viên
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateEmployeeStatusRequest {
    private String status;
    private String note;
}

