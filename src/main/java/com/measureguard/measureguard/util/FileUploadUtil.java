package com.measureguard.measureguard.util;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Component
public class FileUploadUtil {

    private static final Set<String> ALLOWED_IMAGE_EXTENSIONS = Set.of(".jpg", ".jpeg", ".png", ".webp");
    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of("image/jpeg", "image/png", "image/webp");

    private static final Set<String> ALLOWED_DOC_EXTENSIONS = Set.of(".pdf", ".jpg", ".jpeg", ".png", ".webp");
    private static final Set<String> ALLOWED_DOC_TYPES = Set.of(
            "application/pdf", "image/jpeg", "image/png", "image/webp"
    );

    public String saveImage(MultipartFile file, String subfolder, String prefix) {
        return saveFile(
                file,
                subfolder,
                prefix,
                ALLOWED_IMAGE_TYPES,
                ALLOWED_IMAGE_EXTENSIONS,
                "Only JPG, PNG, or WEBP image files are allowed.",
                "Invalid image extension. Allowed: .jpg, .jpeg, .png, .webp",
                "Failed to save uploaded image: "
        );
    }

    public String saveDocument(MultipartFile file, String subfolder, String prefix) {
        return saveFile(
                file,
                subfolder,
                prefix,
                ALLOWED_DOC_TYPES,
                ALLOWED_DOC_EXTENSIONS,
                "Only PDF, JPG, PNG, or WEBP files are allowed.",
                "Invalid document extension. Allowed: .pdf, .jpg, .jpeg, .png, .webp",
                "Failed to save document: "
        );
    }

    private String saveFile(
            MultipartFile file,
            String subfolder,
            String prefix,
            Set<String> allowedTypes,
            Set<String> allowedExtensions,
            String invalidTypeMessage,
            String invalidExtMessage,
            String ioErrorPrefix
    ) {
        if (file == null || file.isEmpty()) {
            return null;
        }

        String contentType = file.getContentType();
        if (contentType == null || !allowedTypes.contains(contentType.toLowerCase())) {
            throw new IllegalArgumentException(invalidTypeMessage);
        }

        String originalName = file.getOriginalFilename();
        String ext = "";
        if (originalName != null && originalName.contains(".")) {
            ext = originalName.substring(originalName.lastIndexOf('.')).toLowerCase();
        }
        if (!allowedExtensions.contains(ext)) {
            throw new IllegalArgumentException(invalidExtMessage);
        }

        try {
            Path uploadPath = Paths.get("uploads", subfolder).toAbsolutePath().normalize();
            Files.createDirectories(uploadPath);

            String fileName = prefix + "-" + UUID.randomUUID() + ext;
            Path target = uploadPath.resolve(fileName);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

            return "/uploads/" + subfolder + "/" + fileName;
        } catch (IOException e) {
            throw new IllegalArgumentException(ioErrorPrefix + e.getMessage());
        }
    }
}