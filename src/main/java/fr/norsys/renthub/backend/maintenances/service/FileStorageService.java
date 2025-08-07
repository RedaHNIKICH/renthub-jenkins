package fr.norsys.renthub.backend.maintenances.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
public class FileStorageService {

    @Value("${app.file.upload-dir:uploads/payment-documents}")
    private String uploadDir;

    private static final String[] ALLOWED_EXTENSIONS = {
            ".pdf", ".docx", ".doc", ".xlsx", ".xls", ".jpg", ".jpeg", ".png", ".gif"
    };

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;

    public String storeFile(MultipartFile file, Long maintenanceId) throws IOException {
        validateFile(file);
        Path uploadPath = Paths.get(uploadDir, "maintenance-" + maintenanceId);
        Files.createDirectories(uploadPath);

        String fileName = UUID.randomUUID().toString() + "_" + file.getOriginalFilename();
        Path filePath = uploadPath.resolve(fileName);

        Files.copy(file.getInputStream(), filePath);

        return filePath.toString();
    }

    public void deleteFile(String filePath) throws IOException {
        Path path = Paths.get(filePath);
        Files.deleteIfExists(path);
    }

    private void validateFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("File is empty");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("File is too large (max 10MB)");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            throw new IllegalArgumentException("Invalid file name");
        }

        boolean validExtension = false;
        for (String extension : ALLOWED_EXTENSIONS) {
            if (originalFilename.toLowerCase().endsWith(extension)) {
                validExtension = true;
                break;
            }
        }

        if (!validExtension) {
            throw new IllegalArgumentException("File type not allowed. Accepted types: PDF, Word, Excel, Images");
        }
    }
}