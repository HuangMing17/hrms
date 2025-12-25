package com.godteam.services.notificationservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.godteam.services.notificationservice.dto.LeaveRequestParseResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Service to interact with Google Gemini AI API for email parsing
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GeminiAIService {

    private final WebClient.Builder webClientBuilder;
    private final ObjectMapper objectMapper;

    @Value("${gemini.api.key:}")
    private String geminiApiKey;

    @Value("${gemini.api.url:https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent}")
    private String geminiApiUrl;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /**
     * Parse email content using Gemini AI
     */
    public LeaveRequestParseResult parseEmailContent(String emailContent) {
        if (geminiApiKey == null || geminiApiKey.isEmpty()) {
            log.warn("Gemini API key not configured, returning null result");
            return LeaveRequestParseResult.builder()
                    .isLeaveRequest(false)
                    .confidence(0.0)
                    .build();
        }

        try {
            String prompt = buildPrompt(emailContent);
            String response = callGeminiAPI(prompt);
            return parseGeminiResponse(response);
        } catch (Exception e) {
            log.error("Failed to parse email content with Gemini AI: {}", e.getMessage(), e);
            return LeaveRequestParseResult.builder()
                    .isLeaveRequest(false)
                    .confidence(0.0)
                    .build();
        }
    }

    /**
     * Build prompt for Gemini AI
     */
    private String buildPrompt(String emailContent) {
        String currentDate = LocalDate.now().format(DATE_FORMATTER);

        return String.format(
                """
                        Bạn là một AI chuyên phân tích email xin nghỉ phép.
                        Phân tích email sau và trích xuất thông tin xin nghỉ phép.

                        Ngày hiện tại: %s

                        Email cần phân tích:
                        %s

                        Trả về JSON với format chính xác sau (không có markdown, chỉ JSON thuần):
                        {
                            "isLeaveRequest": true/false,
                            "employeeName": "Tên nhân viên nếu có trong email, null nếu không có",
                            "startDate": "YYYY-MM-DD hoặc null nếu không rõ",
                            "endDate": "YYYY-MM-DD hoặc null nếu không rõ",
                            "reason": "Lý do nghỉ phép hoặc null nếu không có",
                            "leaveType": "Annual Leave / Sick Leave / Personal Leave / Other hoặc null",
                            "confidence": 0.0-1.0
                        }

                        QUY TẮC QUAN TRỌNG:
                        1. Nếu email không phải xin nghỉ phép, set isLeaveRequest = false và confidence = 0.0

                        2. Nếu email là xin nghỉ phép NHƯNG THIẾU THÔNG TIN NGÀY THÁNG:
                           - startDate và endDate PHẢI là null
                           - confidence PHẢI < 0.7 (khuyến nghị 0.3-0.5)
                           - Ví dụ: "cho em xin nghỉ ốm" → thiếu ngày → confidence = 0.4

                        3. Nếu email có ngày tháng TƯƠNG ĐỐI (ví dụ: "hôm nay", "ngày mai", "tuần sau", "thứ 2"):
                           - BẠN PHẢI TỰ ĐỘNG TÍNH TOÁN thành ngày cụ thể (YYYY-MM-DD) dựa trên "Ngày hiện tại" đã cho
                           - Ví dụ: "hôm nay" → ngày hiện tại, "ngày mai" → ngày hiện tại + 1 ngày
                           - Ví dụ: "thứ 3 tuần sau" → tính toán thứ 3 của tuần tiếp theo
                           - Nếu tính được chính xác → confidence 0.8-0.9
                           - Nếu không chắc chắn → set null và confidence 0.5-0.6

                        4. Nếu email có ngày tháng CỤ THỂ (ví dụ: "25/11/2025", "2025-11-25"):
                           - startDate và endDate là ngày cụ thể (YYYY-MM-DD)
                           - confidence PHẢI >= 0.9 (rất chắc chắn)

                        5. Nếu email có đầy đủ thông tin (ngày tháng đã được tính toán hoặc cụ thể, lý do):
                           - startDate và endDate là ngày cụ thể (YYYY-MM-DD)
                           - confidence PHẢI >= 0.7 (khuyến nghị 0.8-0.9)

                        5. Về leaveType:
                           - Nếu lý do là "ốm", "bệnh", "sức khỏe" → "Sick Leave"
                           - Nếu lý do là "việc riêng", "gia đình" → "Personal Leave"
                           - Nếu lý do là "nghỉ phép", "nghỉ năm" → "Annual Leave"
                           - Nếu không rõ → null

                        6. Confidence phản ánh:
                           - 0.9-1.0: Đầy đủ thông tin, ngày tháng cụ thể
                           - 0.7-0.8: Có đủ thông tin nhưng có thể cần xác nhận
                           - 0.5-0.6: Thiếu một số thông tin hoặc ngày tháng không rõ
                           - 0.3-0.4: Thiếu thông tin quan trọng (ngày tháng)
                           - 0.0-0.2: Không phải email xin nghỉ phép

                        VÍ DỤ (Ngày hiện tại: 2025-11-23):
                        - Email: "cho em xin nghỉ ốm"
                          → isLeaveRequest: true, startDate: null, endDate: null, reason: "ốm", confidence: 0.4

                        - Email: "em xin nghỉ từ 24/11 đến 25/11 vì ốm"
                          → isLeaveRequest: true, startDate: "2025-11-24", endDate: "2025-11-25", reason: "ốm", confidence: 0.9

                        - Email: "cho em xin nghỉ từ hôm nay đến thứ 3 tuần sau lí do về quê"
                          → isLeaveRequest: true, startDate: "2025-11-23" (hôm nay), endDate: "2025-12-02" (thứ 3 tuần sau), reason: "về quê", confidence: 0.8

                        - Email: "em xin nghỉ ngày mai vì ốm"
                          → isLeaveRequest: true, startDate: "2025-11-24" (ngày mai), endDate: "2025-11-24" (cùng ngày), reason: "ốm", confidence: 0.8

                        Chỉ trả về JSON, không có text khác, không có markdown.
                        """,
                currentDate, emailContent);
    }

    /**
     * Call Gemini API – generic method cho JSON parsing (email parser cũ)
     */
    private String callGeminiAPI(String prompt) {
        try {
            WebClient webClient = webClientBuilder.build();

            Map<String, Object> requestBody = new HashMap<>();
            Map<String, Object> content = new HashMap<>();
            Map<String, Object> part = new HashMap<>();
            part.put("text", prompt);
            content.put("parts", java.util.List.of(part));
            requestBody.put("contents", java.util.List.of(content));

            String url = geminiApiUrl + "?key=" + geminiApiKey;

            log.debug("Calling Gemini API: {}", url);

            String response = webClient.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            log.debug("Gemini API response: {}", response);
            return response;
        } catch (Exception e) {
            log.error("Error calling Gemini API: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to call Gemini API: " + e.getMessage(), e);
        }
    }

    /**
     * Parse Gemini API response
     */
    private LeaveRequestParseResult parseGeminiResponse(String response) {
        try {
            // Extract text from Gemini response
            Map<String, Object> responseMap = objectMapper.readValue(response, Map.class);
            List<Map<String, Object>> candidates = (List<Map<String, Object>>) responseMap.get("candidates");

            if (candidates == null || candidates.isEmpty()) {
                log.warn("No candidates in Gemini response");
                return LeaveRequestParseResult.builder()
                        .isLeaveRequest(false)
                        .confidence(0.0)
                        .build();
            }

            Map<String, Object> candidate = candidates.get(0);
            Map<String, Object> content = (Map<String, Object>) candidate.get("content");
            List<Map<String, Object>> parts = (List<Map<String, Object>>) content.get("parts");
            String text = (String) parts.get(0).get("text");

            // Extract JSON from text (remove markdown if any)
            String jsonText = text.trim();
            if (jsonText.startsWith("```json")) {
                jsonText = jsonText.substring(7);
            }
            if (jsonText.startsWith("```")) {
                jsonText = jsonText.substring(3);
            }
            if (jsonText.endsWith("```")) {
                jsonText = jsonText.substring(0, jsonText.length() - 3);
            }
            jsonText = jsonText.trim();

            // Parse JSON to LeaveRequestParseResult
            LeaveRequestParseResult result = objectMapper.readValue(jsonText, LeaveRequestParseResult.class);

            log.info("Parsed email content - isLeaveRequest: {}, confidence: {}, startDate: {}, endDate: {}",
                    result.getIsLeaveRequest(), result.getConfidence(), result.getStartDate(), result.getEndDate());

            return result;
        } catch (Exception e) {
            log.error("Failed to parse Gemini response: {}", e.getMessage(), e);
            log.error("Response was: {}", response);
            return LeaveRequestParseResult.builder()
                    .isLeaveRequest(false)
                    .confidence(0.0)
                    .build();
        }
    }

    /**
     * API public cho phép gọi Gemini và nhận về plain text (không parse JSON) –
     * dùng cho AI Report
     */
    public String callFreeText(String prompt) {
        if (geminiApiKey == null || geminiApiKey.isEmpty()) {
            log.warn("Gemini API key not configured, returning empty text");
            return "";
        }
        try {
            WebClient webClient = webClientBuilder.build();

            Map<String, Object> requestBody = new HashMap<>();
            Map<String, Object> content = new HashMap<>();
            Map<String, Object> part = new HashMap<>();
            part.put("text", prompt);
            content.put("parts", java.util.List.of(part));
            requestBody.put("contents", java.util.List.of(content));
            
            // THÊM GENERATION CONFIG với maxOutputTokens lớn hơn
            Map<String, Object> generationConfig = new HashMap<>();
            generationConfig.put("temperature", 0.7);
            generationConfig.put("maxOutputTokens", 16384); // Tăng từ mặc định lên 16K tokens
            requestBody.put("generationConfig", generationConfig);

            String url = geminiApiUrl + "?key=" + geminiApiKey;
            
            log.debug("Calling Gemini API with maxOutputTokens: 16384");

            String response = webClient.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            // Parse response như cũ
            Map<String, Object> responseMap = objectMapper.readValue(response, Map.class);
            java.util.List<Map<String, Object>> candidates = (java.util.List<Map<String, Object>>) responseMap
                    .get("candidates");
            if (candidates == null || candidates.isEmpty()) {
                log.warn("No candidates in Gemini response (free text)");
                return "";
            }
            Map<String, Object> candidate = candidates.get(0);
            Map<String, Object> contentResponse = (Map<String, Object>) candidate.get("content");
            java.util.List<Map<String, Object>> parts = (java.util.List<Map<String, Object>>) contentResponse.get("parts");
            String text = (String) parts.get(0).get("text");
            return text != null ? text.trim() : "";
        } catch (Exception e) {
            log.error("Failed to get free text from Gemini response: {}", e.getMessage(), e);
            return "";
        }
    }
}
