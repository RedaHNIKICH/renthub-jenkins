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
public class ClientDto {
    private Long id;
    private LegalStatus legalStatus;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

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

    private String companyName;
    private String taxId;
    private String tradeRegister;
    private String headquartersAddress;
    private String businessPhone;
    private String businessEmail;
    private String legalRepresentativeName;
    private String representativePosition;
    private String contactPhone;
    private String contactEmail;
}
