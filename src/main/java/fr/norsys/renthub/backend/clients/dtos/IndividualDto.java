package fr.norsys.renthub.backend.clients.dtos;

import com.fasterxml.jackson.annotation.JsonInclude;
import fr.norsys.renthub.backend.clients.enums.ClientType;
import fr.norsys.renthub.backend.clients.enums.LegalStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class IndividualDto {
    private Long id;
    private LegalStatus legalStatus;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean archived;
    private LocalDateTime archivedAt;

    private String firstName;
    private String lastName;
    private LocalDate birthDate;
    private String phone;
    private String email;
    private ClientType clientType;
    private String cin;
    private String passport;
    private String address;
    private Boolean drivingLicense;
    private LocalDate licenseExpiryDate;
}