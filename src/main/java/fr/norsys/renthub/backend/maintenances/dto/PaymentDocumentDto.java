package fr.norsys.renthub.backend.maintenances.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import fr.norsys.renthub.backend.maintenances.enums.DocumentType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PaymentDocumentDto {
    private Long id;
    private String fileName;
    private String originalFileName;
    private String contentType;
    private Long fileSize;
    private DocumentType documentType;
    private LocalDateTime uploadedAt;
    private String downloadUrl;
}