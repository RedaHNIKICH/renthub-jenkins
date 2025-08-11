package fr.norsys.renthub.backend.rentals.dtos;

import fr.norsys.renthub.backend.rentals.enums.PaymentMethod;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResponseDto {

    private Long id;
    private Long rentalId;
    private BigDecimal amount;
    private PaymentMethod paymentMethod;
    private String reference;
    private String note;
    private LocalDateTime paidAt;
    private String receivedBy;
    private BigDecimal totalAmount;
    private BigDecimal paidAmount;
    private BigDecimal remainingAmount;
    private String paymentStatus;
}
