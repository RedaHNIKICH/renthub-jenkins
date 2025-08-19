package fr.norsys.renthub.backend.invoices.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import fr.norsys.renthub.backend.invoices.enums.InvoiceStatus;
import fr.norsys.renthub.backend.rentals.dto.RentalDto;
import fr.norsys.renthub.backend.auth.dtos.UserDto;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InvoiceDto {
    private Long id;
    private String invoiceReference;
    private Integer version;
    private String fileName;
    private String filePath;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private InvoiceStatus status;
    private RentalDto rental;
    private Long rentalId;
    private BigDecimal totalAmount;
    private BigDecimal taxAmount;
    private BigDecimal subtotalAmount;
    private LocalDateTime issueDate;
    private LocalDateTime dueDate;
    private String cancellationReason;
    private LocalDateTime cancelledAt;
    private UserDto cancelledBy;
    private UserDto generatedBy;
    private String notes;
    private String clientName;
    private String vehicleBrand;
    private String vehicleModel;
    private LocalDateTime rentalStartDate;
    private LocalDateTime rentalEndDate;
}