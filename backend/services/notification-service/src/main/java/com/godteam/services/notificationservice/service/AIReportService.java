package com.godteam.services.notificationservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.godteam.services.notificationservice.dto.request.AIReportRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AIReportService {

    private final GeminiAIService geminiAIService;
    private final EmailService emailService;
    private final ObjectMapper objectMapper;

    /**
     * Gọi Gemini để sinh nội dung báo cáo từ context (dữ liệu đã được tổng hợp ở
     * frontend + các service khác)
     */
    public String generateReport(AIReportRequest request) {
        String prompt = buildReportPrompt(request);
        // Tái sử dụng client Gemini hiện tại: cho phép trả về plain text (không ép
        // JSON)
        String responseText = geminiAIService.callFreeText(prompt);
        log.info("AI report generated with length: {}", responseText != null ? responseText.length() : 0);
        return responseText;
    }

    /**
     * Gửi báo cáo qua email (tạm thời gửi HTML/text, việc đính kèm .docx có thể mở
     * rộng sau)
     */
    public void sendReportEmail(String recipientEmail, String reportText, AIReportRequest.Filters filters) {
        String subject = "Báo cáo nhân sự (AI) " + buildSubjectSuffix(filters);
        String htmlBody = buildEmailBody(reportText, filters);
        emailService.sendHtmlEmail(recipientEmail, "Quản lý/HR", subject, htmlBody);
    }

    /**
     * Export AI report (HTML) to DOCX bytes.
     * Phiên bản đơn giản: trả về nội dung HTML dưới dạng bytes UTF-8, frontend đặt tên file .docx.
     * MS Word vẫn có thể mở và chỉnh sửa, nếu cần sau này có thể dùng thư viện HTML->DOCX.
     */
    public byte[] exportReportToDocx(String reportText) {
        if (reportText == null) {
            reportText = "";
        }
        return reportText.getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    private String buildSubjectSuffix(AIReportRequest.Filters filters) {
        if (filters == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        if (filters.getStartDate() != null && filters.getEndDate() != null) {
            sb.append("(").append(filters.getStartDate()).append(" - ").append(filters.getEndDate()).append(")");
        }
        return sb.toString();
    }

    private String buildEmailBody(String reportText, AIReportRequest.Filters filters) {
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html><html><head><meta charset=\"UTF-8\"></head><body>");
        sb.append("<h2>Báo cáo tổng hợp nhân sự (AI)</h2>");
        if (filters != null) {
            sb.append("<p><strong>Khoảng thời gian:</strong> ")
                    .append(filters.getStartDate() != null ? filters.getStartDate() : "-")
                    .append(" đến ")
                    .append(filters.getEndDate() != null ? filters.getEndDate() : "-")
                    .append("</p>");
        }
        sb.append("<hr/>");
        sb.append("<pre style=\"white-space: pre-wrap; font-family: monospace; font-size: 13px;\">");
        sb.append(reportText != null ? reportText : "");
        sb.append("</pre>");
        sb.append(
                "<p style=\"margin-top:16px;color:#777;font-size:12px;\">Báo cáo được sinh tự động bởi hệ thống AI HRMS.</p>");
        sb.append("</body></html>");
        return sb.toString();
    }

    /**
     * Xây dựng prompt cho Gemini để sinh report text (tiếng Việt, thân thiện cho
     * quản lý)
     * Tập trung vào: nội dung đủ dài, có cấu trúc, dễ đọc, dùng đậm/bullet cho đẹp.
     */
    private String buildReportPrompt(AIReportRequest request) {
        StringBuilder sb = new StringBuilder();

        sb.append(
                "Bạn là TRỢ LÝ HR AI, hãy viết một BÁO CÁO TỔNG HỢP CHẤM CÔNG VÀ LƯƠNG bằng tiếng Việt cho quản lý nhân sự.\n");
        sb.append("Dữ liệu đầu vào là thống kê chấm công và lương được gửi từ hệ thống.\n\n");

        if (request.getFilters() != null) {
            sb.append("Khoảng thời gian báo cáo:\n");
            sb.append("- Từ ngày: ").append(request.getFilters().getStartDate()).append("\n");
            sb.append("- Đến ngày: ").append(request.getFilters().getEndDate()).append("\n");
            sb.append("- DepartmentId (nếu có): ").append(request.getFilters().getDepartmentId()).append("\n\n");
        }

        if (request.getAttendance() != null) {
            sb.append("Thống kê chấm công tổng quan:\n");
            sb.append("- Tổng số bản ghi chấm công: ").append(request.getAttendance().getTotalRecords()).append("\n");
            sb.append("- Số lượng nhân viên có dữ liệu: ").append(request.getAttendance().getTotalEmployees())
                    .append("\n\n");

            if (request.getAttendance().getAggregates() != null && !request.getAttendance().getAggregates().isEmpty()) {
                sb.append(
                        "Một số nhân viên nổi bật về chuyên cần (chỉ liệt kê 3–5 trường hợp tiêu biểu, không cần liệt kê hết):\n");
                for (AIReportRequest.AttendanceAggregate agg : request.getAttendance().getAggregates()) {
                    sb.append("- ")
                            .append(agg.getEmployeeName())
                            .append(" (").append(agg.getEmployeeCode()).append("): ")
                            .append("Có mặt: ").append(agg.getPresentDays())
                            .append(", Đi muộn: ").append(agg.getLateDays())
                            .append(", Vắng: ").append(agg.getAbsentDays())
                            .append("\n");
                }
                sb.append("\n");
            }
        }

        if (request.getLeaveSummary() != null) {
            sb.append("Thống kê nghỉ phép tổng quan:\n");
            sb.append("- Tổng số đơn nghỉ phép trong kỳ: ")
                    .append(request.getLeaveSummary().getTotalRequests()).append("\n");
            if (request.getLeaveSummary().getByStatus() != null
                    && !request.getLeaveSummary().getByStatus().isEmpty()) {
                sb.append("- Phân bổ theo trạng thái đơn:\n");
                for (AIReportRequest.LeaveStatusSummary s : request.getLeaveSummary().getByStatus()) {
                    sb.append("  + ").append(s.getStatus())
                            .append(": ").append(s.getCount()).append(" đơn, ")
                            .append("tổng số ngày nghỉ: ").append(s.getTotalDays()).append("\n");
                }
            }
            sb.append("\n");
        }

        if (request.getWorkScheduleSummary() != null) {
            sb.append("Thống kê lịch làm việc (Work Schedule):\n");
            sb.append("- Tổng số lịch làm việc được tạo trong kỳ: ")
                    .append(request.getWorkScheduleSummary().getTotalSchedules()).append("\n");
            sb.append("- Số lượng nhân viên được phân ca: ")
                    .append(request.getWorkScheduleSummary().getTotalEmployees()).append("\n");
            if (request.getWorkScheduleSummary().getByStatus() != null
                    && !request.getWorkScheduleSummary().getByStatus().isEmpty()) {
                sb.append("- Phân bổ lịch làm việc theo trạng thái:\n");
                for (AIReportRequest.WorkScheduleStatusSummary s : request.getWorkScheduleSummary().getByStatus()) {
                    sb.append("  + ").append(s.getStatus())
                            .append(": ").append(s.getCount()).append(" lịch\n");
                }
            }
            sb.append("\n");
        }

        sb.append("YÊU CẦU ĐỊNH DẠNG (VUI LÒNG TUÂN THỦ CHÍNH XÁC):\n");
        sb.append("- TRẢ VỀ NỘI DUNG Ở DẠNG HTML THUẦN, KHÔNG DÙNG MARKDOWN.\n");
        sb.append("- Dùng các thẻ HTML cơ bản: <p>, <strong>, <em>, <ul>, <ol>, <li>, <br>, <table>, <tr>, <td>, <th>.\n");
        sb.append("- Tiêu đề chính có thể là <p><strong>...</strong></p> (KHÔNG dùng các thẻ <h1>, <h2>, ...).\n");
        sb.append("- Các mục 1, 2, 3 có thể trình bày bằng <p><strong>1. ...</strong></p>.\n");
        sb.append("- Các danh sách (điểm nổi bật, kiến nghị, v.v.) hãy dùng <ul><li>...</li></ul>.\n");
        sb.append(
                "- Có thể dùng <strong>...</strong> để làm nổi bật số liệu quan trọng (ví dụ: <strong>Tỉ lệ đi muộn: 3%</strong>).\n");
        sb.append(
                "- KHÔNG dùng ký tự markdown như **, *, -, ``` hoặc #. Chỉ trả về HTML thuần, không bọc trong <html> hay <body>.\n");
        sb.append("- QUAN TRỌNG: Nên tạo các bảng HTML nhỏ để trình bày số liệu tổng hợp (ví dụ: bảng tổng hợp chấm công, bảng tổng hợp nghỉ phép).\n\n");

        sb.append("YÊU CẦU VỀ BẢNG TỔNG HỢP:\n");
        sb.append("Bạn NÊN tạo các bảng HTML nhỏ để trình bày số liệu tổng hợp, ví dụ:\n");
        sb.append("1. Bảng tổng hợp chấm công: STT, Tên nhân viên, Có mặt, Đi muộn, Vắng mặt, Tổng cộng\n");
        sb.append("2. Bảng tổng hợp nghỉ phép: STT, Tên nhân viên, Số đơn, Tổng ngày nghỉ, Trạng thái\n");
        sb.append("3. Bảng tổng hợp lương: STT, Tên nhân viên, Lương cơ bản, Phụ cấp, Thực nhận\n");
        sb.append("4. Bảng tổng hợp lịch làm việc: STT, Tên nhân viên, Số lịch, Hoàn thành, Vắng mặt\n");
        sb.append("Sử dụng style: border=\"1\" cellpadding=\"5\" cellspacing=\"0\" style=\"border-collapse: collapse; width: 100%; font-size: 11px;\"\n\n");

        sb.append("CẤU TRÚC BÁO CÁO MONG MUỐN:\n");
        sb.append("1. MỞ ĐẦU NGẮN: 1–2 câu chào và giới thiệu phạm vi báo cáo.\n");
        sb.append(
                "2. TỔNG QUAN CHUNG: mô tả xu hướng đi làm, đi muộn, vắng, tăng ca trong kỳ (nên có so sánh nếu có thể, ví dụ: tăng/giảm nhẹ so với kỳ trước).\n");
        sb.append(
                "3. TÌNH HÌNH CHẤM CÔNG CHI TIẾT: nêu rõ một vài nhóm/nhân viên nổi bật (tích cực và tiêu cực), dùng bullet để liệt kê.\n");
        sb.append("   - NÊN có bảng HTML tổng hợp chấm công theo nhân viên (nếu có dữ liệu từ 'attendance.aggregates').\n");
        sb.append(
                "4. TÌNH HÌNH NGHỈ PHÉP: tóm tắt số lượng đơn, phân bố theo trạng thái (PENDING/APPROVED/REJECTED/COMPLETED), nêu ra các xu hướng đáng chú ý nếu có.\n");
        sb.append("   - NÊN có bảng HTML tổng hợp nghỉ phép (nếu có dữ liệu từ 'leaveSummary').\n");
        sb.append(
                "5. LỊCH LÀM VIỆC & PHÂN CA: mô tả việc sử dụng lịch làm việc (số lịch tạo, tỉ lệ COMPLETED/ABSENT/CANCELLED) và các rủi ro nếu lịch không được tuân thủ.\n");
        sb.append("   - NÊN có bảng HTML tổng hợp lịch làm việc (nếu có dữ liệu từ 'workScheduleSummary').\n");
        sb.append(
                "6. CHI PHÍ LƯƠNG & GÓC NHÌN TÀI CHÍNH: nhận xét tổng quan về chi phí lương, tăng ca, phụ cấp (không cần con số chính xác, chỉ cần xu hướng).\n");
        sb.append("   - NÊN có bảng HTML tổng hợp lương (nếu có dữ liệu từ 'payrollSummary').\n");
        sb.append(
                "7. KIẾN NGHỊ VÀ HÀNH ĐỘNG: đề xuất cụ thể cho HR/Manager (khen thưởng, nhắc nhở, đào tạo lại, điều chỉnh ca làm việc, điều chỉnh chính sách nghỉ phép, v.v.).\n\n");

        sb.append("LƯU Ý QUAN TRỌNG:\n");
        sb.append("- Các bảng HTML là tùy chọn nhưng NÊN có để trình bày số liệu rõ ràng hơn.\n");
        sb.append("- Sử dụng style inline trong HTML để đảm bảo bảng hiển thị đẹp trong Word.\n");
        sb.append("- Mỗi bảng nên có tiêu đề rõ ràng trước bảng.\n\n");

        sb.append("VĂN PHONG & ĐỘ DÀI:\n");
        sb.append("- Văn phong chuyên nghiệp, rõ ràng, hướng tới quản lý cấp trung.\n");
        sb.append("- Ưu tiên câu ngắn, dễ đọc, tránh lặp từ.\n");
        sb.append("- Độ dài toàn bộ báo cáo khoảng 800–1200 từ (bao gồm cả các bảng) để nội dung đủ sâu nhưng vẫn súc tích.\n");

        return sb.toString();
    }

    /**
     * Generate attendance report với dữ liệu chi tiết hơn
     */
    public String generateAttendanceReport(AIReportRequest request) {
        String prompt = buildAttendanceReportPrompt(request);
        String responseText = geminiAIService.callFreeText(prompt);
        log.info("Attendance AI report generated with length: {}", responseText != null ? responseText.length() : 0);
        return responseText;
    }

    /**
     * Generate payroll report với dữ liệu chi tiết hơn
     */
    public String generatePayrollReport(AIReportRequest request) {
        String prompt = buildPayrollReportPrompt(request);
        String responseText = geminiAIService.callFreeText(prompt);
        log.info("Payroll AI report generated with length: {}", responseText != null ? responseText.length() : 0);
        return responseText;
    }

    /**
     * Generate leave report với dữ liệu chi tiết hơn
     */
    public String generateLeaveReport(AIReportRequest request) {
        String prompt = buildLeaveReportPrompt(request);
        String responseText = geminiAIService.callFreeText(prompt);
        log.info("Leave AI report generated with length: {}", responseText != null ? responseText.length() : 0);
        return responseText;
    }

    /**
     * Generate schedule report với dữ liệu chi tiết hơn
     */
    public String generateScheduleReport(AIReportRequest request) {
        String prompt = buildScheduleReportPrompt(request);
        String responseText = geminiAIService.callFreeText(prompt);
        log.info("Schedule AI report generated with length: {}", responseText != null ? responseText.length() : 0);
        return responseText;
    }

    private String buildAttendanceReportPrompt(AIReportRequest request) {
        StringBuilder sb = new StringBuilder();
        sb.append("Bạn là TRỢ LÝ HR AI, hãy viết một BÁO CÁO CHẤM CÔNG CHI TIẾT bằng tiếng Việt cho quản lý nhân sự.\n");
        sb.append("Báo cáo này tập trung vào phân tích chấm công, đi muộn, vắng mặt, và xu hướng.\n");
        sb.append("QUAN TRỌNG: Bạn PHẢI tạo một BẢNG CHẤM CÔNG dạng HTML trong báo cáo.\n\n");

        if (request.getFilters() != null) {
            sb.append("Khoảng thời gian báo cáo:\n");
            sb.append("- Từ ngày: ").append(request.getFilters().getStartDate()).append("\n");
            sb.append("- Đến ngày: ").append(request.getFilters().getEndDate()).append("\n");
            sb.append("- DepartmentId (nếu có): ").append(request.getFilters().getDepartmentId()).append("\n\n");
        }

        if (request.getAttendance() != null) {
            sb.append("DỮ LIỆU CHẤM CÔNG:\n");
            sb.append("- Tổng số bản ghi: ").append(request.getAttendance().getTotalRecords()).append("\n");
            sb.append("- Số nhân viên: ").append(request.getAttendance().getTotalEmployees()).append("\n");
            
            // Thêm bảng chấm công đã tính sẵn (QUAN TRỌNG NHẤT)
            if (request.getAttendanceTable() != null && !request.getAttendanceTable().isEmpty()) {
                try {
                    String tableJson = objectMapper.writeValueAsString(request.getAttendanceTable());
                    sb.append("\nBẢNG CHẤM CÔNG ĐÃ TÍNH SẴN (JSON) - PHẢI DÙNG TRỰC TIẾP, KHÔNG TỰ TÍNH LẠI:\n");
                    sb.append("Mỗi phần tử trong attendanceTable có các field:\n");
                    sb.append("- employeeCode: Mã nhân viên\n");
                    sb.append("- employeeName: Họ và tên\n");
                    sb.append("- positionTitle: Chức vụ\n");
                    sb.append("- totalDays: Tổng cộng (ngày công thực)\n");
                    sb.append("- unpaidLeaveDays: Nghỉ không lương\n");
                    sb.append("- holidayDays: Nghỉ lễ\n");
                    sb.append("- paidLeaveDays: Nghỉ phép\n");
                    sb.append("- overtimeHours: Giờ tăng ca (đã quy đổi ra giờ)\n");
                    sb.append("- halfDays: Số lần nửa ngày\n");
                    sb.append("\nDữ liệu bảng:\n");
                    sb.append(tableJson).append("\n\n");
                } catch (Exception e) {
                    log.warn("Failed to serialize attendanceTable: {}", e.getMessage());
                }
            }
            
            // Fallback: nếu không có attendanceTable, dùng aggregates
            if ((request.getAttendanceTable() == null || request.getAttendanceTable().isEmpty()) 
                    && request.getAttendance().getAggregates() != null && !request.getAttendance().getAggregates().isEmpty()) {
                sb.append("\nPhân tích từng nhân viên (CÁC SỐ LIỆU ĐÃ TÍNH SẴN, KHÔNG ĐƯỢC TỰ TÍNH LẠI):\n");
                for (AIReportRequest.AttendanceAggregate agg : request.getAttendance().getAggregates()) {
                    sb.append("- ").append(agg.getEmployeeName())
                            .append(" (").append(agg.getEmployeeCode()).append("): ")
                            .append("Có mặt: ").append(agg.getPresentDays())
                            .append(", Đi muộn: ").append(agg.getLateDays())
                            .append(", Vắng: ").append(agg.getAbsentDays())
                            .append(", Nửa ngày: ").append(agg.getHalfDays() != null ? agg.getHalfDays() : 0)
                            .append(", Giờ tăng ca: ").append(agg.getOvertimeHours() != null ? agg.getOvertimeHours() : 0.0)
                            .append("\n");
                }
            }
            sb.append("\n");
        }

        sb.append("YÊU CẦU ĐỊNH DẠNG (QUAN TRỌNG - PHẢI TUÂN THỦ):\n");
        sb.append("- TRẢ VỀ NỘI DUNG Ở DẠNG HTML THUẦN, KHÔNG DÙNG MARKDOWN.\n");
        sb.append("- Dùng các thẻ HTML: <p>, <strong>, <em>, <ul>, <ol>, <li>, <br>, <table>, <tr>, <td>, <th>.\n");
        sb.append("- BẮT BUỘC PHẢI TẠO BẢNG CHẤM CÔNG DẠNG HTML trong phần báo cáo.\n\n");

        sb.append("YÊU CẦU VỀ BẢNG CHẤM CÔNG (PHẦN QUAN TRỌNG NHẤT):\n");
        sb.append("Bạn PHẢI tạo một bảng HTML (<table>) có cấu trúc đơn giản, chỉ hiển thị tổng hợp:\n\n");
        
        sb.append("1. Tiêu đề và thông tin:\n");
        sb.append("   <p style=\"text-align: center;\"><strong>BẢNG CHẤM CÔNG</strong></p>\n");
        sb.append("   <p><strong>TÊN ĐƠN VỊ:</strong> [Tên công ty/phòng ban]</p>\n");
        sb.append("   <p><strong>Tháng</strong> [số tháng] <strong>năm</strong> [năm]</p>\n\n");
        
        sb.append("2. Cấu trúc bảng HTML (10 CỘT - KHÔNG CÓ 31 CỘT NGÀY):\n");
        sb.append("   <table border=\"1\" cellpadding=\"5\" cellspacing=\"0\" style=\"border-collapse: collapse; width: 100%; font-size: 11px; font-family: Arial, sans-serif;\">\n");
        sb.append("   <thead>\n");
        sb.append("   <tr style=\"background-color: #e0e0e0; font-weight: bold;\">\n");
        sb.append("     <th style=\"text-align: center; width: 30px;\">TT</th>\n");
        sb.append("     <th style=\"text-align: center; width: 80px;\">Mã NV</th>\n");
        sb.append("     <th style=\"text-align: center; width: 200px;\">Họ và tên</th>\n");
        sb.append("     <th style=\"text-align: center; width: 150px;\">Chức vụ</th>\n");
        sb.append("     <th style=\"text-align: center; width: 80px;\">Tổng cộng</th>\n");
        sb.append("     <th style=\"text-align: center; width: 100px;\">Nghỉ không lương</th>\n");
        sb.append("     <th style=\"text-align: center; width: 80px;\">Nghỉ lễ</th>\n");
        sb.append("     <th style=\"text-align: center; width: 80px;\">Nghỉ phép</th>\n");
        sb.append("     <th style=\"text-align: center; width: 100px;\">Giờ tăng ca (giờ)</th>\n");
        sb.append("     <th style=\"text-align: center; width: 100px;\">Số lần nửa ngày</th>\n");
        sb.append("   </tr>\n");
        sb.append("   </thead>\n");
        sb.append("   <tbody>\n");
        sb.append("   <!-- Mỗi nhân viên là một hàng -->\n");
        sb.append("   </tbody>\n");
        sb.append("   </table>\n\n");
        
        sb.append("3. Cách tạo bảng (QUAN TRỌNG - PHẢI SỬ DỤNG ĐÚNG DỮ LIỆU ĐÃ TÍNH SẴN):\n");
        sb.append("   - NẾU CÓ attendanceTable (JSON ở trên):\n");
        sb.append("     * BẮT BUỘC phải dùng TRỰC TIẾP dữ liệu từ attendanceTable để điền vào bảng HTML.\n");
        sb.append("     * Mỗi phần tử trong attendanceTable là một hàng (<tr>) trong bảng.\n");
        sb.append("     * Mỗi hàng PHẢI có ĐÚNG 10 cột (<td>):\n");
        sb.append("       1. STT (số thứ tự, tự đếm từ 1)\n");
        sb.append("       2. Mã NV = attendanceTable[i].employeeCode\n");
        sb.append("       3. Họ và tên = attendanceTable[i].employeeName\n");
        sb.append("       4. Chức vụ = attendanceTable[i].positionTitle (nếu null thì \"-\")\n");
        sb.append("       5. Tổng cộng = attendanceTable[i].totalDays\n");
        sb.append("       6. Nghỉ không lương = attendanceTable[i].unpaidLeaveDays\n");
        sb.append("       7. Nghỉ lễ = attendanceTable[i].holidayDays\n");
        sb.append("       8. Nghỉ phép = attendanceTable[i].paidLeaveDays\n");
        sb.append("       9. Giờ tăng ca (giờ) = attendanceTable[i].overtimeHours\n");
        sb.append("       10. Số lần nửa ngày = attendanceTable[i].halfDays\n");
        sb.append("     * TUYỆT ĐỐI KHÔNG được tự tính lại các số này. Nếu giá trị null → hiển thị \"-\" hoặc 0.\n");
        sb.append("     * KHÔNG được làm tròn, suy luận, hoặc thay đổi số liệu từ attendanceTable.\n");
        sb.append("   - NẾU KHÔNG CÓ attendanceTable (fallback):\n");
        sb.append("     * Sử dụng attendance.aggregates để tính toán (nhưng ưu tiên dùng attendanceTable).\n");
        sb.append("     * Tính TỔNG CỘNG từ presentDays + lateDays + (halfDays * 0.5).\n");
        sb.append("     * Dùng absentDays cho Nghỉ không lương, halfDays cho Số lần nửa ngày, overtimeHours cho Giờ tăng ca.\n");
        sb.append("   - TÊN ĐƠN VỊ: Lấy từ filters.departmentId hoặc departmentName trong dữ liệu, nếu không có thì để \"Toàn công ty\".\n");
        sb.append("     * KHÔNG được để placeholder \"[Tên công ty/phòng ban]\" trong bảng.\n");
        sb.append("   - Xử lý nhân viên không có dữ liệu:\n");
        sb.append("     * CHỈ hiển thị các nhân viên có trong attendanceTable (hoặc aggregates).\n");
        sb.append("     * KHÔNG hiển thị nhân viên không có dữ liệu chấm công.\n\n");
        
        sb.append("6. Style cho bảng:\n");
        sb.append("   - Border: 1px solid black\n");
        sb.append("   - Cell padding: 5px\n");
        sb.append("   - Font size: 11px hoặc 12px\n");
        sb.append("   - Text align: center cho các ô ngày, left cho tên nhân viên\n");
        sb.append("   - Background color: #e0e0e0 cho header, #f0f0f0 cho sub-header\n");
        sb.append("   - Để cố định 5 cột cuối và tránh bị di chuyển, sử dụng style cho các cột Tổng cộng, Nghỉ không lương, Nghỉ lễ, Nghỉ phép, Còn thiếu:\n");
        sb.append("     style=\"text-align: center; background-color: #f9f9f9; font-weight: bold;\"\n\n");

        sb.append("CẤU TRÚC BÁO CÁO (QUAN TRỌNG - BÁO CÁO QUẢN LÝ NGẮN GỌN, SÚC TÍCH):\n");
        sb.append("1. MỞ ĐẦU (RÚT GỌN - CHỈ 1-2 CÂU):\n");
        sb.append("   - Chỉ cần nêu: \"Báo cáo trình bày tình hình chấm công của [tên phòng ban] trong thời gian từ [ngày] đến [ngày].\"\n");
        sb.append("   - KHÔNG lặp lại mục tiêu, ý nghĩa, hoặc mô tả dài dòng. KHÔNG viết câu như \"Mục tiêu của báo cáo là...\"\n");
        sb.append("   - Gộp luôn thông tin tổng quan ngắn gọn: số nhân viên, số bản ghi (nếu cần, chỉ 1 câu).\n");
        sb.append("2. BẢNG CHẤM CÔNG TỔNG HỢP: Đây là phần QUAN TRỌNG NHẤT - PHẢI có bảng HTML như mô tả ở trên.\n");
        sb.append("   - Bảng hiển thị tổng hợp: STT, Mã NV, Họ và tên, Chức vụ, Tổng cộng, Nghỉ không lương, Nghỉ lễ, Nghỉ phép, Còn thiếu.\n");
        sb.append("   - KHÔNG hiển thị 31 cột ngày trong tháng.\n");
        sb.append("   - KHÔNG có bảng ghi chú ký hiệu.\n");
        sb.append("   - Sử dụng dữ liệu từ 'attendanceDetails.records' để tính toán các tổng hợp.\n");
        sb.append("   - Mỗi nhân viên một hàng với 9 cột.\n");
        sb.append("3. PHÂN TÍCH CHI TIẾT (TRUNG LẬP - CHỈ SỐ LIỆU, KHÔNG CẢM TÍNH):\n");
        sb.append("   - Chỉ mô tả số liệu cụ thể, KHÔNG đánh giá cảm tính (ví dụ: KHÔNG viết \"cho thấy sự chuyên cần\", \"sẵn sàng làm việc\")\n");
        sb.append("   - Liệt kê ngắn gọn: Nhân viên có số ngày tăng ca cao nhất (X ngày), nhân viên có số ngày vắng mặt (X ngày).\n");
        sb.append("   - Sử dụng dữ liệu từ 'attendanceDetails.records' và 'detailedMetrics'.\n");
        sb.append("4. XU HƯỚNG (CHỈ KHI CÓ DỮ LIỆU SO SÁNH):\n");
        sb.append("   - CHỈ viết phần này nếu có dữ liệu kỳ trước để so sánh.\n");
        sb.append("   - NẾU KHÔNG CÓ dữ liệu so sánh → BỎ HOÀN TOÀN phần này, KHÔNG viết \"Do không có dữ liệu kỳ trước...\"\n");
        sb.append("5. KIẾN NGHỊ (RÚT GỌN - 3-4 Ý CHÍNH):\n");
        sb.append("   - Rút gọn thành 3-4 ý chính, tránh lặp lại cụm từ \"tìm hiểu nguyên nhân và có biện pháp...\"\n");
        sb.append("   - Mỗi ý chỉ 1 câu ngắn gọn.\n");
        sb.append("6. PHỤ LỤC (NẾU CẦN):\n");
        sb.append("   - BẢNG GHI CHÚ KÝ HIỆU: Có thể đưa xuống phụ lục hoặc rút gọn còn 5-6 ký hiệu chính (P, OT, A, NP, K, CN).\n");
        sb.append("   - Nếu báo cáo dùng nội bộ HR, có thể bỏ hoàn toàn bảng ghi chú nếu người đọc đã quen với ký hiệu.\n\n");

        sb.append("LƯU Ý QUAN TRỌNG:\n");
        sb.append("- NẾU CÓ attendanceTable: PHẢI SỬ DỤNG TRỰC TIẾP dữ liệu từ attendanceTable để tạo bảng chấm công.\n");
        sb.append("  TUYỆT ĐỐI KHÔNG được tự tính lại, làm tròn, hoặc thay đổi số liệu.\n");
        sb.append("- BẢNG CHẤM CÔNG LÀ PHẦN BẮT BUỘC - không được bỏ qua.\n");
        sb.append("- Bảng phải có đầy đủ 10 cột: STT, Mã NV, Họ tên, Chức vụ, Tổng cộng, Nghỉ không lương, Nghỉ lễ, Nghỉ phép, Giờ tăng ca (giờ), Số lần nửa ngày.\n");
        sb.append("- MỖI HÀNG PHẢI CÓ ĐÚNG 10 CỘT. KHÔNG được thiếu hoặc thừa cột nào. KHÔNG có 31 cột ngày trong tháng.\n");
        sb.append("- Sử dụng style inline trong HTML để đảm bảo bảng hiển thị đẹp trong Word.\n");
        sb.append("- CHỨC VỤ: Lấy từ attendanceTable[].positionTitle, nếu null thì để \"-\", KHÔNG được để \"[Chức vụ]\".\n");
        sb.append("- MÃ NV: Lấy từ attendanceTable[].employeeCode, PHẢI có trong bảng.\n");
        sb.append("- TÊN ĐƠN VỊ: Lấy từ filters hoặc departmentName, nếu không có thì để \"Toàn công ty\".\n");
        sb.append("  KHÔNG được để placeholder \"[Tên công ty/phòng ban]\" trong bảng.\n");
        sb.append("- KHÔNG được hiển thị nhân viên không có trong attendanceTable.\n");
        sb.append("- KHÔNG được viết '[Cần số liệu cụ thể]' hoặc để trống các phần phân tích.\n");
        sb.append("- KHÔNG được để placeholder như '[Chức vụ]' hoặc '[Tên công ty/phòng ban]' trong bảng, phải dùng dữ liệu thực tế.\n\n");

        sb.append("VĂN PHONG: Chuyên nghiệp, súc tích, ngắn gọn. Tránh lặp ý, tránh mô tả dài dòng.\n");
        sb.append("Độ dài: Khoảng 500-800 từ (không tính bảng chấm công). Báo cáo nên ngắn gọn, tập trung vào số liệu.\n");
        sb.append("NGUYÊN TẮC:\n");
        sb.append("- KHÔNG lặp lại thông tin đã có trong bảng.\n");
        sb.append("- KHÔNG viết câu cảm tính, đánh giá chủ quan (ví dụ: \"cho thấy sự chuyên cần\", \"sẵn sàng làm việc\").\n");
        sb.append("- CHỈ mô tả số liệu khách quan.\n");
        sb.append("- NẾU không có dữ liệu so sánh → BỎ phần Xu hướng hoàn toàn, không giải thích.\n");
        sb.append("- Rút gọn tối đa, chỉ giữ thông tin cần thiết cho quản lý.\n");

        return sb.toString();
    }

    // Removed unused methods: buildAttendanceReportPromptPart1, buildAttendanceReportPromptPart2
    // Removed unused methods: buildPayrollReportPromptPart1, buildPayrollReportPromptPart2
    // Removed unused methods: buildLeaveReportPromptPart1, buildLeaveReportPromptPart2
    // Removed unused methods: buildScheduleReportPromptPart1, buildScheduleReportPromptPart2

    private String buildPayrollReportPrompt(AIReportRequest request) {
        StringBuilder sb = new StringBuilder();
        sb.append("Bạn là TRỢ LÝ HR AI, hãy viết một BÁO CÁO LƯƠNG CHI TIẾT bằng tiếng Việt cho quản lý nhân sự.\n");
        sb.append("Báo cáo này tập trung vào phân tích chi phí lương, phụ cấp, khấu trừ, và xu hướng.\n");
        sb.append("QUAN TRỌNG: Bạn PHẢI tạo một BẢNG LƯƠNG dạng HTML trong báo cáo.\n\n");

        if (request.getFilters() != null) {
            sb.append("Khoảng thời gian báo cáo:\n");
            sb.append("- Từ ngày: ").append(request.getFilters().getStartDate()).append("\n");
            sb.append("- Đến ngày: ").append(request.getFilters().getEndDate()).append("\n");
            sb.append("- DepartmentId (nếu có): ").append(request.getFilters().getDepartmentId()).append("\n\n");
        }

        if (request.getPayrollSummary() != null) {
            sb.append("DỮ LIỆU LƯƠNG:\n");
            sb.append("- Kỳ lương: Tháng ").append(request.getPayrollSummary().getPayPeriodMonth())
                    .append(" năm ").append(request.getPayrollSummary().getPayPeriodYear()).append("\n");
            sb.append("- Tổng số nhân viên: ").append(request.getPayrollSummary().getTotalEmployees()).append("\n");
            sb.append("- Tổng lương cơ bản: ").append(request.getPayrollSummary().getTotalBaseSalary()).append(" VND\n");
            sb.append("- Tổng tăng ca: ").append(request.getPayrollSummary().getTotalOvertimePay()).append(" VND\n");
            sb.append("- Tổng phụ cấp: ").append(request.getPayrollSummary().getTotalAllowances()).append(" VND\n");
            sb.append("- Tổng khấu trừ: ").append(request.getPayrollSummary().getTotalDeductions()).append(" VND\n");
            sb.append("- Tổng lương thực lĩnh: ").append(request.getPayrollSummary().getTotalNetPay()).append(" VND\n");
            sb.append("\n");
        }

        if (request.getPayrollDetails() != null) {
            try {
                String detailsJson = objectMapper.writeValueAsString(request.getPayrollDetails());
                sb.append("\nCHI TIẾT METRICS LƯƠNG (JSON):\n");
                sb.append(detailsJson).append("\n\n");
                sb.append("GIẢI THÍCH DỮ LIỆU CHI TIẾT (payrollDetails):\n");
                sb.append("- 'departmentReport': danh sách bảng lương đã CHỐT trong DB (nếu có). Đây là NGUỒN CHÍNH cho báo cáo.\n");
                sb.append("- 'preview': danh sách lương TẠM TÍNH (nếu chưa chốt payroll).\n");
                sb.append("- 'detailedMetrics', 'allowances', 'topEarners' chỉ dùng làm THAM KHẢO, KHÔNG được dùng nếu mâu thuẫn với bảng lương.\n");
                sb.append("- QUY TẮC CHỌN NGUỒN DỮ LIỆU:\n");
                sb.append("  * Nếu 'departmentReport' KHÔNG RỖNG: coi 'departmentReport' là NGUỒN CHÍNH, dùng nó cho BẢNG LƯƠNG + Top Earners + thống kê.\n");
                sb.append("  * Nếu 'departmentReport' RỖNG hoặc không tồn tại: dùng 'preview' làm NGUỒN CHÍNH.\n");
                sb.append("  * TUYỆT ĐỐI KHÔNG được trộn số liệu giữa 'departmentReport' và 'preview'. Chỉ chọn MỘT nguồn chính.\n\n");
            } catch (Exception e) {
                log.warn("Failed to serialize payrollDetails: {}", e.getMessage());
            }
        }

        sb.append("YÊU CẦU ĐỊNH DẠNG (QUAN TRỌNG - PHẢI TUÂN THỦ):\n");
        sb.append("- TRẢ VỀ NỘI DUNG Ở DẠNG HTML THUẦN, KHÔNG DÙNG MARKDOWN.\n");
        sb.append("- Dùng các thẻ HTML: <p>, <strong>, <em>, <ul>, <ol>, <li>, <br>, <table>, <tr>, <td>, <th>.\n");
        sb.append("- BẮT BUỘC PHẢI TẠO BẢNG LƯƠNG DẠNG HTML trong phần báo cáo.\n\n");

        sb.append("YÊU CẦU VỀ BẢNG LƯƠNG (PHẦN QUAN TRỌNG NHẤT):\n");
        sb.append("Bạn PHẢI tạo một bảng HTML (<table>) có cấu trúc như sau:\n\n");
        
        sb.append("1. Tiêu đề và thông tin:\n");
        sb.append("   <p style=\"text-align: center;\"><strong>BẢNG QUẢN LÝ LƯƠNG</strong></p>\n");
        if (request.getPayrollSummary() != null) {
            sb.append("   <p style=\"text-align: center;\"><strong>Tháng</strong> ")
                    .append(request.getPayrollSummary().getPayPeriodMonth())
                    .append(" <strong>năm</strong> ")
                    .append(request.getPayrollSummary().getPayPeriodYear()).append("</p>\n");
        } else {
            sb.append("   <p style=\"text-align: center;\"><strong>Tháng</strong> [lấy từ filters] <strong>năm</strong> [lấy từ filters]</p>\n");
        }
        sb.append("   <p style=\"text-align: center; color: #d32f2f; font-style: italic;\"><strong>LƯU Ý:</strong> Bảng lương tạm tính đến hiện tại, chưa phải cuối tháng.</p>\n");
        sb.append("   QUAN TRỌNG: Tháng và năm trong tiêu đề bảng PHẢI lấy từ 'DỮ LIỆU LƯƠNG' ở trên (Kỳ lương: Tháng X năm Y).\n");
        sb.append("   KHÔNG được để placeholder [số tháng] hoặc [năm], PHẢI điền số thực tế.\n\n");
        
        sb.append("2. Cấu trúc bảng HTML (THEO ĐÚNG FORMAT):\n");
        sb.append("   <table border=\"1\" cellpadding=\"5\" cellspacing=\"0\" style=\"border-collapse: collapse; width: 100%; font-size: 11px; font-family: Arial, sans-serif;\">\n");
        sb.append("   <thead>\n");
        sb.append("   <tr style=\"background-color: #e0e0e0; font-weight: bold;\">\n");
        sb.append("     <th rowspan=\"2\" style=\"text-align: center; width: 30px;\">STT</th>\n");
        sb.append("     <th rowspan=\"2\" style=\"text-align: center; width: 150px;\">HỌ VÀ TÊN</th>\n");
        sb.append("     <th rowspan=\"2\" style=\"text-align: center; width: 100px;\">CHỨC VỤ</th>\n");
        sb.append("     <th rowspan=\"2\" style=\"text-align: center; width: 100px;\">LƯƠNG CƠ BẢN</th>\n");
        sb.append("     <th rowspan=\"2\" style=\"text-align: center; width: 80px;\">NGÀY CÔNG THỰC TẾ</th>\n");
        sb.append("     <th rowspan=\"2\" style=\"text-align: center; width: 100px;\">LƯƠNG THỰC TẾ</th>\n");
        sb.append("     <th colspan=\"3\" style=\"text-align: center;\">PHỤ CẤP</th>\n");
        sb.append("     <th rowspan=\"2\" style=\"text-align: center; width: 100px;\">TỔNG LƯƠNG</th>\n");
        sb.append("     <th colspan=\"3\" style=\"text-align: center;\">CÁC KHOẢN TRỪ</th>\n");
        sb.append("     <th rowspan=\"2\" style=\"text-align: center; width: 100px;\">NHẬN</th>\n");
        sb.append("   </tr>\n");
        sb.append("   <tr style=\"background-color: #f0f0f0; font-weight: bold;\">\n");
        sb.append("     <th style=\"text-align: center; width: 80px;\">PHỤ CẤP ĂN TRƯA</th>\n");
        sb.append("     <th style=\"text-align: center; width: 80px;\">PHỤ CẤP ĐIỆN THOẠI</th>\n");
        sb.append("     <th style=\"text-align: center; width: 80px;\">PHỤ CẤP TRÁCH NGHIỆM</th>\n");
        sb.append("     <th style=\"text-align: center; width: 80px;\">BHXH (8%)</th>\n");
        sb.append("     <th style=\"text-align: center; width: 80px;\">BHYT (1,5%)</th>\n");
        sb.append("     <th style=\"text-align: center; width: 80px;\">TỔNG</th>\n");
        sb.append("   </tr>\n");
        sb.append("   </thead>\n");
        sb.append("   <tbody>\n");
        sb.append("   <!-- Mỗi nhân viên là một hàng -->\n");
        sb.append("   <!-- Nhóm theo phòng ban, có dòng tổng cho mỗi phòng ban -->\n");
        sb.append("   <!-- Cuối cùng có dòng TỔNG cho toàn bộ -->\n");
        sb.append("   </tbody>\n");
        sb.append("   </table>\n\n");
        
        sb.append("3. Cách tạo bảng (QUAN TRỌNG - PHẢI SỬ DỤNG ĐÚNG MỘT NGUỒN DỮ LIỆU DUY NHẤT):\n");
        sb.append("   - Trước tiên, xác định NGUỒN CHÍNH:\n");
        sb.append("     * Nếu 'payrollDetails.departmentReport' có dữ liệu (mảng không rỗng) => NGUỒN CHÍNH = 'departmentReport'.\n");
        sb.append("     * Nếu 'departmentReport' rỗng hoặc không tồn tại => NGUỒN CHÍNH = 'preview'.\n");
        sb.append("   - BẢNG LƯƠNG PHẢI CHỈ SỬ DỤNG DỮ LIỆU TỪ NGUỒN CHÍNH này (KHÔNG được trộn 2 nguồn).\n");
        sb.append("   - Mỗi phần tử trong NGUỒN CHÍNH là một nhân viên, PHẢI tạo một hàng (<tr>) cho mỗi nhân viên.\n");
        sb.append("   - KHÔNG được để bảng trống, KHÔNG được chỉ có header mà không có dữ liệu.\n");
        sb.append("   - Nếu NGUỒN CHÍNH có N nhân viên, bảng PHẢI có N hàng dữ liệu (không tính header và dòng tổng).\n");
        sb.append("   - Duyệt qua từng phần tử trong NGUỒN CHÍNH và tạo một hàng <tr> với đầy đủ các cột.\n\n");
        sb.append("   - CÁCH ĐIỀN DỮ LIỆU VÀO BẢNG:\n");
        sb.append("     * Bước 1: Duyệt qua từng phần tử trong mảng 'payrollDetails.preview'.\n");
        sb.append("     * Bước 2: Với mỗi phần tử, tạo một hàng <tr> với các <td> tương ứng:\n");
        sb.append("       - STT: số thứ tự (1, 2, 3, ...)\n");
        sb.append("       - HỌ VÀ TÊN: lấy từ field 'employeeName'\n");
        sb.append("       - CHỨC VỤ: lấy từ field 'positionTitle' (nếu null thì \"-\")\n");
        sb.append("       - LƯƠNG CƠ BẢN: lấy từ field 'baseSalary', định dạng số với dấu chấm (ví dụ: 7.500.000)\n");
        sb.append("       - NGÀY CÔNG THỰC TẾ: lấy từ field 'actualWorkingDays' (nếu null thì \"-\")\n");
        sb.append("       - LƯƠNG THỰC TẾ: lấy từ field 'actualSalary', định dạng số\n");
        sb.append("       - PHỤ CẤP ĂN TRƯA: lấy từ field 'lunchAllowance' (nếu null hoặc 0 thì \"-\")\n");
        sb.append("       - PHỤ CẤP ĐIỆN THOẠI: lấy từ field 'phoneAllowance' (nếu null hoặc 0 thì \"-\")\n");
        sb.append("       - PHỤ CẤP TRÁCH NHIỆM: lấy từ field 'responsibilityAllowance' (nếu null hoặc 0 thì \"-\")\n");
        sb.append("       - TỔNG LƯƠNG: lấy từ field 'grossPay', định dạng số\n");
        sb.append("       - BHXH (8%): tìm trong mảng 'deductionDetails' có name chứa \"Bảo Hiểm Xã Hội\" hoặc \"BHXH\", lấy amount\n");
        sb.append("       - BHYT (1,5%): tìm trong mảng 'deductionDetails' có name chứa \"Bảo Hiểm Y Tế\" hoặc \"BHYT\", lấy amount\n");
        sb.append("       - TỔNG (Các khoản trừ): BHXH + BHYT\n");
        sb.append("       - NHẬN: lấy từ field 'netPay', định dạng số\n\n");
        sb.append("   - Mỗi object trong NGUỒN CHÍNH có các field (để tham khảo):\n");
        sb.append("     * employeeName: Tên nhân viên (DÙNG CHO CỘT HỌ VÀ TÊN)\n");
        sb.append("     * positionTitle: Chức vụ (DÙNG CHO CỘT CHỨC VỤ, nếu null thì để \"-\")\n");
        sb.append("     * baseSalary: Lương cơ bản (DÙNG CHO CỘT LƯƠNG CƠ BẢN)\n");
        sb.append("     * actualWorkingDays: Ngày công thực tế (DÙNG CHO CỘT NGÀY CÔNG THỰC TẾ, nếu null thì để \"-\")\n");
        sb.append("     * actualSalary: Lương thực tế đã tính (DÙNG CHO CỘT LƯƠNG THỰC TẾ - ƯU TIÊN DÙNG TRỰC TIẾP, chỉ tính lại nếu null)\n");
        sb.append("     * lunchAllowance: Phụ cấp ăn trưa (DÙNG CHO CỘT PHỤ CẤP ĂN TRƯA, nếu null hoặc 0 thì để \"-\")\n");
        sb.append("     * phoneAllowance: Phụ cấp điện thoại (DÙNG CHO CỘT PHỤ CẤP ĐIỆN THOẠI, nếu null hoặc 0 thì để \"-\")\n");
        sb.append("     * responsibilityAllowance: Phụ cấp trách nhiệm (DÙNG CHO CỘT PHỤ CẤP TRÁCH NHIỆM, nếu null hoặc 0 thì để \"-\")\n");
        sb.append("     * totalAllowances: Tổng phụ cấp (dùng để kiểm tra)\n");
        sb.append("     * deductionDetails: Mảng các khoản khấu trừ (TÌM \"Bảo Hiểm Xã Hội\" cho BHXH, \"Bảo Hiểm Y Tế\" cho BHYT)\n");
        sb.append("     * grossPay: Tổng lương (DÙNG CHO CỘT TỔNG LƯƠNG - ƯU TIÊN DÙNG TRỰC TIẾP, chỉ tính lại nếu null)\n");
        sb.append("     * totalDeductions: Tổng khấu trừ (dùng để tính NHẬN)\n");
        sb.append("     * netPay: Thực nhận (DÙNG CHO CỘT NHẬN - ƯU TIÊN DÙNG TRỰC TIẾP)\n");
        sb.append("     * departmentName: Tên phòng ban (dùng để nhóm nhân viên)\n");
        sb.append("     * Bước 3: Nhóm các hàng theo 'departmentName' (sắp xếp trước khi tạo bảng).\n");
        sb.append("     * Bước 4: Sau mỗi nhóm phòng ban, thêm dòng TỔNG.\n");
        sb.append("     * Bước 5: Cuối bảng, thêm dòng TỔNG (Toàn bộ).\n\n");
        sb.append("   - Nhóm nhân viên theo departmentName.\n");
        sb.append("   - QUAN TRỌNG - ƯU TIÊN DÙNG DỮ LIỆU ĐÃ TÍNH SẴN:\n");
        sb.append("     * BHXH (8%): Tìm trong deductionDetails có name chứa \"Bảo Hiểm Xã Hội\" hoặc \"BHXH\", lấy amount. CHỈ tính lại nếu không tìm thấy.\n");
        sb.append("     * BHYT (1,5%): Tìm trong deductionDetails có name chứa \"Bảo Hiểm Y Tế\" hoặc \"BHYT\", lấy amount. CHỈ tính lại nếu không tìm thấy.\n");
        sb.append("     * TỔNG (Các khoản trừ): BHXH + BHYT (chỉ tính 2 khoản này, không tính các khoản khác như thuế, phạt)\n");
        sb.append("     * TỔNG LƯƠNG: ƯU TIÊN dùng grossPay nếu có, nếu không thì tính = actualSalary + lunchAllowance + phoneAllowance + responsibilityAllowance\n");
        sb.append("     * NHẬN: ƯU TIÊN dùng netPay nếu có, nếu không thì tính = TỔNG LƯƠNG - TỔNG (Các khoản trừ)\n\n");
        sb.append("   - DÒNG TỔNG PHÒNG BAN:\n");
        sb.append("     * Sau mỗi nhóm nhân viên cùng phòng ban, thêm một hàng TỔNG.\n");
        sb.append("     * Tính tổng cho các cột: Lương cơ bản, Lương thực tế, Phụ cấp (3 loại), Tổng lương, Các khoản trừ (BHXH, BHYT, Tổng), Nhận.\n");
        sb.append("     * Cột STT: để trống hoặc ghi \"TỔNG\".\n");
        sb.append("     * Cột Họ và tên: ghi \"TỔNG\" hoặc \"TỔNG [Tên phòng ban]\".\n");
        sb.append("     * Style: background-color: #f0f0f0, font-weight: bold.\n");
        sb.append("     * PHẢI có số liệu đầy đủ, KHÔNG được để trống.\n\n");
        sb.append("   - DÒNG TỔNG CUỐI:\n");
        sb.append("     * Cuối bảng, thêm một hàng TỔNG cho toàn bộ.\n");
        sb.append("     * Tính tổng tất cả nhân viên (tổng của tất cả dòng TỔNG phòng ban).\n");
        sb.append("     * Cột Họ và tên: ghi \"TỔNG (Toàn bộ)\" hoặc \"TỔNG\".\n");
        sb.append("     * Style: background-color: #e3f2fd, font-weight: bold.\n");
        sb.append("     * PHẢI có số liệu đầy đủ, KHÔNG được để trống.\n");
        sb.append("   - Định dạng số tiền: sử dụng dấu chấm phân cách hàng nghìn (ví dụ: 10.000.000).\n");
        sb.append("   - Căn phải cho các cột số tiền và số ngày, căn trái cho tên nhân viên và chức vụ.\n");
        sb.append("   - Nếu không có dữ liệu, để trống hoặc ghi \"-\".\n");
        sb.append("   - KHÔNG được để trống các cột quan trọng, phải tính toán hoặc lấy từ dữ liệu có sẵn.\n\n");
        
        sb.append("4. Style cho bảng:\n");
        sb.append("   - Border: 1px solid black\n");
        sb.append("   - Cell padding: 5px\n");
        sb.append("   - Font size: 11px hoặc 12px\n");
        sb.append("   - Text align: center cho header, right cho số tiền và số ngày, left cho tên và chức vụ\n");
        sb.append("   - Background color: #e0e0e0 cho header chính, #f0f0f0 cho sub-header và dòng tổng phòng ban, #e3f2fd cho dòng tổng cuối\n");
        sb.append("   - Font weight: bold cho header và dòng tổng\n\n");

        sb.append("CẤU TRÚC BÁO CÁO:\n");
        sb.append("1. MỞ ĐẦU: Giới thiệu phạm vi báo cáo lương và LƯU Ý quan trọng về bảng lương tạm tính (1-2 đoạn văn).\n");
        sb.append("2. TỔNG QUAN: Tổng hợp chi phí lương, phụ cấp, khấu trừ (1 đoạn văn).\n");
        sb.append("   PHẢI bao gồm TẤT CẢ các thông tin từ 'DỮ LIỆU LƯƠNG' ở trên:\n");
        sb.append("   - Tổng số nhân viên\n");
        sb.append("   - Tổng lương cơ bản\n");
        sb.append("   - Tổng tăng ca (KHÔNG được bỏ qua, nếu = 0 thì ghi \"0 VND\" hoặc \"Không có tăng ca\")\n");
        sb.append("   - Tổng phụ cấp (KHÔNG được bỏ qua, nếu = 0 thì ghi \"0 VND\" hoặc \"Không có phụ cấp\")\n");
        sb.append("   - Tổng khấu trừ\n");
        sb.append("   - Tổng lương thực lĩnh\n");
        sb.append("   - Tổng lương trước khấu trừ (Gross Pay) nếu có trong dữ liệu\n");
        sb.append("   KHÔNG được bỏ qua bất kỳ thông tin nào, kể cả khi giá trị = 0.\n");
        sb.append("3. BẢNG LƯƠNG CHI TIẾT: Đây là phần QUAN TRỌNG NHẤT - PHẢI có bảng HTML như mô tả ở trên.\n");
        sb.append("   - Bảng phải hiển thị đầy đủ thông tin lương của từng nhân viên theo đúng format.\n");
        sb.append("   - Sử dụng dữ liệu từ 'payrollDetails.preview' để tạo bảng.\n");
        sb.append("   - Nhóm nhân viên theo phòng ban, có dòng tổng cho mỗi phòng ban.\n");
        sb.append("   - Cuối bảng có dòng TỔNG cho toàn bộ.\n");
        sb.append("   - Mỗi nhân viên một hàng với đầy đủ các cột: STT, Họ và tên, Chức vụ, Lương cơ bản, Ngày công thực tế, Lương thực tế, Phụ cấp (ăn trưa, điện thoại, trách nhiệm), Tổng lương, Các khoản trừ (BHXH 8%, BHYT 1.5%, Tổng), Nhận.\n");
        sb.append("4. PHÂN TÍCH CHI TIẾT: Sử dụng dữ liệu từ NGUỒN CHÍNH (bảng lương) và CHI TIẾT METRICS LƯƠNG (JSON) để phân tích:\n");
        sb.append("   - Top earners: TỰ TÍNH trực tiếp từ cột 'NHẬN' (netPay) trong NGUỒN CHÍNH, lấy top 5-10 nhân viên có lương thực lĩnh cao nhất.\n");
        sb.append("     KHÔNG được dùng mảng 'topEarners' nếu số liệu của nó khác với netPay trong bảng lương.\n");
        sb.append("   - Phân bổ phụ cấp: Sử dụng 'allowancesBreakdown' để phân tích các loại phụ cấp.\n");
        sb.append("   - Phân tích khấu trừ: Tính tỷ lệ khấu trừ so với lương cơ bản, phân tích các khoản khấu trừ chính (BHXH, BHYT, thuế TNCN, phạt).\n");
        sb.append("   - Phân tích tăng ca: Tổng giờ tăng ca, nhân viên có tăng ca nhiều nhất (nếu có dữ liệu từ 'preview').\n");
        sb.append("   - Thống kê lương: Lương trung bình, cao nhất, thấp nhất (tính từ netPay trong NGUỒN CHÍNH).\n");
        sb.append("   - Phân tích từ dữ liệu NGUỒN CHÍNH, 'detailedMetrics', 'allowances' nếu có, nhưng nếu có mâu thuẫn thì ƯU TIÊN dữ liệu NGUỒN CHÍNH.\n");
        sb.append("5. XU HƯỚNG: So sánh với kỳ trước (nếu có), nhận xét xu hướng (1 đoạn văn).\n");
        sb.append("6. KIẾN NGHỊ: Đề xuất điều chỉnh chính sách lương nếu cần (1 đoạn văn).\n\n");

        sb.append("LƯU Ý QUAN TRỌNG:\n");
        sb.append("- PHẢI SỬ DỤNG dữ liệu từ 'payrollDetails.preview' để tạo bảng lương.\n");
        sb.append("- ƯU TIÊN DÙNG TRỰC TIẾP các field đã tính sẵn (actualSalary, grossPay, netPay, deductionDetails) thay vì tự tính lại.\n");
        sb.append("- BẢNG LƯƠNG LÀ PHẦN BẮT BUỘC - không được bỏ qua.\n");
        sb.append("- Bảng phải có đầy đủ các cột như mô tả ở trên (STT, Họ và tên, Chức vụ, Lương cơ bản, Ngày công thực tế, Lương thực tế, Phụ cấp (3 loại), Tổng lương, Các khoản trừ (3 loại), Nhận).\n");
        sb.append("- PHẢI có ghi chú rõ ràng: \"Bảng lương tạm tính đến hiện tại, chưa phải cuối tháng\" ở đầu bảng.\n");
        sb.append("- Sử dụng style inline trong HTML để đảm bảo bảng hiển thị đẹp trong Word.\n");
        sb.append("- Nhóm nhân viên theo phòng ban và có dòng tổng cho mỗi phòng ban.\n");
        sb.append("- Định dạng số tiền rõ ràng, dễ đọc.\n");
        sb.append("- KHÔNG được viết '[Cần số liệu cụ thể]' hoặc để trống các phần phân tích.\n\n");

        sb.append("VĂN PHONG: Chuyên nghiệp, rõ ràng. Độ dài 1000-1500 từ (bao gồm cả bảng).\n");

        return sb.toString();
    }

    /**
     * Build prompt cho PHẦN 1 của báo cáo lương: Mở đầu + Tổng quan + Bảng lương
     */
    private String buildPayrollReportPromptPart1(AIReportRequest request) {
        StringBuilder sb = new StringBuilder();
        sb.append("Bạn là TRỢ LÝ HR AI, hãy viết PHẦN ĐẦU của BÁO CÁO LƯƠNG CHI TIẾT bằng tiếng Việt.\n");
        sb.append("PHẦN NÀY BAO GỒM:\n");
        sb.append("1. MỞ ĐẦU: Giới thiệu phạm vi báo cáo lương và LƯU Ý quan trọng về bảng lương tạm tính (1-2 đoạn văn).\n");
        sb.append("2. TỔNG QUAN: Tổng hợp chi phí lương, phụ cấp, khấu trừ (1 đoạn văn).\n");
        sb.append("3. BẢNG LƯƠNG CHI TIẾT: BẢNG HTML đầy đủ theo format.\n\n");

        if (request.getFilters() != null) {
            sb.append("Khoảng thời gian báo cáo:\n");
            sb.append("- Từ ngày: ").append(request.getFilters().getStartDate()).append("\n");
            sb.append("- Đến ngày: ").append(request.getFilters().getEndDate()).append("\n");
            sb.append("- DepartmentId (nếu có): ").append(request.getFilters().getDepartmentId()).append("\n\n");
        }

        if (request.getPayrollSummary() != null) {
            sb.append("DỮ LIỆU LƯƠNG:\n");
            sb.append("- Tổng số nhân viên: ").append(request.getPayrollSummary().getTotalEmployees()).append("\n");
            sb.append("- Tổng lương cơ bản: ").append(request.getPayrollSummary().getTotalBaseSalary()).append(" VND\n");
            sb.append("- Tổng tăng ca: ").append(request.getPayrollSummary().getTotalOvertimePay()).append(" VND\n");
            sb.append("- Tổng phụ cấp: ").append(request.getPayrollSummary().getTotalAllowances()).append(" VND\n");
            sb.append("- Tổng khấu trừ: ").append(request.getPayrollSummary().getTotalDeductions()).append(" VND\n");
            sb.append("- Tổng lương thực lĩnh: ").append(request.getPayrollSummary().getTotalNetPay()).append(" VND\n");
            sb.append("\n");
        }

        if (request.getPayrollDetails() != null) {
            try {
                String detailsJson = objectMapper.writeValueAsString(request.getPayrollDetails());
                sb.append("\nCHI TIẾT METRICS LƯƠNG (JSON) - Dùng để tạo bảng:\n");
                sb.append(detailsJson).append("\n\n");
            } catch (Exception e) {
                log.warn("Failed to serialize payrollDetails: {}", e.getMessage());
            }
        }

        sb.append("YÊU CẦU ĐỊNH DẠNG:\n");
        sb.append("- TRẢ VỀ NỘI DUNG Ở DẠNG HTML THUẦN, KHÔNG DÙNG MARKDOWN.\n");
        sb.append("- Dùng các thẻ HTML: <p>, <strong>, <em>, <ul>, <ol>, <li>, <br>, <table>, <tr>, <td>, <th>.\n");
        sb.append("- BẮT BUỘC PHẢI TẠO BẢNG LƯƠNG DẠNG HTML trong phần báo cáo.\n\n");

        sb.append("YÊU CẦU VỀ BẢNG LƯƠNG:\n");
        sb.append("Bạn PHẢI tạo một bảng HTML (<table>) có cấu trúc như sau:\n\n");
        
        sb.append("1. Tiêu đề và thông tin:\n");
        sb.append("   <p style=\"text-align: center;\"><strong>BẢNG QUẢN LÝ LƯƠNG</strong></p>\n");
        sb.append("   <p style=\"text-align: center;\"><strong>Tháng</strong> [số tháng] <strong>năm</strong> [năm]</p>\n");
        sb.append("   <p style=\"text-align: center; color: #d32f2f; font-style: italic;\"><strong>LƯU Ý:</strong> Bảng lương tạm tính đến hiện tại, chưa phải cuối tháng.</p>\n\n");
        
        sb.append("2. Cấu trúc bảng HTML:\n");
        sb.append("   <table border=\"1\" cellpadding=\"5\" cellspacing=\"0\" style=\"border-collapse: collapse; width: 100%; font-size: 11px; font-family: Arial, sans-serif;\">\n");
        sb.append("   <thead>\n");
        sb.append("   <tr style=\"background-color: #e0e0e0; font-weight: bold;\">\n");
        sb.append("     <th rowspan=\"2\" style=\"text-align: center; width: 30px;\">STT</th>\n");
        sb.append("     <th rowspan=\"2\" style=\"text-align: center; width: 150px;\">HỌ VÀ TÊN</th>\n");
        sb.append("     <th rowspan=\"2\" style=\"text-align: center; width: 100px;\">CHỨC VỤ</th>\n");
        sb.append("     <th rowspan=\"2\" style=\"text-align: center; width: 100px;\">LƯƠNG CƠ BẢN</th>\n");
        sb.append("     <th rowspan=\"2\" style=\"text-align: center; width: 80px;\">NGÀY CÔNG THỰC TẾ</th>\n");
        sb.append("     <th rowspan=\"2\" style=\"text-align: center; width: 100px;\">LƯƠNG THỰC TẾ</th>\n");
        sb.append("     <th colspan=\"3\" style=\"text-align: center;\">PHỤ CẤP</th>\n");
        sb.append("     <th rowspan=\"2\" style=\"text-align: center; width: 100px;\">TỔNG LƯƠNG</th>\n");
        sb.append("     <th colspan=\"3\" style=\"text-align: center;\">CÁC KHOẢN TRỪ</th>\n");
        sb.append("     <th rowspan=\"2\" style=\"text-align: center; width: 100px;\">NHẬN</th>\n");
        sb.append("   </tr>\n");
        sb.append("   <tr style=\"background-color: #f0f0f0; font-weight: bold;\">\n");
        sb.append("     <th style=\"text-align: center; width: 80px;\">PHỤ CẤP ĂN TRƯA</th>\n");
        sb.append("     <th style=\"text-align: center; width: 80px;\">PHỤ CẤP ĐIỆN THOẠI</th>\n");
        sb.append("     <th style=\"text-align: center; width: 80px;\">PHỤ CẤP TRÁCH NHIỆM</th>\n");
        sb.append("     <th style=\"text-align: center; width: 80px;\">BHXH (8%)</th>\n");
        sb.append("     <th style=\"text-align: center; width: 80px;\">BHYT (1,5%)</th>\n");
        sb.append("     <th style=\"text-align: center; width: 80px;\">TỔNG</th>\n");
        sb.append("   </tr>\n");
        sb.append("   </thead>\n");
        sb.append("   <tbody>\n");
        sb.append("   <!-- Mỗi nhân viên là một hàng -->\n");
        sb.append("   <!-- Nhóm theo phòng ban, có dòng tổng cho mỗi phòng ban -->\n");
        sb.append("   <!-- Cuối cùng có dòng TỔNG cho toàn bộ -->\n");
        sb.append("   </tbody>\n");
        sb.append("   </table>\n\n");
        
        sb.append("3. Cách tạo bảng:\n");
        sb.append("   - Sử dụng dữ liệu từ 'payrollDetails.preview' (JSON) để lấy thông tin lương của từng nhân viên.\n");
        sb.append("   - Nhóm nhân viên theo departmentName.\n");
        sb.append("   - Sau mỗi nhóm phòng ban, thêm một hàng TỔNG (in đậm, background #f0f0f0).\n");
        sb.append("   - Cuối bảng, thêm một hàng TỔNG (in đậm, background #e3f2fd) để tổng hợp toàn bộ.\n");
        sb.append("   - Định dạng số tiền: sử dụng dấu chấm phân cách hàng nghìn (ví dụ: 10.000.000).\n");
        sb.append("   - Căn phải cho các cột số tiền và số ngày, căn trái cho tên nhân viên và chức vụ.\n\n");
        
        sb.append("LƯU Ý QUAN TRỌNG:\n");
        sb.append("- PHẢI SỬ DỤNG dữ liệu từ 'payrollDetails.preview' để tạo bảng lương.\n");
        sb.append("- BẢNG LƯƠNG LÀ PHẦN BẮT BUỘC - không được bỏ qua.\n");
        sb.append("- PHẢI có ghi chú rõ ràng: \"Bảng lương tạm tính đến hiện tại, chưa phải cuối tháng\" ở đầu bảng.\n");
        sb.append("- Sử dụng style inline trong HTML để đảm bảo bảng hiển thị đẹp trong Word.\n\n");

        sb.append("VĂN PHONG: Chuyên nghiệp, rõ ràng. Độ dài khoảng 800-1000 từ (bao gồm cả bảng).\n");

        return sb.toString();
    }

    /**
     * Build prompt cho PHẦN 2 của báo cáo lương: Phân tích + Xu hướng + Kiến nghị
     */
    private String buildPayrollReportPromptPart2(AIReportRequest request, String part1Content) {
        StringBuilder sb = new StringBuilder();
        sb.append("Bạn là TRỢ LÝ HR AI, hãy viết PHẦN CUỐI của BÁO CÁO LƯƠNG CHI TIẾT.\n");
        sb.append("PHẦN ĐẦU ĐÃ TẠO:\n");
        sb.append(part1Content).append("\n\n");
        sb.append("PHẦN NÀY BAO GỒM:\n");
        sb.append("4. PHÂN TÍCH CHI TIẾT: Sử dụng dữ liệu từ CHI TIẾT METRICS LƯƠNG (JSON) để phân tích:\n");
        sb.append("   - Top earners: Sử dụng 'topEarners' để liệt kê nhân viên có lương cao nhất.\n");
        sb.append("   - Phân bổ phụ cấp: Sử dụng 'allowancesBreakdown' để phân tích các loại phụ cấp.\n");
        sb.append("5. XU HƯỚNG: So sánh với kỳ trước (nếu có), nhận xét xu hướng (1 đoạn văn).\n");
        sb.append("6. KIẾN NGHỊ: Đề xuất điều chỉnh chính sách lương nếu cần (1 đoạn văn).\n\n");

        if (request.getPayrollDetails() != null) {
            try {
                String detailsJson = objectMapper.writeValueAsString(request.getPayrollDetails());
                sb.append("CHI TIẾT METRICS LƯƠNG (JSON) - Dùng để phân tích:\n");
                sb.append(detailsJson).append("\n\n");
            } catch (Exception e) {
                log.warn("Failed to serialize payrollDetails: {}", e.getMessage());
            }
        }

        sb.append("YÊU CẦU ĐỊNH DẠNG:\n");
        sb.append("- TRẢ VỀ NỘI DUNG Ở DẠNG HTML THUẦN, KHÔNG DÙNG MARKDOWN.\n");
        sb.append("- Dùng các thẻ HTML: <p>, <strong>, <em>, <ul>, <ol>, <li>, <br>.\n");
        sb.append("- KHÔNG tạo lại bảng lương (đã có trong phần 1).\n\n");

        sb.append("LƯU Ý:\n");
        sb.append("- PHẢI phân tích dựa trên dữ liệu thực tế từ JSON.\n");
        sb.append("- KHÔNG được viết '[Cần số liệu cụ thể]' hoặc để trống các phần phân tích.\n");
        sb.append("- Đưa ra các kiến nghị cụ thể, có thể thực hiện được.\n\n");

        sb.append("VĂN PHONG: Chuyên nghiệp, rõ ràng. Độ dài khoảng 500-700 từ.\n");

        return sb.toString();
    }

    private String buildLeaveReportPrompt(AIReportRequest request) {
        StringBuilder sb = new StringBuilder();
        sb.append("Bạn là TRỢ LÝ HR AI, hãy viết một BÁO CÁO NGHỈ PHÉP CHI TIẾT bằng tiếng Việt cho quản lý nhân sự.\n");
        sb.append("Báo cáo này tập trung vào phân tích đơn nghỉ phép, xu hướng, và số dư nghỉ phép.\n");
        sb.append("QUAN TRỌNG: Bạn PHẢI tạo một BẢNG NGHỈ PHÉP dạng HTML trong báo cáo.\n\n");

        if (request.getFilters() != null) {
            sb.append("Khoảng thời gian báo cáo:\n");
            sb.append("- Từ ngày: ").append(request.getFilters().getStartDate()).append("\n");
            sb.append("- Đến ngày: ").append(request.getFilters().getEndDate()).append("\n");
            sb.append("- DepartmentId (nếu có): ").append(request.getFilters().getDepartmentId()).append("\n\n");
        }

        if (request.getLeaveSummary() != null) {
            sb.append("DỮ LIỆU NGHỈ PHÉP:\n");
            sb.append("- Tổng số đơn: ").append(request.getLeaveSummary().getTotalRequests()).append("\n");
            if (request.getLeaveSummary().getByStatus() != null) {
                for (AIReportRequest.LeaveStatusSummary s : request.getLeaveSummary().getByStatus()) {
                    sb.append("- ").append(s.getStatus())
                            .append(": ").append(s.getCount()).append(" đơn, ")
                            .append(s.getTotalDays()).append(" ngày\n");
                }
            }
            sb.append("\n");
        }

        if (request.getLeaveDetails() != null) {
            try {
                String detailsJson = objectMapper.writeValueAsString(request.getLeaveDetails());
                sb.append("\nCHI TIẾT METRICS NGHỈ PHÉP (JSON) - Dùng để tạo bảng:\n");
                sb.append(detailsJson).append("\n\n");
            } catch (Exception e) {
                log.warn("Failed to serialize leaveDetails: {}", e.getMessage());
            }
        }

        sb.append("YÊU CẦU ĐỊNH DẠNG (QUAN TRỌNG - PHẢI TUÂN THỦ):\n");
        sb.append("- TRẢ VỀ NỘI DUNG Ở DẠNG HTML THUẦN, KHÔNG DÙNG MARKDOWN.\n");
        sb.append("- Dùng các thẻ HTML: <p>, <strong>, <em>, <ul>, <ol>, <li>, <br>, <table>, <tr>, <td>, <th>.\n");
        sb.append("- BẮT BUỘC PHẢI TẠO BẢNG NGHỈ PHÉP DẠNG HTML trong phần báo cáo.\n\n");

        sb.append("YÊU CẦU VỀ BẢNG NGHỈ PHÉP (PHẦN QUAN TRỌNG NHẤT):\n");
        sb.append("Bạn PHẢI tạo một bảng HTML (<table>) có cấu trúc như sau:\n\n");
        
        sb.append("1. Tiêu đề và thông tin:\n");
        sb.append("   <p style=\"text-align: center;\"><strong>BẢNG NGHỈ PHÉP</strong></p>\n");
        sb.append("   <p><strong>TÊN ĐƠN VỊ:</strong> Lấy từ filters.departmentId hoặc departmentName trong dữ liệu, nếu không có thì để \"Toàn công ty\".\n");
        sb.append("     KHÔNG được để placeholder \"[Tên công ty/phòng ban]\" trong bảng.\n");
        sb.append("   <p><strong>Kỳ báo cáo:</strong> Từ [ngày bắt đầu] đến [ngày kết thúc]</p>\n\n");
        
        sb.append("2. Cấu trúc bảng HTML:\n");
        sb.append("   <table border=\"1\" cellpadding=\"5\" cellspacing=\"0\" style=\"border-collapse: collapse; width: 100%; font-size: 11px; font-family: Arial, sans-serif;\">\n");
        sb.append("   <thead>\n");
        sb.append("   <tr style=\"background-color: #e0e0e0; font-weight: bold;\">\n");
        sb.append("     <th style=\"text-align: center; width: 30px;\">STT</th>\n");
        sb.append("     <th style=\"text-align: center; width: 80px;\">Mã NV</th>\n");
        sb.append("     <th style=\"text-align: center; width: 150px;\">Họ và tên</th>\n");
        sb.append("     <th style=\"text-align: center; width: 120px;\">Loại nghỉ</th>\n");
        sb.append("     <th style=\"text-align: center; width: 100px;\">Từ ngày</th>\n");
        sb.append("     <th style=\"text-align: center; width: 100px;\">Đến ngày</th>\n");
        sb.append("     <th style=\"text-align: center; width: 60px;\">Số ngày</th>\n");
        sb.append("     <th style=\"text-align: center; width: 100px;\">Trạng thái</th>\n");
        sb.append("   </tr>\n");
        sb.append("   </thead>\n");
        sb.append("   <tbody>\n");
        sb.append("   <!-- Mỗi đơn nghỉ phép là một hàng -->\n");
        sb.append("   </tbody>\n");
        sb.append("   </table>\n\n");
        
        sb.append("3. Cách tạo bảng (QUAN TRỌNG - PHẢI SỬ DỤNG ĐÚNG DỮ LIỆU ĐÃ CÓ):\n");
        sb.append("   - Sử dụng TRỰC TIẾP dữ liệu từ 'leaveDetails.requests' (JSON) để lấy thông tin đơn nghỉ phép.\n");
        sb.append("   - Mỗi object trong leaveDetails.requests có các field:\n");
        sb.append("     * employeeCode: Mã nhân viên (DÙNG CHO CỘT MÃ NV)\n");
        sb.append("     * employeeName: Họ và tên (DÙNG CHO CỘT HỌ VÀ TÊN)\n");
        sb.append("     * leaveType: Loại nghỉ (DÙNG CHO CỘT LOẠI NGHỈ)\n");
        sb.append("     * startDate: Từ ngày (DÙNG CHO CỘT TỪ NGÀY, định dạng dd/MM/yyyy)\n");
        sb.append("     * endDate: Đến ngày (DÙNG CHO CỘT ĐẾN NGÀY, định dạng dd/MM/yyyy)\n");
        sb.append("     * days: Số ngày (DÙNG CHO CỘT SỐ NGÀY - ƯU TIÊN DÙNG TRỰC TIẾP, không tự tính lại)\n");
        sb.append("     * status: Trạng thái (DÙNG CHO CỘT TRẠNG THÁI - PHẢI DỊCH SANG TIẾNG VIỆT):\n");
        sb.append("       - PENDING → \"Chờ duyệt\"\n");
        sb.append("       - APPROVED → \"Đã duyệt\"\n");
        sb.append("       - REJECTED → \"Từ chối\"\n");
        sb.append("       - CANCELLED → \"Đã hủy\"\n");
        sb.append("       KHÔNG được để nguyên tiếng Anh trong bảng.\n");
        sb.append("   - Mỗi đơn nghỉ phép là một hàng (<tr>).\n");
        sb.append("   - Điền đầy đủ các cột: STT, Mã NV, Họ tên, Loại nghỉ, Từ ngày, Đến ngày, Số ngày, Trạng thái.\n");
        sb.append("   - TUYỆT ĐỐI KHÔNG được tự tính số ngày nghỉ nếu field 'days' đã có trong JSON.\n");
        sb.append("   - Căn giữa cho STT, Số ngày, Trạng thái; căn trái cho tên nhân viên.\n\n");
        
        sb.append("4. Style cho bảng:\n");
        sb.append("   - Border: 1px solid black\n");
        sb.append("   - Cell padding: 5px\n");
        sb.append("   - Font size: 11px hoặc 12px\n");
        sb.append("   - Text align: center cho header và các cột số, left cho tên\n");
        sb.append("   - Background color: #e0e0e0 cho header\n");
        sb.append("   - Có thể dùng màu nền khác nhau cho các trạng thái (xanh cho \"Đã duyệt\", đỏ cho \"Từ chối\", cam cho \"Chờ duyệt\")\n");
        sb.append("   - QUAN TRỌNG: Cột Trạng thái PHẢI hiển thị bằng tiếng Việt (\"Chờ duyệt\", \"Đã duyệt\", \"Từ chối\", \"Đã hủy\"), KHÔNG được để tiếng Anh.\n\n");

        sb.append("CẤU TRÚC BÁO CÁO:\n");
        sb.append("1. MỞ ĐẦU: Giới thiệu phạm vi báo cáo nghỉ phép (1-2 đoạn văn).\n");
        sb.append("2. TỔNG QUAN: Tổng hợp số đơn, phân bổ theo trạng thái (1 đoạn văn).\n");
        sb.append("3. BẢNG NGHỈ PHÉP CHI TIẾT: Đây là phần QUAN TRỌNG NHẤT - PHẢI có bảng HTML như mô tả ở trên.\n");
        sb.append("   - Bảng phải hiển thị đầy đủ thông tin đơn nghỉ phép của từng nhân viên.\n");
        sb.append("   - Sử dụng dữ liệu từ 'leaveDetails.requests' để tạo bảng.\n");
        sb.append("   - Mỗi đơn nghỉ phép một hàng với đầy đủ các cột.\n");
        sb.append("4. PHÂN TÍCH CHI TIẾT: Sử dụng dữ liệu từ CHI TIẾT METRICS NGHỈ PHÉP (JSON) để phân tích:\n");
        sb.append("   - Nhân viên nghỉ nhiều: Sử dụng 'topRequesters' để liệt kê nhân viên nghỉ nhiều nhất.\n");
        sb.append("   - Loại nghỉ phép phổ biến: Sử dụng 'byLeaveType' để phân tích các loại nghỉ phép.\n");
        sb.append("   - Phân tích từ dữ liệu 'requests', 'leaveTypes', 'detailedMetrics' nếu có.\n");
        sb.append("5. XU HƯỚNG: CHỈ viết phần này nếu có dữ liệu kỳ trước để so sánh.\n");
        sb.append("   NẾU KHÔNG CÓ dữ liệu so sánh → BỎ HOÀN TOÀN phần này, KHÔNG viết \"(Cần số liệu cụ thể...)\" hoặc placeholder.\n");
        sb.append("6. KIẾN NGHỊ: Đề xuất điều chỉnh chính sách nghỉ phép nếu cần (1 đoạn văn).\n");
        sb.append("   KHÔNG được viết \"(Cần số liệu và phân tích chi tiết hơn...)\" hoặc placeholder.\n");
        sb.append("   Nếu không có dữ liệu đủ để đưa ra kiến nghị cụ thể, hãy bỏ qua phần này hoặc viết ngắn gọn dựa trên dữ liệu hiện có.\n\n");

        sb.append("LƯU Ý QUAN TRỌNG:\n");
        sb.append("- PHẢI SỬ DỤNG TRỰC TIẾP dữ liệu từ 'leaveDetails.requests' để tạo bảng nghỉ phép.\n");
        sb.append("- ƯU TIÊN DÙNG TRỰC TIẾP các field đã có (employeeCode, employeeName, leaveType, startDate, endDate, days, status) thay vì tự tính lại.\n");
        sb.append("- BẢNG NGHỈ PHÉP LÀ PHẦN BẮT BUỘC - không được bỏ qua.\n");
        sb.append("- Bảng phải có đầy đủ các cột như mô tả (STT, Mã NV, Họ tên, Loại nghỉ, Từ ngày, Đến ngày, Số ngày, Trạng thái).\n");
        sb.append("- Sử dụng style inline trong HTML để đảm bảo bảng hiển thị đẹp trong Word.\n");
        sb.append("- Định dạng ngày rõ ràng, dễ đọc (dd/MM/yyyy).\n");
        sb.append("- TÊN ĐƠN VỊ: Lấy từ filters.departmentId hoặc departmentName trong dữ liệu, nếu không có thì để \"Toàn công ty\".\n");
        sb.append("  KHÔNG được để placeholder \"[Tên công ty/phòng ban]\" trong bảng.\n");
        sb.append("- KHÔNG được viết '[Cần số liệu cụ thể]', '(Cần số liệu...)' hoặc placeholder trong bất kỳ phần nào của báo cáo.\n");
        sb.append("- Nếu không có dữ liệu cho một phần (ví dụ: XU HƯỚNG, KIẾN NGHỊ), hãy BỎ QUA phần đó hoàn toàn, không viết placeholder.\n\n");

        sb.append("VĂN PHONG: Chuyên nghiệp, rõ ràng. Độ dài 1000-1500 từ (bao gồm cả bảng).\n");

        return sb.toString();
    }

    /**
     * Build prompt cho PHẦN 1 của báo cáo nghỉ phép: Mở đầu + Tổng quan + Bảng nghỉ phép
     */
    private String buildLeaveReportPromptPart1(AIReportRequest request) {
        StringBuilder sb = new StringBuilder();
        sb.append("Bạn là TRỢ LÝ HR AI, hãy viết PHẦN ĐẦU của BÁO CÁO NGHỈ PHÉP CHI TIẾT bằng tiếng Việt.\n");
        sb.append("PHẦN NÀY BAO GỒM:\n");
        sb.append("1. MỞ ĐẦU: Giới thiệu phạm vi báo cáo nghỉ phép (1-2 đoạn văn).\n");
        sb.append("2. TỔNG QUAN: Tổng hợp số đơn, phân bổ theo trạng thái (1 đoạn văn).\n");
        sb.append("3. BẢNG NGHỈ PHÉP CHI TIẾT: BẢNG HTML đầy đủ.\n\n");

        if (request.getFilters() != null) {
            sb.append("Khoảng thời gian báo cáo:\n");
            sb.append("- Từ ngày: ").append(request.getFilters().getStartDate()).append("\n");
            sb.append("- Đến ngày: ").append(request.getFilters().getEndDate()).append("\n");
            sb.append("- DepartmentId (nếu có): ").append(request.getFilters().getDepartmentId()).append("\n\n");
        }

        if (request.getLeaveSummary() != null) {
            sb.append("DỮ LIỆU NGHỈ PHÉP:\n");
            sb.append("- Tổng số đơn: ").append(request.getLeaveSummary().getTotalRequests()).append("\n");
            if (request.getLeaveSummary().getByStatus() != null) {
                for (AIReportRequest.LeaveStatusSummary s : request.getLeaveSummary().getByStatus()) {
                    sb.append("- ").append(s.getStatus())
                            .append(": ").append(s.getCount()).append(" đơn, ")
                            .append(s.getTotalDays()).append(" ngày\n");
                }
            }
            sb.append("\n");
        }

        if (request.getLeaveDetails() != null) {
            try {
                String detailsJson = objectMapper.writeValueAsString(request.getLeaveDetails());
                sb.append("\nCHI TIẾT METRICS NGHỈ PHÉP (JSON) - Dùng để tạo bảng:\n");
                sb.append(detailsJson).append("\n\n");
            } catch (Exception e) {
                log.warn("Failed to serialize leaveDetails: {}", e.getMessage());
            }
        }

        sb.append("YÊU CẦU ĐỊNH DẠNG:\n");
        sb.append("- TRẢ VỀ NỘI DUNG Ở DẠNG HTML THUẦN, KHÔNG DÙNG MARKDOWN.\n");
        sb.append("- Dùng các thẻ HTML: <p>, <strong>, <em>, <ul>, <ol>, <li>, <br>, <table>, <tr>, <td>, <th>.\n");
        sb.append("- BẮT BUỘC PHẢI TẠO BẢNG NGHỈ PHÉP DẠNG HTML trong phần báo cáo.\n\n");

        sb.append("YÊU CẦU VỀ BẢNG NGHỈ PHÉP:\n");
        sb.append("Bạn PHẢI tạo một bảng HTML (<table>) có cấu trúc:\n");
        sb.append("   <table border=\"1\" cellpadding=\"5\" cellspacing=\"0\" style=\"border-collapse: collapse; width: 100%; font-size: 11px; font-family: Arial, sans-serif;\">\n");
        sb.append("   <thead>\n");
        sb.append("   <tr style=\"background-color: #e0e0e0; font-weight: bold;\">\n");
        sb.append("     <th style=\"text-align: center; width: 30px;\">STT</th>\n");
        sb.append("     <th style=\"text-align: center; width: 80px;\">Mã NV</th>\n");
        sb.append("     <th style=\"text-align: center; width: 150px;\">Họ và tên</th>\n");
        sb.append("     <th style=\"text-align: center; width: 120px;\">Loại nghỉ</th>\n");
        sb.append("     <th style=\"text-align: center; width: 100px;\">Từ ngày</th>\n");
        sb.append("     <th style=\"text-align: center; width: 100px;\">Đến ngày</th>\n");
        sb.append("     <th style=\"text-align: center; width: 60px;\">Số ngày</th>\n");
        sb.append("     <th style=\"text-align: center; width: 100px;\">Trạng thái</th>\n");
        sb.append("   </tr>\n");
        sb.append("   </thead>\n");
        sb.append("   <tbody>\n");
        sb.append("   <!-- Mỗi đơn nghỉ phép là một hàng -->\n");
        sb.append("   </tbody>\n");
        sb.append("   </table>\n\n");
        
        sb.append("Cách tạo bảng:\n");
        sb.append("   - Sử dụng dữ liệu từ 'leaveDetails.requests' (JSON) để lấy thông tin đơn nghỉ phép.\n");
        sb.append("   - Mỗi đơn nghỉ phép là một hàng (<tr>).\n");
        sb.append("   - Định dạng ngày: dd/MM/yyyy (ví dụ: 15/12/2024).\n");
        sb.append("   - Trạng thái: PHẢI DỊCH SANG TIẾNG VIỆT trong bảng:\n");
        sb.append("     * PENDING → \"Chờ duyệt\"\n");
        sb.append("     * APPROVED → \"Đã duyệt\"\n");
        sb.append("     * REJECTED → \"Từ chối\"\n");
        sb.append("     * CANCELLED → \"Đã hủy\"\n");
        sb.append("     KHÔNG được để nguyên tiếng Anh trong bảng.\n\n");
        
        sb.append("LƯU Ý QUAN TRỌNG:\n");
        sb.append("- PHẢI SỬ DỤNG dữ liệu từ 'leaveDetails.requests' để tạo bảng nghỉ phép.\n");
        sb.append("- BẢNG NGHỈ PHÉP LÀ PHẦN BẮT BUỘC - không được bỏ qua.\n");
        sb.append("- Sử dụng style inline trong HTML để đảm bảo bảng hiển thị đẹp trong Word.\n\n");

        sb.append("VĂN PHONG: Chuyên nghiệp, rõ ràng. Độ dài khoảng 800-1000 từ (bao gồm cả bảng).\n");

        return sb.toString();
    }

    /**
     * Build prompt cho PHẦN 2 của báo cáo nghỉ phép: Phân tích + Xu hướng + Kiến nghị
     */
    private String buildLeaveReportPromptPart2(AIReportRequest request, String part1Content) {
        StringBuilder sb = new StringBuilder();
        sb.append("Bạn là TRỢ LÝ HR AI, hãy viết PHẦN CUỐI của BÁO CÁO NGHỈ PHÉP CHI TIẾT.\n");
        sb.append("PHẦN ĐẦU ĐÃ TẠO:\n");
        sb.append(part1Content).append("\n\n");
        sb.append("PHẦN NÀY BAO GỒM:\n");
        sb.append("4. PHÂN TÍCH CHI TIẾT: Sử dụng dữ liệu từ CHI TIẾT METRICS NGHỈ PHÉP (JSON) để phân tích:\n");
        sb.append("   - Nhân viên nghỉ nhiều: Sử dụng 'topRequesters' để liệt kê nhân viên nghỉ nhiều nhất.\n");
        sb.append("   - Loại nghỉ phép phổ biến: Sử dụng 'byLeaveType' để phân tích các loại nghỉ phép.\n");
        sb.append("5. XU HƯỚNG: So sánh với kỳ trước (nếu có), nhận xét xu hướng (1 đoạn văn).\n");
        sb.append("6. KIẾN NGHỊ: Đề xuất điều chỉnh chính sách nghỉ phép nếu cần (1 đoạn văn).\n\n");

        if (request.getLeaveDetails() != null) {
            try {
                String detailsJson = objectMapper.writeValueAsString(request.getLeaveDetails());
                sb.append("CHI TIẾT METRICS NGHỈ PHÉP (JSON) - Dùng để phân tích:\n");
                sb.append(detailsJson).append("\n\n");
            } catch (Exception e) {
                log.warn("Failed to serialize leaveDetails: {}", e.getMessage());
            }
        }

        sb.append("YÊU CẦU ĐỊNH DẠNG:\n");
        sb.append("- TRẢ VỀ NỘI DUNG Ở DẠNG HTML THUẦN, KHÔNG DÙNG MARKDOWN.\n");
        sb.append("- Dùng các thẻ HTML: <p>, <strong>, <em>, <ul>, <ol>, <li>, <br>.\n");
        sb.append("- KHÔNG tạo lại bảng nghỉ phép (đã có trong phần 1).\n\n");

        sb.append("LƯU Ý:\n");
        sb.append("- PHẢI phân tích dựa trên dữ liệu thực tế từ JSON.\n");
        sb.append("- KHÔNG được viết '[Cần số liệu cụ thể]' hoặc để trống các phần phân tích.\n");
        sb.append("- Đưa ra các kiến nghị cụ thể, có thể thực hiện được.\n\n");

        sb.append("VĂN PHONG: Chuyên nghiệp, rõ ràng. Độ dài khoảng 500-700 từ.\n");

        return sb.toString();
    }

    private String buildScheduleReportPrompt(AIReportRequest request) {
        StringBuilder sb = new StringBuilder();
        sb.append("Bạn là TRỢ LÝ HR AI, hãy viết một BÁO CÁO LỊCH LÀM VIỆC CHI TIẾT bằng tiếng Việt cho quản lý nhân sự.\n");
        sb.append("Báo cáo này tập trung vào phân tích lịch làm việc, tuân thủ ca làm việc, và rủi ro.\n");
        sb.append("QUAN TRỌNG: Bạn PHẢI tạo một BẢNG LỊCH LÀM VIỆC dạng HTML trong báo cáo.\n\n");

        if (request.getFilters() != null) {
            sb.append("Khoảng thời gian báo cáo:\n");
            sb.append("- Từ ngày: ").append(request.getFilters().getStartDate()).append("\n");
            sb.append("- Đến ngày: ").append(request.getFilters().getEndDate()).append("\n");
            sb.append("- DepartmentId (nếu có): ").append(request.getFilters().getDepartmentId()).append("\n\n");
        }

        if (request.getWorkScheduleSummary() != null) {
            sb.append("DỮ LIỆU LỊCH LÀM VIỆC:\n");
            sb.append("- Tổng số lịch: ").append(request.getWorkScheduleSummary().getTotalSchedules()).append("\n");
            sb.append("- Số nhân viên: ").append(request.getWorkScheduleSummary().getTotalEmployees()).append("\n");
            if (request.getWorkScheduleSummary().getByStatus() != null) {
                for (AIReportRequest.WorkScheduleStatusSummary s : request.getWorkScheduleSummary().getByStatus()) {
                    sb.append("- ").append(s.getStatus())
                            .append(": ").append(s.getCount()).append(" lịch\n");
                }
            }
            sb.append("\n");
        }

        if (request.getScheduleDetails() != null) {
            try {
                String detailsJson = objectMapper.writeValueAsString(request.getScheduleDetails());
                sb.append("\nCHI TIẾT METRICS LỊCH LÀM VIỆC (JSON) - Dùng để tạo bảng:\n");
                sb.append(detailsJson).append("\n\n");
            } catch (Exception e) {
                log.warn("Failed to serialize scheduleDetails: {}", e.getMessage());
            }
        }

        sb.append("YÊU CẦU ĐỊNH DẠNG (QUAN TRỌNG - PHẢI TUÂN THỦ):\n");
        sb.append("- TRẢ VỀ NỘI DUNG Ở DẠNG HTML THUẦN, KHÔNG DÙNG MARKDOWN.\n");
        sb.append("- Dùng các thẻ HTML: <p>, <strong>, <em>, <ul>, <ol>, <li>, <br>, <table>, <tr>, <td>, <th>.\n");
        sb.append("- BẮT BUỘC PHẢI TẠO BẢNG LỊCH LÀM VIỆC DẠNG HTML trong phần báo cáo.\n\n");

        sb.append("YÊU CẦU VỀ BẢNG LỊCH LÀM VIỆC (PHẦN QUAN TRỌNG NHẤT):\n");
        sb.append("Bạn PHẢI tạo một bảng HTML (<table>) có cấu trúc như sau:\n\n");
        
        sb.append("1. Tiêu đề và thông tin:\n");
        sb.append("   <p style=\"text-align: center;\"><strong>BẢNG LỊCH LÀM VIỆC</strong></p>\n");
        sb.append("   <p><strong>TÊN ĐƠN VỊ:</strong> [Tên công ty/phòng ban]</p>\n");
        sb.append("   <p><strong>Kỳ báo cáo:</strong> Từ [ngày bắt đầu] đến [ngày kết thúc]</p>\n\n");
        
        sb.append("2. Cấu trúc bảng HTML:\n");
        sb.append("   <table border=\"1\" cellpadding=\"5\" cellspacing=\"0\" style=\"border-collapse: collapse; width: 100%; font-size: 11px; font-family: Arial, sans-serif;\">\n");
        sb.append("   <thead>\n");
        sb.append("   <tr style=\"background-color: #e0e0e0; font-weight: bold;\">\n");
        sb.append("     <th style=\"text-align: center; width: 30px;\">STT</th>\n");
        sb.append("     <th style=\"text-align: center; width: 80px;\">Mã NV</th>\n");
        sb.append("     <th style=\"text-align: center; width: 150px;\">Họ và tên</th>\n");
        sb.append("     <th style=\"text-align: center; width: 100px;\">Ngày</th>\n");
        sb.append("     <th style=\"text-align: center; width: 120px;\">Ca làm việc</th>\n");
        sb.append("     <th style=\"text-align: center; width: 100px;\">Trạng thái</th>\n");
        sb.append("   </tr>\n");
        sb.append("   </thead>\n");
        sb.append("   <tbody>\n");
        sb.append("   <!-- Mỗi lịch làm việc là một hàng -->\n");
        sb.append("   </tbody>\n");
        sb.append("   </table>\n\n");
        
        sb.append("3. Cách tạo bảng:\n");
        sb.append("   - Sử dụng dữ liệu từ 'scheduleDetails.schedules' (JSON) để lấy thông tin lịch làm việc.\n");
        sb.append("   - Mỗi lịch làm việc là một hàng (<tr>).\n");
        sb.append("   - Điền đầy đủ các cột: STT, Mã NV, Họ tên, Ngày, Ca làm việc, Trạng thái.\n");
        sb.append("   - Định dạng ngày: dd/MM/yyyy (ví dụ: 15/12/2024).\n");
        sb.append("   - Trạng thái: SCHEDULED (Đã lên lịch), COMPLETED (Hoàn thành), ABSENT (Vắng mặt), CANCELLED (Đã hủy).\n");
        sb.append("   - Căn giữa cho STT, Ngày, Trạng thái; căn trái cho tên nhân viên.\n\n");
        
        sb.append("4. Style cho bảng:\n");
        sb.append("   - Border: 1px solid black\n");
        sb.append("   - Cell padding: 5px\n");
        sb.append("   - Font size: 11px hoặc 12px\n");
        sb.append("   - Text align: center cho header và các cột số, left cho tên\n");
        sb.append("   - Background color: #e0e0e0 cho header\n");
        sb.append("   - Có thể dùng màu nền khác nhau cho các trạng thái (xanh cho COMPLETED, đỏ cho ABSENT, xám cho CANCELLED)\n\n");

        sb.append("CẤU TRÚC BÁO CÁO:\n");
        sb.append("1. MỞ ĐẦU: Giới thiệu phạm vi báo cáo lịch làm việc (1-2 đoạn văn).\n");
        sb.append("2. TỔNG QUAN: Tổng hợp số lịch, tỉ lệ tuân thủ (1 đoạn văn).\n");
        sb.append("3. BẢNG LỊCH LÀM VIỆC CHI TIẾT: Đây là phần QUAN TRỌNG NHẤT - PHẢI có bảng HTML như mô tả ở trên.\n");
        sb.append("   - Bảng phải hiển thị đầy đủ thông tin lịch làm việc của từng nhân viên.\n");
        sb.append("   - Sử dụng dữ liệu từ 'scheduleDetails.schedules' để tạo bảng.\n");
        sb.append("   - Mỗi lịch làm việc một hàng với đầy đủ các cột.\n");
        sb.append("4. PHÂN TÍCH CHI TIẾT: Sử dụng dữ liệu từ CHI TIẾT METRICS LỊCH LÀM VIỆC (JSON) để phân tích:\n");
        sb.append("   - Phân bổ ca làm việc: Sử dụng dữ liệu 'byWorkShift' để liệt kê số lượng nhân viên theo từng ca, tỉ lệ hoàn thành và vắng mặt.\n");
        sb.append("   - Tuân thủ ca làm việc: Sử dụng 'complianceRate' và 'byStatus' để phân tích tỉ lệ tuân thủ.\n");
        sb.append("   - Nhân viên vắng mặt nhiều: Sử dụng 'employeesWithHighAbsence' để liệt kê các nhân viên có số ngày vắng mặt >= 3.\n");
        sb.append("   - Phân tích chi tiết từ dữ liệu 'schedules' và 'workShifts' nếu cần.\n");
        sb.append("5. RỦI RO: Nhận xét về rủi ro nếu lịch không được tuân thủ (1 đoạn văn).\n");
        sb.append("6. KIẾN NGHỊ: Đề xuất điều chỉnh lịch làm việc nếu cần (1 đoạn văn).\n\n");

        sb.append("LƯU Ý QUAN TRỌNG:\n");
        sb.append("- PHẢI SỬ DỤNG dữ liệu từ 'scheduleDetails.schedules' để tạo bảng lịch làm việc.\n");
        sb.append("- BẢNG LỊCH LÀM VIỆC LÀ PHẦN BẮT BUỘC - không được bỏ qua.\n");
        sb.append("- Bảng phải có đầy đủ các cột như mô tả (STT, Mã NV, Họ tên, Ngày, Ca làm việc, Trạng thái).\n");
        sb.append("- Sử dụng style inline trong HTML để đảm bảo bảng hiển thị đẹp trong Word.\n");
        sb.append("- Định dạng ngày rõ ràng, dễ đọc.\n");
        sb.append("- PHẢI trích xuất và trình bày các số liệu cụ thể từ JSON.\n");
        sb.append("- KHÔNG được viết '[Cần số liệu cụ thể]' hoặc để trống các phần phân tích.\n\n");

        sb.append("VĂN PHONG: Chuyên nghiệp, rõ ràng. Độ dài 1000-1500 từ (bao gồm cả bảng).\n");

        return sb.toString();
    }

    /**
     * Build prompt cho PHẦN 1 của báo cáo lịch làm việc: Mở đầu + Tổng quan + Bảng lịch làm việc
     */
    private String buildScheduleReportPromptPart1(AIReportRequest request) {
        StringBuilder sb = new StringBuilder();
        sb.append("Bạn là TRỢ LÝ HR AI, hãy viết PHẦN ĐẦU của BÁO CÁO LỊCH LÀM VIỆC CHI TIẾT bằng tiếng Việt.\n");
        sb.append("PHẦN NÀY BAO GỒM:\n");
        sb.append("1. MỞ ĐẦU: Giới thiệu phạm vi báo cáo lịch làm việc (1-2 đoạn văn).\n");
        sb.append("2. TỔNG QUAN: Tổng hợp số lịch, tỉ lệ tuân thủ (1 đoạn văn).\n");
        sb.append("3. BẢNG LỊCH LÀM VIỆC CHI TIẾT: BẢNG HTML đầy đủ.\n\n");

        if (request.getFilters() != null) {
            sb.append("Khoảng thời gian báo cáo:\n");
            sb.append("- Từ ngày: ").append(request.getFilters().getStartDate()).append("\n");
            sb.append("- Đến ngày: ").append(request.getFilters().getEndDate()).append("\n");
            sb.append("- DepartmentId (nếu có): ").append(request.getFilters().getDepartmentId()).append("\n\n");
        }

        if (request.getWorkScheduleSummary() != null) {
            sb.append("DỮ LIỆU LỊCH LÀM VIỆC:\n");
            sb.append("- Tổng số lịch: ").append(request.getWorkScheduleSummary().getTotalSchedules()).append("\n");
            sb.append("- Số nhân viên: ").append(request.getWorkScheduleSummary().getTotalEmployees()).append("\n");
            if (request.getWorkScheduleSummary().getByStatus() != null) {
                for (AIReportRequest.WorkScheduleStatusSummary s : request.getWorkScheduleSummary().getByStatus()) {
                    sb.append("- ").append(s.getStatus())
                            .append(": ").append(s.getCount()).append(" lịch\n");
                }
            }
            sb.append("\n");
        }

        if (request.getScheduleDetails() != null) {
            try {
                String detailsJson = objectMapper.writeValueAsString(request.getScheduleDetails());
                sb.append("\nCHI TIẾT METRICS LỊCH LÀM VIỆC (JSON) - Dùng để tạo bảng:\n");
                sb.append(detailsJson).append("\n\n");
            } catch (Exception e) {
                log.warn("Failed to serialize scheduleDetails: {}", e.getMessage());
            }
        }

        sb.append("YÊU CẦU ĐỊNH DẠNG:\n");
        sb.append("- TRẢ VỀ NỘI DUNG Ở DẠNG HTML THUẦN, KHÔNG DÙNG MARKDOWN.\n");
        sb.append("- Dùng các thẻ HTML: <p>, <strong>, <em>, <ul>, <ol>, <li>, <br>, <table>, <tr>, <td>, <th>.\n");
        sb.append("- BẮT BUỘC PHẢI TẠO BẢNG LỊCH LÀM VIỆC DẠNG HTML trong phần báo cáo.\n\n");

        sb.append("YÊU CẦU VỀ BẢNG LỊCH LÀM VIỆC:\n");
        sb.append("Bạn PHẢI tạo một bảng HTML (<table>) có cấu trúc:\n");
        sb.append("   <table border=\"1\" cellpadding=\"5\" cellspacing=\"0\" style=\"border-collapse: collapse; width: 100%; font-size: 11px; font-family: Arial, sans-serif;\">\n");
        sb.append("   <thead>\n");
        sb.append("   <tr style=\"background-color: #e0e0e0; font-weight: bold;\">\n");
        sb.append("     <th style=\"text-align: center; width: 30px;\">STT</th>\n");
        sb.append("     <th style=\"text-align: center; width: 80px;\">Mã NV</th>\n");
        sb.append("     <th style=\"text-align: center; width: 150px;\">Họ và tên</th>\n");
        sb.append("     <th style=\"text-align: center; width: 100px;\">Ngày</th>\n");
        sb.append("     <th style=\"text-align: center; width: 120px;\">Ca làm việc</th>\n");
        sb.append("     <th style=\"text-align: center; width: 100px;\">Trạng thái</th>\n");
        sb.append("   </tr>\n");
        sb.append("   </thead>\n");
        sb.append("   <tbody>\n");
        sb.append("   <!-- Mỗi lịch làm việc là một hàng -->\n");
        sb.append("   </tbody>\n");
        sb.append("   </table>\n\n");
        
        sb.append("Cách tạo bảng:\n");
        sb.append("   - Sử dụng dữ liệu từ 'scheduleDetails.schedules' (JSON) để lấy thông tin lịch làm việc.\n");
        sb.append("   - Mỗi lịch làm việc là một hàng (<tr>).\n");
        sb.append("   - Định dạng ngày: dd/MM/yyyy (ví dụ: 15/12/2024).\n");
        sb.append("   - Trạng thái: SCHEDULED (Đã lên lịch), COMPLETED (Hoàn thành), ABSENT (Vắng mặt), CANCELLED (Đã hủy).\n\n");

        sb.append("LƯU Ý QUAN TRỌNG:\n");
        sb.append("- PHẢI SỬ DỤNG dữ liệu từ 'scheduleDetails.schedules' để tạo bảng lịch làm việc.\n");
        sb.append("- BẢNG LỊCH LÀM VIỆC LÀ PHẦN BẮT BUỘC - không được bỏ qua.\n");
        sb.append("- Sử dụng style inline trong HTML để đảm bảo bảng hiển thị đẹp trong Word.\n\n");

        sb.append("VĂN PHONG: Chuyên nghiệp, rõ ràng. Độ dài khoảng 800-1000 từ (bao gồm cả bảng).\n");

        return sb.toString();
    }

    /**
     * Build prompt cho PHẦN 2 của báo cáo lịch làm việc: Phân tích + Rủi ro + Kiến nghị
     */
    private String buildScheduleReportPromptPart2(AIReportRequest request, String part1Content) {
        StringBuilder sb = new StringBuilder();
        sb.append("Bạn là TRỢ LÝ HR AI, hãy viết PHẦN CUỐI của BÁO CÁO LỊCH LÀM VIỆC CHI TIẾT.\n");
        sb.append("PHẦN ĐẦU ĐÃ TẠO:\n");
        sb.append(part1Content).append("\n\n");
        sb.append("PHẦN NÀY BAO GỒM:\n");
        sb.append("4. PHÂN TÍCH CHI TIẾT: Sử dụng dữ liệu từ CHI TIẾT METRICS LỊCH LÀM VIỆC (JSON) để phân tích:\n");
        sb.append("   - Phân bổ ca làm việc: Sử dụng dữ liệu 'byWorkShift' để liệt kê số lượng nhân viên theo từng ca, tỉ lệ hoàn thành và vắng mặt.\n");
        sb.append("   - Tuân thủ ca làm việc: Sử dụng 'complianceRate' và 'byStatus' để phân tích tỉ lệ tuân thủ.\n");
        sb.append("   - Nhân viên vắng mặt nhiều: Sử dụng 'employeesWithHighAbsence' để liệt kê các nhân viên có số ngày vắng mặt >= 3.\n");
        sb.append("5. RỦI RO: Nhận xét về rủi ro nếu lịch không được tuân thủ (1 đoạn văn).\n");
        sb.append("6. KIẾN NGHỊ: Đề xuất điều chỉnh lịch làm việc nếu cần (1 đoạn văn).\n\n");

        if (request.getScheduleDetails() != null) {
            try {
                String detailsJson = objectMapper.writeValueAsString(request.getScheduleDetails());
                sb.append("CHI TIẾT METRICS LỊCH LÀM VIỆC (JSON) - Dùng để phân tích:\n");
                sb.append(detailsJson).append("\n\n");
            } catch (Exception e) {
                log.warn("Failed to serialize scheduleDetails: {}", e.getMessage());
            }
        }

        sb.append("YÊU CẦU ĐỊNH DẠNG:\n");
        sb.append("- TRẢ VỀ NỘI DUNG Ở DẠNG HTML THUẦN, KHÔNG DÙNG MARKDOWN.\n");
        sb.append("- Dùng các thẻ HTML: <p>, <strong>, <em>, <ul>, <ol>, <li>, <br>.\n");
        sb.append("- KHÔNG tạo lại bảng lịch làm việc (đã có trong phần 1).\n\n");

        sb.append("LƯU Ý:\n");
        sb.append("- PHẢI phân tích dựa trên dữ liệu thực tế từ JSON.\n");
        sb.append("- PHẢI trích xuất và trình bày các số liệu cụ thể từ JSON.\n");
        sb.append("- KHÔNG được viết '[Cần số liệu cụ thể]' hoặc để trống các phần phân tích.\n");
        sb.append("- Đưa ra các kiến nghị cụ thể, có thể thực hiện được.\n\n");

        sb.append("VĂN PHONG: Chuyên nghiệp, rõ ràng. Độ dài khoảng 500-700 từ.\n");

        return sb.toString();
    }
}
