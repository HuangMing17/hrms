package com.godteam.services.employeeservice.service;

import com.godteam.services.employeeservice.dto.request.CreateDocumentRequest;
import com.godteam.services.employeeservice.dto.response.DocumentResponse;
import com.godteam.services.employeeservice.entity.Employee;
import com.godteam.services.employeeservice.entity.EmployeeDocument;
import com.godteam.services.employeeservice.exception.EmployeeNotFoundException;
import com.godteam.services.employeeservice.repository.EmployeeDocumentRepository;
import com.godteam.services.employeeservice.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service xử lý business logic cho EmployeeDocument
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentService {

    private final EmployeeDocumentRepository documentRepository;
    private final EmployeeRepository employeeRepository;
    private final FileStorageService fileStorageService;

    /**
     * Upload document cho nhân viên
     */
    @Transactional
    public DocumentResponse uploadDocument(Long employeeId, MultipartFile file, CreateDocumentRequest request) throws IOException {
        log.info("Uploading document for employee: {}, type: {}", employeeId, request.getDocumentType());

        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException("Employee not found with id: " + employeeId));

        if (employee.isDeleted()) {
            throw new RuntimeException("Cannot upload document for deleted employee");
        }

        // Lưu file
        String filePath = fileStorageService.saveDocument(file, employeeId, request.getDocumentType());

        // Tạo document record
        EmployeeDocument document = new EmployeeDocument();
        document.setEmployee(employee);
        document.setDocumentType(request.getDocumentType());
        document.setFileName(file.getOriginalFilename());
        document.setFilePath(filePath);
        document.setFileSize(file.getSize());
        document.setMimeType(file.getContentType());
        document.setDescription(request.getDescription());

        document = documentRepository.save(document);

        log.info("Document uploaded successfully: {}", document.getId());
        return mapToResponse(document);
    }

    /**
     * Lấy danh sách documents của nhân viên
     */
    @Transactional(readOnly = true)
    public List<DocumentResponse> getDocumentsByEmployeeId(Long employeeId) {
        log.info("Getting documents for employee: {}", employeeId);

        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException("Employee not found with id: " + employeeId));

        if (employee.isDeleted()) {
            throw new RuntimeException("Employee has been deleted");
        }

        List<EmployeeDocument> documents = documentRepository.findByEmployeeId(employeeId);
        return documents.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    /**
     * Lấy document theo ID
     */
    @Transactional(readOnly = true)
    public DocumentResponse getDocumentById(Long documentId) {
        log.info("Getting document: {}", documentId);

        EmployeeDocument document = documentRepository.findById(documentId)
                .orElseThrow(() -> new RuntimeException("Document not found with id: " + documentId));

        return mapToResponse(document);
    }

    /**
     * Xóa document
     */
    @Transactional
    public void deleteDocument(Long documentId) {
        log.info("Deleting document: {}", documentId);

        EmployeeDocument document = documentRepository.findById(documentId)
                .orElseThrow(() -> new RuntimeException("Document not found with id: " + documentId));

        // Xóa file
        try {
            fileStorageService.deleteFile(document.getFilePath());
        } catch (IOException e) {
            log.warn("Failed to delete document file: {}", document.getFilePath(), e);
        }

        documentRepository.delete(document);
        log.info("Document deleted successfully: {}", documentId);
    }

    /**
     * Map EmployeeDocument to DocumentResponse
     */
    private DocumentResponse mapToResponse(EmployeeDocument document) {
        return DocumentResponse.builder()
                .id(document.getId())
                .employeeId(document.getEmployee().getId())
                .documentType(document.getDocumentType())
                .fileName(document.getFileName())
                .filePath(document.getFilePath())
                .fileUrl(fileStorageService.getFileUrl(document.getFilePath()))
                .fileSize(document.getFileSize())
                .mimeType(document.getMimeType())
                .uploadedAt(document.getUploadedAt())
                .description(document.getDescription())
                .build();
    }
}

