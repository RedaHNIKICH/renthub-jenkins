package fr.norsys.renthub.backend.maintenances.service;

import fr.norsys.renthub.backend.maintenances.dto.MaintenanceDto;
import fr.norsys.renthub.backend.maintenances.dto.PaymentDocumentDto;
import fr.norsys.renthub.backend.maintenances.enums.DocumentType;
import fr.norsys.renthub.backend.maintenances.exceptions.MaintenanceNotFoundException;
import fr.norsys.renthub.backend.maintenances.exceptions.NoProvidersAssociatedException;
import fr.norsys.renthub.backend.maintenances.model.Maintenance;
import fr.norsys.renthub.backend.maintenances.model.PaymentDocument;
import fr.norsys.renthub.backend.maintenances.repository.MaintenanceRepository;
import fr.norsys.renthub.backend.maintenances.repository.PaymentDocumentRepository;
import fr.norsys.renthub.backend.providers.dto.ProviderDto;
import fr.norsys.renthub.backend.providers.exceptions.ProviderNotFoundException;
import fr.norsys.renthub.backend.providers.model.Provider;
import fr.norsys.renthub.backend.providers.repository.ProviderRepository;
import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.exceptions.VehicleNotFoundException;
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import fr.norsys.renthub.backend.vehicles.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class MaintenanceService {

    private final MaintenanceRepository maintenanceRepository;
    private final VehicleRepository vehicleRepository;
    private final ProviderRepository providerRepository;
    private final PaymentDocumentRepository paymentDocumentRepository;
    private final FileStorageService fileStorageService;
    private final ModelMapper modelMapper;

    public MaintenanceDto saveMaintenance(MaintenanceDto maintenanceDto) {
        Maintenance maintenance = modelMapper.map(maintenanceDto, Maintenance.class);

        if (maintenanceDto.getVehicles() != null && !maintenanceDto.getVehicles().isEmpty()) {
            List<Long> vehicleIds = maintenanceDto.getVehicles().stream()
                    .map(VehicleDto::getId)
                    .filter(id -> id != null)
                    .collect(Collectors.toList());

            if (!vehicleIds.isEmpty()) {
                List<Vehicle> vehicles = vehicleRepository.findAllById(vehicleIds);
                if (vehicles.size() != vehicleIds.size()) {
                    throw new VehicleNotFoundException("One or more specified vehicles do not exist");
                }
                maintenance.setVehicles(vehicles);
            } else {
                maintenance.setVehicles(Collections.emptyList());
            }
        } else {
            maintenance.setVehicles(Collections.emptyList());
        }

        if (maintenanceDto.getProviders() != null && !maintenanceDto.getProviders().isEmpty()) {
            List<Long> providerIds = maintenanceDto.getProviders().stream()
                    .map(ProviderDto::getId)
                    .filter(id -> id != null)
                    .collect(Collectors.toList());

            if (!providerIds.isEmpty()) {
                List<Provider> providers = providerRepository.findAllById(providerIds);
                if (providers.size() != providerIds.size()) {
                    throw new ProviderNotFoundException("One or more specified providers do not exist");
                }
                maintenance.setProviders(providers);
            } else {
                maintenance.setProviders(Collections.emptyList());
            }
        } else {
            maintenance.setProviders(Collections.emptyList());
        }

        Maintenance savedMaintenance = maintenanceRepository.save(maintenance);
        return convertToDto(savedMaintenance);
    }

    public List<Vehicle> getVehiclesByMaintenanceId(Long maintenanceId) {
        Maintenance maintenance = maintenanceRepository.findById(maintenanceId)
                .orElseThrow(() -> new MaintenanceNotFoundException("Maintenance with ID " + maintenanceId + " not found"));
        return maintenance.getVehicles();
    }

    @Transactional(readOnly = true)
    public List<ProviderDto> getMaintenanceProviders(Long maintenanceId) {
        Optional<Maintenance> maintenanceOptional = maintenanceRepository.findByIdWithProviders(maintenanceId);

        if (maintenanceOptional.isEmpty()) {
            throw new MaintenanceNotFoundException("Maintenance with ID " + maintenanceId + " not found");
        }

        Maintenance maintenance = maintenanceOptional.get();

        if (maintenance.getProviders() == null || maintenance.getProviders().isEmpty()) {
            throw new NoProvidersAssociatedException("No providers associated with maintenance ID " + maintenanceId);
        }

        return maintenance.getProviders().stream()
                .map(provider -> modelMapper.map(provider, ProviderDto.class))
                .collect(Collectors.toList());
    }

    private MaintenanceDto convertToDto(Maintenance maintenance) {
        MaintenanceDto maintenanceDto = modelMapper.map(maintenance, MaintenanceDto.class);

        if (maintenance.getVehicles() != null && !maintenance.getVehicles().isEmpty()) {
            List<VehicleDto> vehicleDtos = maintenance.getVehicles().stream()
                    .map(vehicle -> modelMapper.map(vehicle, VehicleDto.class))
                    .collect(Collectors.toList());
            maintenanceDto.setVehicles(vehicleDtos);
        }

        if (maintenance.getProviders() != null && !maintenance.getProviders().isEmpty()) {
            List<ProviderDto> providerDtos = maintenance.getProviders().stream()
                    .map(provider -> modelMapper.map(provider, ProviderDto.class))
                    .collect(Collectors.toList());
            maintenanceDto.setProviders(providerDtos);
        }

        if (maintenance.getPaymentDocuments() != null && !maintenance.getPaymentDocuments().isEmpty()) {
            List<PaymentDocumentDto> documentDtos = maintenance.getPaymentDocuments().stream()
                    .map(this::convertToPaymentDocumentDto)
                    .collect(Collectors.toList());
            maintenanceDto.setPaymentDocuments(documentDtos);
        }

        return maintenanceDto;
    }

    private PaymentDocumentDto convertToPaymentDocumentDto(PaymentDocument document) {
        PaymentDocumentDto dto = modelMapper.map(document, PaymentDocumentDto.class);
        dto.setDownloadUrl("/v1/api/maintenance/payment-documents/" + document.getId() + "/download");
        return dto;
    }

    public List<MaintenanceDto> getMaintenancesByVehicleId(Long vehicleId) {
        if (!vehicleRepository.existsById(vehicleId)) {
            throw new VehicleNotFoundException("Vehicle with id " + vehicleId + " not found");
        }

        List<Maintenance> maintenances = maintenanceRepository.findByVehicleId(vehicleId);
        return maintenances.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<MaintenanceDto> getAllMaintenances() {
        List<Maintenance> maintenances = maintenanceRepository.findAll();
        return maintenances.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public MaintenanceDto getMaintenanceById(Long id) {
        Maintenance maintenance = maintenanceRepository.findById(id)
                .orElseThrow(() -> new MaintenanceNotFoundException("Maintenance with ID " + id + " not found"));
        return convertToDto(maintenance);
    }

    public PaymentDocumentDto uploadPaymentDocument(Long maintenanceId, MultipartFile file, DocumentType documentType) {
        Maintenance maintenance = maintenanceRepository.findById(maintenanceId)
                .orElseThrow(() -> new MaintenanceNotFoundException("Maintenance with ID " + maintenanceId + " not found"));

        try {
            String filePath = fileStorageService.storeFile(file, maintenanceId);

            PaymentDocument document = PaymentDocument.builder()
                    .fileName(Paths.get(filePath).getFileName().toString())
                    .originalFileName(file.getOriginalFilename())
                    .filePath(filePath)
                    .contentType(file.getContentType())
                    .fileSize(file.getSize())
                    .documentType(documentType)
                    .maintenance(maintenance)
                    .build();

            PaymentDocument savedDocument = paymentDocumentRepository.save(document);
            return convertToPaymentDocumentDto(savedDocument);

        } catch (IOException e) {
            throw new RuntimeException("Error during file upload: " + e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public List<PaymentDocumentDto> getPaymentDocuments(Long maintenanceId) {
        List<PaymentDocument> documents = paymentDocumentRepository.findByMaintenanceId(maintenanceId);
        return documents.stream()
                .map(this::convertToPaymentDocumentDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Resource downloadPaymentDocument(Long documentId) {
        PaymentDocument document = paymentDocumentRepository.findById(documentId)
                .orElseThrow(() -> new RuntimeException("Document not found with ID: " + documentId));

        try {
            Path filePath = Paths.get(document.getFilePath()).normalize();
            Resource resource = new UrlResource(filePath.toUri());

            if (resource.exists()) {
                return resource;
            } else {
                throw new RuntimeException("File not found: " + document.getFileName());
            }
        } catch (MalformedURLException e) {
            throw new RuntimeException("File not found: " + document.getFileName());
        }
    }

    @Transactional(readOnly = true)
    public PaymentDocumentDto getPaymentDocumentById(Long documentId) {
        PaymentDocument document = paymentDocumentRepository.findById(documentId)
                .orElseThrow(() -> new RuntimeException("Document not found with ID: " + documentId));
        return convertToPaymentDocumentDto(document);
    }

    public void deletePaymentDocument(Long documentId) {
        PaymentDocument document = paymentDocumentRepository.findById(documentId)
                .orElseThrow(() -> new RuntimeException("Document not found with ID: " + documentId));

        try {
            fileStorageService.deleteFile(document.getFilePath());
            paymentDocumentRepository.delete(document);
        } catch (IOException e) {
            throw new RuntimeException("Error during file deletion: " + e.getMessage());
        }
    }
}