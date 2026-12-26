package com.mahayatra.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Safely validates and stores uploaded cover images on local disk (development/demo storage).
 * Note: For persistent cloud uploads across container restarts, plug in S3 / Cloudflare R2 / Cloudinary.
 */
@Service
public class ImageStorageService {

    private static final long MAX_FILE_BYTES = 2L * 1024L * 1024L; // 2 MB
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp"
    );
    private static final Map<String, String> EXTENSION_BY_TYPE = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp"
    );

    private final Path uploadRoot;

    public ImageStorageService(@Value("${app.upload-dir:uploads}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public Path getUploadRoot() {
        return uploadRoot;
    }

    public String storeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw new IllegalArgumentException("Image must be 2 MB or smaller.");
        }

        String contentType = file.getContentType() == null
                ? ""
                : file.getContentType().trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new IllegalArgumentException("Only JPG, PNG, or WebP images are allowed.");
        }

        String originalName = file.getOriginalFilename() == null
                ? ""
                : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!originalName.endsWith(".jpg") && !originalName.endsWith(".jpeg")
                && !originalName.endsWith(".png") && !originalName.endsWith(".webp")) {
            throw new IllegalArgumentException("Only .jpg, .jpeg, .png, or .webp files are allowed.");
        }

        String filename = UUID.randomUUID() + EXTENSION_BY_TYPE.get(contentType);
        try {
            Files.createDirectories(uploadRoot);
            Path destination = uploadRoot.resolve(filename).normalize();
            if (!destination.startsWith(uploadRoot)) {
                throw new IllegalArgumentException("Invalid upload path.");
            }
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, destination, StandardCopyOption.REPLACE_EXISTING);
            }
            return "/uploads/" + filename;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to save uploaded image.", ex);
        }
    }
}
