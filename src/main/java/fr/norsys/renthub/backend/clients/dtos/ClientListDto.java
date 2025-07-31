package fr.norsys.renthub.backend.clients.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ClientListDto {
    private Long id;
    private String legalStatus;
    private String cin;
    private String passport;
    private String firstName;
    private String lastName;
    private String phone;
    private String email;
    private String taxId;
    private String tradeRegister;
    private String companyName;
    private String businessPhone;
    private String businessEmail;
    private Boolean archived;
    private LocalDateTime archivedAt;
}