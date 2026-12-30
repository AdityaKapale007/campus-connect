package com.campusconnect.service;

import com.campusconnect.config.AppProperties;
import com.campusconnect.exception.BadRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class FileValidationTest {

    private FileStorageService storage;

    @BeforeEach
    void setup() {
        AppProperties props = new AppProperties();
        props.getUpload().setDir("./target/test-uploads-unit");
        storage = new FileStorageService(props);
        storage.init();
    }

    @Test
    void acceptsValidPdfAndReturnsSafeUuidPath() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "lecture-notes.pdf", "application/pdf",
                "%PDF-1.4 demo content".getBytes(StandardCharsets.UTF_8));
        var stored = storage.store(file, "materials", FileStorageService.DOCUMENT_EXTENSIONS);
        assertEquals("lecture-notes.pdf", stored.originalName());
        assertEquals("PDF", stored.fileType());
        assertTrue(stored.storedPath().startsWith("materials/"));
        assertTrue(stored.storedPath().endsWith(".pdf"));
        storage.deleteQuietly(stored.storedPath());
    }

    @Test
    void rejectsExecutableFileUpload() {
        MockMultipartFile bad = new MockMultipartFile(
                "file", "malware.exe", "application/octet-stream", "MZ".getBytes(StandardCharsets.UTF_8));
        assertThrows(BadRequestException.class, () ->
                storage.store(bad, "materials", FileStorageService.DOCUMENT_EXTENSIONS));
    }

    @Test
    void rejectsPathTraversalFileName() {
        MockMultipartFile bad = new MockMultipartFile(
                "file", "../../etc/passwd.txt", "text/plain", "x".getBytes(StandardCharsets.UTF_8));
        assertThrows(BadRequestException.class, () ->
                storage.store(bad, "materials", FileStorageService.DOCUMENT_EXTENSIONS));
    }
}
