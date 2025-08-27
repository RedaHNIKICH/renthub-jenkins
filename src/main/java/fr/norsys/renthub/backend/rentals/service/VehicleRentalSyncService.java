package fr.norsys.renthub.backend.rentals.service;

import fr.norsys.renthub.backend.maintenances.enums.MaintenanceStatus;
import fr.norsys.renthub.backend.maintenances.model.Maintenance;
import fr.norsys.renthub.backend.maintenances.repository.MaintenanceRepository;
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import fr.norsys.renthub.backend.vehicles.repository.VehicleRepository;
import fr.norsys.renthub.backend.vehicles.enums.VehicleStatus;
import fr.norsys.renthub.backend.rentals.model.Rental;
import fr.norsys.renthub.backend.rentals.repository.RentalRepository;
import fr.norsys.renthub.backend.rentals.enums.RentalStatus;
import fr.norsys.renthub.backend.rentals.exceptions.VehicleNotAvailableException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
@Slf4j
public class VehicleRentalSyncService {

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private RentalRepository rentalRepository;

    @Autowired
    private MaintenanceRepository maintenanceRepository;

    public void validateNoMaintenanceConflicts(Long vehicleId, String rentalStatus) {
        if (!isActiveRentalStatus(rentalStatus)) {
            return;
        }

        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new RuntimeException("Vehicle not found with ID: " + vehicleId));

        if (vehicle.getStatus() == VehicleStatus.MAINTENANCE) {
            List<Maintenance> activeMaintenances = getActiveMaintenancesForVehicle(vehicleId);
            if (!activeMaintenances.isEmpty()) {
                StringBuilder maintenanceDetails = new StringBuilder();
                for (Maintenance maintenance : activeMaintenances) {
                    maintenanceDetails.append("Entretien #").append(maintenance.getId())
                            .append(" (").append(maintenance.getStatus()).append("), ");
                }

                throw new VehicleNotAvailableException(
                        "Impossible de louer le véhicule " + vehicle.getPlateNumber() +
                                ". Ce véhicule est actuellement en maintenance. " +
                                "Entretiens actifs: " + maintenanceDetails.toString()
                );
            }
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

    public void validateVehicleAvailability(Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new RuntimeException("Vehicle not found with ID: " + vehicleId));

        if (vehicle.getStatus() != VehicleStatus.AVAILABLE) {
            String message = String.format("Vehicle with plate number %s is not available for rental. Current status: %s",
                    vehicle.getPlateNumber(), vehicle.getStatus());
            throw new VehicleNotAvailableException(message);
        }

        if (hasActiveRentals(vehicleId, null)) {
            String message = String.format("Vehicle %s appears available but has active rentals. Status synchronization needed.",
                    vehicle.getPlateNumber());
            log.warn(message);

            updateVehicleStatus(vehicleId, VehicleStatus.RENTED);

            throw new VehicleNotAvailableException(
                    String.format("Vehicle with plate number %s is not available - it has active rentals",
                            vehicle.getPlateNumber()));
        }

        validateNoMaintenanceConflicts(vehicleId, "CONFIRMED");
    }

    public void synchronizeVehicleStatusOnRentalCreation(Rental rental) {
        if (rental.getRentalStatus() == RentalStatus.CONFIRMED ||
                rental.getRentalStatus() == RentalStatus.IN_PROGRESS) {

            VehicleStatus currentStatus = rental.getVehicle().getStatus();

            if (currentStatus == VehicleStatus.MAINTENANCE) {
                List<Maintenance> activeMaintenances = getActiveMaintenancesForVehicle(rental.getVehicle().getId());
                if (!activeMaintenances.isEmpty()) {
                    throw new VehicleNotAvailableException(
                            "Cannot rent vehicle " + rental.getVehicle().getPlateNumber() +
                                    " - it has active maintenance operations"
                    );
                }
            }

            if (currentStatus == VehicleStatus.ARCHIVED) {
                log.warn("Cannot rent vehicle {} - status is {}",
                        rental.getVehicle().getPlateNumber(), currentStatus);
                return;
            }

            updateVehicleStatus(rental.getVehicle().getId(), VehicleStatus.RENTED);
            log.info("Vehicle {} status updated to RENTED for rental {}",
                    rental.getVehicle().getPlateNumber(), rental.getId());
        }
    }

    public void validateNoActiveRentals(Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new RuntimeException("Vehicle not found with ID: " + vehicleId));

        if (hasActiveRentals(vehicleId, null)) {
            List<Rental> activeRentals = rentalRepository.findByVehicleId(vehicleId).stream()
                    .filter(rental -> !rental.getIsArchived() &&
                            (rental.getRentalStatus() == RentalStatus.CONFIRMED ||
                                    rental.getRentalStatus() == RentalStatus.IN_PROGRESS ||
                                    rental.getRentalStatus() == RentalStatus.OVERDUE))
                    .toList();

            StringBuilder message = new StringBuilder();
            message.append("Cannot change vehicle status to AVAILABLE. Vehicle ")
                    .append(vehicle.getPlateNumber())
                    .append(" has active rentals: ");

            activeRentals.forEach(rental ->
                    message.append("Rental #").append(rental.getId())
                            .append(" (").append(rental.getRentalStatus()).append("), "));

            throw new VehicleNotAvailableException(message.toString());
        }
    }

    public void validateHasActiveRentals(Long vehicleId) {
        if (!hasActiveRentals(vehicleId, null)) {
            Vehicle vehicle = vehicleRepository.findById(vehicleId)
                    .orElseThrow(() -> new RuntimeException("Vehicle not found with ID: " + vehicleId));

            throw new VehicleNotAvailableException(
                    "Cannot set vehicle " + vehicle.getPlateNumber() +
                            " to RENTED status - no active rentals found");
        }
    }

    public void synchronizeVehicleStatusOnRentalUpdate(Rental rental, RentalStatus oldStatus) {
        RentalStatus newStatus = rental.getRentalStatus();
        Long vehicleId = rental.getVehicle().getId();

        log.debug("Synchronizing vehicle {} status: rental {} changed from {} to {}",
                rental.getVehicle().getPlateNumber(), rental.getId(), oldStatus, newStatus);

          if ((newStatus == RentalStatus.COMPLETED || newStatus == RentalStatus.CANCELLED) &&
                (oldStatus == RentalStatus.CONFIRMED || oldStatus == RentalStatus.IN_PROGRESS || oldStatus == RentalStatus.OVERDUE)) {

            if (!hasActiveRentals(vehicleId, rental.getId())) {
                  Vehicle vehicle = vehicleRepository.findById(vehicleId).orElse(null);
                if (vehicle != null && vehicle.getStatus() != VehicleStatus.MAINTENANCE &&
                        vehicle.getStatus() != VehicleStatus.ARCHIVED) {

                    updateVehicleStatus(vehicleId, VehicleStatus.AVAILABLE);
                    log.info("Vehicle {} status updated to AVAILABLE after rental {} completion/cancellation",
                            rental.getVehicle().getPlateNumber(), rental.getId());
                }
            } else {
                log.debug("Vehicle {} remains RENTED - other active rentals exist",
                        rental.getVehicle().getPlateNumber());
            }
        }
        else if ((newStatus == RentalStatus.CONFIRMED || newStatus == RentalStatus.IN_PROGRESS) &&
                (oldStatus == RentalStatus.CANCELLED || oldStatus == RentalStatus.COMPLETED)) {

            Vehicle vehicle = vehicleRepository.findById(vehicleId).orElse(null);
            if (vehicle != null && vehicle.getStatus() == VehicleStatus.AVAILABLE) {
                updateVehicleStatus(vehicleId, VehicleStatus.RENTED);
                log.info("Vehicle {} status updated to RENTED for rental {} reactivation",
                        rental.getVehicle().getPlateNumber(), rental.getId());
            }
        }
           else if (newStatus == RentalStatus.IN_PROGRESS && oldStatus == RentalStatus.CONFIRMED) {
             Vehicle vehicle = vehicleRepository.findById(vehicleId).orElse(null);
            if (vehicle != null && vehicle.getStatus() == VehicleStatus.AVAILABLE) {
                updateVehicleStatus(vehicleId, VehicleStatus.RENTED);
                log.info("Vehicle {} status updated to RENTED for in-progress rental {}",
                        rental.getVehicle().getPlateNumber(), rental.getId());
            }
        }
          else if (newStatus == RentalStatus.OVERDUE) {
            Vehicle vehicle = vehicleRepository.findById(vehicleId).orElse(null);
            if (vehicle != null && vehicle.getStatus() == VehicleStatus.AVAILABLE) {
                updateVehicleStatus(vehicleId, VehicleStatus.RENTED);
                log.info("Vehicle {} status updated to RENTED for overdue rental {}",
                        rental.getVehicle().getPlateNumber(), rental.getId());
            }
        }
    }

    public void synchronizeVehicleStatusOnRentalDeletion(Rental rental) {
        Long vehicleId = rental.getVehicle().getId();

        if (!hasActiveRentals(vehicleId, rental.getId())) {
            Vehicle vehicle = vehicleRepository.findById(vehicleId).orElse(null);
            if (vehicle != null && vehicle.getStatus() != VehicleStatus.MAINTENANCE &&
                    vehicle.getStatus() != VehicleStatus.ARCHIVED) {

                updateVehicleStatus(vehicleId, VehicleStatus.AVAILABLE);
                log.info("Vehicle {} status updated to AVAILABLE after rental {} deletion",
                        rental.getVehicle().getPlateNumber(), rental.getId());
            }
        }
    }

    public void validateStatusConsistency() {
        log.info("Starting comprehensive status consistency validation");

         List<Vehicle> availableVehicles = vehicleRepository.findByStatusAndIsArchivedFalse(VehicleStatus.AVAILABLE);
        for (Vehicle vehicle : availableVehicles) {
            if (hasActiveRentals(vehicle.getId(), null)) {
                updateVehicleStatus(vehicle.getId(), VehicleStatus.RENTED);
                log.warn("Fixed inconsistency: Vehicle {} was AVAILABLE but has active rentals",
                        vehicle.getPlateNumber());
            }
        }

        List<Vehicle> rentedVehicles = vehicleRepository.findByStatusAndIsArchivedFalse(VehicleStatus.RENTED);
        for (Vehicle vehicle : rentedVehicles) {
            if (!hasActiveRentals(vehicle.getId(), null)) {
                updateVehicleStatus(vehicle.getId(), VehicleStatus.AVAILABLE);
                log.warn("Fixed inconsistency: Vehicle {} was RENTED but has no active rentals",
                        vehicle.getPlateNumber());
            }
        }

        log.info("Status consistency validation completed");
    }
    @Transactional
    public void forceSyncVehicleStatus(Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new RuntimeException("Vehicle not found with ID: " + vehicleId));

         if (vehicle.getStatus() == VehicleStatus.MAINTENANCE || vehicle.getStatus() == VehicleStatus.ARCHIVED) {
            log.debug("Skipping sync for vehicle {} - status is {}",
                    vehicle.getPlateNumber(), vehicle.getStatus());
            return;
        }

        boolean hasActive = hasActiveRentals(vehicleId, null);
        VehicleStatus expectedStatus = hasActive ? VehicleStatus.RENTED : VehicleStatus.AVAILABLE;

        if (vehicle.getStatus() != expectedStatus) {
            updateVehicleStatus(vehicleId, expectedStatus);
            log.info("Force synced vehicle {} status from {} to {}",
                    vehicle.getPlateNumber(), vehicle.getStatus(), expectedStatus);
        }
    }
    private void updateVehicleStatus(Long vehicleId, VehicleStatus status) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new RuntimeException("Vehicle not found with ID: " + vehicleId));

        VehicleStatus oldStatus = vehicle.getStatus();
        vehicle.setStatus(status);
        vehicleRepository.save(vehicle);

        log.debug("Updated vehicle {} status from {} to {}",
                vehicle.getPlateNumber(), oldStatus, status);
    }

    private boolean hasActiveRentals(Long vehicleId, Long excludeRentalId) {
        List<Rental> allRentals = rentalRepository.findByVehicleId(vehicleId);

        LocalDateTime now = LocalDateTime.now();

        return allRentals.stream()
                .anyMatch(rental -> {
                     if (excludeRentalId != null && rental.getId().equals(excludeRentalId)) {
                        return false;
                    }

                     if (rental.getIsArchived()) {
                        return false;
                    }

                       RentalStatus status = rental.getRentalStatus();
                    if (status == RentalStatus.CONFIRMED ||
                            status == RentalStatus.IN_PROGRESS ||
                            status == RentalStatus.OVERDUE) {

                          if (rental.getEndDate() != null &&
                                rental.getEndDate().plusDays(7).isBefore(now) &&
                                status != RentalStatus.IN_PROGRESS) {

                            log.warn("Found expired rental {} for vehicle {} - should be cleaned up",
                                    rental.getId(), vehicleId);
                            return false;
                        }

                        return true;
                    }

                    return false;
                });
    }

    @Transactional
    public void syncVehicleStatusAfterRentalChange(Long oldVehicleId, Long newVehicleId, String rentalStatus) {
        log.info("Synchronizing vehicle statuses after rental change: old={}, new={}, status={}",
                oldVehicleId, newVehicleId, rentalStatus);

        try {
            if (oldVehicleId != null) {
                forceSyncVehicleStatus(oldVehicleId);
                log.info("Old vehicle {} status synchronized", oldVehicleId);
            }

            if (newVehicleId != null) {
                Vehicle newVehicle = vehicleRepository.findById(newVehicleId)
                        .orElseThrow(() -> new RuntimeException("Vehicle not found with ID: " + newVehicleId));

                if (isActiveRentalStatus(rentalStatus) && newVehicle.getStatus() != VehicleStatus.RENTED) {

                    if (newVehicle.getStatus() != VehicleStatus.MAINTENANCE &&
                            newVehicle.getStatus() != VehicleStatus.ARCHIVED) {

                        updateVehicleStatus(newVehicleId, VehicleStatus.RENTED);
                        log.info("New vehicle {} status updated to RENTED", newVehicleId);
                    } else {
                        log.warn("Cannot rent vehicle {} - status is {}",
                                newVehicle.getPlateNumber(), newVehicle.getStatus());
                    }
                } else {
                    forceSyncVehicleStatus(newVehicleId);
                }
            }

        } catch (Exception e) {
            throw new RuntimeException("Failed to sync vehicle statuses: " + e.getMessage(), e);
        }
    }

    private boolean isActiveRentalStatus(String status) {
        if (status == null) return false;

        try {
            RentalStatus rentalStatus = RentalStatus.valueOf(status.toUpperCase());
            return rentalStatus == RentalStatus.CONFIRMED ||
                    rentalStatus == RentalStatus.IN_PROGRESS ||
                    rentalStatus == RentalStatus.OVERDUE;
        } catch (IllegalArgumentException e) {
            log.warn("Invalid rental status: {}", status);
            return false;
        }
    }
}