package com.example.collab.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/public")
@Tag(name = "公共素材")
public class PublicAssetController {

    private final Path configuredPath;

    public PublicAssetController(
            @Value("${collab.assets.boot-background-path:private-assets/boot-background.webp}") String configuredPath) {
        this.configuredPath = Path.of(configuredPath);
    }

    @GetMapping({"/boot-background.webp", "/boot-background"})
    @Operation(summary = "获取首页启动背景素材")
    public ResponseEntity<Resource> bootBackground() {
        Path workingDirectory = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize();
        Path primaryPath = configuredPath.isAbsolute()
                ? configuredPath.normalize()
                : workingDirectory.resolve(configuredPath).normalize();
        Path workbenchPrivatePath = workingDirectory.resolve("repository/private-assets/boot-background.webp").normalize();

        for (Path imageBase : List.of(primaryPath, workbenchPrivatePath)) {
            String filename = imageBase.getFileName().toString();
            int extensionIndex = filename.lastIndexOf('.');
            String basename = extensionIndex > 0 ? filename.substring(0, extensionIndex) : filename;
            for (String extension : List.of(".webp", ".png", ".jpg", ".jpeg")) {
                ResponseEntity<Resource> response = readImage(imageBase.resolveSibling(basename + extension));
                if (response != null) return response;
            }
        }
        return ResponseEntity.notFound().build();
    }

    private ResponseEntity<Resource> readImage(Path candidate) {
        try {
            if (!Files.isRegularFile(candidate)) return null;
            String filename = candidate.getFileName().toString().toLowerCase(Locale.ROOT);
            String contentType = filename.endsWith(".webp") ? "image/webp"
                    : filename.endsWith(".png") ? "image/png"
                    : filename.endsWith(".jpg") || filename.endsWith(".jpeg") ? "image/jpeg"
                    : null;
            if (contentType == null) return null;
            Resource resource = new FileSystemResource(candidate);
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePublic())
                    .body(resource);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
