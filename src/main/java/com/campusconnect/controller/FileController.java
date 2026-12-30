package com.campusconnect.controller;

import com.campusconnect.service.FileStorageService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/files")
public class FileController {

    private final FileStorageService fileStorageService;

    public FileController(FileStorageService fileStorageService) {
        this.fileStorageService = fileStorageService;
    }

    @GetMapping("/view")
    public ResponseEntity<Resource> view(@RequestParam String path) {
        // Restrict direct preview to public campus content directories (images/community/marketplace/lostfound)
        if (!path.startsWith("posts/") && !path.startsWith("marketplace/") && !path.startsWith("lostfound/") && !path.startsWith("events/")) {
            return ResponseEntity.status(403).build();
        }
        Resource resource = fileStorageService.loadAsResource(path);
        String ct = fileStorageService.contentTypeFor(path);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(ct))
                .header(HttpHeaders.CACHE_CONTROL, "max-age=3600")
                .body(resource);
    }
}
