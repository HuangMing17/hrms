package com.godteam.services.payrollservice.dto.email;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Response DTO cho email sending operations
 * Bao gồm summary và detailed results
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SendEmailResponse {

    /**
     * Tổng số emails đã cố gắng gửi
     */
    private int totalAttempted;

    /**
     * Số emails gửi thành công
     */
    private int successCount;

    /**
     * Số emails gửi thất bại
     */
    private int failedCount;

    /**
     * Chi tiết kết quả của từng email
     */
    @Builder.Default
    private List<EmailSendResult> results = new ArrayList<>();

    /**
     * Overall success status
     * True nếu TẤT CẢ emails đều gửi thành công
     * False nếu có BẤT KỲ email nào failed
     */
    private boolean allSuccess;

    /**
     * Message tổng kết
     */
    private String message;

    /**
     * Helper method để add result
     */
    public void addResult(EmailSendResult result) {
        if (results == null) {
            results = new ArrayList<>();
        }
        results.add(result);
        
        totalAttempted++;
        if (result.isSuccess()) {
            successCount++;
        } else {
            failedCount++;
        }
        
        // Update allSuccess flag
        allSuccess = (failedCount == 0);
    }

    /**
     * Helper method để generate summary message
     */
    public void generateMessage() {
        if (allSuccess) {
            message = String.format("Successfully sent %d email(s)", successCount);
        } else if (successCount == 0) {
            message = String.format("Failed to send all %d email(s)", totalAttempted);
        } else {
            message = String.format("Sent %d/%d email(s) successfully. %d failed.", 
                                    successCount, totalAttempted, failedCount);
        }
    }
}

