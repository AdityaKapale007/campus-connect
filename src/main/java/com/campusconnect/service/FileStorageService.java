package com.campusconnect.service;

import com.campusconnect.config.AppProperties;
import com.campusconnect.exception.BadRequestException;
import com.campusconnect.exception.ResourceNotFoundException;
import jakarta.annotation.PostConstruct;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.*;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    public static final Set<String> DOCUMENT_EXTENSIONS = Set.of("pdf", "ppt", "pptx", "doc", "docx", "txt");
    public static final Set<String> IMAGE_EXTENSIONS = Set.of("png", "jpg", "jpeg", "webp");
    public static final Set<String> ALL_ALLOWED_EXTENSIONS = Set.of("pdf", "ppt", "pptx", "doc", "docx", "txt", "png", "jpg", "jpeg", "webp");

    private final AppProperties appProperties;
    private Path rootLocation;

    public FileStorageService(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @PostConstruct
    public void init() {
        this.rootLocation = Paths.get(appProperties.getUpload().getDir()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.rootLocation);
        } catch (IOException e) {
            throw new IllegalStateException("Could not initialize upload directory", e);
        }
    }

    public StoredFile store(MultipartFile file, String subDir, Set<String> allowedExtensions) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please select a non-empty file to upload");
        }
        if (file.getSize() > appProperties.getUpload().getMaxSizeBytes()) {
            throw new BadRequestException("File exceeds maximum allowed size (15 MB)");
        }
        String rawName = file.getOriginalFilename() == null ? "file" : StringUtils.cleanPath(file.getOriginalFilename());
        if (rawName.contains("..")) {
            throw new BadRequestException("Invalid file name");
        }
        String ext = extractExtension(rawName);
        if (!allowedExtensions.contains(ext)) {
            throw new BadRequestException("File type '." + ext + "' is not permitted. Allowed: " + String.join(", ", allowedExtensions));
        }

        String safeStoredName = UUID.randomUUID() + "." + ext;
        Path targetDir = rootLocation.resolve(subDir).normalize();
        if (!targetDir.startsWith(rootLocation)) {
            throw new BadRequestException("Invalid storage directory");
        }
        try {
            Files.createDirectories(targetDir);
            Path destination = targetDir.resolve(safeStoredName).normalize();
            if (!destination.startsWith(targetDir)) {
                throw new BadRequestException("Invalid file destination");
            }
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, destination, StandardCopyOption.REPLACE_EXISTING);
            }
            String relStored = subDir + "/" + safeStoredName;
            return new StoredFile(sanitizeDisplayName(rawName), relStored, ext.toUpperCase(Locale.ROOT), file.getSize());
        } catch (IOException e) {
            throw new BadRequestException("Failed to store uploaded file");
        }
    }

    public Resource loadAsResource(String storedRelativePath) {
        if (!StringUtils.hasText(storedRelativePath) || storedRelativePath.contains("..")) {
            throw new ResourceNotFoundException("File not found");
        }
        try {
            Path filePath = rootLocation.resolve(storedRelativePath).normalize();
            if (!filePath.startsWith(rootLocation)) {
                throw new ResourceNotFoundException("File not found");
            }
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("File not found");
            }
            return resource;
        } catch (MalformedURLException e) {
            throw new ResourceNotFoundException("File not found");
        }
    }

    public void deleteQuietly(String storedRelativePath) {
        if (!StringUtils.hasText(storedRelativePath) || storedRelativePath.contains("..")) return;
        try {
            Path p = rootLocation.resolve(storedRelativePath).normalize();
            if (p.startsWith(rootLocation)) {
                Files.deleteIfExists(p);
            }
        } catch (IOException ignored) {}
    }

    public String contentTypeFor(String storedPath) {
        String ext = extractExtension(storedPath);
        return switch (ext) {
            case "pdf" -> "application/pdf";
            case "png" -> "image/png";
            case "jpg", "jpeg" -> "image/jpeg";
            case "webp" -> "image/webp";
            case "ppt" -> "application/vnd.ms-powerpoint";
            case "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation";
            case "doc" -> "application/msword";
            case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "txt" -> "text/plain; charset=UTF-8";
            default -> "application/octet-stream";
        };
    }

    public String extractExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) return "";
        return filename.substring(idx + 1).toLowerCase(Locale.ROOT);
    }

    private String sanitizeDisplayName(String name) {
        String base = Paths.get(name).getFileName().toString();
        return base.replaceAll("[\\r\\n\"\\\\]", "_");
    }

    public record StoredFile(String originalName, String storedPath, String fileType, long fileSize) {}
}
