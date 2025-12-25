package com.godteam.services.payrollservice.entity.converter;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.godteam.services.payrollservice.dto.response.DeductionDetail;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;

/**
 * Converter để chuyển đổi List<DeductionDetail> <-> JSON string
 */
@Converter
@Slf4j
public class DeductionDetailListConverter implements AttributeConverter<List<DeductionDetail>, String> {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public String convertToDatabaseColumn(List<DeductionDetail> deductionDetails) {
        if (deductionDetails == null || deductionDetails.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(deductionDetails);
        } catch (Exception e) {
            log.error("Error converting DeductionDetail list to JSON", e);
            return null;
        }
    }

    @Override
    public List<DeductionDetail> convertToEntityAttribute(String json) {
        if (json == null || json.trim().isEmpty()) {
            return new ArrayList<>();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<DeductionDetail>>() {});
        } catch (Exception e) {
            log.error("Error converting JSON to DeductionDetail list: {}", json, e);
            return new ArrayList<>();
        }
    }
}



