package com.godteam.services.employeeservice.controller;

import com.godteam.services.employeeservice.service.FileStorageService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Objects;

/**
 * Serve static files (avatars, documents) stored by employee-service.
 */
@Slf4j
@RestController
@RequestMapping("/files")
@RequiredArgsConstructor
public class FileController {

    private final FileStorageService fileStorageService;

    @GetMapping("/{directory}/{filename:.+}")
    public ResponseEntity<Resource> getFile(
            @PathVariable("directory") String directory,
            @PathVariable("filename") String filename,
            HttpServletRequest request) {

        validateDirectory(directory);
        String relativePath = directory + "/" + filename;
        Resource resource = fileStorageService.loadFileAsResource(relativePath);
        String safeFilename = resource.getFilename() != null ? resource.getFilename() : "file";
        MediaType mediaType = Objects.requireNonNull(determineContentType(resource, safeFilename, request),
                "mediaType must not be null");

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + safeFilename + "\"")
                .body(resource);
    }

    private void validateDirectory(String directory) {
        if (!"avatars".equalsIgnoreCase(directory) && !"documents".equalsIgnoreCase(directory)) {
            throw new RuntimeException("Invalid directory: " + directory);
        }
    }

    private MediaType determineContentType(Resource resource, String filename, HttpServletRequest request) {
        String safeName = Objects.requireNonNull(filename, "filename must not be null");
        try {
            String contentType = Files.probeContentType(resource.getFile().toPath());
            if (!StringUtils.hasText(contentType)) {
                contentType = request.getServletContext().getMimeType(safeName);
            }
            if (!StringUtils.hasText(contentType)) {
                return MediaType.APPLICATION_OCTET_STREAM;
            }
            return MediaType.parseMediaType(Objects.requireNonNull(contentType));
        } catch (IOException e) {
            log.warn("Could not determine content type for {}", safeName, e);
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }
}
