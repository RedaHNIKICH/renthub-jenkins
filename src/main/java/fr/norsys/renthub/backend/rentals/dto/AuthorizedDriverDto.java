package fr.norsys.renthub.backend.rentals.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Future;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuthorizedDriverDto {
    private Long id;

    @NotBlank(message = "Le nom du conducteur est obligatoire")
    private String driverName;

    @NotBlank(message = "Le numéro de permis est obligatoire")
    private String driverLicenseNumber;

    @Future(message = "La date d'expiration du permis doit être dans le futur")
    @JsonFormat(pattern = "yyyy-MM-dd", shape = JsonFormat.Shape.STRING)
    private LocalDate driverLicenseExpiryDate;

    private String driverPhone;

    @Email(message = "Format d'email invalide")
    private String driverEmail;
}