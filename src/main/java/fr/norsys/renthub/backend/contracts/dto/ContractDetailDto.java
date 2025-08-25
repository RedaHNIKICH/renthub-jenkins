package fr.norsys.renthub.backend.contracts.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import fr.norsys.renthub.backend.contracts.enums.ContractStatus;

@Data
public class ContractDetailDto {
    private Long id;
    private String reference;
    private Integer version;
    private String authorName;
    private LocalDateTime createdAt;
    private String fileName;
    private Boolean isArchived;
    private ContractStatus status;

    private Long rentalId;
    private LocalDateTime rentalStartDate;
    private LocalDateTime rentalEndDate;
    private BigDecimal totalAmount;

    private Long clientId;
    private String clientName;
    private String clientType;
    private String clientPhone;
    private String clientEmail;
    private String clientIdentifier;

    private String vehicleBrand;
    private String vehicleModel;
    private String vehiclePlateNumber;
    private String vehicleColor;
    private Integer vehicleYear;
}
