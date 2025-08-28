package fr.norsys.renthub.backend.rentals.controller;

import fr.norsys.renthub.backend.rentals.dto.RentalDto;
import fr.norsys.renthub.backend.rentals.dto.RentalDetailDto;
import fr.norsys.renthub.backend.rentals.service.RentalService;
import fr.norsys.renthub.backend.rentals.dto.RentalExtensionRequest;
import fr.norsys.renthub.backend.rentals.dto.RentalExtensionResponse;
import fr.norsys.renthub.backend.rentals.exceptions.RentalNotFoundException;
import fr.norsys.renthub.backend.rentals.exceptions.VehicleNotAvailableException;
import fr.norsys.renthub.backend.rentals.exceptions.InvalidRentalDatesException;
import fr.norsys.renthub.backend.contracts.service.ContractService;
import fr.norsys.renthub.backend.contracts.dto.ContractDto;
import fr.norsys.renthub.backend.rentals.service.VehicleRentalSyncService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;
import fr.norsys.renthub.backend.rentals.dto.StatusUpdateRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Objects;

import fr.norsys.renthub.backend.invoices.service.InvoiceService;
import fr.norsys.renthub.backend.invoices.dto.InvoiceDto;
import fr.norsys.renthub.backend.invoices.exceptions.InvoiceGenerationException;

@RestController
@RequestMapping("/v1/api/rental")
@CrossOrigin(origins = "*")
public class RentalController {

    @Autowired
    private RentalService rentalService;

    @Autowired
    private InvoiceService invoiceService;

    @Autowired
    private ContractService contractService;

    @Autowired
    private VehicleRentalSyncService vehicleRentalSyncService;

    @GetMapping
    public ResponseEntity<List<RentalDto>> getAllRentals() {
        List<RentalDto> rentals = rentalService.getAllRentals();
        return ResponseEntity.ok(rentals);
    }

    @GetMapping("/{id}")
    public ResponseEntity<RentalDto> getRentalById(@PathVariable Long id) {
        try {
            RentalDto rental = rentalService.getRentalById(id);
            return ResponseEntity.ok(rental);
        } catch (RentalNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/{id}/detail")
    public ResponseEntity<RentalDetailDto> getRentalDetailById(@PathVariable Long id) {
        try {
            RentalDetailDto rentalDetail = rentalService.getRentalDetailById(id);
            return ResponseEntity.ok(rentalDetail);
        } catch (RentalNotFoundException e) {
            return ResponseEntity.notFound().build();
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
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateRental(@PathVariable Long id, @RequestBody RentalDto rentalDto) {
        try {
            String validationError = validateRentalDtoForUpdate(rentalDto);
            if (validationError != null) {
                return ResponseEntity.badRequest().body(validationError);
            }

            RentalDto oldRental = rentalService.getRentalById(id);
            Long oldVehicleId = oldRental.getVehicleId();
            Long newVehicleId = rentalDto.getVehicleId();
            boolean vehicleChanged = !Objects.equals(oldVehicleId, newVehicleId);

            RentalDto updatedRental = rentalService.updateRental(id, rentalDto);

            if (vehicleChanged && vehicleRentalSyncService != null) {
                try {
                    vehicleRentalSyncService.syncVehicleStatusAfterRentalChange(
                            oldVehicleId,
                            newVehicleId,
                            rentalDto.getRentalStatus()
                    );

                       } catch (Exception e) {

                }
            }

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
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteRental(@PathVariable Long id) {
        try {
            rentalService.deleteRental(id);
            return ResponseEntity.noContent().build();
        } catch (RentalNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/client/{clientId}")
    public ResponseEntity<List<RentalDto>> getRentalsByClientId(@PathVariable Long clientId) {
        List<RentalDto> rentals = rentalService.getRentalsByClientId(clientId);
        return ResponseEntity.ok(rentals);
    }

    @GetMapping("/vehicle/{vehicleId}")
    public ResponseEntity<List<RentalDto>> getRentalsByVehicleId(@PathVariable Long vehicleId) {
        List<RentalDto> rentals = rentalService.getRentalsByVehicleId(vehicleId);
        return ResponseEntity.ok(rentals);
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<List<RentalDto>> getRentalsByStatus(@PathVariable String status) {
        List<RentalDto> rentals = rentalService.getRentalsByStatus(status);
        return ResponseEntity.ok(rentals);
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<?> cancelRental(@PathVariable Long id, @RequestBody RentalDto rentalDto) {
        RentalDto cancelledRental = rentalService.cancelRental(id, rentalDto.getCancellationReason());
        return ResponseEntity.ok(Map.of(
                "message", "Rental cancelled successfully.",
                "success", true,
                "rental", cancelledRental
        ));
    }

    @PutMapping("/{id}/extend")
    public ResponseEntity<?> extendRental(@PathVariable Long id, @RequestBody RentalExtensionRequest request) {
        try {
            RentalExtensionResponse response = rentalService.extendRental(id, request);
            return ResponseEntity.ok(response);
        } catch (RentalNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(createErrorResponse(e.getMessage()));
        } catch (InvalidRentalDatesException | VehicleNotAvailableException e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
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
        }
    }

    @GetMapping("/archived")
    public ResponseEntity<List<RentalDto>> getArchivedRentals() {
        List<RentalDto> archivedRentals = rentalService.getArchivedRentals();
        return ResponseEntity.ok(archivedRentals);
    }

    @GetMapping("/current")
    public ResponseEntity<List<RentalDto>> getCurrentRentals() {
        List<RentalDto> currentRentals = rentalService.getCurrentRentals();
        return ResponseEntity.ok(currentRentals);
    }

    @GetMapping("/archived/count")
    public ResponseEntity<Long> getArchivedRentalsCount() {
        Long count = rentalService.getArchivedRentalsCount();
        return ResponseEntity.ok(count);
    }

    @GetMapping("/current/count")
    public ResponseEntity<Long> getCurrentRentalsCount() {
        Long count = rentalService.getCurrentRentalsCount();
        return ResponseEntity.ok(count);
    }

    @PutMapping("/status")
    public ResponseEntity<?> updateRentalStatus(@Valid @RequestBody StatusUpdateRequest request) {
        try {
            RentalDto updated = rentalService.updateRentalStatus(request);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Status updated successfully",
                    "rental", updated
            ));
        } catch (RentalNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                    "success", false,
                    "message", e.getMessage()
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", e.getMessage()
            ));
        }
    }

    @PostMapping("/{id}/generate-contract")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ContractDto> generateContract(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.CREATED).body(contractService.generateForRental(id));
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

    @PostMapping("/{id}/generate-invoice")
    public ResponseEntity<?> generateInvoiceForRental(@PathVariable Long id) {
        try {
            rentalService.getRentalById(id);

            InvoiceDto invoice = invoiceService.generateInvoiceForRental(id, null);

            return ResponseEntity.status(HttpStatus.CREATED).body(createSuccessResponse(
                    "Invoice generated successfully for rental", invoice));
        } catch (RentalNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (InvoiceGenerationException e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Failed to generate invoice: " + e.getMessage()));
        }
    }

    @PostMapping("/check-overlap")
    public ResponseEntity<?> checkRentalOverlap(@RequestBody RentalDto rentalDto) {
        try {
            boolean hasOverlap = rentalService.checkRentalOverlap(rentalDto);
            String message = hasOverlap ? "This vehicle is already rented for this period" : null;

            Map<String, Object> responseBody = new HashMap<>();
            responseBody.put("hasOverlap", hasOverlap);
            responseBody.put("message", message);

            return ResponseEntity.ok(responseBody);
        } catch (Exception e) {
            Map<String, Object> errorBody = new HashMap<>();
            errorBody.put("hasOverlap", false);
            errorBody.put("message", e.getMessage());

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorBody);
        }
    }

    @GetMapping("/active/count")
    public ResponseEntity<Long> getActiveRentalsCount() {
        Long count = rentalService.getActiveRentalsCount();
        return ResponseEntity.ok(count);
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportRentalsToExcel() {
        try {
            byte[] excelBytes = rentalService.exportRentalsToExcel();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
            headers.setContentDispositionFormData("attachment", "rentals.xlsx");
            headers.setCacheControl("must-revalidate, post-check=0, pre-check=0");

            return new ResponseEntity<>(excelBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
