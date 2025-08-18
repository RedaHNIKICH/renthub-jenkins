package fr.norsys.renthub.backend.contracts.service;

import fr.norsys.renthub.backend.contracts.dto.ContractListDto;
import fr.norsys.renthub.backend.contracts.repository.ContractRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ContractService {
    private final ContractRepository contractRepository;

    @Value("${renthub.upload.contracts-directory:uploads/contracts}")

    public List<ContractListDto> getCurrentContracts() {
        return contractRepository.findByIsArchivedFalse().stream().map(contract -> {
            ContractListDto dto = new ContractListDto();
            dto.setId(contract.getId());
            dto.setReference(contract.getReference());
            dto.setVersion(contract.getVersion());
            String authorName = contract.getAuthor() != null ? (contract.getAuthor().getFirstName() + " " + contract.getAuthor().getLastName()) : "";
            dto.setAuthorName(authorName.trim());
            dto.setCreatedAt(contract.getCreatedAt());
            return dto;
        }).collect(Collectors.toList());
    }
}


