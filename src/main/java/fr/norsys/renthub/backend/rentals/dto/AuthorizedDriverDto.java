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

    @NotBlank(message = "Driver name is required")
    private String driverName;

    @NotBlank(message = "License number is required")
    private String driverLicenseNumber;

    @Future(message = "License expiry date must be in the future")
    @JsonFormat(pattern = "yyyy-MM-dd", shape = JsonFormat.Shape.STRING)
    private LocalDate driverLicenseExpiryDate;

    private String driverPhone;

    @Email(message = "Invalid email format")
    private String driverEmail;
}