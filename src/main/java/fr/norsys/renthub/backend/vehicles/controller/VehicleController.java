package fr.norsys.renthub.backend.vehicles.controller;

import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.service.VehicleService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
@RequestMapping("/v1/api/vehicle")
@RequiredArgsConstructor
public class VehicleController {

    private final VehicleService vehicleService;

    @PostMapping("/save")
    public ResponseEntity<VehicleDto> saveVehicle(@RequestBody VehicleDto vehicleDto) {
        VehicleDto savedVehicle = vehicleService.saveVehicle(vehicleDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedVehicle);
    }

    @GetMapping("/{id}")
    public ResponseEntity<VehicleDto> getVehicleById(@PathVariable Long id) {
        VehicleDto vehicle = vehicleService.getVehicleById(id);
        return ResponseEntity.ok(vehicle);
    }

    @PutMapping("/{id}/restore")
    public ResponseEntity<VehicleDto> restoreVehicle(@PathVariable Long id) {
        try {
            VehicleDto restoredVehicle = vehicleService.restoreVehicle(id);
            return ResponseEntity.ok(restoredVehicle);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    @GetMapping("/check-plate-number")
    public ResponseEntity<Boolean> checkPlateNumberExists(@RequestParam String plateNumber) {
        boolean exists = vehicleService.isPlateNumberExists(plateNumber);
        return ResponseEntity.ok(exists);
    }

    @GetMapping("/check-plate-number/{vehicleId}")
    public ResponseEntity<Boolean> checkPlateNumberExistsForOtherVehicle(
            @RequestParam String plateNumber,
            @PathVariable Long vehicleId) {
        boolean exists = vehicleService.isPlateNumberExistsForOtherVehicle(plateNumber, vehicleId);
        return ResponseEntity.ok(exists);
    }
}
