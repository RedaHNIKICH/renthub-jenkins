package fr.norsys.renthub.backend.contracts.service;

import fr.norsys.renthub.backend.contracts.dto.ContractDto;
import fr.norsys.renthub.backend.contracts.dto.ContractListDto;
import fr.norsys.renthub.backend.contracts.dto.ContractDetailDto;
import fr.norsys.renthub.backend.contracts.enums.ContractStatus;
import fr.norsys.renthub.backend.contracts.model.Contract;
import fr.norsys.renthub.backend.contracts.repository.ContractRepository;
import fr.norsys.renthub.backend.rentals.model.Rental;
import fr.norsys.renthub.backend.rentals.repository.RentalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
@RequiredArgsConstructor
public class ContractService {
    private final ContractRepository contractRepository;
    private final RentalRepository rentalRepository;
    private final TemplateEngine templateEngine;

    @Value("${renthub.upload.contracts-directory:uploads/contracts}")
    private String contractsDirectory;

    public ContractDto getById(Long id) {
        Contract contract = contractRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Contract not found"));
        ContractDto dto = new ContractDto();
        dto.setId(contract.getId());
        dto.setReference(contract.getReference());
        dto.setVersion(contract.getVersion());
        String authorName = contract.getAuthor() != null ? (contract.getAuthor().getFirstName() + " " + contract.getAuthor().getLastName()) : "";
        dto.setAuthorName(authorName.trim());
        dto.setCreatedAt(contract.getCreatedAt());
        dto.setFileName(contract.getFileName());
        dto.setIsArchived(contract.getIsArchived());
        return dto;
    }

    public ContractDetailDto getContractDetailById(Long id) {
        Contract contract = contractRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Contract not found"));
        
        ContractDetailDto dto = new ContractDetailDto();
        dto.setId(contract.getId());
        dto.setReference(contract.getReference());
        dto.setVersion(contract.getVersion());
        String authorName = contract.getAuthor() != null ? (contract.getAuthor().getFirstName() + " " + contract.getAuthor().getLastName()) : "";
        dto.setAuthorName(authorName.trim());
        dto.setCreatedAt(contract.getCreatedAt());
        dto.setFileName(contract.getFileName());
        dto.setIsArchived(contract.getIsArchived());
        dto.setStatus(contract.getStatus());
        
        if (contract.getRental() != null) {
            Rental rental = contract.getRental();
            dto.setRentalId(rental.getId());
            dto.setRentalStartDate(rental.getStartDate());
            dto.setRentalEndDate(rental.getEndDate());
            dto.setTotalAmount(rental.getTotalAmount());
            
            if (rental.getClient() != null) {
                var client = rental.getClient();
                dto.setClientId(client.getId());
                
                String name = "";
                String phone = "";
                String email = "";
                String identifier = "";
                
                if (client instanceof fr.norsys.renthub.backend.clients.model.Individual) {
                    var individual = (fr.norsys.renthub.backend.clients.model.Individual) client;
                    name = (individual.getFirstName() != null ? individual.getFirstName() + " " : "") + 
                           (individual.getLastName() != null ? individual.getLastName() : "");
                    phone = individual.getPhone();
                    email = individual.getEmail();
                    identifier = individual.getCin() != null ? individual.getCin() : individual.getPassport();
                } else if (client instanceof fr.norsys.renthub.backend.clients.model.LegalEntity) {
                    var legalEntity = (fr.norsys.renthub.backend.clients.model.LegalEntity) client;
                    name = legalEntity.getCompanyName();
                    phone = legalEntity.getBusinessPhone();
                    email = legalEntity.getBusinessEmail();
                    identifier = legalEntity.getTaxId() != null ? legalEntity.getTaxId() : legalEntity.getTradeRegister();
                }
                
                dto.setClientName(name.trim());
                dto.setClientType(client.getLegalStatus() != null ? client.getLegalStatus().name() : null);
                dto.setClientPhone(phone);
                dto.setClientEmail(email);
                dto.setClientIdentifier(identifier);
            }
            
            if (rental.getVehicle() != null) {
                var vehicle = rental.getVehicle();
                dto.setVehicleBrand(vehicle.getBrand());
                dto.setVehicleModel(vehicle.getModel() != null ? vehicle.getModel().toString() : null);
                dto.setVehiclePlateNumber(vehicle.getPlateNumber());
                dto.setVehicleColor(vehicle.getColor());
                dto.setVehicleYear(vehicle.getAcquisitionDate() != null ? vehicle.getAcquisitionDate().getYear() + 1900 : null);
            }
        }
        
        return dto;
    }

    public ContractDto generateForRental(Long rentalId) {
        Rental rental = rentalRepository.findById(rentalId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Rental not found"));
        Contract contract = new Contract();
        contract.setRental(rental);
        contract.setReference(buildUniqueReference(rental));
        contract.setVersion(nextVersionForRental(rentalId));
        contract.setAuthor(rental.getResponsible());
        String fileName = contract.getReference() + ".pdf";
        String filePath = Path.of(contractsDirectory, fileName).toString();
        renderContractPdfToFile(rental, filePath);
        contract.setFileName(fileName);
        contract.setFilePath(filePath);
        contract.setStatus(ContractStatus.ACTIVE);
        Contract saved = contractRepository.save(contract);
        return getById(saved.getId());
    }

    public void cancelContractsForRental(Long rentalId) {
        List<Contract> contracts = contractRepository.findByRentalIdAndIsArchivedFalse(rentalId);
        for (Contract c : contracts) {
            c.setStatus(ContractStatus.CANCELLED);
            contractRepository.save(c);
        }
    }

    private int nextVersionForRental(Long rentalId) {
        List<Contract> list = contractRepository.findByRentalIdAndIsArchivedFalse(rentalId);
        return list.size() + 1;
    }

    private String buildUniqueReference(Rental rental) {
        String base = "RENT-" + rental.getStartDate().getYear() + "-" + rental.getId();
        String ref = base;
        int attempt = 1;
        while (contractRepository.findByReference(ref).isPresent()) {
            ref = base + "-v" + (++attempt);
        }
        return ref;
    }

    private void renderContractPdfToFile(Rental rental, String outputPath) {
        try {
            Context context = new Context();
            context.setVariable("rental", rental);
            String html = templateEngine.process("contract", context);
            Files.createDirectories(Path.of(contractsDirectory));

            java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.withHtmlContent(html, "");
            builder.toStream(baos);
            builder.run();

            byte[] pdfBytes = baos.toByteArray();
            if (pdfBytes.length < 4 || pdfBytes[0] != '%' || pdfBytes[1] != 'P' || pdfBytes[2] != 'D' || pdfBytes[3] != 'F') {
                throw new RuntimeException("Generated file is not a valid PDF");
            }
            try (java.io.OutputStream os = Files.newOutputStream(Path.of(outputPath))) {
                os.write(pdfBytes);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to render contract PDF", e);
        }
    }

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

    public ResponseEntity<byte[]> downloadContractFile(Long contractId) throws IOException, IOException {
        Contract contract = contractRepository.findById(contractId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Contract not found"));
        Path filePath = Path.of(contract.getFilePath());
        if (!Files.exists(filePath)) {
            throw new ResponseStatusException(NOT_FOUND, "File not found");
        }
        byte[] fileBytes = Files.readAllBytes(filePath);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment", contract.getFileName());
        headers.setContentLength(fileBytes.length);
        return ResponseEntity.ok().headers(headers).body(fileBytes);
    }
    public void archiveContract(Long contractId) {
        Contract contract = contractRepository.findById(contractId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Contract not found"));
        contract.setIsArchived(true);
        contract.setArchivedAt(LocalDateTime.now());
        contractRepository.save(contract);
    }

    public List<ContractListDto> getArchivedContracts() {
        return contractRepository.findByIsArchivedTrue().stream().map(contract -> {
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

    public void restoreContract(Long contractId) {
        Contract contract = contractRepository.findById(contractId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Contract not found"));
        contract.setIsArchived(false);
        contract.setArchivedAt(null);
        contract.setStatus(ContractStatus.ACTIVE);
        contractRepository.save(contract);
    }

    public void deleteContract(Long contractId) {
        Contract contract = contractRepository.findById(contractId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Contract not found"));
        contractRepository.delete(contract);
    }

    public long countContracts() {
        return contractRepository.countByIsArchivedFalse();
    }

    public long countArchivedContracts() {
        return contractRepository.countByIsArchivedTrue();
    }

    public List<ContractListDto> getContractsByRentalId(Long rentalId) {
        return contractRepository.findByRentalIdAndIsArchivedFalse(rentalId).stream().map(contract -> {
            ContractListDto dto = new ContractListDto();
            dto.setId(contract.getId());
            dto.setReference(contract.getReference());
            dto.setVersion(contract.getVersion());
            String authorName = contract.getAuthor() != null ? (contract.getAuthor().getFirstName() + " " + contract.getAuthor().getLastName()) : "";
            dto.setAuthorName(authorName.trim());
            dto.setCreatedAt(contract.getCreatedAt());
            dto.setStatus(contract.getStatus() != null ? contract.getStatus().name() : null);
            return dto;
        }).collect(Collectors.toList());
    }
}
