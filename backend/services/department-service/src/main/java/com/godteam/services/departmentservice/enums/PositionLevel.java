package com.godteam.services.departmentservice.enums;

/**
 * Cấp độ vị trí - Phù hợp với 1 cửa hàng mỹ phẩm
 * 
 * Các cấp độ từ thấp đến cao:
 * - INTERN: Thực tập sinh
 * - STAFF: Nhân viên
 * - SENIOR_STAFF: Nhân viên cấp cao
 * - SUPERVISOR: Giám sát
 * - ASSISTANT_MANAGER: Phó quản lý
 * - MANAGER: Quản lý cửa hàng
 * - DIRECTOR: Giám đốc (nếu có)
 */
public enum PositionLevel {
    INTERN, // Thực tập sinh
    STAFF, // Nhân viên
    SENIOR_STAFF, // Nhân viên cấp cao
    SUPERVISOR, // Giám sát
    ASSISTANT_MANAGER, // Phó quản lý
    MANAGER, // Quản lý cửa hàng
    DIRECTOR // Giám đốc
}
