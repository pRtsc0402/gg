package com.greenhouse.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.Map;

@RestController
@CrossOrigin(origins = "http://localhost:5173")
public class UploadController {
    @PostMapping("/uploads/species")
    public ResponseEntity<?> uploadSpecies(@RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "file is empty"));
        }
        String baseUploadDir = System.getProperty("user.dir") + "/uploads/species";
        Files.createDirectories(Path.of(baseUploadDir));
        String ext = "";
        String original = file.getOriginalFilename();
        if (original != null && original.contains(".")) {
            ext = original.substring(original.lastIndexOf('.'));
        }
        String filename = String.format("%d_%s%s", System.currentTimeMillis(), java.util.UUID.randomUUID(), ext);
        Path dest = Path.of(baseUploadDir, filename);
        Files.copy(file.getInputStream(), dest, StandardCopyOption.REPLACE_EXISTING);
        String url = "/uploads/species/" + filename;
        return ResponseEntity.ok(Map.of("url", url, "uploadedAt", LocalDateTime.now().toString()));
    }
}