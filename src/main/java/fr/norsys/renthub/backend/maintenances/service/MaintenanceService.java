package fr.norsys.renthub.backend.maintenances.service;

import fr.norsys.renthub.backend.maintenances.dto.MaintenanceDto;
import fr.norsys.renthub.backend.maintenances.dto.PaymentDocumentDto;
import fr.norsys.renthub.backend.maintenances.enums.DocumentType;
import fr.norsys.renthub.backend.maintenances.enums.MaintenanceStatus;
import fr.norsys.renthub.backend.maintenances.exceptions.MaintenanceVehicleConflictException;
import fr.norsys.renthub.backend.maintenances.exceptions.NoProvidersAssociatedException;
import fr.norsys.renthub.backend.maintenances.exceptions.MaintenanceNotFoundException;
import fr.norsys.renthub.backend.maintenances.exceptions.InvalidMaintenanceDateException;
import fr.norsys.renthub.backend.maintenances.exceptions.VehicleInMaintenanceException;
import fr.norsys.renthub.backend.maintenances.model.Maintenance;
import fr.norsys.renthub.backend.maintenances.model.PaymentDocument;
import fr.norsys.renthub.backend.maintenances.repository.MaintenanceRepository;
import fr.norsys.renthub.backend.maintenances.repository.PaymentDocumentRepository;
import fr.norsys.renthub.backend.providers.dto.ProviderDto;
import fr.norsys.renthub.backend.providers.exceptions.ProviderNotFoundException;
import fr.norsys.renthub.backend.providers.model.Provider;
import fr.norsys.renthub.backend.providers.repository.ProviderRepository;
import fr.norsys.renthub.backend.rentals.enums.RentalStatus;
import fr.norsys.renthub.backend.rentals.model.Rental;
import fr.norsys.renthub.backend.rentals.repository.RentalRepository;
import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.enums.VehicleStatus;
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
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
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
    private final RentalRepository rentalRepository;

    public void validateMaintenanceConflicts(MaintenanceDto maintenanceDto) {
        if (maintenanceDto.getVehicles() == null || maintenanceDto.getVehicles().isEmpty()) {
            return;
        }

        for (VehicleDto vehicleDto : maintenanceDto.getVehicles()) {
            if (vehicleDto.getId() == null) continue;

            List<Rental> conflictingRentals = findConflictingRentals(vehicleDto.getId(),
                    maintenanceDto.getScheduledDate(), maintenanceDto.getEstimatedEndDate());

            if (!conflictingRentals.isEmpty()) {
                Vehicle vehicle = vehicleRepository.findById(vehicleDto.getId()).orElse(null);
                String plateNumber = vehicle != null ? vehicle.getPlateNumber() : "ID " + vehicleDto.getId();

                StringBuilder conflictDetails = new StringBuilder();
                for (Rental rental : conflictingRentals) {
                    conflictDetails.append("Rental #").append(rental.getId())
                            .append(" (").append(rental.getStartDate().toLocalDate())
                            .append(" to ").append(rental.getEndDate().toLocalDate())
                            .append("), ");
                }

                throw new MaintenanceVehicleConflictException(
                        "Cannot schedule maintenance for vehicle " + plateNumber +
                                ". This vehicle is already rented during this period. " +
                                "Conflicts detected: " + conflictDetails.toString()
                );
            }
        }
    }

    public void validateMaintenanceStatusChange(Long maintenanceId, MaintenanceStatus newStatus,
                                                List<VehicleDto> vehicles) {
        if (newStatus != MaintenanceStatus.IN_PROGRESS && newStatus != MaintenanceStatus.SCHEDULED) {
            return;
        }

        if (vehicles == null || vehicles.isEmpty()) {
            return;
        }

        for (VehicleDto vehicleDto : vehicles) {
            if (vehicleDto.getId() == null) continue;

            List<Rental> activeRentals = rentalRepository.findByVehicleId(vehicleDto.getId())
                    .stream()
                    .filter(rental -> !rental.getIsArchived() &&
                            (rental.getRentalStatus() == RentalStatus.CONFIRMED ||
                                    rental.getRentalStatus() == RentalStatus.IN_PROGRESS ||
                                    rental.getRentalStatus() == RentalStatus.OVERDUE))
                    .collect(Collectors.toList());

            if (!activeRentals.isEmpty()) {
                Vehicle vehicle = vehicleRepository.findById(vehicleDto.getId()).orElse(null);
                String plateNumber = vehicle != null ? vehicle.getPlateNumber() : "ID " + vehicleDto.getId();

                throw new MaintenanceVehicleConflictException(
                        "Cannot start maintenance for vehicle " + plateNumber +
                                ". This vehicle has active rentals."
                );
            }
        }
    }

    private List<Rental> findConflictingRentals(Long vehicleId, LocalDateTime maintenanceStart,
                                                LocalDateTime maintenanceEnd) {
        if (maintenanceStart == null) {
            return Collections.emptyList();
        }

        LocalDateTime effectiveEnd = maintenanceEnd != null ? maintenanceEnd : maintenanceStart.plusDays(1);

        List<Rental> allRentals = rentalRepository.findByVehicleId(vehicleId);

        return allRentals.stream()
                .filter(rental -> !rental.getIsArchived())
                .filter(rental -> rental.getRentalStatus() == RentalStatus.CONFIRMED ||
                        rental.getRentalStatus() == RentalStatus.IN_PROGRESS ||
                        rental.getRentalStatus() == RentalStatus.OVERDUE)
                .filter(rental -> {
                    LocalDateTime rentalStart = rental.getStartDate();
                    LocalDateTime rentalEnd = rental.getEndDate();

                    return !(effectiveEnd.isBefore(rentalStart) || maintenanceStart.isAfter(rentalEnd));
                })
                .collect(Collectors.toList());
    }

    public MaintenanceDto saveMaintenance(MaintenanceDto maintenanceDto) {
        validateMaintenanceConflicts(maintenanceDto);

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

                for (Vehicle vehicle : vehicles) {
                    if (vehicle.getStatus() != VehicleStatus.MAINTENANCE &&
                            (maintenance.getStatus() == MaintenanceStatus.SCHEDULED ||
                                    maintenance.getStatus() == MaintenanceStatus.IN_PROGRESS)) {
                        vehicle.setStatus(VehicleStatus.MAINTENANCE);
                    }
                }
                vehicleRepository.saveAll(vehicles);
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

    public MaintenanceDto updateMaintenance(Long id, MaintenanceDto maintenanceDto) {
        Maintenance existingMaintenance = maintenanceRepository.findById(id)
                .orElseThrow(() -> new MaintenanceNotFoundException("Maintenance with ID " + id + " not found"));

        validateMaintenanceConflicts(maintenanceDto);
        validateMaintenanceStatusChange(id, maintenanceDto.getStatus(), maintenanceDto.getVehicles());

        List<Vehicle> oldVehicles = new ArrayList<>(existingMaintenance.getVehicles());
        MaintenanceStatus oldStatus = existingMaintenance.getStatus();

        existingMaintenance.setName(maintenanceDto.getName());
        existingMaintenance.setDescription(maintenanceDto.getDescription());
        existingMaintenance.setTotalAmount(maintenanceDto.getTotalAmount());
        handleStatusChange(existingMaintenance, maintenanceDto);

        validateMaintenanceUpdate(existingMaintenance, maintenanceDto);

        if (maintenanceDto.getVehicles() != null && !maintenanceDto.getVehicles().isEmpty()) {
            List<Long> vehicleIds = maintenanceDto.getVehicles().stream()
                    .map(VehicleDto::getId)
                    .filter(vehicleId -> vehicleId != null)
                    .collect(Collectors.toList());

            if (!vehicleIds.isEmpty()) {
                List<Vehicle> vehicles = vehicleRepository.findAllById(vehicleIds);
                if (vehicles.size() != vehicleIds.size()) {
                    throw new VehicleNotFoundException("One or more specified vehicles do not exist");
                }

                if (existingMaintenance.getStatus() == MaintenanceStatus.SCHEDULED ||
                        existingMaintenance.getStatus() == MaintenanceStatus.IN_PROGRESS) {
                    for (Vehicle vehicle : vehicles) {
                        if (vehicle.getStatus() != VehicleStatus.MAINTENANCE) {
                            vehicle.setStatus(VehicleStatus.MAINTENANCE);
                        }
                    }
                    vehicleRepository.saveAll(vehicles);
                }

                existingMaintenance.setVehicles(vehicles);
            } else {
                existingMaintenance.setVehicles(Collections.emptyList());
            }
        } else {
            existingMaintenance.setVehicles(Collections.emptyList());
        }

        if (maintenanceDto.getProviders() != null && !maintenanceDto.getProviders().isEmpty()) {
            List<Long> providerIds = maintenanceDto.getProviders().stream()
                    .map(ProviderDto::getId)
                    .filter(providerId -> providerId != null)
                    .collect(Collectors.toList());

            if (!providerIds.isEmpty()) {
                List<Provider> providers = providerRepository.findAllById(providerIds);
                if (providers.size() != providerIds.size()) {
                    throw new ProviderNotFoundException("One or more specified providers do not exist");
                }
                existingMaintenance.setProviders(providers);
            } else {
                existingMaintenance.setProviders(Collections.emptyList());
            }
        } else {
            existingMaintenance.setProviders(Collections.emptyList());
        }

        Maintenance updatedMaintenance = maintenanceRepository.save(existingMaintenance);

        for (Vehicle oldVehicle : oldVehicles) {
            recalculateVehicleStatus(oldVehicle.getId());
        }

        if (updatedMaintenance.getVehicles() != null && !updatedMaintenance.getVehicles().isEmpty()) {
            for (Vehicle vehicle : updatedMaintenance.getVehicles()) {
                recalculateVehicleStatus(vehicle.getId());
            }
        }

        return convertToDto(updatedMaintenance);
    }

    public void deleteMaintenance(Long maintenanceId) {
        Maintenance maintenance = maintenanceRepository.findById(maintenanceId)
                .orElseThrow(() -> new MaintenanceNotFoundException("Maintenance with ID " + maintenanceId + " not found"));

        List<Vehicle> associatedVehicles = new ArrayList<>(maintenance.getVehicles());

        maintenanceRepository.delete(maintenance);

        for (Vehicle vehicle : associatedVehicles) {
            recalculateVehicleStatus(vehicle.getId());
        }
    }

    public void validateVehicleAvailableForRental(Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new VehicleNotFoundException("Vehicle with ID " + vehicleId + " not found"));

        if (vehicle.getStatus() == VehicleStatus.MAINTENANCE) {
            List<Maintenance> activeMaintenances = getActiveMaintenancesForVehicleEntity(vehicleId);
            if (!activeMaintenances.isEmpty()) {
                throw new VehicleInMaintenanceException(
                        "Cannot rent vehicle " + vehicle.getPlateNumber() +
                                " - it has " + activeMaintenances.size() + " active maintenance(s)"
                );
            }
        }
    }

    public List<MaintenanceDto> getActiveMaintenancesForVehicle(Long vehicleId) {
        List<Maintenance> maintenances = maintenanceRepository.findByVehicleIdAndNotArchived(vehicleId);

        return maintenances.stream()
                .filter(maintenance ->
                        maintenance.getStatus() == MaintenanceStatus.SCHEDULED ||
                                maintenance.getStatus() == MaintenanceStatus.IN_PROGRESS)
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    private List<Maintenance> getActiveMaintenancesForVehicleEntity(Long vehicleId) {
        List<Maintenance> maintenances = maintenanceRepository.findByVehicleIdAndNotArchived(vehicleId);

        return maintenances.stream()
                .filter(maintenance ->
                        maintenance.getStatus() == MaintenanceStatus.SCHEDULED ||
                                maintenance.getStatus() == MaintenanceStatus.IN_PROGRESS)
                .collect(Collectors.toList());
    }

    private void recalculateVehicleStatus(Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new VehicleNotFoundException("Vehicle with ID " + vehicleId + " not found"));

        VehicleStatus newStatus = calculateOptimalVehicleStatus(vehicleId);

        if (vehicle.getStatus() != newStatus) {
            vehicle.setStatus(newStatus);
            vehicleRepository.save(vehicle);
        }
    }

    private VehicleStatus calculateOptimalVehicleStatus(Long vehicleId) {
        List<Maintenance> activeMaintenances = getActiveMaintenancesForVehicleEntity(vehicleId);
        if (!activeMaintenances.isEmpty()) {
            return VehicleStatus.MAINTENANCE;
        }

        Vehicle vehicle = vehicleRepository.findById(vehicleId).orElse(null);
        if (vehicle != null && vehicle.getIsArchived()) {
            return VehicleStatus.ARCHIVED;
        }

        return VehicleStatus.AVAILABLE;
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
        if (maintenance == null) {
            throw new IllegalArgumentException("Maintenance cannot be null");
        }

        MaintenanceDto maintenanceDto = modelMapper.map(maintenance, MaintenanceDto.class);

        if (maintenance.getVehicles() != null && !maintenance.getVehicles().isEmpty()) {
            List<VehicleDto> vehicleDtos = maintenance.getVehicles().stream()
                    .map(vehicle -> modelMapper.map(vehicle, VehicleDto.class))
                    .collect(Collectors.toList());
            maintenanceDto.setVehicles(vehicleDtos);
        } else {
            maintenanceDto.setVehicles(Collections.emptyList());
        }

        if (maintenance.getProviders() != null && !maintenance.getProviders().isEmpty()) {
            List<ProviderDto> providerDtos = maintenance.getProviders().stream()
                    .map(provider -> modelMapper.map(provider, ProviderDto.class))
                    .collect(Collectors.toList());
            maintenanceDto.setProviders(providerDtos);
        } else {
            maintenanceDto.setProviders(Collections.emptyList());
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

        List<Maintenance> maintenances = maintenanceRepository.findByVehicleIdAndNotArchived(vehicleId);
        return maintenances.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<MaintenanceDto> getAllMaintenances() {
        List<Maintenance> maintenances = maintenanceRepository.findByIsArchivedFalse();
        return maintenances.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    private void validateMaintenanceUpdate(Maintenance existingMaintenance, MaintenanceDto maintenanceDto) {
        if (existingMaintenance.getStatus() == MaintenanceStatus.SCHEDULED) {
            if (existingMaintenance.getScheduledDate() == null) {
                throw new InvalidMaintenanceDateException("Scheduled date is required for SCHEDULED status");
            }
            if (existingMaintenance.getEstimatedEndDate() != null &&
                    existingMaintenance.getScheduledDate().isAfter(existingMaintenance.getEstimatedEndDate())) {
                throw new InvalidMaintenanceDateException("Scheduled date cannot be after estimated end date");
            }
        }
        if (existingMaintenance.getStatus() == MaintenanceStatus.IN_PROGRESS) {
            if (existingMaintenance.getScheduledDate() == null) {
                throw new InvalidMaintenanceDateException("Scheduled date is required for IN_PROGRESS status");
            }
            if (existingMaintenance.getScheduledDate().isAfter(LocalDateTime.now())) {
                throw new InvalidMaintenanceDateException("Scheduled date cannot be in the future for IN_PROGRESS status");
            }
        }
        if (existingMaintenance.getStatus() == MaintenanceStatus.COMPLETED) {
            if (existingMaintenance.getActualEndDate() == null) {
                throw new InvalidMaintenanceDateException("Actual end date is required for COMPLETED status");
            }
        }
    }

    private void handleStatusChange(Maintenance existingMaintenance, MaintenanceDto maintenanceDto) {
        MaintenanceStatus newStatus = maintenanceDto.getStatus();

        if (newStatus == MaintenanceStatus.CANCELLED) {
            existingMaintenance.setScheduledDate(null);
            existingMaintenance.setEstimatedEndDate(null);
            existingMaintenance.setActualEndDate(null);
        } else if (newStatus == MaintenanceStatus.COMPLETED) {
            if (maintenanceDto.getActualEndDate() == null) {
                existingMaintenance.setActualEndDate(LocalDateTime.now());
            } else {
                existingMaintenance.setActualEndDate(maintenanceDto.getActualEndDate());
            }
        } else {
            existingMaintenance.setScheduledDate(maintenanceDto.getScheduledDate());
            existingMaintenance.setEstimatedEndDate(maintenanceDto.getEstimatedEndDate());
            existingMaintenance.setActualEndDate(maintenanceDto.getActualEndDate());
        }

        existingMaintenance.setStatus(newStatus);
    }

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

    @Transactional(readOnly = true)
    public List<MaintenanceDto> getAllActiveMaintenances() {
        List<Maintenance> maintenances = maintenanceRepository.findByIsArchivedFalse();
        return maintenances.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<MaintenanceDto> getAllArchivedMaintenances() {
        List<Maintenance> maintenances = maintenanceRepository.findByIsArchivedTrue();
        return maintenances.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    public MaintenanceDto archiveMaintenance(Long id) {
        Maintenance maintenance = maintenanceRepository.findById(id)
                .orElseThrow(() -> new MaintenanceNotFoundException("Maintenance with ID " + id + " not found"));

        if (maintenance.getStatus() == MaintenanceStatus.IN_PROGRESS) {
            throw new IllegalStateException("Cannot archive maintenance that is currently in progress");
        }

        maintenance.setIsArchived(true);
        List<Vehicle> associatedVehicles = new ArrayList<>(maintenance.getVehicles());

        Maintenance archivedMaintenance = maintenanceRepository.save(maintenance);

        for (Vehicle vehicle : associatedVehicles) {
            recalculateVehicleStatus(vehicle.getId());
        }

        return convertToDto(archivedMaintenance);
    }

    public MaintenanceDto restoreMaintenance(Long id) {
        Maintenance maintenance = maintenanceRepository.findById(id)
                .orElseThrow(() -> new MaintenanceNotFoundException("Maintenance with ID " + id + " not found"));

        if (!maintenance.getIsArchived()) {
            throw new IllegalStateException("Maintenance is not archived");
        }

        maintenance.setIsArchived(false);
        List<Vehicle> associatedVehicles = new ArrayList<>(maintenance.getVehicles());

        Maintenance restoredMaintenance = maintenanceRepository.save(maintenance);

        for (Vehicle vehicle : associatedVehicles) {
            recalculateVehicleStatus(vehicle.getId());
        }

        return convertToDto(restoredMaintenance);
    }

    public void permanentDeleteMaintenance(Long id) {
        Maintenance maintenance = maintenanceRepository.findById(id)
                .orElseThrow(() -> new MaintenanceNotFoundException("Maintenance with ID " + id + " not found"));

        if (!maintenance.getIsArchived()) {
            throw new IllegalStateException("Maintenance must be archived before permanent deletion");
        }

        List<Vehicle> associatedVehicles = new ArrayList<>(maintenance.getVehicles());

        if (maintenance.getPaymentDocuments() != null && !maintenance.getPaymentDocuments().isEmpty()) {
            for (PaymentDocument document : maintenance.getPaymentDocuments()) {
                try {
                    fileStorageService.deleteFile(document.getFilePath());
                } catch (IOException e) {
                    throw new RuntimeException("Error deleting file: " + document.getFileName());
                }
            }
        }

        maintenanceRepository.delete(maintenance);

        for (Vehicle vehicle : associatedVehicles) {
            recalculateVehicleStatus(vehicle.getId());
        }
    }

    public byte[] exportMaintenancesToExcel(String mode) {
        List<Maintenance> maintenances = mode.equals("archived")
                ? maintenanceRepository.findByIsArchivedTrue()
                : maintenanceRepository.findByIsArchivedFalse();

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet(mode.equals("archived") ? "Entretiens Archivés" : "Entretiens");

            Row headerRow = sheet.createRow(0);
            String[] headers = {
                    "ID", "Nom", "Description", "Statut", "Montant Total",
                    "Date Programmée", "Date Fin Estimée", "Date Fin Réelle",
                    "Nombre de Véhicules", "Nombre de Fournisseurs",
                    "Créé le", "Modifié le"
            };

            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
            }

            int rowIndex = 1;
            for (Maintenance maintenance : maintenances) {
                Row row = sheet.createRow(rowIndex++);

                row.createCell(0).setCellValue(maintenance.getId());
                row.createCell(1).setCellValue(maintenance.getName());
                row.createCell(2).setCellValue(maintenance.getDescription() != null ? maintenance.getDescription() : "");
                row.createCell(3).setCellValue(getStatusDisplayName(maintenance.getStatus()));
                row.createCell(4).setCellValue(maintenance.getTotalAmount().doubleValue());

                row.createCell(5).setCellValue(maintenance.getScheduledDate() != null ?
                        maintenance.getScheduledDate().toString() : "");
                row.createCell(6).setCellValue(maintenance.getEstimatedEndDate() != null ?
                        maintenance.getEstimatedEndDate().toString() : "");
                row.createCell(7).setCellValue(maintenance.getActualEndDate() != null ?
                        maintenance.getActualEndDate().toString() : "");

                row.createCell(8).setCellValue(maintenance.getVehicles() != null ?
                        maintenance.getVehicles().size() : 0);
                row.createCell(9).setCellValue(maintenance.getProviders() != null ?
                        maintenance.getProviders().size() : 0);

                row.createCell(10).setCellValue(maintenance.getCreatedAt() != null ?
                        maintenance.getCreatedAt().toString() : "");
                row.createCell(11).setCellValue(maintenance.getUpdatedAt() != null ?
                        maintenance.getUpdatedAt().toString() : "");
            }

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
                workbook.write(outputStream);
                return outputStream.toByteArray();
            }

        } catch (IOException e) {
            throw new RuntimeException("Error creating Excel file", e);
        }
    }

    private String getStatusDisplayName(MaintenanceStatus status) {
        switch (status) {
            case SCHEDULED: return "Planifié";
            case IN_PROGRESS: return "En cours";
            case COMPLETED: return "Terminé";
            case CANCELLED: return "Annulé";
            default: return status.toString();
        }
    }
}