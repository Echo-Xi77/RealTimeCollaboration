package com.example.collab.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class PublicAssetControllerTest {

    @TempDir
    Path tempDirectory;

    @Test
    void servesConfiguredPrivateWebpImage() throws Exception {
        Path image = tempDirectory.resolve("boot-background.webp");
        Files.write(image, new byte[]{1, 2, 3});

        var response = new PublicAssetController(image.toString()).bootBackground();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("image/webp", response.getHeaders().getContentType().toString());
        Resource body = response.getBody();
        assertNotNull(body);
        try (var inputStream = body.getInputStream()) {
            assertArrayEquals(new byte[]{1, 2, 3}, inputStream.readAllBytes());
        }
    }

    @Test
    void returnsNotFoundWhenPrivateImageIsMissing() {
        Path missingImage = tempDirectory.resolve("missing.webp");

        var response = new PublicAssetController(missingImage.toString()).bootBackground();

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void servesPngWhenDefaultWebpFileIsAbsent() throws Exception {
        Path image = tempDirectory.resolve("boot-background.png");
        Files.write(image, new byte[]{4, 5, 6});

        var response = new PublicAssetController(tempDirectory.resolve("boot-background.webp").toString())
                .bootBackground();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("image/png", response.getHeaders().getContentType().toString());
        try (var inputStream = response.getBody().getInputStream()) {
            assertArrayEquals(new byte[]{4, 5, 6}, inputStream.readAllBytes());
        }
    }

    @Test
    void refusesUnsupportedFileExtensions() throws Exception {
        Path image = tempDirectory.resolve("boot-background.svg");
        Files.writeString(image, "<svg/>");

        var response = new PublicAssetController(image.toString()).bootBackground();

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }
}
