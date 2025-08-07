package fr.norsys.renthub.backend.rentals.controller;

import fr.norsys.renthub.backend.rentals.dto.RentalDto;
import fr.norsys.renthub.backend.rentals.dto.RentalDetailDto;
import fr.norsys.renthub.backend.rentals.service.RentalService;
import fr.norsys.renthub.backend.rentals.exceptions.RentalNotFoundException;
import fr.norsys.renthub.backend.rentals.exceptions.VehicleNotAvailableException;
import fr.norsys.renthub.backend.rentals.exceptions.InvalidRentalDatesException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

@RestController
@RequestMapping("/v1/api/rental")
@CrossOrigin(origins = "*")
public class RentalController {

    @Autowired
    private RentalService rentalService;

    @GetMapping
    public ResponseEntity<List<RentalDto>> getAllRentals() {
        try {
            List<RentalDto> rentals = rentalService.getAllRentals();
            return ResponseEntity.ok(rentals);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<RentalDto> getRentalById(@PathVariable Long id) {
        try {
            RentalDto rental = rentalService.getRentalById(id);
            return ResponseEntity.ok(rental);
        } catch (RentalNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/{id}/detail")
    public ResponseEntity<RentalDetailDto> getRentalDetailById(@PathVariable Long id) {
        try {
            RentalDetailDto rentalDetail = rentalService.getRentalDetailById(id);
            return ResponseEntity.ok(rentalDetail);
        } catch (RentalNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping
    public ResponseEntity<?> createRental(@Valid @RequestBody RentalDto rentalDto) {
        try {

            String validationError = validateRentalDto(rentalDto);
            if (validationError != null) {
                return ResponseEntity.badRequest().body(validationError);
            }

            RentalDto createdRental = rentalService.createRental(rentalDto);
            return ResponseEntity.status(HttpStatus.CREATED).body(createdRental);

        } catch (VehicleNotAvailableException e) {
            return ResponseEntity.badRequest().body("Vehicle not available: " + e.getMessage());
        } catch (InvalidRentalDatesException e) {
            return ResponseEntity.badRequest().body("Invalid dates: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("Invalid value: " + e.getMessage());
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Internal server error: " + e.getMessage());
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateRental(@PathVariable Long id, @Valid @RequestBody RentalDto rentalDto) {
        try {
            String validationError = validateRentalDtoForUpdate(rentalDto);
            if (validationError != null) {
                return ResponseEntity.badRequest().body(validationError);
            }

            RentalDto updatedRental = rentalService.updateRental(id, rentalDto);
            return ResponseEntity.ok(updatedRental);

        } catch (RentalNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (VehicleNotAvailableException e) {
            return ResponseEntity.badRequest().body("Vehicle not available: " + e.getMessage());
        } catch (InvalidRentalDatesException e) {
            return ResponseEntity.badRequest().body("Invalid dates: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("Invalid value: " + e.getMessage());
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Internal server error");
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteRental(@PathVariable Long id) {
        try {
            rentalService.deleteRental(id);
            return ResponseEntity.noContent().build();
        } catch (RentalNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error during deletion");
        }
    }

    @GetMapping("/client/{clientId}")
    public ResponseEntity<List<RentalDto>> getRentalsByClientId(@PathVariable Long clientId) {
        try {
            List<RentalDto> rentals = rentalService.getRentalsByClientId(clientId);
            return ResponseEntity.ok(rentals);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    @GetMapping("/vehicle/{vehicleId}")
    public ResponseEntity<List<RentalDto>> getRentalsByVehicleId(@PathVariable Long vehicleId) {
        try {
            List<RentalDto> rentals = rentalService.getRentalsByVehicleId(vehicleId);
            return ResponseEntity.ok(rentals);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<?> getRentalsByStatus(@PathVariable String status) {
        try {
            List<RentalDto> rentals = rentalService.getRentalsByStatus(status);
            return ResponseEntity.ok(rentals);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("Invalid status: " + e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Internal server error");
        }
    }

    @PutMapping("/{id}/archive")
    public ResponseEntity<?> archiveRental(@PathVariable Long id) {
        try {
            rentalService.archiveRental(id);
            return ResponseEntity.ok().body(createSuccessResponse("Rental archived successfully", null));
        } catch (RentalNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(createErrorResponse("Error while archiving: " + e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Internal server error"));
        }
    }

    @PutMapping("/{id}/restore")
    public ResponseEntity<?> restoreRental(@PathVariable Long id) {
        try {
            RentalDto restoredRental = rentalService.restoreRental(id);
            return ResponseEntity.ok().body(createSuccessResponse("Rental restored successfully", restoredRental));
        } catch (RentalNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(createErrorResponse("Error while restoring: " + e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Internal server error"));
        }
    }

    @GetMapping("/archived")
    public ResponseEntity<List<RentalDto>> getArchivedRentals() {
        try {
            List<RentalDto> archivedRentals = rentalService.getArchivedRentals();
            return ResponseEntity.ok(archivedRentals);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    @GetMapping("/current")
    public ResponseEntity<List<RentalDto>> getCurrentRentals() {
        try {
            List<RentalDto> currentRentals = rentalService.getCurrentRentals();
            return ResponseEntity.ok(currentRentals);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    @GetMapping("/archived/count")
    public ResponseEntity<Long> getArchivedRentalsCount() {
        try {
            Long count = rentalService.getArchivedRentalsCount();
            return ResponseEntity.ok(count);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(0L);
        }
    }

    @GetMapping("/current/count")
    public ResponseEntity<Long> getCurrentRentalsCount() {
        try {
            Long count = rentalService.getCurrentRentalsCount();
            return ResponseEntity.ok(count);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(0L);
        }
    }

    private String validateRentalDto(RentalDto rentalDto) {
        if (rentalDto.getClientId() == null) {
            return "Client ID is required";
        }
        if (rentalDto.getVehicleId() == null) {
            return "Vehicle ID is required";
        }
        if (rentalDto.getStartDate() == null) {
            return "Start date is required";
        }
        if (rentalDto.getEndDate() == null) {
            return "End date is required";
        }
        if (rentalDto.getRentalStatus() == null || rentalDto.getRentalStatus().trim().isEmpty()) {
            return "Rental status is required";
        }
        if (rentalDto.getPaymentStatus() == null || rentalDto.getPaymentStatus().trim().isEmpty()) {
            return "Payment status is required";
        }
        return null;
    }

    private String validateRentalDtoForUpdate(RentalDto rentalDto) {
        if (rentalDto.getClientId() == null) {
            return "Client ID is required";
        }
        if (rentalDto.getVehicleId() == null) {
            return "Vehicle ID is required";
        }
        if (rentalDto.getStartDate() == null) {
            return "Start date is required";
        }
        if (rentalDto.getEndDate() == null) {
            return "End date is required";
        }
        return null;
    }

    private Map<String, Object> createErrorResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        response.put("timestamp", System.currentTimeMillis());
        return response;
    }

    private Map<String, Object> createSuccessResponse(String message, Object data) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", message);
        response.put("timestamp", System.currentTimeMillis());
        if (data != null) {
            if (data instanceof RentalDto) {
                response.put("rental", data);
            } else {
                response.put("data", data);
            }
        }
        return response;
    }
}