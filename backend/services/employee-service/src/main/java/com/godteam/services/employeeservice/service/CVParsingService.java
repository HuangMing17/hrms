package com.godteam.services.employeeservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.godteam.services.employeeservice.dto.response.CVParseResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClient.Builder;

import java.io.IOException;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.awt.Rectangle;

/**
 * Service để parse CV/Resume từ file (image hoặc PDF) sử dụng Gemini Vision API
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CVParsingService {

    private final Builder webClientBuilder;
    private final ObjectMapper objectMapper;

    @Value("${gemini.api.key:}")
    private String geminiApiKey;

    @Value("${gemini.api.url:https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash-exp:generateContent}")
    private String geminiApiUrl;

    @Value("${file.max-cv-size:10485760}") // 10MB default
    private long maxCVSize;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /**
     * Parse CV từ file (image hoặc PDF)
     */
    public CVParseResult parseCV(MultipartFile file) throws IOException {
        if (geminiApiKey == null || geminiApiKey.isEmpty()) {
            log.warn("Gemini API key not configured");
            throw new RuntimeException("Gemini API key not configured");
        }

        // Validate file
        validateFile(file);

        try {
            // 1. Convert file to base64 images
            List<String> imageBase64List = convertFileToBase64Images(file);
            String firstImageBase64 = imageBase64List.get(0);

            // 2. Build prompt cho Gemini (bao gồm yêu cầu detect avatar)
            String prompt = buildCVParsingPrompt();

            // 3. Call Gemini Vision API để parse CV info (không dùng strict config)
            String response = callGeminiVisionAPI(prompt, imageBase64List, false);

            // 4. Parse response và lấy avatarLocation
            CVParseResult result = parseGeminiResponse(response, firstImageBase64);

            return result;

        } catch (Exception e) {
            log.error("Failed to parse CV: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to parse CV: " + e.getMessage(), e);
        }
    }

    /**
     * Validate file
     */
    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File is required");
        }

        String contentType = file.getContentType();
        if (contentType == null || 
            (!contentType.startsWith("image/") && !contentType.equals("application/pdf"))) {
            throw new IllegalArgumentException("Unsupported file type. Only images (JPG, PNG) and PDF are supported.");
        }

        if (file.getSize() > maxCVSize) {
            throw new IllegalArgumentException("File size exceeds maximum allowed size: " + (maxCVSize / 1024 / 1024) + "MB");
        }
    }

    /**
     * Convert file to base64 images
     * - Nếu là image: convert trực tiếp
     * - Nếu là PDF: convert từng page thành images (sẽ implement sau với PDFBox)
     */
    public List<String> convertFileToBase64Images(MultipartFile file) throws IOException {
        String contentType = file.getContentType();
        List<String> images = new ArrayList<>();

        if (contentType != null && contentType.startsWith("image/")) {
            // Image file - convert to base64
            byte[] imageBytes = file.getBytes();
            String base64 = Base64.getEncoder().encodeToString(imageBytes);
            images.add(base64);
            log.debug("Converted image file to base64, size: {} bytes", imageBytes.length);
        } else if (contentType != null && contentType.equals("application/pdf")) {
            // PDF file - TODO: implement PDF to images conversion với PDFBox
            // Tạm thời throw exception, sẽ implement sau
            throw new UnsupportedOperationException("PDF conversion to images is not yet implemented. Please convert PDF to images first.");
            // images = convertPDFToImages(file);
        } else {
            throw new IllegalArgumentException("Unsupported file type: " + contentType);
        }

        return images;
    }

    /**
     * Build prompt cho CV parsing
     */
    private String buildCVParsingPrompt() {
        String currentDate = LocalDate.now().format(DATE_FORMATTER);

        return String.format(
                """
                Bạn là một AI chuyên phân tích CV/Resume tiếng Việt và tiếng Anh.
                Phân tích CV này và trích xuất thông tin nhân viên.
                
                Ngày hiện tại: %s
                
                XỬ LÝ CV SONG NGỮ (BILINGUAL CV):
                - Nếu CV có cả tiếng Việt và tiếng Anh với nội dung tương tự/trùng lặp:
                  + Ưu tiên trích xuất từ phần tiếng Việt
                  + Loại bỏ phần tiếng Anh trùng lặp
                  + Chỉ trích xuất thông tin một lần (không duplicate)
                - Ví dụ: Nếu có "Tôi là một chuyên gia Marketing..." và "I am an experienced Marketing professional..." → chỉ trích xuất phần tiếng Việt
                - Áp dụng cho tất cả các trường: bio, skills, previousExperience, certifications, v.v.
                
                Trả về JSON với format chính xác sau (không có markdown, chỉ JSON thuần):
                {
                    "firstName": "Tên (không có họ)",
                    "lastName": "Họ",
                    "email": "Email hoặc null",
                    "phone": "Số điện thoại hoặc null",
                    "address": "Địa chỉ hoặc null",
                    "birthDate": "YYYY-MM-DD hoặc null",
                    "nationalId": "CMND/CCCD hoặc null",
                    "gender": "MALE/FEMALE/OTHER hoặc null",
                    "maritalStatus": "SINGLE/MARRIED/DIVORCED/WIDOWED hoặc null",
                    "educationLevel": "Trình độ học vấn (ví dụ: Đại học, Cao đẳng) hoặc null",
                    "educationMajor": "Chuyên ngành (ví dụ: Quản trị kinh doanh) hoặc null",
                    "educationSchool": "Tên trường hoặc null",
                    "educationGraduationYear": Năm tốt nghiệp (số nguyên) hoặc null,
                    "yearsOfExperience": Số năm kinh nghiệm TỔNG CỘNG từ năm đầu tiên đi làm đến hiện tại (số nguyên) hoặc null,
                    "previousExperience": [
                        {
                            "company": "Tên công ty",
                            "position": "Vị trí",
                            "duration": "Thời gian (ví dụ: 2020-2023)",
                            "description": "Mô tả công việc"
                        }
                    ] hoặc [],
                    "skills": ["Kỹ năng 1", "Kỹ năng 2", ...] hoặc [],
                    "languages": [
                        {
                            "language": "Tên ngôn ngữ",
                            "level": "Basic/Intermediate/Advanced/Native"
                        }
                    ] hoặc [],
                    "certifications": ["Chứng chỉ 1", "Chứng chỉ 2", ...] hoặc [],
                    "bio": "Tóm tắt CV hoặc null",
                    "linkedinUrl": "LinkedIn URL hoặc null",
                    "portfolioUrl": "Portfolio URL hoặc null",
                    "avatarLocation": "Vị trí avatar trong CV - format: 'x,y,width,height' (tọa độ pixel) hoặc 'NOT_FOUND' nếu không có",
                    "confidence": 0.0-1.0
                }
                
                QUY TẮC:
                1. firstName và lastName: Tách từ "Họ và Tên" theo đúng cách người Việt (họ đứng trước, tên đứng sau)
                   - Ví dụ: "Nguyễn Trúc Quỳnh My" → lastName: "Nguyễn", firstName: "Trúc Quỳnh My"
                   - Ví dụ: "Nguyễn Văn A" → lastName: "Nguyễn", firstName: "Văn A"
                   - Ví dụ: "Trần Thị B" → lastName: "Trần", firstName: "Thị B"
                   - Lưu ý: Họ là từ đầu tiên, phần còn lại là tên (bao gồm tên đệm và tên chính)
                2. email: Tìm trong CV, có thể ở header hoặc contact info
                3. phone: Tìm số điện thoại Việt Nam (10-11 số) hoặc quốc tế
                4. birthDate: Parse từ "Ngày sinh", "Date of Birth", "DOB" (format: DD/MM/YYYY hoặc YYYY-MM-DD)
                5. nationalId: Tìm CMND/CCCD (9-12 số)
                6. gender: Từ "Giới tính" hoặc infer từ tên/anh (MALE/FEMALE/OTHER)
                7. maritalStatus: Từ "Tình trạng hôn nhân" (SINGLE/MARRIED/DIVORCED/WIDOWED)
                8. educationLevel: Từ "Trình độ học vấn" - QUAN TRỌNG: Phân biệt đúng các cấp độ
                   - "Master", "Master's", "Thạc sĩ", "M.A.", "M.S.", "MBA" → "Thạc sĩ"
                   - "Bachelor", "Bachelor's", "Đại học", "B.A.", "B.S.", "Cử nhân" → "Đại học"
                   - "Doctor", "PhD", "Tiến sĩ", "Ph.D." → "Tiến sĩ"
                   - "Cao đẳng", "Associate" → "Cao đẳng"
                   - "Trung cấp", "Diploma" → "Trung cấp"
                   - Nếu CV viết "Master of Business Marketing" → educationLevel: "Thạc sĩ", educationMajor: "Business Marketing"
                9. skills: Trích xuất từ phần "Kỹ năng", "Skills", "Technical Skills" - nếu có cả tiếng Việt và Anh, chỉ lấy tiếng Việt
                10. languages: Trích xuất từ phần "Ngôn ngữ", "Languages" với mức độ thành thạo - loại bỏ duplicate
                11. certifications: Trích xuất từ phần "Chứng chỉ", "Certifications", "Awards", "Thành tích", "Achievements" - gộp chung cả chứng chỉ và thành tích vào một mảng. Nếu có cả tiếng Việt và Anh, chỉ lấy tiếng Việt
                12. previousExperience: Trích xuất từ phần "Kinh nghiệm", "Experience", "Work History" - nếu có cả tiếng Việt và Anh, chỉ lấy tiếng Việt
                13. yearsOfExperience: Tính TỔNG SỐ NĂM kinh nghiệm từ năm ĐẦU TIÊN đi làm đến hiện tại
                   - Ví dụ: Nếu có kinh nghiệm từ 2011-2015 và 2015 đến nay → yearsOfExperience = năm hiện tại - 2011
                   - Nếu chỉ có một công việc từ 2015 đến nay → yearsOfExperience = năm hiện tại - 2015
                   - PHẢI tính từ năm ĐẦU TIÊN trong previousExperience, không phải chỉ từ công việc hiện tại
                14. bio: Trích xuất phần "Tóm tắt", "About Me", "Summary" - nếu có cả tiếng Việt và Anh với nội dung tương tự, chỉ lấy tiếng Việt
                15. avatarLocation: Tìm ảnh đại diện (avatar/photo/chân dung) HOÀN CHỈNH của người trong CV. 
                    - Ảnh phải là chân dung HOÀN CHỈNH (headshot) của một người, không phải logo, icon, hoặc hình minh họa
                    - QUAN TRỌNG: Phải là TOÀN BỘ ảnh chân dung, không chỉ một phần nhỏ (ví dụ: chỉ một góc, chỉ tóc, chỉ áo)
                    - Ảnh phải hiển thị đầy đủ khuôn mặt (mắt, mũi, miệng)
                    - Ảnh thường ở góc trên bên trái hoặc phải của CV
                    - Kích thước thường là hình vuông hoặc tròn, khoảng 100-250px
                    - Nếu chỉ thấy một phần nhỏ của ảnh, KHÔNG trả về tọa độ đó, trả về "NOT_FOUND"
                    - Nếu không tìm thấy ảnh chân dung HOÀN CHỈNH rõ ràng, trả về "NOT_FOUND"
                    - Trả về tọa độ CHÍNH XÁC và ĐẦY ĐỦ theo format: "x,y,width,height" (tọa độ pixel, bắt đầu từ góc trên bên trái)
                    - Ví dụ: "50,30,150,150" nghĩa là avatar ở vị trí x=50, y=30, kích thước 150x150px (TOÀN BỘ ảnh)
                15. confidence: Đánh giá độ chính xác (0.9+ nếu rõ ràng, 0.7-0.8 nếu thiếu một số thông tin, <0.7 nếu thiếu nhiều thông tin)
                
                QUAN TRỌNG: 
                - Luôn ưu tiên tiếng Việt khi CV có cả hai ngôn ngữ
                - Loại bỏ hoàn toàn phần tiếng Anh trùng lặp với tiếng Việt
                - Chỉ trích xuất thông tin một lần, không duplicate
                - Nếu phần tiếng Anh có thông tin bổ sung không có trong tiếng Việt, có thể kết hợp nhưng ưu tiên tiếng Việt
                
                Chỉ trả về JSON, không có text khác, không có markdown.
                """,
                currentDate);
    }

    /**
     * Call Gemini Vision API với images
     * @param useStrictConfig true nếu dùng strict config (cho avatar detection), false cho CV parsing
     */
    private String callGeminiVisionAPI(String prompt, List<String> imageBase64List, boolean useStrictConfig) {
        try {
            WebClient webClient = webClientBuilder.build();

            Map<String, Object> requestBody = new HashMap<>();
            List<Map<String, Object>> contents = new ArrayList<>();
            Map<String, Object> content = new HashMap<>();
            List<Map<String, Object>> parts = new ArrayList<>();

            // Add text prompt
            Map<String, Object> textPart = new HashMap<>();
            textPart.put("text", prompt);
            parts.add(textPart);

            // Add images
            for (String base64Image : imageBase64List) {
                Map<String, Object> imagePart = new HashMap<>();
                Map<String, Object> inlineData = new HashMap<>();
                inlineData.put("mime_type", "image/jpeg"); // Default, có thể detect từ file
                inlineData.put("data", base64Image);
                imagePart.put("inline_data", inlineData);
                parts.add(imagePart);
            }

            content.put("parts", parts);
            contents.add(content);
            requestBody.put("contents", contents);
            
            // Thêm generation config tùy theo loại request
            Map<String, Object> generationConfig = new HashMap<>();
            if (useStrictConfig) {
                // Strict config cho avatar detection (cần kết quả ngắn gọn và nhất quán)
                generationConfig.put("temperature", 0.1);
                generationConfig.put("topK", 1);
                generationConfig.put("topP", 0.8);
                generationConfig.put("maxOutputTokens", 50);
            } else {
                // Config cho CV parsing (cần output dài hơn)
                generationConfig.put("temperature", 0.2);
                generationConfig.put("maxOutputTokens", 4096); // Đủ lớn cho CV parsing JSON
            }
            requestBody.put("generationConfig", generationConfig);

            String url = geminiApiUrl + "?key=" + geminiApiKey;

            log.debug("Calling Gemini Vision API with {} images, useStrictConfig: {}", imageBase64List.size(), useStrictConfig);
            
            // #region agent log
            try {
                java.io.FileWriter fw = new java.io.FileWriter("d:\\savecode\\hrms\\.cursor\\debug.log", true);
                fw.write(String.format("{\"sessionId\":\"debug-session\",\"runId\":\"run1\",\"hypothesisId\":\"D\",\"location\":\"CVParsingService.java:285\",\"message\":\"Calling Gemini API\",\"data\":{\"useStrictConfig\":%s,\"maxOutputTokens\":%s},\"timestamp\":%d}\n",
                    useStrictConfig,
                    useStrictConfig ? "50" : "4096",
                    System.currentTimeMillis()));
                fw.close();
            } catch (Exception e) {}
            // #endregion

            String response = webClient.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            // #region agent log
            try {
                java.io.FileWriter fw = new java.io.FileWriter("d:\\savecode\\hrms\\.cursor\\debug.log", true);
                fw.write(String.format("{\"sessionId\":\"debug-session\",\"runId\":\"run1\",\"hypothesisId\":\"D\",\"location\":\"CVParsingService.java:300\",\"message\":\"Gemini API response received\",\"data\":{\"responseLength\":%d},\"timestamp\":%d}\n",
                    response != null ? response.length() : 0,
                    System.currentTimeMillis()));
                fw.close();
            } catch (Exception e) {}
            // #endregion
            
            log.debug("Gemini Vision API response received");
            return response;
        } catch (Exception e) {
            log.error("Error calling Gemini Vision API: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to call Gemini Vision API: " + e.getMessage(), e);
        }
    }

    /**
     * Parse Gemini response thành CVParseResult và extract avatar
     */
    private CVParseResult parseGeminiResponse(String response, String firstImageBase64) {
        try {
            // Extract text from Gemini response
            Map<String, Object> responseMap = objectMapper.readValue(response, Map.class);
            List<Map<String, Object>> candidates = (List<Map<String, Object>>) responseMap.get("candidates");

            if (candidates == null || candidates.isEmpty()) {
                log.warn("No candidates in Gemini response");
                throw new RuntimeException("No response from Gemini API");
            }

            Map<String, Object> candidate = candidates.get(0);
            Map<String, Object> content = (Map<String, Object>) candidate.get("content");
            List<Map<String, Object>> parts = (List<Map<String, Object>>) content.get("parts");
            String text = (String) parts.get(0).get("text");
            
            // #region agent log
            try {
                java.io.FileWriter fw = new java.io.FileWriter("d:\\savecode\\hrms\\.cursor\\debug.log", true);
                fw.write(String.format("{\"sessionId\":\"debug-session\",\"runId\":\"run1\",\"hypothesisId\":\"D\",\"location\":\"CVParsingService.java:318\",\"message\":\"Extracted text from Gemini\",\"data\":{\"textLength\":%d,\"partsCount\":%d,\"textEnd\":\"%s\"},\"timestamp\":%d}\n",
                    text != null ? text.length() : 0,
                    parts != null ? parts.size() : 0,
                    text != null && text.length() > 100 ? text.substring(Math.max(0, text.length() - 100)).replace("\"", "\\\"").replace("\n", "\\n") : (text != null ? text.replace("\"", "\\\"").replace("\n", "\\n") : "null"),
                    System.currentTimeMillis()));
                fw.close();
            } catch (Exception e) {}
            // #endregion
            
            // Kiểm tra finishReason để xem response có bị cắt không
            String finishReason = (String) candidate.get("finishReason");
            // #region agent log
            try {
                java.io.FileWriter fw = new java.io.FileWriter("d:\\savecode\\hrms\\.cursor\\debug.log", true);
                fw.write(String.format("{\"sessionId\":\"debug-session\",\"runId\":\"run1\",\"hypothesisId\":\"D\",\"location\":\"CVParsingService.java:320\",\"message\":\"Gemini finish reason\",\"data\":{\"finishReason\":\"%s\"},\"timestamp\":%d}\n",
                    finishReason != null ? finishReason : "null",
                    System.currentTimeMillis()));
                fw.close();
            } catch (Exception e) {}
            // #endregion
            
            if ("MAX_TOKENS".equals(finishReason)) {
                log.warn("Gemini response was truncated due to MAX_TOKENS limit. Text length: {}", 
                        text != null ? text.length() : 0);
            }

            // Extract JSON from text (remove markdown if any)
            String jsonText = text.trim();
            
            // #region agent log
            try {
                java.io.FileWriter fw = new java.io.FileWriter("d:\\savecode\\hrms\\.cursor\\debug.log", true);
                fw.write(String.format("{\"sessionId\":\"debug-session\",\"runId\":\"run1\",\"hypothesisId\":\"E\",\"location\":\"CVParsingService.java:355\",\"message\":\"Text before markdown removal\",\"data\":{\"length\":%d,\"startsWithJson\":%s,\"endsWithBackticks\":%s},\"timestamp\":%d}\n",
                    jsonText.length(),
                    jsonText.startsWith("```json") || jsonText.startsWith("```"),
                    jsonText.endsWith("```"),
                    System.currentTimeMillis()));
                fw.close();
            } catch (Exception e) {}
            // #endregion
            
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
            
            // #region agent log
            try {
                java.io.FileWriter fw = new java.io.FileWriter("d:\\savecode\\hrms\\.cursor\\debug.log", true);
                fw.write(String.format("{\"sessionId\":\"debug-session\",\"runId\":\"run1\",\"hypothesisId\":\"E\",\"location\":\"CVParsingService.java:370\",\"message\":\"Text after markdown removal\",\"data\":{\"length\":%d,\"last100Chars\":\"%s\"},\"timestamp\":%d}\n",
                    jsonText.length(),
                    jsonText.length() > 100 ? jsonText.substring(Math.max(0, jsonText.length() - 100)).replace("\"", "\\\"").replace("\n", "\\n") : jsonText.replace("\"", "\\\"").replace("\n", "\\n"),
                    System.currentTimeMillis()));
                fw.close();
            } catch (Exception e) {}
            // #endregion

            // #region agent log
            try {
                java.io.FileWriter fw = new java.io.FileWriter("d:\\savecode\\hrms\\.cursor\\debug.log", true);
                fw.write(String.format("{\"sessionId\":\"debug-session\",\"runId\":\"run1\",\"hypothesisId\":\"A\",\"location\":\"CVParsingService.java:321\",\"message\":\"JSON text before repair\",\"data\":{\"length\":%d,\"preview\":\"%s\"},\"timestamp\":%d}\n",
                    jsonText.length(),
                    jsonText.length() > 200 ? jsonText.substring(0, 200).replace("\"", "\\\"").replace("\n", "\\n") : jsonText.replace("\"", "\\\"").replace("\n", "\\n"),
                    System.currentTimeMillis()));
                fw.close();
            } catch (Exception e) {}
            // #endregion

            // Kiểm tra và sửa JSON bị cắt
            jsonText = repairIncompleteJSON(jsonText);

            // #region agent log
            try {
                java.io.FileWriter fw = new java.io.FileWriter("d:\\savecode\\hrms\\.cursor\\debug.log", true);
                fw.write(String.format("{\"sessionId\":\"debug-session\",\"runId\":\"run1\",\"hypothesisId\":\"A\",\"location\":\"CVParsingService.java:330\",\"message\":\"JSON text after repair\",\"data\":{\"length\":%d,\"preview\":\"%s\"},\"timestamp\":%d}\n",
                    jsonText.length(),
                    jsonText.length() > 200 ? jsonText.substring(0, 200).replace("\"", "\\\"").replace("\n", "\\n") : jsonText.replace("\"", "\\\"").replace("\n", "\\n"),
                    System.currentTimeMillis()));
                fw.close();
            } catch (Exception e) {}
            // #endregion

            // Parse JSON to CVParseResult với error handling tốt hơn
            Map<String, Object> jsonMap;
            try {
                jsonMap = objectMapper.readValue(jsonText, Map.class);
            } catch (Exception e) {
                // #region agent log
                try {
                    java.io.FileWriter fw = new java.io.FileWriter("d:\\savecode\\hrms\\.cursor\\debug.log", true);
                    fw.write(String.format("{\"sessionId\":\"debug-session\",\"runId\":\"run1\",\"hypothesisId\":\"B\",\"location\":\"CVParsingService.java:343\",\"message\":\"JSON parsing failed\",\"data\":{\"error\":\"%s\",\"jsonLength\":%d,\"jsonPreview\":\"%s\"},\"timestamp\":%d}\n",
                        e.getMessage().replace("\"", "\\\""),
                        jsonText.length(),
                        jsonText.length() > 500 ? jsonText.substring(0, 500).replace("\"", "\\\"").replace("\n", "\\n") : jsonText.replace("\"", "\\\"").replace("\n", "\\n"),
                        System.currentTimeMillis()));
                    fw.close();
                } catch (Exception ex) {}
                // #endregion
                log.error("Failed to parse JSON. Text length: {}, Preview: {}", jsonText.length(), 
                         jsonText.length() > 500 ? jsonText.substring(0, 500) + "..." : jsonText);
                log.error("JSON parsing error: {}", e.getMessage());
                throw new RuntimeException("Failed to parse CV: Invalid JSON response from Gemini. " + 
                                         "Response may be truncated. Original error: " + e.getMessage(), e);
            }
            CVParseResult result = objectMapper.convertValue(jsonMap, CVParseResult.class);

            // Extract avatar từ image - Sử dụng 3 phương pháp kết hợp
            try {
                String avatarBase64 = null;
                String extractionMethod = null;
                
                // Phương pháp 1: Thử dùng Gemini detect từ CV parsing response
                String avatarLocation = (String) jsonMap.get("avatarLocation");
                log.debug("Avatar location from Gemini CV parsing: {}", avatarLocation);
                
                if (avatarLocation != null && !avatarLocation.isEmpty() && !"NOT_FOUND".equals(avatarLocation)) {
                    log.debug("Method 1: Attempting to crop avatar using Gemini CV parsing coordinates: {}", avatarLocation);
                    avatarBase64 = cropAvatarFromImage(firstImageBase64, avatarLocation);
                    if (avatarBase64 != null) {
                        extractionMethod = "Gemini CV parsing";
                        log.info("✓ Avatar extracted successfully using Gemini CV parsing coordinates: {}", avatarLocation);
                    } else {
                        log.warn("✗ Failed to crop avatar from Gemini CV parsing coordinates: {}", avatarLocation);
                    }
                } else {
                    log.debug("Method 1: No avatar location in CV parsing response (value: {})", avatarLocation);
                }
                
                // Phương pháp 2: Nếu không có, gọi Gemini riêng để detect avatar với prompt chuyên biệt
                if (avatarBase64 == null) {
                    log.debug("Method 2: Trying dedicated Gemini avatar detection");
                    String geminiCoordinates = detectAvatarWithGemini(firstImageBase64);
                    if (geminiCoordinates != null && !"NOT_FOUND".equals(geminiCoordinates)) {
                        log.debug("Gemini detected avatar at: {}", geminiCoordinates);
                        avatarBase64 = cropAvatarFromImage(firstImageBase64, geminiCoordinates);
                        if (avatarBase64 != null) {
                            extractionMethod = "Dedicated Gemini detection";
                            log.info("✓ Avatar extracted successfully using dedicated Gemini detection: {}", geminiCoordinates);
                        } else {
                            log.warn("✗ Failed to crop avatar from dedicated Gemini coordinates: {}", geminiCoordinates);
                        }
                    } else {
                        log.debug("Method 2: Dedicated Gemini detection returned: {}", geminiCoordinates);
                    }
                }
                
                // Phương pháp 3: Nếu vẫn không có, dùng auto-detect với grid scanning
                if (avatarBase64 == null) {
                    log.debug("Method 3: Attempting auto-detect avatar with grid scanning");
                    avatarBase64 = autoDetectAndExtractAvatar(firstImageBase64);
                    if (avatarBase64 != null) {
                        extractionMethod = "Auto-detect grid scanning";
                        log.info("✓ Avatar extracted successfully using auto-detect grid scanning");
                    } else {
                        log.warn("✗ Could not extract avatar from CV (all 3 methods failed)");
                    }
                }
                
                if (avatarBase64 != null) {
                    result.setAvatarImageBase64(avatarBase64);
                    result.setAvatarImageFormat("jpeg");
                    log.info("Avatar extraction SUCCESS - Method: {}", extractionMethod);
                } else {
                    log.warn("Avatar extraction FAILED - All 3 methods returned null");
                }
            } catch (Exception e) {
                log.error("Exception during avatar extraction: {}", e.getMessage(), e);
                // Không throw error, avatar là optional
            }

            // Auto-calculate yearsOfExperience from previousExperience if not provided or incorrect
            if (result.getPreviousExperience() != null && !result.getPreviousExperience().isEmpty()) {
                Integer calculatedYears = calculateYearsOfExperienceFromPreviousExperience(result.getPreviousExperience());
                if (calculatedYears != null) {
                    // Nếu Gemini không tính hoặc tính sai (nhỏ hơn thực tế), dùng giá trị tính được
                    if (result.getYearsOfExperience() == null || result.getYearsOfExperience() < calculatedYears) {
                        log.debug("Auto-calculated yearsOfExperience: {} (from previousExperience), was: {}", 
                                calculatedYears, result.getYearsOfExperience());
                        result.setYearsOfExperience(calculatedYears);
                    }
                }
            }

            log.info("Parsed CV - Name: {} {}, Email: {}, Confidence: {}, YearsOfExperience: {}",
                    result.getLastName(), result.getFirstName(), result.getEmail(), result.getConfidence(), 
                    result.getYearsOfExperience());

            return result;
        } catch (Exception e) {
            log.error("Failed to parse Gemini response: {}", e.getMessage(), e);
            log.error("Response was: {}", response);
            throw new RuntimeException("Failed to parse CV: " + e.getMessage(), e);
        }
    }

    /**
     * Crop avatar từ image base64 theo tọa độ từ Gemini
     * @param imageBase64 Base64 image (không có data:image prefix)
     * @param coordinates Format: "x,y,width,height"
     * @return Base64 avatar image với data:image prefix
     */
    public String cropAvatarFromImage(String imageBase64, String coordinates) {
        try {
            // Parse coordinates: "x,y,width,height"
            String[] parts = coordinates.split(",");
            if (parts.length != 4) {
                log.warn("Invalid avatar coordinates format: {}", coordinates);
                return null;
            }
            
            int x = Integer.parseInt(parts[0].trim());
            int y = Integer.parseInt(parts[1].trim());
            int width = Integer.parseInt(parts[2].trim());
            int height = Integer.parseInt(parts[3].trim());
            
            // Decode base64 to BufferedImage
            byte[] imageBytes = Base64.getDecoder().decode(imageBase64);
            BufferedImage originalImage = ImageIO.read(new ByteArrayInputStream(imageBytes));
            
            if (originalImage == null) {
                log.error("Failed to decode image from base64");
                return null;
            }
            
            int originalWidth = originalImage.getWidth();
            int originalHeight = originalImage.getHeight();
            
            log.debug("Original image size: {}x{}, crop coordinates: x={}, y={}, width={}, height={}", 
                     originalWidth, originalHeight, x, y, width, height);
            
            // Validate coordinates cơ bản
            if (x < 0 || y < 0 || width <= 0 || height <= 0) {
                log.warn("Invalid avatar coordinates: x={}, y={}, width={}, height={}", x, y, width, height);
                return null;
            }
            
            // Tự động điều chỉnh x, y nếu vượt quá bounds
            if (x >= originalWidth) {
                log.debug("Adjusting x from {} to {}", x, originalWidth - 1);
                x = Math.max(0, originalWidth - 1);
            }
            if (y >= originalHeight) {
                log.debug("Adjusting y from {} to {}", y, originalHeight - 1);
                y = Math.max(0, originalHeight - 1);
            }
            
            // Tính toán kích thước tối đa có thể
            int maxWidth = originalWidth - x;
            int maxHeight = originalHeight - y;
            
            // Nếu vượt quá bounds, scale down nhưng giữ aspect ratio
            if (width > maxWidth || height > maxHeight) {
                double scaleX = (double) maxWidth / width;
                double scaleY = (double) maxHeight / height;
                double scale = Math.min(scaleX, scaleY); // Dùng scale nhỏ hơn để fit cả 2 chiều
                
                int adjustedWidth = (int) (width * scale);
                int adjustedHeight = (int) (height * scale);
                
                log.info("Scaling crop size from {}x{} to {}x{} to fit image bounds (scale: {:.2f})", 
                         width, height, adjustedWidth, adjustedHeight, scale);
                
                width = adjustedWidth;
                height = adjustedHeight;
            } else {
                // Nếu không vượt quá, vẫn có thể điều chỉnh nhẹ để tối ưu
                int finalWidth = Math.min(width, maxWidth);
                int finalHeight = Math.min(height, maxHeight);
                
                if (finalWidth != width || finalHeight != height) {
                    log.debug("Adjusted crop size from {}x{} to {}x{} to fit image bounds", 
                             width, height, finalWidth, finalHeight);
                    width = finalWidth;
                    height = finalHeight;
                }
            }
            
            // Validate kích thước tối thiểu
            if (width < 50 || height < 50) {
                log.warn("Adjusted crop size too small: {}x{} (minimum: 50x50). Adjusting...", width, height);
                // Vẫn cố gắng crop với kích thước nhỏ nhất
                width = Math.max(50, width);
                height = Math.max(50, height);
                
                // Điều chỉnh lại x, y nếu cần
                if (x + width > originalWidth) {
                    x = Math.max(0, originalWidth - width);
                }
                if (y + height > originalHeight) {
                    y = Math.max(0, originalHeight - height);
                }
                
                // Nếu vẫn không fit, giảm kích thước
                if (x + width > originalWidth) {
                    width = originalWidth - x;
                }
                if (y + height > originalHeight) {
                    height = originalHeight - y;
                }
                
                if (width < 50 || height < 50) {
                    log.error("Cannot adjust crop size to fit image bounds. Final size: {}x{}", width, height);
                    return null;
                }
            }
            
            // Multi-crop: Thử nhiều expansion rates và chọn tốt nhất
            // Expansion rate động: avatar nhỏ tăng nhiều hơn, avatar lớn tăng ít hơn
            double baseExpansion = width < 120 ? 1.35 : (width < 180 ? 1.25 : 1.20);
            double[] expansionRates = {
                baseExpansion,           // Expansion chính (20-35% tùy kích thước)
                baseExpansion + 0.10,    // +10% nữa
                baseExpansion + 0.20,     // +20% nữa
                1.50                     // Tối đa 50%
            };
            
            BufferedImage bestCrop = null;
            double bestScore = 0;
            int bestX = 0, bestY = 0, bestW = 0, bestH = 0;
            double bestRate = 0;
            
            for (double scaleFactor : expansionRates) {
                int expandedWidth = (int)(width * scaleFactor);
                int expandedHeight = (int)(height * scaleFactor);
                
                // Tính toán tọa độ mới để giữ avatar ở giữa
                int widthIncrease = expandedWidth - width;
                int heightIncrease = expandedHeight - height;
                
                int newX = Math.max(0, x - widthIncrease / 2);
                int newY = Math.max(0, y - heightIncrease / 2);
                
                // Đảm bảo không vượt quá bounds
                if (newX + expandedWidth > originalWidth) {
                    newX = Math.max(0, originalWidth - expandedWidth);
                }
                if (newY + expandedHeight > originalHeight) {
                    newY = Math.max(0, originalHeight - expandedHeight);
                }
                
                // Đảm bảo kích thước cuối cùng không vượt quá bounds
                int cropWidth = Math.min(expandedWidth, originalWidth - newX);
                int cropHeight = Math.min(expandedHeight, originalHeight - newY);
                
                // Validate kích thước hợp lý
                if (cropWidth < 80 || cropHeight < 80 || cropWidth > 500 || cropHeight > 500) {
                    continue; // Skip nếu kích thước không hợp lý
                }
                
                try {
                    BufferedImage croppedImage = originalImage.getSubimage(newX, newY, cropWidth, cropHeight);
                    
                    // Validate và tính score
                    double score = calculateCropScore(croppedImage, newX, newY, originalWidth, originalHeight);
                    
                    if (score > bestScore) {
                        bestScore = score;
                        bestCrop = croppedImage;
                        bestX = newX;
                        bestY = newY;
                        bestW = cropWidth;
                        bestH = cropHeight;
                        bestRate = scaleFactor;
                    }
                } catch (Exception e) {
                    log.debug("Failed to crop with expansion {}: {}", scaleFactor, e.getMessage());
                    continue;
                }
            }
            
            // Nếu không tìm được crop tốt, thử với kích thước đã điều chỉnh (fallback)
            if (bestCrop == null) {
                log.debug("No good crop found with expansion, trying adjusted size");
                int adjustedCropWidth = Math.min(width, originalWidth - x);
                int adjustedCropHeight = Math.min(height, originalHeight - y);
                
                // Fallback: Crop trực tiếp với kích thước đã điều chỉnh (không cần score check)
                if (adjustedCropWidth >= 50 && adjustedCropHeight >= 50) {
                    try {
                        bestCrop = originalImage.getSubimage(x, y, adjustedCropWidth, adjustedCropHeight);
                        bestX = x;
                        bestY = y;
                        bestW = adjustedCropWidth;
                        bestH = adjustedCropHeight;
                        bestRate = 1.0;
                        bestScore = 0.5; // Default score cho fallback
                        log.info("Using fallback crop with adjusted size: {}x{} at ({}, {})", 
                                adjustedCropWidth, adjustedCropHeight, x, y);
                    } catch (Exception e) {
                        log.error("Failed to crop with adjusted size: {}", e.getMessage(), e);
                        // Vẫn cố gắng crop với kích thước tối thiểu
                        if (adjustedCropWidth >= 50 && adjustedCropHeight >= 50) {
                            try {
                                // Thử crop lại với bounds chính xác
                                int safeWidth = Math.min(adjustedCropWidth, originalWidth - x);
                                int safeHeight = Math.min(adjustedCropHeight, originalHeight - y);
                                if (safeWidth > 0 && safeHeight > 0) {
                                    bestCrop = originalImage.getSubimage(x, y, safeWidth, safeHeight);
                                    bestX = x;
                                    bestY = y;
                                    bestW = safeWidth;
                                    bestH = safeHeight;
                                    bestRate = 1.0;
                                    bestScore = 0.5;
                                    log.info("Successfully cropped with safe bounds: {}x{}", safeWidth, safeHeight);
                                }
                            } catch (Exception e2) {
                                log.error("Failed to crop even with safe bounds: {}", e2.getMessage());
                            }
                        }
                    }
                } else {
                    log.warn("Adjusted size too small: {}x{} (minimum: 50x50)", adjustedCropWidth, adjustedCropHeight);
                }
            }
            
            // Final fallback: Nếu vẫn null, cố gắng crop với bất kỳ kích thước hợp lệ nào
            if (bestCrop == null) {
                log.warn("All crop attempts failed, trying final fallback with any valid size");
                int finalWidth = Math.min(Math.max(50, width), originalWidth - x);
                int finalHeight = Math.min(Math.max(50, height), originalHeight - y);
                
                if (finalWidth > 0 && finalHeight > 0 && x + finalWidth <= originalWidth && y + finalHeight <= originalHeight) {
                    try {
                        bestCrop = originalImage.getSubimage(x, y, finalWidth, finalHeight);
                        bestX = x;
                        bestY = y;
                        bestW = finalWidth;
                        bestH = finalHeight;
                        bestRate = 1.0;
                        bestScore = 0.3;
                        log.info("Final fallback crop successful: {}x{} at ({}, {})", finalWidth, finalHeight, x, y);
                    } catch (Exception e) {
                        log.error("Final fallback crop failed: {}", e.getMessage(), e);
                        return null;
                    }
                } else {
                    log.error("Cannot create valid crop: x={}, y={}, width={}, height={}, image={}x{}", 
                             x, y, finalWidth, finalHeight, originalWidth, originalHeight);
                    return null;
                }
            }
            
            // Post-processing: Center face nếu có thể
            Rectangle faceRegion = detectFaceRegion(bestCrop);
            if (faceRegion != null) {
                bestCrop = centerFaceInCrop(bestCrop, faceRegion);
                log.debug("Face detected and centered in crop");
            }
            
            // Resize to standard avatar size (200x200) if needed
            if (bestW != 200 || bestH != 200) {
                bestCrop = resizeImage(bestCrop, 200, 200);
            }
            
            // Convert back to base64
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(bestCrop, "jpeg", baos);
            byte[] croppedBytes = baos.toByteArray();
            String croppedBase64 = Base64.getEncoder().encodeToString(croppedBytes);
            
            log.info("Successfully cropped avatar with multi-crop: ({}, {}) size {}x{} (original: {}x{}, best expansion: {}%, score: {})", 
                    bestX, bestY, bestW, bestH, width, height, 
                    String.format("%.2f", (bestRate - 1.0) * 100), 
                    String.format("%.2f", bestScore));
            return "data:image/jpeg;base64," + croppedBase64;
            
        } catch (Exception e) {
            log.error("Failed to crop avatar from image: {}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * Gọi Gemini riêng để detect avatar với prompt chuyên biệt
     */
    private String detectAvatarWithGemini(String imageBase64) {
        try {
            String avatarPrompt = """
                Tìm ảnh đại diện (avatar/photo/chân dung) của người trong CV này.
                
                QUAN TRỌNG NHẤT - TỌA ĐỘ PHẢI BAO GỒM TOÀN BỘ KHUÔN MẶT:
                - Phải thấy RÕ từ đỉnh đầu (hoặc tóc) đến cằm
                - Phải bao gồm: tóc/đỉnh đầu, trán, mắt, mũi, miệng, cằm
                - KHÔNG được chỉ crop một phần (ví dụ: chỉ từ mắt xuống, chỉ vai/cổ)
                - Nếu avatar có border tròn/vuông, bao gồm cả border trong tọa độ
                
                QUY TẮC TÌM KIẾM:
                1. Tìm ảnh chân dung HOÀN CHỈNH của một người (headshot), thường là:
                   - Hình tròn hoặc vuông với góc bo tròn
                   - Có khuôn mặt đầy đủ từ đỉnh đầu đến cằm
                   - Kích thước: 80-300px (thường 100-200px)
                   - Tỷ lệ gần hình vuông (0.7-1.4)
                
                2. VỊ TRÍ THƯỜNG GẶP (tìm theo thứ tự):
                   - Góc trên bên trái (80% CV)
                   - Góc trên bên phải (15% CV)
                   - Giữa header, bên cạnh tên (5% CV)
                   - Chỉ tìm trong 30% đầu của CV (y từ 0 đến 30% chiều cao)
                
                3. LOẠI TRỪ (KHÔNG phải avatar):
                   - Logo công ty, icon, hình minh họa
                   - Ảnh nhóm, ảnh toàn thân
                   - Chỉ một phần nhỏ (một góc, một màu, chỉ tóc, chỉ áo, chỉ vai/cổ)
                   - Background color thuần, border đơn giản
                   - Ảnh quá nhỏ (<80px) hoặc quá lớn (>400px)
                
                4. TRẢ VỀ:
                   - Format: "x,y,width,height" (tọa độ pixel, bắt đầu từ 0)
                   - x, y: góc trên bên trái của TOÀN BỘ ảnh chân dung (bao gồm cả border nếu có)
                   - width, height: kích thước TOÀN BỘ ảnh (từ đỉnh đầu đến cằm, bao gồm border)
                   - Ví dụ: "120,50,180,180" = avatar ở x=120, y=50, kích thước 180x180px
                   - Nếu không tìm thấy: "NOT_FOUND"
                
                5. YÊU CẦU:
                   - Tọa độ phải bao gồm TOÀN BỘ khuôn mặt từ đỉnh đầu đến cằm
                   - Phải thấy rõ: tóc/đỉnh đầu, trán, mắt, mũi, miệng, cằm
                   - Tọa độ phải chính xác, không được crop chỉ một phần
                   - Nếu không chắc chắn, trả về "NOT_FOUND"
                
                Chỉ trả về tọa độ ("x,y,width,height") hoặc "NOT_FOUND", không có text khác.
                """;
            
            String response = callGeminiVisionAPI(avatarPrompt, Arrays.asList(imageBase64), true);
            
            // Parse response để lấy tọa độ
            Map<String, Object> responseMap = objectMapper.readValue(response, Map.class);
            List<Map<String, Object>> candidates = (List<Map<String, Object>>) responseMap.get("candidates");
            
            if (candidates != null && !candidates.isEmpty()) {
                Map<String, Object> candidate = candidates.get(0);
                Map<String, Object> content = (Map<String, Object>) candidate.get("content");
                List<Map<String, Object>> parts = (List<Map<String, Object>>) content.get("parts");
                String text = (String) parts.get(0).get("text");
                
                String coordinates = text.trim();
                // Remove markdown if any
                if (coordinates.startsWith("```")) {
                    coordinates = coordinates.replaceAll("```", "").trim();
                }
                // Remove any leading/trailing quotes
                coordinates = coordinates.replaceAll("^[\"']|[\"']$", "");
                
                if (!"NOT_FOUND".equals(coordinates) && coordinates.matches("\\d+,\\d+,\\d+,\\d+")) {
                    log.info("Gemini detected avatar at: {}", coordinates);
                    return coordinates;
                } else {
                    log.debug("Gemini did not find avatar or returned invalid format: {}", coordinates);
                }
            }
            
            return null;
        } catch (Exception e) {
            log.warn("Failed to detect avatar with Gemini: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Tự động detect và extract avatar từ vùng thường có avatar trong CV
     * Sử dụng grid scanning để tìm avatar ở nhiều vị trí khác nhau
     */
    private String autoDetectAndExtractAvatar(String imageBase64) {
        try {
            // Decode base64 to BufferedImage
            byte[] imageBytes = Base64.getDecoder().decode(imageBase64);
            BufferedImage originalImage = ImageIO.read(new ByteArrayInputStream(imageBytes));
            
            int imageWidth = originalImage.getWidth();
            int imageHeight = originalImage.getHeight();
            
            // Chỉ scan 30% đầu của CV (nơi thường có avatar)
            int scanHeight = (int) (imageHeight * 0.3);
            
            // Thử nhiều kích thước avatar khác nhau
            int[] avatarSizes = {
                Math.min(250, Math.min(imageWidth, imageHeight) / 3),
                Math.min(200, Math.min(imageWidth, imageHeight) / 4),
                Math.min(150, Math.min(imageWidth, imageHeight) / 5),
                Math.min(100, Math.min(imageWidth, imageHeight) / 6)
            };
            
            // Ưu tiên thử các vị trí thường có avatar trước (góc trên)
            // Thử nhiều vị trí và kích thước khác nhau để tìm avatar chính xác
            int[][] priorityPositions = {
                // Góc trên bên trái (nhiều vị trí khác nhau)
                {(int) (imageWidth * 0.01), (int) (imageHeight * 0.01)},
                {(int) (imageWidth * 0.02), (int) (imageHeight * 0.02)},
                {(int) (imageWidth * 0.03), (int) (imageHeight * 0.03)},
                {(int) (imageWidth * 0.05), (int) (imageHeight * 0.05)},
                {(int) (imageWidth * 0.08), (int) (imageHeight * 0.08)},
                // Góc trên bên phải
                {(int) (imageWidth * 0.98), (int) (imageHeight * 0.02)},
                {(int) (imageWidth * 0.95), (int) (imageHeight * 0.05)},
                // Giữa trên (có thể avatar ở giữa header)
                {(int) (imageWidth * 0.3), (int) (imageHeight * 0.02)},
                {(int) (imageWidth * 0.4), (int) (imageHeight * 0.02)},
                {(int) (imageWidth * 0.5), (int) (imageHeight * 0.02)}
            };
            
            // Thử các vị trí ưu tiên trước
            for (int avatarSize : avatarSizes) {
                for (int[] pos : priorityPositions) {
                    int x = pos[0];
                    int y = pos[1];
                    
                    // Điều chỉnh x nếu ở bên phải
                    if (x > imageWidth / 2) {
                        x = x - avatarSize;
                    }
                    
                    // Đảm bảo không vượt quá bounds
                    if (x < 0) x = 0;
                    if (y < 0) y = 0;
                    if (x + avatarSize > imageWidth) {
                        x = Math.max(0, imageWidth - avatarSize);
                    }
                    if (y + avatarSize > scanHeight) {
                        y = Math.max(0, scanHeight - avatarSize);
                    }
                    if (y + avatarSize > imageHeight) {
                        y = Math.max(0, imageHeight - avatarSize);
                    }
                    
                    // Crop image
                    int cropWidth = Math.min(avatarSize, imageWidth - x);
                    int cropHeight = Math.min(avatarSize, imageHeight - y);
                    
                    if (cropWidth <= 0 || cropHeight <= 0 || cropWidth < 80 || cropHeight < 80) {
                        continue; // Skip nếu kích thước quá nhỏ
                    }
                    
                    try {
                        BufferedImage croppedImage = originalImage.getSubimage(x, y, cropWidth, cropHeight);
                        
                        // Kiểm tra xem có phải là chân dung không
                        if (isLikelyPortrait(croppedImage, x, y, imageWidth, imageHeight)) {
                            croppedImage = resizeImage(croppedImage, 200, 200);
                            
                            ByteArrayOutputStream baos = new ByteArrayOutputStream();
                            ImageIO.write(croppedImage, "jpeg", baos);
                            byte[] croppedBytes = baos.toByteArray();
                            String croppedBase64 = Base64.getEncoder().encodeToString(croppedBytes);
                            
                            log.info("Auto-detected avatar at position ({}, {}) with size {}", x, y, avatarSize);
                            return "data:image/jpeg;base64," + croppedBase64;
                        }
                    } catch (Exception e) {
                        log.debug("Failed to crop at position ({}, {}): {}", x, y, e.getMessage());
                        continue;
                    }
                }
            }
            
            // Nếu không tìm thấy ở vị trí ưu tiên, thử grid scanning
            log.debug("Trying grid scanning for avatar detection");
            int gridX = 8;
            int gridY = 6;
            int stepX = imageWidth / gridX;
            int stepY = scanHeight / gridY;
            
            for (int avatarSize : avatarSizes) {
                for (int i = 0; i < gridX; i++) {
                    for (int j = 0; j < gridY; j++) {
                        int x = i * stepX;
                        int y = j * stepY;
                        
                        // Đảm bảo không vượt quá bounds
                        if (x + avatarSize > imageWidth || y + avatarSize > scanHeight) {
                            continue;
                        }
                        
                        try {
                            BufferedImage croppedImage = originalImage.getSubimage(x, y, avatarSize, avatarSize);
                            
                            // Kiểm tra xem có phải là chân dung không
                            if (isLikelyPortrait(croppedImage, x, y, imageWidth, imageHeight)) {
                                croppedImage = resizeImage(croppedImage, 200, 200);
                                
                                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                                ImageIO.write(croppedImage, "jpeg", baos);
                                byte[] croppedBytes = baos.toByteArray();
                                String croppedBase64 = Base64.getEncoder().encodeToString(croppedBytes);
                                
                                log.info("Auto-detected avatar at grid position ({}, {}) with size {}", x, y, avatarSize);
                                return "data:image/jpeg;base64," + croppedBase64;
                            }
                        } catch (Exception e) {
                            continue;
                        }
                    }
                }
            }
            
            // Nếu không tìm thấy ở bất kỳ vị trí nào, return null
            log.warn("Could not auto-detect avatar from any position");
            return null;
            
        } catch (Exception e) {
            log.warn("Failed to auto-detect avatar: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Validate cropped avatar để đảm bảo crop đúng và đầy đủ
     */
    private boolean validateCroppedAvatar(BufferedImage croppedImage, int x, int y, int imageWidth, int imageHeight) {
        // 1. Kiểm tra kích thước hợp lý (80-500px)
        int width = croppedImage.getWidth();
        int height = croppedImage.getHeight();
        if (width < 80 || height < 80 || width > 500 || height > 500) {
            log.debug("Invalid avatar size: {}x{}", width, height);
            return false;
        }
        
        // 2. Kiểm tra tỷ lệ: avatar thường gần hình vuông (tỷ lệ 0.6-1.6 để linh hoạt hơn)
        double aspectRatio = (double) width / height;
        if (aspectRatio < 0.6 || aspectRatio > 1.6) {
            log.debug("Invalid avatar aspect ratio: {} (expected 0.6-1.6)", aspectRatio);
            return false;
        }
        
        // 3. Kiểm tra vị trí: avatar thường ở trên cùng (35% đầu của CV để linh hoạt hơn)
        boolean isNearTop = y < imageHeight * 0.35;
        if (!isNearTop) {
            log.debug("Avatar not in top section: y={}, imageHeight={}, threshold={}", 
                     y, imageHeight, (int)(imageHeight * 0.35));
            return false;
        }
        
        // 4. Kiểm tra độ tương phản (avatar thường có độ tương phản cao) - giảm threshold
        double contrast = calculateContrast(croppedImage);
        if (contrast < 20) {
            log.debug("Avatar contrast too low: {} (expected >= 20)", contrast);
            return false;
        }
        
        // 5. Kiểm tra độ đầy đủ của ảnh (không phải chỉ một góc nhỏ) - giảm threshold
        double contentRatio = calculateContentRatio(croppedImage);
        if (contentRatio < 0.25) {
            log.debug("Avatar content ratio too low: {} (expected >= 0.25, might be partial crop)", contentRatio);
            return false;
        }
        
        // 6. Kiểm tra phân bố màu sắc (avatar chân dung thường có phân bố màu đa dạng) - giảm threshold
        double colorVariance = calculateColorVariance(croppedImage);
        if (colorVariance < 800) {
            log.debug("Avatar color variance too low: {} (expected >= 800, might be too uniform/background)", colorVariance);
            return false;
        }
        
        // 7. MỚI: Kiểm tra vùng trung tâm có nhiều chi tiết không (nơi có mắt, mũi, miệng)
        double centerDetail = calculateCenterDetailDensity(croppedImage);
        if (centerDetail < 0.15) { // Vùng trung tâm phải có ít nhất 15% chi tiết
            log.debug("Avatar center detail too low: {} (expected >= 0.15, might be missing face features)", centerDetail);
            return false;
        }
        
        return true;
    }

    /**
     * Kiểm tra xem vùng crop có phải là chân dung không (dùng cho auto-detect)
     */
    private boolean isLikelyPortrait(BufferedImage image, int x, int y, int imageWidth, int imageHeight) {
        // Sử dụng validateCroppedAvatar nhưng với điều kiện linh hoạt hơn cho auto-detect
        int width = image.getWidth();
        int height = image.getHeight();
        
        // Kiểm tra kích thước hợp lý
        if (width < 80 || height < 80 || width > 300 || height > 300) {
            return false;
        }
        
        // Kiểm tra tỷ lệ
        double aspectRatio = (double) width / height;
        if (aspectRatio < 0.6 || aspectRatio > 1.6) {
            return false;
        }
        
        // Kiểm tra vị trí
        boolean isNearTop = y < imageHeight * 0.3;
        if (!isNearTop) {
            return false;
        }
        
        // Kiểm tra độ tương phản (giảm threshold cho auto-detect)
        double contrast = calculateContrast(image);
        if (contrast < 15) {
            return false;
        }
        
        // Kiểm tra content ratio (giảm threshold cho auto-detect)
        double contentRatio = calculateContentRatio(image);
        if (contentRatio < 0.2) {
            return false;
        }
        
        // Kiểm tra color variance (giảm threshold cho auto-detect)
        double colorVariance = calculateColorVariance(image);
        if (colorVariance < 600) {
            return false;
        }
        
        return true;
    }

    /**
     * Tính tỷ lệ phần có nội dung (không phải background trống)
     */
    private double calculateContentRatio(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        int nonEmptyPixels = 0;
        int totalPixels = width * height;
        
        // Sample pixels để tính nhanh
        int step = Math.max(1, Math.min(width, height) / 20);
        
        // Tính màu trung bình của ảnh
        long sumR = 0, sumG = 0, sumB = 0;
        int sampleCount = 0;
        
        for (int y = 0; y < height; y += step) {
            for (int x = 0; x < width; x += step) {
                int rgb = image.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                sumR += r;
                sumG += g;
                sumB += b;
                sampleCount++;
            }
        }
        
        if (sampleCount == 0) return 0;
        
        int avgR = (int) (sumR / sampleCount);
        int avgG = (int) (sumG / sampleCount);
        int avgB = (int) (sumB / sampleCount);
        
        // Đếm pixels khác biệt với màu trung bình (có nội dung)
        int threshold = 30; // Ngưỡng khác biệt
        for (int y = 0; y < height; y += step) {
            for (int x = 0; x < width; x += step) {
                int rgb = image.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                
                int diff = Math.abs(r - avgR) + Math.abs(g - avgG) + Math.abs(b - avgB);
                if (diff > threshold) {
                    nonEmptyPixels++;
                }
            }
        }
        
        return (double) nonEmptyPixels / (totalPixels / (step * step));
    }

    /**
     * Tính độ phân tán màu sắc (variance)
     */
    private double calculateColorVariance(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        
        // Sample pixels
        int step = Math.max(1, Math.min(width, height) / 15);
        List<Integer> rValues = new ArrayList<>();
        List<Integer> gValues = new ArrayList<>();
        List<Integer> bValues = new ArrayList<>();
        
        for (int y = 0; y < height; y += step) {
            for (int x = 0; x < width; x += step) {
                int rgb = image.getRGB(x, y);
                rValues.add((rgb >> 16) & 0xFF);
                gValues.add((rgb >> 8) & 0xFF);
                bValues.add(rgb & 0xFF);
            }
        }
        
        if (rValues.isEmpty()) return 0;
        
        // Tính variance cho từng channel
        double rVar = calculateVariance(rValues);
        double gVar = calculateVariance(gValues);
        double bVar = calculateVariance(bValues);
        
        return (rVar + gVar + bVar) / 3.0;
    }

    /**
     * Tính variance của một list số
     */
    private double calculateVariance(List<Integer> values) {
        if (values.isEmpty()) return 0;
        
        double mean = values.stream().mapToInt(Integer::intValue).average().orElse(0);
        double variance = values.stream()
                .mapToDouble(v -> Math.pow(v - mean, 2))
                .average()
                .orElse(0);
        
        return variance;
    }

    /**
     * Log chi tiết validation để debug
     */
    private void logValidationDetails(BufferedImage image, int x, int y, int imageWidth, int imageHeight) {
        int width = image.getWidth();
        int height = image.getHeight();
        double aspectRatio = (double) width / height;
        double contrast = calculateContrast(image);
        double contentRatio = calculateContentRatio(image);
        double colorVariance = calculateColorVariance(image);
        boolean isNearTop = y < imageHeight * 0.35;
        
        log.debug("Validation details - Size: {}x{}, AspectRatio: {:.2f}, Position: ({},{}), " +
                 "IsNearTop: {}, Contrast: {:.2f}, ContentRatio: {:.2f}, ColorVariance: {:.2f}",
                 width, height, String.format("%.2f", aspectRatio), x, y, isNearTop, 
                 String.format("%.2f", contrast), String.format("%.2f", contentRatio), 
                 String.format("%.2f", colorVariance));
    }

    /**
     * Tính độ tương phản của ảnh (đơn giản)
     */
    private double calculateContrast(BufferedImage image) {
        long sum = 0;
        long sumSq = 0;
        int pixelCount = 0;
        
        // Sample một số pixel để tính nhanh
        int step = Math.max(1, Math.min(image.getWidth(), image.getHeight()) / 20);
        
        for (int y = 0; y < image.getHeight(); y += step) {
            for (int x = 0; x < image.getWidth(); x += step) {
                int rgb = image.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                int gray = (r + g + b) / 3;
                
                sum += gray;
                sumSq += gray * gray;
                pixelCount++;
            }
        }
        
        if (pixelCount == 0) return 0;
        
        double mean = (double) sum / pixelCount;
        double variance = ((double) sumSq / pixelCount) - (mean * mean);
        double stdDev = Math.sqrt(variance);
        
        return stdDev; // Standard deviation là một chỉ số tương phản
    }

    /**
     * Resize image to target dimensions
     */
    private BufferedImage resizeImage(BufferedImage originalImage, int targetWidth, int targetHeight) {
        BufferedImage resizedImage = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = resizedImage.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(originalImage, 0, 0, targetWidth, targetHeight, null);
        g.dispose();
        return resizedImage;
    }

    /**
     * Sửa JSON bị cắt hoặc không hợp lệ
     */
    private String repairIncompleteJSON(String jsonText) {
        if (jsonText == null || jsonText.trim().isEmpty()) {
            return "{}";
        }
        
        // #region agent log
        try {
            java.io.FileWriter fw = new java.io.FileWriter("d:\\savecode\\hrms\\.cursor\\debug.log", true);
            fw.write(String.format("{\"sessionId\":\"debug-session\",\"runId\":\"run1\",\"hypothesisId\":\"C\",\"location\":\"CVParsingService.java:1050\",\"message\":\"Starting JSON repair\",\"data\":{\"originalLength\":%d},\"timestamp\":%d}\n",
                jsonText.length(), System.currentTimeMillis()));
            fw.close();
        } catch (Exception e) {}
        // #endregion
        
        // Nếu JSON không bắt đầu bằng {, thử tìm
        if (!jsonText.trim().startsWith("{")) {
            int startIdx = jsonText.indexOf("{");
            if (startIdx >= 0) {
                jsonText = jsonText.substring(startIdx);
            } else {
                return "{}";
            }
        }
        
        // Đếm số dấu ngoặc để kiểm tra JSON có đầy đủ không
        int openBraces = 0;
        int openBrackets = 0;
        boolean inString = false;
        char lastChar = 0;
        int lastQuotePos = -1;
        
        for (int i = 0; i < jsonText.length(); i++) {
            char c = jsonText.charAt(i);
            
            if (c == '"' && lastChar != '\\') {
                inString = !inString;
                if (inString) {
                    lastQuotePos = i;
                }
            } else if (!inString) {
                if (c == '{') openBraces++;
                else if (c == '}') openBraces--;
                else if (c == '[') openBrackets++;
                else if (c == ']') openBrackets--;
            }
            
            lastChar = c;
        }
        
        // #region agent log
        try {
            java.io.FileWriter fw = new java.io.FileWriter("d:\\savecode\\hrms\\.cursor\\debug.log", true);
            fw.write(String.format("{\"sessionId\":\"debug-session\",\"runId\":\"run1\",\"hypothesisId\":\"C\",\"location\":\"CVParsingService.java:1085\",\"message\":\"JSON structure check\",\"data\":{\"openBraces\":%d,\"openBrackets\":%d,\"inString\":%s,\"lastQuotePos\":%d},\"timestamp\":%d}\n",
                openBraces, openBrackets, inString, lastQuotePos, System.currentTimeMillis()));
            fw.close();
        } catch (Exception e) {}
        // #endregion
        
        // Nếu JSON bị cắt (thiếu closing braces hoặc string chưa đóng)
        if (openBraces > 0 || openBrackets > 0 || inString) {
            log.warn("JSON appears to be incomplete. Missing {} braces, {} brackets, inString: {}", 
                     openBraces, openBrackets, inString);
            
            // Thử tìm vị trí cắt và đóng các string đang mở
            StringBuilder repaired = new StringBuilder(jsonText);
            
            // Đóng string đang mở (nếu có)
            if (inString && lastQuotePos >= 0) {
                // Nếu string bị cắt ở giữa, đóng nó
                repaired.append('"');
            }
            
            // Đóng các brackets
            for (int i = 0; i < openBrackets; i++) {
                repaired.append(']');
            }
            
            // Đóng các braces
            for (int i = 0; i < openBraces; i++) {
                repaired.append('}');
            }
            
            // #region agent log
            try {
                java.io.FileWriter fw = new java.io.FileWriter("d:\\savecode\\hrms\\.cursor\\debug.log", true);
                fw.write(String.format("{\"sessionId\":\"debug-session\",\"runId\":\"run1\",\"hypothesisId\":\"C\",\"location\":\"CVParsingService.java:1120\",\"message\":\"JSON repaired\",\"data\":{\"repairedLength\":%d,\"addedChars\":%d},\"timestamp\":%d}\n",
                    repaired.length(), repaired.length() - jsonText.length(), System.currentTimeMillis()));
                fw.close();
            } catch (Exception e) {}
            // #endregion
            
            log.info("Attempted to repair incomplete JSON. Original length: {}, Repaired length: {}", 
                    jsonText.length(), repaired.length());
            return repaired.toString();
        }
        
        return jsonText;
    }

    /**
     * Tính số năm kinh nghiệm từ previousExperience bằng cách tìm năm đầu tiên đi làm
     * @param previousExperience Danh sách kinh nghiệm làm việc
     * @return Số năm kinh nghiệm tính từ năm đầu tiên đến hiện tại, hoặc null nếu không parse được
     */
    private Integer calculateYearsOfExperienceFromPreviousExperience(
            List<com.godteam.services.employeeservice.dto.response.CVParseResult.ExperienceItem> previousExperience) {
        if (previousExperience == null || previousExperience.isEmpty()) {
            return null;
        }

        int currentYear = java.time.LocalDate.now().getYear();
        int earliestYear = Integer.MAX_VALUE;

        for (com.godteam.services.employeeservice.dto.response.CVParseResult.ExperienceItem exp : previousExperience) {
            if (exp.getDuration() == null || exp.getDuration().isEmpty()) {
                continue;
            }

            String duration = exp.getDuration().trim();
            
            // Parse các format phổ biến:
            // "2011-2015", "2011 - 2015", "2011 đến 2015", "2011-2015 (4 years)"
            // "2015 đến nay", "2015 - Present", "2015 - Hiện tại"
            // "2 years", "3 years 6 months"
            
            // Tìm pattern năm (4 chữ số)
            java.util.regex.Pattern yearPattern = java.util.regex.Pattern.compile("\\b(19|20)\\d{2}\\b");
            java.util.regex.Matcher matcher = yearPattern.matcher(duration);
            
            int startYear = -1;
            int endYear = -1;
            
            while (matcher.find()) {
                int year = Integer.parseInt(matcher.group());
                if (startYear == -1) {
                    startYear = year;
                } else {
                    endYear = year;
                }
            }
            
            // Nếu có "nay", "Present", "Hiện tại" -> endYear = currentYear
            if (duration.toLowerCase().contains("nay") || 
                duration.toLowerCase().contains("present") || 
                duration.toLowerCase().contains("hiện tại") ||
                duration.toLowerCase().contains("current")) {
                endYear = currentYear;
            }
            
            // Nếu chỉ có startYear, giả sử đang làm việc đến hiện tại
            if (startYear > 0 && endYear == -1) {
                endYear = currentYear;
            }
            
            // Cập nhật earliestYear
            if (startYear > 0 && startYear < earliestYear) {
                earliestYear = startYear;
            }
        }

        if (earliestYear != Integer.MAX_VALUE && earliestYear <= currentYear) {
            return currentYear - earliestYear;
        }

        return null;
    }

    /**
     * Tính score cho crop để chọn crop tốt nhất
     * Score cao hơn = crop tốt hơn
     */
    private double calculateCropScore(BufferedImage croppedImage, int x, int y, int imageWidth, int imageHeight) {
        double score = 0.0;
        
        // 1. Validation cơ bản (40% weight)
        if (!validateCroppedAvatar(croppedImage, x, y, imageWidth, imageHeight)) {
            return 0.0; // Nếu validation fail, score = 0
        }
        score += 0.4;
        
        // 2. Kiểm tra vùng trung tâm có nhiều chi tiết không (30% weight)
        // Vùng trung tâm thường có mắt, mũi, miệng
        double centerDetail = calculateCenterDetailDensity(croppedImage);
        score += 0.3 * Math.min(1.0, centerDetail / 0.5); // Normalize về 0-1
        
        // 3. Kiểm tra độ tương phản (15% weight)
        double contrast = calculateContrast(croppedImage);
        score += 0.15 * Math.min(1.0, contrast / 50.0); // Normalize về 0-1
        
        // 4. Kiểm tra phân bố màu sắc (15% weight)
        double colorVariance = calculateColorVariance(croppedImage);
        score += 0.15 * Math.min(1.0, colorVariance / 2000.0); // Normalize về 0-1
        
        return score;
    }

    /**
     * Tính mật độ chi tiết ở vùng trung tâm (nơi có mắt, mũi, miệng)
     */
    private double calculateCenterDetailDensity(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        
        // Vùng trung tâm: 40% giữa của ảnh
        int centerX = width / 2;
        int centerY = height / 2;
        int regionWidth = (int)(width * 0.4);
        int regionHeight = (int)(height * 0.4);
        
        int startX = Math.max(0, centerX - regionWidth / 2);
        int startY = Math.max(0, centerY - regionHeight / 2);
        int endX = Math.min(width, centerX + regionWidth / 2);
        int endY = Math.min(height, centerY + regionHeight / 2);
        
        // Tính gradient (chi tiết) trong vùng trung tâm
        long totalGradient = 0;
        int pixelCount = 0;
        
        int step = Math.max(1, Math.min(regionWidth, regionHeight) / 20);
        
        for (int y = startY; y < endY; y += step) {
            for (int x = startX; x < endX; x += step) {
                if (x + 1 < width && y + 1 < height) {
                    int rgb1 = image.getRGB(x, y);
                    int rgb2 = image.getRGB(x + 1, y);
                    int rgb3 = image.getRGB(x, y + 1);
                    
                    int r1 = (rgb1 >> 16) & 0xFF;
                    int g1 = (rgb1 >> 8) & 0xFF;
                    int b1 = rgb1 & 0xFF;
                    
                    int r2 = (rgb2 >> 16) & 0xFF;
                    int g2 = (rgb2 >> 8) & 0xFF;
                    int b2 = rgb2 & 0xFF;
                    
                    int r3 = (rgb3 >> 16) & 0xFF;
                    int g3 = (rgb3 >> 8) & 0xFF;
                    int b3 = rgb3 & 0xFF;
                    
                    // Tính gradient (sự thay đổi màu sắc)
                    int gradientX = Math.abs(r1 - r2) + Math.abs(g1 - g2) + Math.abs(b1 - b2);
                    int gradientY = Math.abs(r1 - r3) + Math.abs(g1 - g3) + Math.abs(b1 - b3);
                    
                    totalGradient += (gradientX + gradientY) / 2;
                    pixelCount++;
                }
            }
        }
        
        if (pixelCount == 0) return 0.0;
        
        // Normalize: gradient trung bình / 255 (max possible)
        return (double) totalGradient / pixelCount / 255.0;
    }

    /**
     * Detect face region trong cropped image (đơn giản, dựa trên image analysis)
     * Trả về Rectangle của vùng có khả năng là khuôn mặt, hoặc null nếu không tìm thấy
     */
    private Rectangle detectFaceRegion(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        
        // Vùng trung tâm (nơi thường có khuôn mặt)
        int centerX = width / 2;
        int centerY = height / 2;
        
        // Khuôn mặt thường chiếm 60-80% chiều rộng và 70-90% chiều cao
        int faceWidth = (int)(width * 0.7);
        int faceHeight = (int)(height * 0.8);
        
        int faceX = Math.max(0, centerX - faceWidth / 2);
        int faceY = Math.max(0, centerY - faceHeight / 2);
        
        // Đảm bảo không vượt quá bounds
        if (faceX + faceWidth > width) {
            faceX = width - faceWidth;
        }
        if (faceY + faceHeight > height) {
            faceY = height - faceHeight;
        }
        
        // Kiểm tra vùng này có nhiều chi tiết không (có thể là khuôn mặt)
        try {
            BufferedImage faceRegion = image.getSubimage(faceX, faceY, faceWidth, faceHeight);
            double detail = calculateCenterDetailDensity(faceRegion);
            
            if (detail > 0.15) { // Threshold tối thiểu
                return new Rectangle(faceX, faceY, faceWidth, faceHeight);
            }
        } catch (Exception e) {
            log.debug("Failed to detect face region: {}", e.getMessage());
        }
        
        return null;
    }

    /**
     * Center face trong crop để khuôn mặt ở giữa
     */
    private BufferedImage centerFaceInCrop(BufferedImage crop, Rectangle faceRegion) {
        int cropWidth = crop.getWidth();
        int cropHeight = crop.getHeight();
        
        int faceCenterX = faceRegion.x + faceRegion.width / 2;
        int faceCenterY = faceRegion.y + faceRegion.height / 2;
        
        int cropCenterX = cropWidth / 2;
        int cropCenterY = cropHeight / 2;
        
        // Tính offset cần dịch chuyển
        int offsetX = cropCenterX - faceCenterX;
        int offsetY = cropCenterY - faceCenterY;
        
        // Nếu offset quá nhỏ (< 5px), không cần center
        if (Math.abs(offsetX) < 5 && Math.abs(offsetY) < 5) {
            return crop;
        }
        
        // Tạo ảnh mới với face ở giữa
        BufferedImage centered = new BufferedImage(cropWidth, cropHeight, BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = centered.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        
        // Vẽ ảnh gốc với offset
        g.drawImage(crop, offsetX, offsetY, null);
        g.dispose();
        
        return centered;
    }
}

