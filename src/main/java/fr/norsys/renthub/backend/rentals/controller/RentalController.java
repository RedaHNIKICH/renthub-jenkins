package fr.norsys.renthub.backend.rentals.controller;

import fr.norsys.renthub.backend.rentals.dto.RentalDto;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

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

    @PostMapping
    public ResponseEntity<?> createRental(@RequestBody RentalDto rentalDto) {
        try {
            if (rentalDto.getClientId() == null) {
                return ResponseEntity.badRequest().body("L'ID du client est obligatoire");
            }
            if (rentalDto.getVehicleId() == null) {
                return ResponseEntity.badRequest().body("L'ID du véhicule est obligatoire");
            }
            if (rentalDto.getStartDate() == null) {
                return ResponseEntity.badRequest().body("La date de début est obligatoire");
            }
            if (rentalDto.getEndDate() == null) {
                return ResponseEntity.badRequest().body("La date de fin est obligatoire");
            }
            if (rentalDto.getRentalStatus() == null || rentalDto.getRentalStatus().trim().isEmpty()) {
                return ResponseEntity.badRequest().body("Le statut de location est obligatoire");
            }
            if (rentalDto.getPaymentStatus() == null || rentalDto.getPaymentStatus().trim().isEmpty()) {
                return ResponseEntity.badRequest().body("Le statut de paiement est obligatoire");
            }

            RentalDto createdRental = rentalService.createRental(rentalDto);
            return ResponseEntity.status(HttpStatus.CREATED).body(createdRental);

        } catch (VehicleNotAvailableException e) {
            return ResponseEntity.badRequest().body("Véhicule non disponible: " + e.getMessage());
        } catch (InvalidRentalDatesException e) {
            return ResponseEntity.badRequest().body("Dates invalides: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("Valeur invalide: " + e.getMessage());
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body("Erreur: " + e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Erreur interne du serveur: " + e.getMessage());
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateRental(@PathVariable Long id, @RequestBody RentalDto rentalDto) {

        try {

            if (rentalDto.getClientId() == null) {
                return ResponseEntity.badRequest().body("L'ID du client est obligatoire");
            }
            if (rentalDto.getVehicleId() == null) {
                return ResponseEntity.badRequest().body("L'ID du véhicule est obligatoire");
            }
            if (rentalDto.getStartDate() == null) {
                return ResponseEntity.badRequest().body("La date de début est obligatoire");
            }
            if (rentalDto.getEndDate() == null) {
                return ResponseEntity.badRequest().body("La date de fin est obligatoire");
            }

            RentalDto updatedRental = rentalService.updateRental(id, rentalDto);
            return ResponseEntity.ok(updatedRental);
        } catch (RentalNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (VehicleNotAvailableException e) {
            return ResponseEntity.badRequest().body("Véhicule non disponible: " + e.getMessage());
        } catch (InvalidRentalDatesException e) {
            return ResponseEntity.badRequest().body("Dates invalides: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("Valeur invalide: " + e.getMessage());
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body("Erreur: " + e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Erreur interne du serveur");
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
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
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
            return ResponseEntity.badRequest().body("Statut invalide: " + e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Erreur interne du serveur");
        }
    }
}