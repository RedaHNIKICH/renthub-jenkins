package fr.norsys.renthub.backend.rentals.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RentalDetailDto {
    private Long id;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private LocalDateTime actualEndDate;
    private String rentalStatus;
    private String paymentStatus;
    private BigDecimal totalAmount;
    private BigDecimal remainingAmount;
    private String paymentMethod;
    private String paymentProof;
    private BigDecimal depositAmount;
    private BigDecimal depositReturned;
    private String internalNotes;
    private Integer customerRating;
    private String customerComment;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    private Long clientId;
    private String clientName;
    private String clientEmail;
    private String clientPhone;
    private String clientAddress;
    private String clientType;
    private String clientIdentityNumber;
    
    private Long vehicleId;
    private String vehiclePlateNumber;
    private String vehicleBrand;
    private String vehicleModel;
    private String vehicleType;
    private String vehicleColor;
    private Long vehicleSeatsNumber;
    private Long vehicleDoorsNumber;
    private String vehicleEngineType;
    private String vehicleBodyType;
    private Long vehicleFiscalHorsePower;
    private String vehicleTransmissionType;
    private Long vehicleConsumption;
    private Long vehicleDailyRentalPrice;
    private Long vehicleWeeklyRentalPrice;
    private Long vehicleMonthlyRentalPrice;
    private String vehicleStatus;
    
    private Long responsibleId;
    private String responsibleName;
    private String responsibleEmail;
    private String responsiblePhone;
    
    private List<AuthorizedDriverDto> authorizedDrivers;
    
    private Long rentalDurationDays;
    private BigDecimal dailyRate;
    private BigDecimal totalDeposit;
    private BigDecimal depositBalance;
    private Boolean isOverdue;
    private Long overdueDays;
    private BigDecimal overduePenalty;
} 