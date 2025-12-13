package com.dating.chat.service;

import com.dating.chat.exception.AttachmentNotFoundException;
import com.dating.chat.exception.FileValidationException;
import com.dating.chat.model.FileAttachment;
import com.dating.chat.repository.FileAttachmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("null")
class FileAttachmentServiceTest {

    private static final String CONTENT_TYPE_JPEG = "image/jpeg";
    private static final String TEST_FILENAME = "test.jpg";
    private static final String ALLOWED_TYPES = "image/jpeg,image/png,image/gif";

    @Mock
    private FileAttachmentRepository attachmentRepository;

    @Mock
    private MultipartFile multipartFile;

    @TempDir
    Path tempDir;

    private FileAttachmentService attachmentService;

    @BeforeEach
    @SuppressWarnings("unused")
    void setUp() {
        attachmentService = new FileAttachmentService(attachmentRepository);
        ReflectionTestUtils.setField(attachmentService, "attachmentsEnabled", true);
        ReflectionTestUtils.setField(attachmentService, "maxFileSize", 10485760L);
        ReflectionTestUtils.setField(attachmentService, "allowedTypes", ALLOWED_TYPES);
        ReflectionTestUtils.setField(attachmentService, "storagePath", tempDir.toString());
    }

    @Test
    void uploadAttachmentShouldSucceed() throws IOException {
        UUID userId = UUID.randomUUID();
        byte[] content = "test content".getBytes();

        when(multipartFile.isEmpty()).thenReturn(false);
        when(multipartFile.getSize()).thenReturn(1000L);
        when(multipartFile.getContentType()).thenReturn(CONTENT_TYPE_JPEG);
        when(multipartFile.getOriginalFilename()).thenReturn(TEST_FILENAME);
        when(multipartFile.getInputStream()).thenReturn(new ByteArrayInputStream(content));
        when(attachmentRepository.save(any(FileAttachment.class)))
                .thenAnswer(invocation -> {
                    FileAttachment att = invocation.getArgument(0);
                    att.setId(UUID.randomUUID());
                    return att;
                });

        FileAttachment result = attachmentService.uploadAttachment(userId, multipartFile);

        assertNotNull(result);
        assertEquals(userId, result.getUploadedBy());
        assertEquals(TEST_FILENAME, result.getOriginalFilename());
        assertEquals(CONTENT_TYPE_JPEG, result.getContentType());
        assertEquals(FileAttachment.AttachmentStatus.READY, result.getStatus());
    }

    @Test
    void uploadAttachmentShouldThrowExceptionWhenDisabled() {
        ReflectionTestUtils.setField(attachmentService, "attachmentsEnabled", false);

        FileValidationException exception = assertThrows(FileValidationException.class,
                () -> attachmentService.uploadAttachment(UUID.randomUUID(), multipartFile));
        assertNotNull(exception);
    }

    @Test
    void uploadAttachmentShouldThrowExceptionWhenEmptyFile() {
        when(multipartFile.isEmpty()).thenReturn(true);

        FileValidationException exception = assertThrows(FileValidationException.class,
                () -> attachmentService.uploadAttachment(UUID.randomUUID(), multipartFile));
        assertNotNull(exception);
    }

    @Test
    void uploadAttachmentShouldThrowExceptionWhenFileTooLarge() {
        when(multipartFile.isEmpty()).thenReturn(false);
        when(multipartFile.getSize()).thenReturn(20000000L);

        FileValidationException exception = assertThrows(FileValidationException.class,
                () -> attachmentService.uploadAttachment(UUID.randomUUID(), multipartFile));
        assertNotNull(exception);
    }

    @Test
    void uploadAttachmentShouldThrowExceptionWhenInvalidContentType() {
        when(multipartFile.isEmpty()).thenReturn(false);
        when(multipartFile.getSize()).thenReturn(1000L);
        when(multipartFile.getContentType()).thenReturn("application/exe");

        FileValidationException exception = assertThrows(FileValidationException.class,
                () -> attachmentService.uploadAttachment(UUID.randomUUID(), multipartFile));
        assertNotNull(exception);
    }

    @Test
    void uploadAttachmentShouldThrowExceptionWhenInvalidFilename() {
        when(multipartFile.isEmpty()).thenReturn(false);
        when(multipartFile.getSize()).thenReturn(1000L);
        when(multipartFile.getContentType()).thenReturn(CONTENT_TYPE_JPEG);
        when(multipartFile.getOriginalFilename()).thenReturn("../test.jpg");

        FileValidationException exception = assertThrows(FileValidationException.class,
                () -> attachmentService.uploadAttachment(UUID.randomUUID(), multipartFile));
        assertNotNull(exception);
    }

    @Test
    void getAttachmentShouldReturnAttachmentWhenFound() {
        UUID attachmentId = UUID.randomUUID();
        FileAttachment expected = FileAttachment.builder()
                .id(attachmentId)
                .originalFilename(TEST_FILENAME)
                .build();

        when(attachmentRepository.findById(attachmentId)).thenReturn(Optional.of(expected));

        FileAttachment result = attachmentService.getAttachment(attachmentId);

        assertEquals(expected, result);
    }

    @Test
    void getAttachmentShouldThrowExceptionWhenNotFound() {
        UUID attachmentId = UUID.randomUUID();
        when(attachmentRepository.findById(attachmentId)).thenReturn(Optional.empty());

        AttachmentNotFoundException exception = assertThrows(AttachmentNotFoundException.class,
                () -> attachmentService.getAttachment(attachmentId));
        assertNotNull(exception);
    }

    @Test
    void getAttachmentForUserShouldReturnAttachmentWhenFound() {
        UUID attachmentId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        FileAttachment expected = FileAttachment.builder()
                .id(attachmentId)
                .uploadedBy(userId)
                .build();

        when(attachmentRepository.findByIdAndUploadedBy(attachmentId, userId))
                .thenReturn(Optional.of(expected));

        FileAttachment result = attachmentService.getAttachmentForUser(attachmentId, userId);

        assertEquals(expected, result);
    }

    @Test
    void linkToMessageShouldUpdateAttachment() {
        UUID attachmentId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        FileAttachment attachment = FileAttachment.builder()
                .id(attachmentId)
                .build();

        when(attachmentRepository.findById(attachmentId)).thenReturn(Optional.of(attachment));

        attachmentService.linkToMessage(attachmentId, messageId);

        assertEquals(messageId, attachment.getMessageId());
        verify(attachmentRepository).save(attachment);
    }

    @Test
    void deleteAttachmentShouldMarkAsDeleted() {
        UUID attachmentId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        FileAttachment attachment = FileAttachment.builder()
                .id(attachmentId)
                .uploadedBy(userId)
                .storagePath(tempDir.resolve(TEST_FILENAME).toString())
                .build();

        when(attachmentRepository.findByIdAndUploadedBy(attachmentId, userId))
                .thenReturn(Optional.of(attachment));

        attachmentService.deleteAttachment(attachmentId, userId);

        assertEquals(FileAttachment.AttachmentStatus.DELETED, attachment.getStatus());
        verify(attachmentRepository).save(attachment);
    }
}
