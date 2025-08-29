package fr.norsys.renthub.backend.maintenances.controller;

import fr.norsys.renthub.backend.maintenances.dto.MaintenanceDto;
import fr.norsys.renthub.backend.maintenances.dto.PaymentDocumentDto;
import fr.norsys.renthub.backend.maintenances.enums.DocumentType;
import fr.norsys.renthub.backend.maintenances.enums.MaintenanceStatus;
import fr.norsys.renthub.backend.maintenances.exceptions.MaintenanceVehicleConflictException;
import fr.norsys.renthub.backend.maintenances.model.Maintenance;
import fr.norsys.renthub.backend.maintenances.repository.MaintenanceRepository;
import fr.norsys.renthub.backend.maintenances.service.MaintenanceService;
import fr.norsys.renthub.backend.providers.dto.ProviderDto;
import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.enums.VehicleStatus;
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import fr.norsys.renthub.backend.vehicles.repository.VehicleRepository;
import fr.norsys.renthub.backend.vehicles.service.VehicleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/v1/api/maintenance")
@RequiredArgsConstructor
public class MaintenanceController {

    private final MaintenanceService maintenanceService;
    private final VehicleService vehicleService;
    private final VehicleRepository vehicleRepository;
    private final MaintenanceRepository maintenanceRepository;
    private final ModelMapper modelMapper;

    @PostMapping("/save")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MaintenanceDto> saveMaintenance(@Valid @RequestBody MaintenanceDto maintenanceDto) {
        try {
            MaintenanceDto savedMaintenance = maintenanceService.saveMaintenance(maintenanceDto);
            return ResponseEntity.status(HttpStatus.CREATED).body(savedMaintenance);
        } catch (MaintenanceVehicleConflictException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
        }
    }

    @GetMapping("/{maintenanceId}/vehicles")
    public ResponseEntity<List<VehicleDto>> getVehiclesByMaintenance(@PathVariable Long maintenanceId) {
        List<Vehicle> vehicles = maintenanceService.getVehiclesByMaintenanceId(maintenanceId);
        List<VehicleDto> vehicleDtos = vehicles.stream()
                .map(vehicle -> modelMapper.map(vehicle, VehicleDto.class))
                .collect(Collectors.toList());
        return ResponseEntity.ok(vehicleDtos);
    }

    @GetMapping("/{maintenanceId}/providers")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<List<ProviderDto>> getMaintenanceProviders(@PathVariable Long maintenanceId) {
        List<ProviderDto> providers = maintenanceService.getMaintenanceProviders(maintenanceId);
        return ResponseEntity.ok(providers);
    }

    @GetMapping("/vehicle/{vehicleId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<List<MaintenanceDto>> getMaintenancesByVehicleId(@PathVariable Long vehicleId) {
        List<MaintenanceDto> maintenances = maintenanceService.getMaintenancesByVehicleId(vehicleId);
        return ResponseEntity.ok(maintenances);
    }

    @GetMapping("/vehicle/{vehicleId}/active")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<List<MaintenanceDto>> getActiveMaintenancesByVehicleId(@PathVariable Long vehicleId) {
        List<MaintenanceDto> activeMaintenances = maintenanceService.getActiveMaintenancesForVehicle(vehicleId);
        return ResponseEntity.ok(activeMaintenances);
    }

    @GetMapping("/list")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<List<MaintenanceDto>> getAllMaintenances() {
        List<MaintenanceDto> maintenances = maintenanceService.getAllMaintenances();
        return ResponseEntity.ok(maintenances);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<MaintenanceDto> getMaintenanceById(@PathVariable Long id) {
        MaintenanceDto maintenance = maintenanceService.getMaintenanceById(id);
        return ResponseEntity.ok(maintenance);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteMaintenance(@PathVariable Long id) {
        maintenanceService.deleteMaintenance(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{maintenanceId}/payment-documents")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PaymentDocumentDto> uploadPaymentDocument(
            @PathVariable Long maintenanceId,
            @RequestParam("file") MultipartFile file,
            @RequestParam("documentType") DocumentType documentType) {

        PaymentDocumentDto uploadedDocument = maintenanceService.uploadPaymentDocument(maintenanceId, file, documentType);
        return ResponseEntity.status(HttpStatus.CREATED).body(uploadedDocument);
    }

    @GetMapping("/{maintenanceId}/payment-documents")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<List<PaymentDocumentDto>> getPaymentDocuments(@PathVariable Long maintenanceId) {
        List<PaymentDocumentDto> documents = maintenanceService.getPaymentDocuments(maintenanceId);
        return ResponseEntity.ok(documents);
    }

    @GetMapping("/payment-documents/{documentId}/download")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<Resource> downloadPaymentDocument(@PathVariable Long documentId) {
        Resource resource = maintenanceService.downloadPaymentDocument(documentId);
        PaymentDocumentDto document = maintenanceService.getPaymentDocumentById(documentId);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(document.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + document.getOriginalFileName() + "\"")
                .body(resource);
    }

    @DeleteMapping("/payment-documents/{documentId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deletePaymentDocument(@PathVariable Long documentId) {
        maintenanceService.deletePaymentDocument(documentId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/update/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MaintenanceDto> updateMaintenance(@PathVariable Long id, @Valid @RequestBody MaintenanceDto maintenanceDto) {
        try {
            MaintenanceDto updatedMaintenance = maintenanceService.updateMaintenance(id, maintenanceDto);
            return ResponseEntity.ok(updatedMaintenance);
        } catch (MaintenanceVehicleConflictException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
        }
    }

    @PostMapping("/sync/all-vehicle-statuses")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> syncAllVehicleMaintenanceStatuses() {
        try {
            Map<String, Object> syncResult = vehicleService.syncAllVehicleStatuses();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Global vehicle-maintenance synchronization completed");
            response.put("sync_details", syncResult);
            response.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error during global synchronization: " + e.getMessage());
            response.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @GetMapping("/report/status-consistency")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<Map<String, Object>> getStatusConsistencyReport() {
        try {
            List<Vehicle> allVehicles = vehicleRepository.findByIsArchivedFalse();
            List<Map<String, Object>> inconsistencies = new ArrayList<>();
            int totalVehicles = allVehicles.size();
            int consistentCount = 0;

            for (Vehicle vehicle : allVehicles) {
                VehicleStatus currentStatus = vehicle.getStatus();
                List<Maintenance> activeMaintenances = getActiveMaintenancesForVehicle(vehicle.getId());

                boolean shouldBeInMaintenance = !activeMaintenances.isEmpty();
                boolean isInMaintenance = currentStatus == VehicleStatus.MAINTENANCE;

                if (shouldBeInMaintenance != isInMaintenance) {
                    Map<String, Object> inconsistency = new HashMap<>();
                    inconsistency.put("vehicleId", vehicle.getId());
                    inconsistency.put("plateNumber", vehicle.getPlateNumber());
                    inconsistency.put("currentStatus", currentStatus);
                    inconsistency.put("expectedStatus", shouldBeInMaintenance ? VehicleStatus.MAINTENANCE : VehicleStatus.AVAILABLE);
                    inconsistency.put("activeMaintenances", activeMaintenances.size());
                    inconsistency.put("reason", shouldBeInMaintenance ?
                            "Vehicle should be in MAINTENANCE (has active maintenances)" :
                            "Vehicle should not be in MAINTENANCE (no active maintenances)");
                    inconsistencies.add(inconsistency);
                } else {
                    consistentCount++;
                }
            }

            Map<String, Object> report = new HashMap<>();
            report.put("total_vehicles", totalVehicles);
            report.put("consistent_vehicles", consistentCount);
            report.put("inconsistent_vehicles", inconsistencies.size());
            report.put("consistency_percentage", totalVehicles > 0 ? (consistentCount * 100.0 / totalVehicles) : 100.0);
            report.put("inconsistencies", inconsistencies);
            report.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.ok(report);

        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Failed to generate consistency report: " + e.getMessage());
            error.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    private List<Maintenance> getActiveMaintenancesForVehicle(Long vehicleId) {
        List<Maintenance> allMaintenances = maintenanceRepository.findByVehicleId(vehicleId);

        return allMaintenances.stream()
                .filter(maintenance ->
                        maintenance.getStatus() == MaintenanceStatus.SCHEDULED ||
                                maintenance.getStatus() == MaintenanceStatus.IN_PROGRESS)
                .collect(Collectors.toList());
    }

    @PostMapping("/validate-vehicle-conflicts")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> validateVehicleConflicts(@Valid @RequestBody MaintenanceDto maintenanceDto) {
        Map<String, Object> response = new HashMap<>();

        try {
            maintenanceService.validateMaintenanceConflicts(maintenanceDto);

            response.put("valid", true);
            response.put("message", "No conflicts detected");
            response.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.ok(response);

        } catch (MaintenanceVehicleConflictException e) {
            response.put("valid", false);
            response.put("message", e.getMessage());
            response.put("conflict_type", "RENTAL_CONFLICT");
            response.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.status(HttpStatus.CONFLICT).body(response);

        } catch (Exception e) {
            response.put("valid", false);
            response.put("message", "Error validating conflicts: " + e.getMessage());
            response.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @GetMapping("/active")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<List<MaintenanceDto>> getAllActiveMaintenances() {
        List<MaintenanceDto> activeMaintenances = maintenanceService.getAllActiveMaintenances();
        return ResponseEntity.ok(activeMaintenances);
    }

    @GetMapping("/archived")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<List<MaintenanceDto>> getAllArchivedMaintenances() {
        List<MaintenanceDto> archivedMaintenances = maintenanceService.getAllArchivedMaintenances();
        return ResponseEntity.ok(archivedMaintenances);
    }

    @PutMapping("/{id}/archive")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MaintenanceDto> archiveMaintenance(@PathVariable Long id) {
        MaintenanceDto archivedMaintenance = maintenanceService.archiveMaintenance(id);
        return ResponseEntity.ok(archivedMaintenance);
    }

    @PutMapping("/{id}/restore")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MaintenanceDto> restoreMaintenance(@PathVariable Long id) {
        MaintenanceDto restoredMaintenance = maintenanceService.restoreMaintenance(id);
        return ResponseEntity.ok(restoredMaintenance);
    }

    @DeleteMapping("/{id}/permanent")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> permanentDeleteMaintenance(@PathVariable Long id) {
        try {
            maintenanceService.permanentDeleteMaintenance(id);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Maintenance permanently deleted");
            response.put("maintenanceId", id);
            response.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error during permanent deletion: " + e.getMessage());
            response.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
    @GetMapping("/export")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<byte[]> exportMaintenancesToExcel(@RequestParam(defaultValue = "current") String mode) {
        try {
            byte[] excelData = maintenanceService.exportMaintenancesToExcel(mode);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentDispositionFormData("attachment",
                    (mode.equals("archived") ? "maintenances_archivees_" : "maintenances_") +
                            LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")) + ".xlsx");

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(excelData);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}