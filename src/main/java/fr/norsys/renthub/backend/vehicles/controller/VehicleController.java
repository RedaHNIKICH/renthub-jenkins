package fr.norsys.renthub.backend.vehicles.controller;

import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.service.VehicleService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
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
import org.springframework.security.access.prepost.PreAuthorize;
import java.util.List;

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

    @GetMapping("/vehicles")
    public ResponseEntity<List<VehicleDto>> getAllVehicles() {
        List<VehicleDto> vehicles = vehicleService.getAllVehicles();
        return ResponseEntity.ok(vehicles);
    }

    @GetMapping("/plate/{plateNumber}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<VehicleDto> getVehicleByPlateNumber(@PathVariable String plateNumber) {
        VehicleDto vehicleDto = vehicleService.getVehicleByPlateNumber(plateNumber);
        return ResponseEntity.ok(vehicleDto);
    }

    @GetMapping("/{id}")
    public ResponseEntity<VehicleDto> getVehicleById(@PathVariable Long id) {
        VehicleDto vehicle = vehicleService.getVehicleById(id);
        return ResponseEntity.ok(vehicle);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteVehicle(@PathVariable Long id) {
        vehicleService.deleteVehicleById(id);
        return ResponseEntity.noContent().build();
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

    @PutMapping("/{id}")
    public ResponseEntity<VehicleDto> updateVehicle(@PathVariable Long id, @RequestBody VehicleDto vehicleDto) {
        VehicleDto updatedVehicle = vehicleService.updateVehicle(id, vehicleDto);
        return ResponseEntity.ok(updatedVehicle);
    }

    @PostMapping("/{id}/images")
    public ResponseEntity<String> uploadVehicleImages(@PathVariable Long id, @RequestParam("images") List<MultipartFile> images) {
        vehicleService.addImagesToVehicle(id, images, null);
        return ResponseEntity.ok("Images uploaded successfully");
    }
    @PostMapping("/vehicles/archive")
    public ResponseEntity<String> archiveVehicle(@RequestBody VehicleDto vehicleDto) {
        vehicleService.archiveVehicle(vehicleDto.getId());
        return ResponseEntity.ok("Vehicle archived successfully");
    }

    @GetMapping("/check-plate-number")
    public ResponseEntity<Boolean> checkPlateNumberExists(@RequestParam String plateNumber) {
        boolean exists = vehicleService.isPlateNumberExists(plateNumber);
        return ResponseEntity.ok(exists);
    }

    @GetMapping("/archived")
    public ResponseEntity<List<VehicleDto>> getArchivedVehicles() {
        return ResponseEntity.ok(vehicleService.getArchivedVehicles());
    }

    @GetMapping("/check-plate-number/{vehicleId}")
    public ResponseEntity<Boolean> checkPlateNumberExistsForOtherVehicle(
            @RequestParam String plateNumber,
            @PathVariable Long vehicleId) {
        boolean exists = vehicleService.isPlateNumberExistsForOtherVehicle(plateNumber, vehicleId);
        return ResponseEntity.ok(exists);
    }
    @GetMapping("/current")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<List<VehicleDto>> getCurrentVehicles() {
        List<VehicleDto> currentVehicles = vehicleService.getCurrentVehicles();
        return ResponseEntity.ok(currentVehicles);
    }
}
