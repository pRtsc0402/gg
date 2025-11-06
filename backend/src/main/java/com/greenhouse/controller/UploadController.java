package com.greenhouse.controller;

import org.springframework.http.ResponseEntity;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/uploads")
public class UploadController {
    @PostMapping("/species")
    public ResponseEntity<?> uploadSpecies(@RequestPart("file") MultipartFile file, HttpServletRequest request) throws IOException {
        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest().body("file is required");
        }
        Path root = Paths.get("uploads/species");
        Files.createDirectories(root);
        String original = StringUtils.cleanPath(file.getOriginalFilename() != null ? file.getOriginalFilename() : "image");
        String name = Instant.now().toEpochMilli() + "_" + original;
        Path dest = root.resolve(name);
        Files.write(dest, file.getBytes());
        // Static resources are served from 'file:uploads/', so '/species/...'
        // maps to 'uploads/species/...'
        String relative = "/species/" + name; // served by static locations
        String absolute = String.format("%s://%s:%d%s",
                request.getScheme(),
                request.getServerName(),
                request.getServerPort(),
                relative);
        return ResponseEntity.ok(Map.of("url", absolute));
    }
}