package fr.norsys.renthub.backend.maintenances.controller;

import fr.norsys.renthub.backend.maintenances.dto.MaintenanceDto;
import fr.norsys.renthub.backend.maintenances.dto.PaymentDocumentDto;
import fr.norsys.renthub.backend.maintenances.enums.DocumentType;
import fr.norsys.renthub.backend.maintenances.service.MaintenanceService;
import fr.norsys.renthub.backend.providers.dto.ProviderDto;
import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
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

import java.util.List;
import java.util.stream.Collectors;
import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import org.modelmapper.ModelMapper;

@RestController
@RequestMapping("/v1/api/maintenance")
@RequiredArgsConstructor
public class MaintenanceController {

    private final MaintenanceService maintenanceService;
    private final ModelMapper modelMapper;

    @PostMapping("/save")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MaintenanceDto> saveMaintenance(@Valid @RequestBody MaintenanceDto maintenanceDto) {
        MaintenanceDto savedMaintenance = maintenanceService.saveMaintenance(maintenanceDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedMaintenance);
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
        MaintenanceDto updatedMaintenance = maintenanceService.updateMaintenance(id, maintenanceDto);
        return ResponseEntity.ok(updatedMaintenance);
    }

}