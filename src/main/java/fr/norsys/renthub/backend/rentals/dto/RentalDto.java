package fr.norsys.renthub.backend.rentals.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Email;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RentalDto {
    private Long id;

    @NotNull(message = "Client ID is required")
    private Long clientId;

    @NotNull(message = "Vehicle ID is required")
    private Long vehicleId;

    @NotNull(message = "Start date is required")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss", shape = JsonFormat.Shape.STRING)
    private LocalDateTime startDate;

    @NotNull(message = "End date is required")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss", shape = JsonFormat.Shape.STRING)
    private LocalDateTime endDate;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss", shape = JsonFormat.Shape.STRING)
    private LocalDateTime actualEndDate;

    private Long responsibleId;
    private String internalNotes;

    @Min(value = 1, message = "Customer rating must be between 1 and 5")
    @Max(value = 5, message = "Customer rating must be between 1 and 5")
    private Integer customerRating;

    private String customerComment;

    @NotNull(message = "Rental status is required")
    private String rentalStatus;

    @NotNull(message = "Payment status is required")
    private String paymentStatus;

    @DecimalMin(value = "0.0", inclusive = false, message = "Total amount must be greater than 0")
    private BigDecimal totalAmount;

    @DecimalMin(value = "0.0", message = "Remaining amount cannot be negative")
    private BigDecimal remainingAmount;

    private String paymentMethod;
    private String paymentProof;

    @DecimalMin(value = "0.0", message = "Deposit amount cannot be negative")
    private BigDecimal depositAmount;

    @DecimalMin(value = "0.0", message = "Deposit returned amount cannot be negative")
    private BigDecimal depositReturned;

    @Valid
    private String cancellationReason;
    private List<AuthorizedDriverDto> authorizedDrivers;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss", shape = JsonFormat.Shape.STRING)
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss", shape = JsonFormat.Shape.STRING)
    private LocalDateTime updatedAt;

    private String clientName;

    @Email(message = "Invalid email format")
    private String clientEmail;

    private String clientPhone;
    private String vehicleBrand;
    private String vehicleModel;
    private String responsibleName;
    private Boolean isArchived = false;
}