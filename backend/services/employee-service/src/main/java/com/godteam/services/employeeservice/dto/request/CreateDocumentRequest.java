package com.godteam.services.employeeservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO cho request tạo document
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateDocumentRequest {
    
    @NotBlank(message = "Document type is required")
    @Size(max = 50, message = "Document type must not exceed 50 characters")
    private String documentType; // CV, CONTRACT, CERTIFICATE, ID_CARD, INSURANCE, etc.
    
    @Size(max = 500, message = "Description must not exceed 500 characters")
    private String description;
}

