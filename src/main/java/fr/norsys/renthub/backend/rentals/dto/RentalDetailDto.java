package fr.norsys.renthub.backend.rentals.dto;

import fr.norsys.renthub.backend.clients.dtos.ClientListDto;
import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.auth.dtos.UserDto;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import fr.norsys.renthub.backend.rentals.enums.RentalStatus;
import fr.norsys.renthub.backend.rentals.enums.PaymentStatus;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RentalDetailDto {
    private Long id;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private LocalDateTime actualEndDate;
    private RentalStatus rentalStatus;
    private PaymentStatus paymentStatus;
    private BigDecimal totalAmount;
    private BigDecimal remainingAmount;
    private String paymentMethod;
    private String paymentProof;
    private BigDecimal depositAmount;
    private BigDecimal depositReturned;
    private String internalNotes;
    private Integer customerRating;
    private String customerComment;
    private String cancellationReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private ClientListDto client;
    private VehicleDto vehicle;
    private UserDto responsible;
    private List<AuthorizedDriverDto> authorizedDrivers;
    private Long rentalDurationDays;
    private BigDecimal dailyRate;
    private BigDecimal totalDeposit;
    private BigDecimal depositBalance;
    private Boolean isOverdue;
    private Long overdueDays;
    private BigDecimal overduePenalty;
}