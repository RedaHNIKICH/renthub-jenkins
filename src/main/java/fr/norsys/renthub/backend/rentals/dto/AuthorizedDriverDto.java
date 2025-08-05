package fr.norsys.renthub.backend.rentals.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuthorizedDriverDto {
    private Long id;
    private String driverName;
    private String driverLicenseNumber;
    private LocalDateTime driverLicenseExpiryDate;
    private String driverPhone;
    private String driverEmail;
} 