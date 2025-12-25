package com.godteam.services.employeeservice.service;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.UUID;

/**
 * Service xử lý lưu trữ file
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Slf4j
@Service
public class FileStorageService {

    @Value("${file.upload-dir:uploads}")
    private String uploadDir;

    @Value("${file.avatar-dir:avatars}")
    private String avatarDir;

    @Value("${file.document-dir:documents}")
    private String documentDir;

    @PostConstruct
    public void init() {
        try {
            Path basePath = getUploadBasePath();
            log.info("Initialized upload directory at {}", basePath);
        } catch (IOException e) {
            log.error("Failed to initialize upload directory: {}", uploadDir, e);
            throw new RuntimeException("Could not initialize upload directory: " + uploadDir, e);
        }
    }

    /**
     * Lưu avatar file
     */
    public String saveAvatar(MultipartFile file, Long employeeId) throws IOException {
        validateImageFile(file);

        String originalFilename = file.getOriginalFilename();
        String extension = getFileExtension(originalFilename);
        String filename = "avatar_" + employeeId + "_" + UUID.randomUUID().toString() + extension;

        Path uploadPath = getUploadBasePath().resolve(avatarDir);
        createDirectoryIfNotExists(uploadPath);

        Path filePath = uploadPath.resolve(filename);
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

        // Return relative path for URL
        String relativePath = avatarDir + "/" + filename;
        log.info("Avatar saved: {}", relativePath);

        return relativePath;
    }

    /**
     * Lưu document file
     */
    public String saveDocument(MultipartFile file, Long employeeId, String documentType) throws IOException {
        validateDocumentFile(file);

        String originalFilename = file.getOriginalFilename();
        String extension = getFileExtension(originalFilename);
        String filename = "doc_" + employeeId + "_" + documentType + "_" + UUID.randomUUID().toString() + extension;

        Path uploadPath = getUploadBasePath().resolve(documentDir);
        createDirectoryIfNotExists(uploadPath);

        Path filePath = uploadPath.resolve(filename);
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

        // Return relative path for URL
        String relativePath = documentDir + "/" + filename;
        log.info("Document saved: {}", relativePath);

        return relativePath;
    }

    /**
     * Xóa file
     */
    public void deleteFile(String filePath) throws IOException {
        if (filePath == null || filePath.isEmpty()) {
            return;
        }

        Path path = resolveRelativePath(filePath);
        if (Files.exists(path)) {
            Files.delete(path);
            log.info("File deleted: {}", filePath);
        }
    }

    /**
     * Validate image file
     */
    private void validateImageFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new RuntimeException("File is empty");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new RuntimeException("File must be an image");
        }

        // Check file size (max 5MB)
        long maxSize = 5 * 1024 * 1024; // 5MB
        if (file.getSize() > maxSize) {
            throw new RuntimeException("File size exceeds 5MB limit");
        }
    }

    /**
     * Validate document file
     */
    private void validateDocumentFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new RuntimeException("File is empty");
        }

        // Check file size (max 10MB)
        long maxSize = 10 * 1024 * 1024; // 10MB
        if (file.getSize() > maxSize) {
            throw new RuntimeException("File size exceeds 10MB limit");
        }
    }

    /**
     * Get file extension
     */
    private String getFileExtension(String filename) {
        if (filename == null || filename.isEmpty()) {
            return "";
        }
        int lastDotIndex = filename.lastIndexOf('.');
        if (lastDotIndex == -1) {
            return "";
        }
        return filename.substring(lastDotIndex);
    }

    /**
     * Create directory if not exists
     */
    private void createDirectoryIfNotExists(Path path) throws IOException {
        if (!Files.exists(path)) {
            Files.createDirectories(path);
            log.info("Created directory: {}", path);
        }
    }

    /**
     * Get full URL path (for response)
     */
    public String getFileUrl(String relativePath) {
        if (relativePath == null || relativePath.isEmpty()) {
            return null;
        }
        // Return path that can be used to access file via API
        return "/api/files/" + relativePath;
    }

    /**
     * Load file as Spring Resource for download/preview
     */
    public Resource loadFileAsResource(String relativePath) {
        if (relativePath == null || relativePath.isEmpty()) {
            throw new RuntimeException("File path is empty");
        }

        try {
            Path filePath = resolveRelativePath(relativePath);
            URI fileUri = Objects.requireNonNull(filePath.toUri(), "File URI must not be null");
            Resource resource = new UrlResource(fileUri);

            if (resource.exists() && resource.isReadable()) {
                return resource;
            }

            throw new RuntimeException("File not found: " + relativePath);
        } catch (IOException ex) {
            throw new RuntimeException("Could not read file: " + relativePath, ex);
        }
    }

    private Path getUploadBasePath() throws IOException {
        Path basePath = Paths.get(uploadDir).toAbsolutePath().normalize();
        createDirectoryIfNotExists(basePath);
        return basePath;
    }

    private Path resolveRelativePath(String relativePath) throws IOException {
        Path basePath = getUploadBasePath();
        Path resolvedPath = basePath.resolve(relativePath).normalize();
        if (!resolvedPath.startsWith(basePath)) {
            throw new RuntimeException("Invalid file path: " + relativePath);
        }
        return resolvedPath;
    }
}
