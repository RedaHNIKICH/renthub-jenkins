package fr.norsys.renthub.backend.maintenances.controller;

import fr.norsys.renthub.backend.maintenances.dto.MaintenanceDto;
import fr.norsys.renthub.backend.maintenances.service.MaintenanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/v1/api/maintenance")
@RequiredArgsConstructor
public class MaintenanceController {

    private final MaintenanceService maintenanceService;

    @PostMapping("/save")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MaintenanceDto> saveMaintenance(@Valid @RequestBody MaintenanceDto maintenanceDto) {
        MaintenanceDto savedMaintenance = maintenanceService.saveMaintenance(maintenanceDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedMaintenance);
    }

    @GetMapping("/vehicle/{vehicleId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<List<MaintenanceDto>> getMaintenancesByVehicleId(@PathVariable Long vehicleId) {
        List<MaintenanceDto> maintenances = maintenanceService.getMaintenancesByVehicleId(vehicleId);
        return ResponseEntity.ok(maintenances);
    }
}