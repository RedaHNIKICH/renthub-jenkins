package fr.norsys.renthub.backend.invoices.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Bean;
import lombok.extern.slf4j.Slf4j;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.Files;
import java.io.IOException;

@Configuration
@Slf4j
public class InvoiceFileConfiguration {

    @Value("${app.file.upload-dir:uploads/invoices}")
    private String uploadDir;

    @Bean
    public Path invoiceStorageDirectory() {
        Path storagePath = Paths.get(uploadDir);
        try {
            Files.createDirectories(storagePath);
        } catch (IOException e) {
            throw new RuntimeException("Cannot create invoice storage directory", e);
        }
        return storagePath;
    }
}