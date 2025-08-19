package fr.norsys.renthub.backend.rentals.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class RentalExtensionResponse {
	private Long rentalId;
	private String message;
	private LocalDateTime oldEndDate;
	private LocalDateTime newEndDate;
	private Long additionalDays;
	private BigDecimal additionalAmount;
	private BigDecimal newTotalAmount;
	private BigDecimal remainingAmount;
	private LocalDateTime extendedAt;
}


