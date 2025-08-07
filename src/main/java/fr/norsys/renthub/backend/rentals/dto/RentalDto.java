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

    @NotNull(message = "L'ID du client est obligatoire")
    private Long clientId;

    @NotNull(message = "L'ID du véhicule est obligatoire")
    private Long vehicleId;

    @NotNull(message = "La date de début est obligatoire")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss", shape = JsonFormat.Shape.STRING)
    private LocalDateTime startDate;

    @NotNull(message = "La date de fin est obligatoire")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss", shape = JsonFormat.Shape.STRING)
    private LocalDateTime endDate;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss", shape = JsonFormat.Shape.STRING)
    private LocalDateTime actualEndDate;

    private Long responsibleId;
    private String internalNotes;

    @Min(value = 1, message = "La note client doit être entre 1 et 5")
    @Max(value = 5, message = "La note client doit être entre 1 et 5")
    private Integer customerRating;

    private String customerComment;

    @NotNull(message = "Le statut de location est obligatoire")
    private String rentalStatus;

    @NotNull(message = "Le statut de paiement est obligatoire")
    private String paymentStatus;

    @DecimalMin(value = "0.0", inclusive = false, message = "Le montant total doit être supérieur à 0")
    private BigDecimal totalAmount;

    @DecimalMin(value = "0.0", message = "Le montant restant ne peut pas être négatif")
    private BigDecimal remainingAmount;

    private String paymentMethod;
    private String paymentProof;

    @DecimalMin(value = "0.0", message = "Le montant de la caution ne peut pas être négatif")
    private BigDecimal depositAmount;

    @DecimalMin(value = "0.0", message = "Le montant de caution retournée ne peut pas être négatif")
    private BigDecimal depositReturned;

    @Valid
    private List<AuthorizedDriverDto> authorizedDrivers;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss", shape = JsonFormat.Shape.STRING)
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss", shape = JsonFormat.Shape.STRING)
    private LocalDateTime updatedAt;

    private String clientName;

    @Email(message = "Format d'email invalide")
    private String clientEmail;

    private String clientPhone;
    private String vehicleBrand;
    private String vehicleModel;
    private String responsibleName;
    private Boolean isArchived = false;
}