package com.dating.chat.controller;

import com.dating.chat.model.FileAttachment;
import com.dating.chat.service.FileAttachmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

/**
 * REST Controller for file attachment operations.
 */
@RestController
@RequestMapping("/api/attachments")
@RequiredArgsConstructor
@Slf4j
public class FileAttachmentController {

    private final FileAttachmentService attachmentService;

    /**
     * Upload a file attachment.
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AttachmentResponse> uploadAttachment(
            @NonNull @RequestHeader("X-User-Id") String userIdHeader,
            @NonNull @RequestParam("file") MultipartFile file) {

        UUID userId;
        try {
            userId = UUID.fromString(userIdHeader);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
        FileAttachment attachment = attachmentService.uploadAttachment(userId, file);

        return ResponseEntity.ok(new AttachmentResponse(
                attachment.getId(),
                attachment.getOriginalFilename(),
                attachment.getContentType(),
                attachment.getFileSize(),
                attachment.getStatus().name()));
    }

    /**
     * Get attachment metadata.
     */
    @GetMapping("/{attachmentId}")
    public ResponseEntity<AttachmentResponse> getAttachment(
            @NonNull @PathVariable UUID attachmentId) {

        FileAttachment attachment = attachmentService.getAttachment(attachmentId);

        return ResponseEntity.ok(new AttachmentResponse(
                attachment.getId(),
                attachment.getOriginalFilename(),
                attachment.getContentType(),
                attachment.getFileSize(),
                attachment.getStatus().name()));
    }

    /**
     * Download attachment content.
     * Requires authentication - only the original uploader can download.
     */
    @GetMapping("/{attachmentId}/download")
    public ResponseEntity<byte[]> downloadAttachment(
            @NonNull @RequestHeader("X-User-Id") String userIdHeader,
            @NonNull @PathVariable UUID attachmentId) {

        UUID userId;
        try {
            userId = UUID.fromString(userIdHeader);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }

        // Get attachment and verify ownership - only uploader can download
        FileAttachment attachment = attachmentService.getAttachmentForUser(attachmentId, userId);

        // Verify status is READY before serving
        if (attachment.getStatus() != FileAttachment.AttachmentStatus.READY) {
            return ResponseEntity.notFound().build();
        }

        byte[] content = attachmentService.getFileContent(attachmentId);
        String filename = attachment.getOriginalFilename() != null ? attachment.getOriginalFilename() : "download";

        // Sanitize filename to prevent header injection
        String sanitizedFilename = filename
                .replaceAll("[\\r\\n]", "") // Remove newlines
                .replace("\"", "\\\"") // Escape quotes
                .replaceAll("[^\\w\\s.\\-]", "_"); // Replace special chars

        String contentType = attachment.getContentType();
        if (contentType == null) {
            contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
        }

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + sanitizedFilename + "\"")
                .contentType(MediaType.parseMediaType(contentType))
                .contentLength(content.length)
                .body(content);
    }

    /**
     * Delete an attachment.
     */
    @DeleteMapping("/{attachmentId}")
    public ResponseEntity<Void> deleteAttachment(
            @NonNull @RequestHeader("X-User-Id") String userIdHeader,
            @NonNull @PathVariable UUID attachmentId) {

        UUID userId;
        try {
            userId = UUID.fromString(userIdHeader);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
        attachmentService.deleteAttachment(attachmentId, userId);

        return ResponseEntity.noContent().build();
    }

    /**
     * Response DTO for attachment operations.
     */
    public record AttachmentResponse(
            UUID id,
            String filename,
            String contentType,
            Long fileSize,
            String status) {
    }
}
