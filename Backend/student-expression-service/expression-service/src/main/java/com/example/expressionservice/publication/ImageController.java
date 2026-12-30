package com.example.expressionservice.publication;

import com.example.expressionservice.storage.FileStorageService;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;

@RestController
@RequestMapping("/api/publications/images")
public class ImageController {

    private final FileStorageService fileStorage;

    public ImageController(FileStorageService fileStorage) {
        this.fileStorage = fileStorage;
    }

    @GetMapping("/{filename:.+}")
    public ResponseEntity<Resource> serveImage(@PathVariable String filename) {
        try {
            Path file = fileStorage.load(filename);
            Resource resource = new UrlResource(file.toUri());
            if (!Files.isRegularFile(file) || !resource.isReadable()) {
                return ResponseEntity.notFound().build();
            }
            MediaType contentType = MediaType.APPLICATION_OCTET_STREAM;
            try {
                String type = Files.probeContentType(file);
                if (type != null) {
                    contentType = MediaType.parseMediaType(type);
                }
            } catch (IOException ignored) {
            }
            return ResponseEntity.ok()
                    .contentType(contentType)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + file.getFileName().toString() + "\"")
                    .body(resource);
        } catch (MalformedURLException e) {
            return ResponseEntity.notFound().build();
        }
    }
}
