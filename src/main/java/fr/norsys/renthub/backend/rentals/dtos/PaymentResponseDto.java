package fr.norsys.renthub.backend.rentals.dtos;

import fr.norsys.renthub.backend.rentals.enums.PaymentMethod;
import fr.norsys.renthub.backend.rentals.enums.PaymentStatus;
import fr.norsys.renthub.backend.auth.dtos.UserDto;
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
    private LocalDateTime paidAt;
    private UserDto receivedBy;
    private PaymentStatus paymentStatus;
}
