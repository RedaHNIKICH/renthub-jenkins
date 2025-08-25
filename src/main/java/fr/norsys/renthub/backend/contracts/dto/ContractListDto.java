package fr.norsys.renthub.backend.contracts.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ContractListDto {
    private Long id;
    private String reference;
    private Integer version;
    private String authorName;
    private LocalDateTime createdAt;
    private String status;
}
