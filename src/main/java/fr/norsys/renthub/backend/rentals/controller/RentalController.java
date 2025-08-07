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
import org.springframework.web.bind.annotation.*;
import lombok.extern.slf4j.Slf4j;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

@RestController
@RequestMapping("/v1/api/rental")
@CrossOrigin(origins = "*")
@Slf4j
public class RentalController {

    @Autowired
    private RentalService rentalService;

    @GetMapping
    public ResponseEntity<List<RentalDto>> getAllRentals() {
        try {
            List<RentalDto> rentals = rentalService.getAllRentals();
            return ResponseEntity.ok(rentals);
        } catch (Exception e) {
            log.error("Erreur lors de la récupération de toutes les locations: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<RentalDto> getRentalById(@PathVariable Long id) {
        try {
            RentalDto rental = rentalService.getRentalById(id);
            return ResponseEntity.ok(rental);
        } catch (RentalNotFoundException e) {
            log.warn("Location non trouvée avec l'ID: {}", id);
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            log.error("Erreur lors de la récupération de la location ID {}: {}", id, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/{id}/detail")
    public ResponseEntity<RentalDetailDto> getRentalDetailById(@PathVariable Long id) {
        try {
            RentalDetailDto rentalDetail = rentalService.getRentalDetailById(id);
            return ResponseEntity.ok(rentalDetail);
        } catch (RentalNotFoundException e) {
            log.warn("Détails de location non trouvés avec l'ID: {}", id);
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            log.error("Erreur lors de la récupération des détails de la location ID {}: {}", id, e.getMessage());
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
            log.info("Nouvelle location créée avec l'ID: {}", createdRental.getId());
            return ResponseEntity.status(HttpStatus.CREATED).body(createdRental);

        } catch (VehicleNotAvailableException e) {
            log.warn("Véhicule non disponible: {}", e.getMessage());
            return ResponseEntity.badRequest().body("Véhicule non disponible: " + e.getMessage());
        } catch (InvalidRentalDatesException e) {
            log.warn("Dates de location invalides: {}", e.getMessage());
            return ResponseEntity.badRequest().body("Dates invalides: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            log.warn("Argument invalide: {}", e.getMessage());
            return ResponseEntity.badRequest().body("Valeur invalide: " + e.getMessage());
        } catch (RuntimeException e) {
            log.error("Erreur lors de la création de la location: {}", e.getMessage());
            return ResponseEntity.badRequest().body("Erreur: " + e.getMessage());
        } catch (Exception e) {
            log.error("Erreur interne lors de la création de la location: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Erreur interne du serveur: " + e.getMessage());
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
            log.info("Location mise à jour avec l'ID: {}", id);
            return ResponseEntity.ok(updatedRental);

        } catch (RentalNotFoundException e) {
            log.warn("Location non trouvée pour mise à jour avec l'ID: {}", id);
            return ResponseEntity.notFound().build();
        } catch (VehicleNotAvailableException e) {
            log.warn("Véhicule non disponible lors de la mise à jour: {}", e.getMessage());
            return ResponseEntity.badRequest().body("Véhicule non disponible: " + e.getMessage());
        } catch (InvalidRentalDatesException e) {
            log.warn("Dates invalides lors de la mise à jour: {}", e.getMessage());
            return ResponseEntity.badRequest().body("Dates invalides: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            log.warn("Argument invalide lors de la mise à jour: {}", e.getMessage());
            return ResponseEntity.badRequest().body("Valeur invalide: " + e.getMessage());
        } catch (RuntimeException e) {
            log.error("Erreur lors de la mise à jour de la location ID {}: {}", id, e.getMessage());
            return ResponseEntity.badRequest().body("Erreur: " + e.getMessage());
        } catch (Exception e) {
            log.error("Erreur interne lors de la mise à jour de la location ID {}: {}", id, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Erreur interne du serveur");
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteRental(@PathVariable Long id) {
        try {
            rentalService.deleteRental(id);
            log.info("Location supprimée avec l'ID: {}", id);
            return ResponseEntity.noContent().build();
        } catch (RentalNotFoundException e) {
            log.warn("Location non trouvée pour suppression avec l'ID: {}", id);
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            log.error("Erreur lors de la suppression de la location ID {}: {}", id, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Erreur lors de la suppression");
        }
    }

    @GetMapping("/client/{clientId}")
    public ResponseEntity<List<RentalDto>> getRentalsByClientId(@PathVariable Long clientId) {
        try {
            List<RentalDto> rentals = rentalService.getRentalsByClientId(clientId);
            return ResponseEntity.ok(rentals);
        } catch (Exception e) {
            log.error("Erreur lors de la récupération des locations du client ID {}: {}", clientId, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    @GetMapping("/vehicle/{vehicleId}")
    public ResponseEntity<List<RentalDto>> getRentalsByVehicleId(@PathVariable Long vehicleId) {
        try {
            List<RentalDto> rentals = rentalService.getRentalsByVehicleId(vehicleId);
            return ResponseEntity.ok(rentals);
        } catch (Exception e) {
            log.error("Erreur lors de la récupération des locations du véhicule ID {}: {}", vehicleId, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<?> getRentalsByStatus(@PathVariable String status) {
        try {
            List<RentalDto> rentals = rentalService.getRentalsByStatus(status);
            return ResponseEntity.ok(rentals);
        } catch (IllegalArgumentException e) {
            log.warn("Statut de location invalide: {}", status);
            return ResponseEntity.badRequest().body("Statut invalide: " + e.getMessage());
        } catch (Exception e) {
            log.error("Erreur lors de la récupération des locations par statut '{}': {}", status, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Erreur interne du serveur");
        }
    }

    @PutMapping("/{id}/archive")
    public ResponseEntity<?> archiveRental(@PathVariable Long id) {
        try {
            rentalService.archiveRental(id);
            log.info("Location archivée avec l'ID: {}", id);
            return ResponseEntity.ok().body(createSuccessResponse("Rental archived successfully", null));
        } catch (RentalNotFoundException e) {
            log.warn("Location non trouvée pour archivage avec l'ID: {}", id);
            return ResponseEntity.notFound().build();
        } catch (RuntimeException e) {
            log.error("Erreur lors de l'archivage de la location ID {}: {}", id, e.getMessage());
            return ResponseEntity.badRequest().body(createErrorResponse("Error while archiving: " + e.getMessage()));
        } catch (Exception e) {
            log.error("Erreur interne lors de l'archivage de la location ID {}: {}", id, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Erreur interne du serveur"));
        }
    }

    @PutMapping("/{id}/restore")
    public ResponseEntity<?> restoreRental(@PathVariable Long id) {
        try {
            RentalDto restoredRental = rentalService.restoreRental(id);
            log.info("Location restaurée avec l'ID: {}", id);
            return ResponseEntity.ok().body(createSuccessResponse("Rental restored successfully", restoredRental));
        } catch (RentalNotFoundException e) {
            log.warn("Location archivée non trouvée pour restauration avec l'ID: {}", id);
            return ResponseEntity.notFound().build();
        } catch (RuntimeException e) {
            log.error("Erreur lors de la restauration de la location ID {}: {}", id, e.getMessage());
            return ResponseEntity.badRequest().body(createErrorResponse("Error while restoring: " + e.getMessage()));
        } catch (Exception e) {
            log.error("Erreur interne lors de la restauration de la location ID {}: {}", id, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Erreur interne du serveur"));
        }
    }

    @GetMapping("/archived")
    public ResponseEntity<List<RentalDto>> getArchivedRentals() {
        try {
            List<RentalDto> archivedRentals = rentalService.getArchivedRentals();
            return ResponseEntity.ok(archivedRentals);
        } catch (Exception e) {
            log.error("Erreur lors de la récupération des locations archivées: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    @GetMapping("/current")
    public ResponseEntity<List<RentalDto>> getCurrentRentals() {
        try {
            List<RentalDto> currentRentals = rentalService.getCurrentRentals();
            return ResponseEntity.ok(currentRentals);
        } catch (Exception e) {
            log.error("Erreur lors de la récupération des locations actuelles: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    @GetMapping("/archived/count")
    public ResponseEntity<Long> getArchivedRentalsCount() {
        try {
            Long count = rentalService.getArchivedRentalsCount();
            return ResponseEntity.ok(count);
        } catch (Exception e) {
            log.error("Erreur lors du comptage des locations archivées: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(0L);
        }
    }

    @GetMapping("/current/count")
    public ResponseEntity<Long> getCurrentRentalsCount() {
        try {
            Long count = rentalService.getCurrentRentalsCount();
            return ResponseEntity.ok(count);
        } catch (Exception e) {
            log.error("Erreur lors du comptage des locations actuelles: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(0L);
        }
    }


    private String validateRentalDto(RentalDto rentalDto) {
        if (rentalDto.getClientId() == null) {
            return "L'ID du client est obligatoire";
        }
        if (rentalDto.getVehicleId() == null) {
            return "L'ID du véhicule est obligatoire";
        }
        if (rentalDto.getStartDate() == null) {
            return "La date de début est obligatoire";
        }
        if (rentalDto.getEndDate() == null) {
            return "La date de fin est obligatoire";
        }
        if (rentalDto.getRentalStatus() == null || rentalDto.getRentalStatus().trim().isEmpty()) {
            return "Le statut de location est obligatoire";
        }
        if (rentalDto.getPaymentStatus() == null || rentalDto.getPaymentStatus().trim().isEmpty()) {
            return "Le statut de paiement est obligatoire";
        }
        return null;
    }

    private String validateRentalDtoForUpdate(RentalDto rentalDto) {
        if (rentalDto.getClientId() == null) {
            return "L'ID du client est obligatoire";
        }
        if (rentalDto.getVehicleId() == null) {
            return "L'ID du véhicule est obligatoire";
        }
        if (rentalDto.getStartDate() == null) {
            return "La date de début est obligatoire";
        }
        if (rentalDto.getEndDate() == null) {
            return "La date de fin est obligatoire";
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