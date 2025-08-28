package fr.norsys.renthub.backend.maintenances.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import fr.norsys.renthub.backend.maintenances.enums.MaintenanceStatus;
import fr.norsys.renthub.backend.providers.dto.ProviderDto;
import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MaintenanceDto {
    private Long id;
    private String name;
    private String description;
    private BigDecimal totalAmount;
    private MaintenanceStatus status;
    private LocalDateTime scheduledDate;
    private LocalDateTime estimatedEndDate;
    private LocalDateTime actualEndDate;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<VehicleDto> vehicles;
    private List<ProviderDto> providers;
    private List<PaymentDocumentDto> paymentDocuments;
    private Boolean isArchived;
}