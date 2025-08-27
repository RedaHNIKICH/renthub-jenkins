package fr.norsys.renthub.backend.rentals.service;

import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import fr.norsys.renthub.backend.vehicles.repository.VehicleRepository;
import fr.norsys.renthub.backend.vehicles.enums.VehicleStatus;
import fr.norsys.renthub.backend.rentals.model.Rental;
import fr.norsys.renthub.backend.rentals.repository.RentalRepository;
import fr.norsys.renthub.backend.rentals.enums.RentalStatus;
import fr.norsys.renthub.backend.rentals.exceptions.VehicleNotAvailableException;
import fr.norsys.renthub.backend.maintenances.repository.MaintenanceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.times;

@ExtendWith(MockitoExtension.class)
class VehicleRentalSyncServiceTest {

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private RentalRepository rentalRepository;

    @InjectMocks
    private VehicleRentalSyncService vehicleRentalSyncService;

    @Mock
    private MaintenanceRepository maintenanceRepository;

    private Vehicle vehicle;
    private Rental rental;
    private LocalDateTime now;

    @BeforeEach
    void setUp() {
        now = LocalDateTime.now();

        vehicle = new Vehicle();
        vehicle.setId(1L);
        vehicle.setPlateNumber("ABC-123");
        vehicle.setStatus(VehicleStatus.AVAILABLE);

        rental = new Rental();
        rental.setId(1L);
        rental.setVehicle(vehicle);
        rental.setStartDate(now.plusDays(1));
        rental.setEndDate(now.plusDays(5));
        rental.setRentalStatus(RentalStatus.CONFIRMED);
        rental.setIsArchived(false);
    }

    @Test
    void validateVehicleAvailability_shouldPass_whenVehicleIsAvailable() {
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        when(rentalRepository.findByVehicleId(1L)).thenReturn(Collections.emptyList());
        vehicleRentalSyncService.validateVehicleAvailability(1L);
        verify(vehicleRepository, times(2)).findById(1L);
        verify(rentalRepository).findByVehicleId(1L);
        verify(maintenanceRepository, never()).findByVehicleId(1L);
    }

    @Test
    void validateVehicleAvailability_shouldThrow_whenVehicleNotFound() {
        when(vehicleRepository.findById(999L)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            vehicleRentalSyncService.validateVehicleAvailability(999L);
        });

        assertTrue(exception.getMessage().contains("Vehicle not found with ID: 999"));
        verify(vehicleRepository).findById(999L);
    }

    @Test
    void validateVehicleAvailability_shouldThrow_whenVehicleNotAvailable() {
        vehicle.setStatus(VehicleStatus.MAINTENANCE);
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));

        VehicleNotAvailableException exception = assertThrows(VehicleNotAvailableException.class, () -> {
            vehicleRentalSyncService.validateVehicleAvailability(1L);
        });

        assertTrue(exception.getMessage().contains("is not available for rental"));
        verify(vehicleRepository).findById(1L);
    }

    @Test
    void validateNoActiveRentals_shouldPass_whenNoActiveRentals() {
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        when(rentalRepository.findByVehicleId(1L)).thenReturn(Collections.emptyList());

        vehicleRentalSyncService.validateNoActiveRentals(1L);

        verify(vehicleRepository).findById(1L);
        verify(rentalRepository).findByVehicleId(1L);
    }

    @Test
    void validateHasActiveRentals_shouldPass_whenActiveRentalsExist() {
        when(rentalRepository.findByVehicleId(1L)).thenReturn(Arrays.asList(rental));

        vehicleRentalSyncService.validateHasActiveRentals(1L);

        verify(rentalRepository).findByVehicleId(1L);
    }

    @Test
    void validateHasActiveRentals_shouldThrow_whenNoActiveRentals() {
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        when(rentalRepository.findByVehicleId(1L)).thenReturn(Collections.emptyList());

        VehicleNotAvailableException exception = assertThrows(VehicleNotAvailableException.class, () -> {
            vehicleRentalSyncService.validateHasActiveRentals(1L);
        });

        assertTrue(exception.getMessage().contains("no active rentals found"));
        verify(vehicleRepository).findById(1L);
        verify(rentalRepository).findByVehicleId(1L);
    }

    @Test
    void synchronizeVehicleStatusOnRentalCreation_shouldUpdateToRented_whenRentalConfirmed() {
        rental.setRentalStatus(RentalStatus.CONFIRMED);
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        when(vehicleRepository.save(any(Vehicle.class))).thenReturn(vehicle);

        vehicleRentalSyncService.synchronizeVehicleStatusOnRentalCreation(rental);

        verify(vehicleRepository).findById(1L);
        verify(vehicleRepository).save(any(Vehicle.class));
    }

    @Test
    void synchronizeVehicleStatusOnRentalCreation_shouldUpdateToRented_whenRentalInProgress() {
        rental.setRentalStatus(RentalStatus.IN_PROGRESS);
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        when(vehicleRepository.save(any(Vehicle.class))).thenReturn(vehicle);

        vehicleRentalSyncService.synchronizeVehicleStatusOnRentalCreation(rental);

        verify(vehicleRepository).findById(1L);
        verify(vehicleRepository).save(any(Vehicle.class));
    }
}