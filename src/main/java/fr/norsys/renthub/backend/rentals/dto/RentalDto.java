package fr.norsys.renthub.backend.rentals.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RentalDto {
    private Long id;
    private Long clientId;
    private Long vehicleId;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private LocalDateTime actualEndDate;
    private Long responsibleId;
    private String internalNotes;
    private Integer customerRating;
    private String customerComment;
    private String rentalStatus;
    private String paymentStatus;
    private BigDecimal totalAmount;
    private BigDecimal remainingAmount;
    private String paymentMethod;
    private String paymentProof;
    private BigDecimal depositAmount;
    private BigDecimal depositReturned;
    private List<AuthorizedDriverDto> authorizedDrivers;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String clientName;
    private String clientEmail;
    private String clientPhone;
    private String vehicleBrand;
    private String vehicleModel;
    private String responsibleName;
    private Boolean isArchived = false;
} 