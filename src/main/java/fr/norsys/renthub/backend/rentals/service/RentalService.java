package fr.norsys.renthub.backend.rentals.service;

import fr.norsys.renthub.backend.clients.dtos.ClientListDto;
import fr.norsys.renthub.backend.rentals.dto.RentalDto;
import fr.norsys.renthub.backend.rentals.dto.StatusUpdateRequest;
import fr.norsys.renthub.backend.rentals.dto.RentalDetailDto;
import fr.norsys.renthub.backend.rentals.dto.RentalExtensionRequest;
import fr.norsys.renthub.backend.rentals.dto.RentalExtensionResponse;
import fr.norsys.renthub.backend.rentals.dto.AuthorizedDriverDto;
import fr.norsys.renthub.backend.rentals.model.Rental;
import fr.norsys.renthub.backend.rentals.model.AuthorizedDriver;
import fr.norsys.renthub.backend.rentals.enums.RentalStatus;
import fr.norsys.renthub.backend.rentals.enums.PaymentStatus;
import fr.norsys.renthub.backend.rentals.enums.PaymentMethod;
import fr.norsys.renthub.backend.rentals.repository.RentalRepository;
import fr.norsys.renthub.backend.clients.model.Client;
import fr.norsys.renthub.backend.clients.model.Individual;
import fr.norsys.renthub.backend.clients.model.LegalEntity;
import fr.norsys.renthub.backend.clients.repositories.ClientRepository;
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import fr.norsys.renthub.backend.vehicles.repository.VehicleRepository;
import fr.norsys.renthub.backend.vehicles.enums.VehicleStatus;
import fr.norsys.renthub.backend.auth.models.User;
import fr.norsys.renthub.backend.auth.repositories.UserRepository;
import fr.norsys.renthub.backend.notifications.service.EmailService;
import fr.norsys.renthub.backend.contracts.service.ContractService;
import fr.norsys.renthub.backend.rentals.exceptions.RentalNotFoundException;
import fr.norsys.renthub.backend.rentals.exceptions.VehicleNotAvailableException;
import fr.norsys.renthub.backend.rentals.exceptions.InvalidRentalDatesException;
import fr.norsys.renthub.backend.rentals.exceptions.RentalCancellationException;
import fr.norsys.renthub.backend.rentals.exceptions.RentalDateOverlapException;
import fr.norsys.renthub.backend.rentals.exceptions.MissingFieldException;
import fr.norsys.renthub.backend.invoices.service.InvoiceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.scheduling.annotation.Scheduled;
import lombok.extern.slf4j.Slf4j;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.auth.dtos.UserDto;

@Service
@Transactional
@Slf4j
public class RentalService {

    @Autowired
    private RentalRepository rentalRepository;

    @Autowired
    private ClientRepository clientRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EmailService emailService;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private InvoiceService invoiceService;

    @Autowired
    private ContractService contractService;

    @Autowired
    private VehicleRentalSyncService vehicleRentalSyncService;

    public List<RentalDto> getAllRentals() {
        return rentalRepository.findByIsArchivedFalse().stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    public RentalDto getRentalById(Long id) {
        Rental rental = rentalRepository.findById(id)
                .orElseThrow(() -> new RentalNotFoundException("Rental not found with ID: " + id));
        return convertToDto(rental);
    }

    public RentalDto createRental(RentalDto rentalDto) {
        try {
            validateRentalData(rentalDto);
            validateRentalDates(rentalDto);

            vehicleRentalSyncService.validateVehicleAvailability(rentalDto.getVehicleId());
            validateVehicleAvailabilityWithLock(rentalDto);

            Client client = clientRepository.findById(rentalDto.getClientId())
                    .orElseThrow(() -> new RuntimeException("Client not found with ID: " + rentalDto.getClientId()));

            Vehicle vehicle = vehicleRepository.findById(rentalDto.getVehicleId())
                    .orElseThrow(() -> new RuntimeException("Vehicle not found with ID: " + rentalDto.getVehicleId()));

            if (vehicle.getStatus() != VehicleStatus.AVAILABLE) {
                throw new VehicleNotAvailableException(
                        String.format("Vehicle %s is not available (status: %s)",
                                vehicle.getPlateNumber(), vehicle.getStatus()));
            }

            if (vehicle.getStatus() == VehicleStatus.MAINTENANCE) {
                throw new VehicleNotAvailableException(
                        String.format("Vehicle %s is currently in maintenance and cannot be rented",
                                vehicle.getPlateNumber()));
            }

            User responsible = null;
            if (rentalDto.getResponsibleId() != null) {
                responsible = userRepository.findById(rentalDto.getResponsibleId())
                        .orElse(null);
            }

            Rental rental = new Rental();
            rental.setClient(client);
            rental.setVehicle(vehicle);
            rental.setStartDate(rentalDto.getStartDate());
            rental.setEndDate(rentalDto.getEndDate());
            rental.setResponsible(responsible);
            rental.setInternalNotes(rentalDto.getInternalNotes());
            rental.setCancellationReason(rentalDto.getCancellationReason());

            try {
                rental.setRentalStatus(RentalStatus.valueOf(rentalDto.getRentalStatus().toUpperCase()));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid rental status: " + rentalDto.getRentalStatus());
            }

            try {
                rental.setPaymentStatus(PaymentStatus.valueOf(rentalDto.getPaymentStatus().toUpperCase()));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid payment status: " + rentalDto.getPaymentStatus());
            }

            if (rentalDto.getPaymentMethod() != null && !rentalDto.getPaymentMethod().trim().isEmpty()) {
                try {
                    rental.setPaymentMethod(PaymentMethod.valueOf(rentalDto.getPaymentMethod().toUpperCase()));
                } catch (IllegalArgumentException e) {
                    throw new IllegalArgumentException("Invalid payment method: " + rentalDto.getPaymentMethod());
                }
            }

            rental.setTotalAmount(calculateTotalAmount(rentalDto, vehicle));
            rental.setRemainingAmount(rentalDto.getRemainingAmount() != null ?
                    rentalDto.getRemainingAmount() : rental.getTotalAmount());
            rental.setDepositAmount(rentalDto.getDepositAmount() != null ?
                    rentalDto.getDepositAmount() : BigDecimal.ZERO);
            rental.setIsArchived(rentalDto.getIsArchived() != null ? rentalDto.getIsArchived() : false);

            if (rentalDto.getAuthorizedDrivers() != null && !rentalDto.getAuthorizedDrivers().isEmpty()) {
                validateAuthorizedDrivers(rentalDto.getAuthorizedDrivers());
                List<AuthorizedDriver> authorizedDrivers = rentalDto.getAuthorizedDrivers().stream()
                        .map(driverDto -> convertToAuthorizedDriver(driverDto, rental))
                        .collect(Collectors.toList());
                rental.setAuthorizedDrivers(authorizedDrivers);
            }

            Rental savedRental = rentalRepository.save(rental);
            vehicleRentalSyncService.synchronizeVehicleStatusOnRentalCreation(savedRental);

            if (savedRental.getRentalStatus() == RentalStatus.CONFIRMED) {
                invoiceService.generateInvoiceForRental(savedRental.getId(), responsible);
            }

            if (savedRental.getRentalStatus() == RentalStatus.CONFIRMED) {
                try {
                    contractService.generateForRental(savedRental.getId());
                } catch (Exception e) {
                    log.warn("Failed to generate contract for rental {}: {}", savedRental.getId(), e.getMessage());
                }
            }

            try {
                emailService.sendRentalConfirmationEmail(savedRental);
            } catch (Exception e) {
                log.warn("Failed to send confirmation email for rental {}: {}", savedRental.getId(), e.getMessage());
            }

            return convertToDto(savedRental);

        } catch (VehicleNotAvailableException | InvalidRentalDatesException | RentalDateOverlapException e) {
            try {
                vehicleRentalSyncService.forceSyncVehicleStatus(rentalDto.getVehicleId());
            } catch (Exception syncError) {
                log.warn("Failed to sync vehicle status after rental creation error: {}", syncError.getMessage());
            }
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error creating rental", e);
            throw e;
        }
    }

    private void validateVehicleAvailabilityWithLock(RentalDto rentalDto) {
        List<Rental> overlappingRentals = rentalRepository.findOverlappingRentalsForCreationWithLock(
                rentalDto.getVehicleId(),
                rentalDto.getStartDate(),
                rentalDto.getEndDate()
        );

        if (!overlappingRentals.isEmpty()) {
            StringBuilder errorMessage = new StringBuilder();
            errorMessage.append("Vehicle is not available for this period. ");
            errorMessage.append("Conflicting rentals: ");

            for (Rental rental : overlappingRentals) {
                errorMessage.append(String.format(
                        "Rental #%d (%s to %s, status: %s), ",
                        rental.getId(),
                        rental.getStartDate().toLocalDate(),
                        rental.getEndDate().toLocalDate(),
                        rental.getRentalStatus()
                ));
            }

            errorMessage.setLength(errorMessage.length() - 2);
            throw new RentalDateOverlapException(errorMessage.toString());
        }
    }

    public RentalDto updateRental(Long id, RentalDto rentalDto) {
        Rental existingRental = rentalRepository.findById(id)
                .orElseThrow(() -> new RentalNotFoundException("Rental not found with ID: " + id));

        RentalDto oldRentalDto = convertToDto(existingRental);
        RentalStatus oldStatus = existingRental.getRentalStatus();

        validateRentalData(rentalDto);
        validateRentalDates(rentalDto);
        validateRentalUpdateByStatus(existingRental, rentalDto);

        if (!Objects.equals(existingRental.getVehicle().getId(), rentalDto.getVehicleId())) {
            vehicleRentalSyncService.validateVehicleAvailability(rentalDto.getVehicleId());
            validateVehicleChangeWithLock(rentalDto, existingRental.getId());
        }

        validateRentalDateOverlap(rentalDto, existingRental.getId());

        Client client = clientRepository.findById(rentalDto.getClientId())
                .orElseThrow(() -> new RuntimeException("Client not found with ID: " + rentalDto.getClientId()));

        Vehicle vehicle = vehicleRepository.findById(rentalDto.getVehicleId())
                .orElseThrow(() -> new RuntimeException("Vehicle not found with ID: " + rentalDto.getVehicleId()));

        if (!Objects.equals(existingRental.getVehicle().getId(), rentalDto.getVehicleId())) {
            if (vehicle.getStatus() != VehicleStatus.AVAILABLE) {
                throw new VehicleNotAvailableException(
                        String.format("Cannot change to vehicle %s - it is not available (status: %s)",
                                vehicle.getPlateNumber(), vehicle.getStatus()));
            }

            if (vehicle.getStatus() == VehicleStatus.MAINTENANCE) {
                throw new VehicleNotAvailableException(
                        String.format("Cannot change to vehicle %s - it is currently in maintenance",
                                vehicle.getPlateNumber()));
            }
        }

        User responsible = null;
        if (rentalDto.getResponsibleId() != null) {
            responsible = userRepository.findById(rentalDto.getResponsibleId()).orElse(null);
        }

        Vehicle oldVehicle = existingRental.getVehicle();

        existingRental.setClient(client);
        existingRental.setVehicle(vehicle);
        existingRental.setStartDate(rentalDto.getStartDate());
        existingRental.setEndDate(rentalDto.getEndDate());
        existingRental.setActualEndDate(rentalDto.getActualEndDate());
        existingRental.setResponsible(responsible);
        existingRental.setInternalNotes(rentalDto.getInternalNotes());
        existingRental.setCustomerRating(rentalDto.getCustomerRating());
        existingRental.setCustomerComment(rentalDto.getCustomerComment());
        existingRental.setCancellationReason(rentalDto.getCancellationReason());

        RentalStatus newStatus = null;
        if (rentalDto.getRentalStatus() != null && !rentalDto.getRentalStatus().trim().isEmpty()) {
            try {
                newStatus = RentalStatus.valueOf(rentalDto.getRentalStatus().toUpperCase());

                if ((newStatus == RentalStatus.CONFIRMED || newStatus == RentalStatus.IN_PROGRESS) &&
                        vehicle.getStatus() == VehicleStatus.MAINTENANCE) {
                    throw new VehicleNotAvailableException(
                            String.format("Cannot confirm/start rental for vehicle %s - it is currently in maintenance",
                                    vehicle.getPlateNumber()));
                }

                existingRental.setRentalStatus(newStatus);
            } catch (IllegalArgumentException e) {
                throw new RuntimeException("Invalid rental status: " + rentalDto.getRentalStatus() +
                        ". Accepted values: " + java.util.Arrays.toString(RentalStatus.values()));
            }
        }

        if (rentalDto.getPaymentStatus() != null && !rentalDto.getPaymentStatus().trim().isEmpty()) {
            try {
                existingRental.setPaymentStatus(PaymentStatus.valueOf(rentalDto.getPaymentStatus().toUpperCase()));
            } catch (IllegalArgumentException e) {
                throw new RuntimeException("Invalid payment status: " + rentalDto.getPaymentStatus() +
                        ". Accepted values: " + java.util.Arrays.toString(PaymentStatus.values()));
            }
        }

        if (rentalDto.getPaymentMethod() != null && !rentalDto.getPaymentMethod().trim().isEmpty()) {
            try {
                existingRental.setPaymentMethod(PaymentMethod.valueOf(rentalDto.getPaymentMethod().toUpperCase()));
            } catch (IllegalArgumentException e) {
                throw new RuntimeException("Invalid payment method: " + rentalDto.getPaymentMethod() +
                        ". Accepted values: " + java.util.Arrays.toString(PaymentMethod.values()));
            }
        } else {
            existingRental.setPaymentMethod(null);
        }

        existingRental.setTotalAmount(calculateTotalAmount(rentalDto, vehicle));
        existingRental.setRemainingAmount(rentalDto.getRemainingAmount() != null ?
                rentalDto.getRemainingAmount() : existingRental.getTotalAmount());
        existingRental.setPaymentProof(rentalDto.getPaymentProof());
        existingRental.setDepositAmount(rentalDto.getDepositAmount());
        existingRental.setDepositReturned(rentalDto.getDepositReturned());

        if (rentalDto.getAuthorizedDrivers() != null && !rentalDto.getAuthorizedDrivers().isEmpty()) {
            validateAuthorizedDrivers(rentalDto.getAuthorizedDrivers());
            existingRental.getAuthorizedDrivers().clear();
            List<AuthorizedDriver> authorizedDrivers = rentalDto.getAuthorizedDrivers().stream()
                    .map(driverDto -> convertToAuthorizedDriver(driverDto, existingRental))
                    .collect(Collectors.toList());
            existingRental.setAuthorizedDrivers(authorizedDrivers);
        } else {
            if (existingRental.getAuthorizedDrivers() != null) {
                existingRental.getAuthorizedDrivers().clear();
            }
        }

        Rental savedRental = rentalRepository.save(existingRental);

        vehicleRentalSyncService.synchronizeVehicleStatusOnRentalUpdate(savedRental, oldStatus);
        if (!Objects.equals(oldVehicle.getId(), vehicle.getId())) {
            vehicleRentalSyncService.forceSyncVehicleStatus(oldVehicle.getId());
        }

        handleInvoiceStatusChanges(oldStatus, newStatus, savedRental, responsible);

        RentalStatus previousStatus = oldRentalDto.getRentalStatus() != null ?
                RentalStatus.valueOf(oldRentalDto.getRentalStatus()) : null;
        if ((previousStatus == RentalStatus.CANCELLED || previousStatus == RentalStatus.IN_PROGRESS ||
                previousStatus == RentalStatus.COMPLETED || previousStatus == RentalStatus.OVERDUE) &&
                (savedRental.getRentalStatus() == RentalStatus.CONFIRMED)) {
            try {
                contractService.generateForRental(savedRental.getId());
            } catch (Exception e) {
                log.warn("Failed to generate contract for updated rental {}: {}", savedRental.getId(), e.getMessage());
            }
        }

        try {
            paymentService.recomputeRentalPaymentStatus(savedRental.getId());
        } catch (Exception e) {
            log.warn("Failed to recompute rental payment status for rental {}: {}", savedRental.getId(), e.getMessage());
        }

        try {
            emailService.sendRentalUpdateEmail(convertToDto(savedRental), oldRentalDto);
        } catch (Exception e) {
            log.warn("Failed to send rental update email for rental {}: {}", savedRental.getId(), e.getMessage());
        }

        return convertToDto(savedRental);
    }

    private void validateVehicleChangeWithLock(RentalDto rentalDto, Long excludeRentalId) {
        List<Rental> overlappingRentals = rentalRepository.findOverlappingRentalsWithLock(
                rentalDto.getVehicleId(),
                rentalDto.getStartDate(),
                rentalDto.getEndDate(),
                excludeRentalId
        );

        if (!overlappingRentals.isEmpty()) {
            StringBuilder errorMessage = new StringBuilder();
            errorMessage.append("Cannot change to this vehicle - it has conflicting rentals: ");

            for (Rental rental : overlappingRentals) {
                errorMessage.append(String.format(
                        "Rental #%d (%s to %s), ",
                        rental.getId(),
                        rental.getStartDate().toLocalDate(),
                        rental.getEndDate().toLocalDate()
                ));
            }

            errorMessage.setLength(errorMessage.length() - 2);
            throw new VehicleNotAvailableException(errorMessage.toString());
        }
    }

    private void handleInvoiceStatusChanges(RentalStatus oldStatus, RentalStatus newStatus, Rental rental, User responsible) {
        if (newStatus == null) return;

        if (oldStatus != RentalStatus.CONFIRMED && newStatus == RentalStatus.CONFIRMED) {
            invoiceService.generateInvoiceForRental(rental.getId(), responsible);
        }

        if (newStatus == RentalStatus.CANCELLED) {
            try {
                String cancellationReason = rental.getCancellationReason() != null ?
                        rental.getCancellationReason() : "Rental cancelled";
                invoiceService.cancelInvoicesForRental(rental.getId(), cancellationReason, responsible);
            } catch (Exception e) {
                log.warn("Failed to cancel invoices for rental ID {}: {}", rental.getId(), e.getMessage());
            }
        }
    }

    public void deleteRental(Long id) {
        Rental rental = rentalRepository.findById(id)
                .orElseThrow(() -> new RentalNotFoundException("Rental not found with ID: " + id));
        vehicleRentalSyncService.synchronizeVehicleStatusOnRentalDeletion(rental);

        rentalRepository.deleteById(id);
    }

    public List<RentalDto> getRentalsByClientId(Long clientId) {
        return rentalRepository.findByClientId(clientId).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    public List<RentalDto> getRentalsByVehicleId(Long vehicleId) {
        return rentalRepository.findByVehicleId(vehicleId).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    public List<RentalDto> getRentalsByStatus(String status) {
        try {
            RentalStatus rentalStatus = RentalStatus.valueOf(status.toUpperCase());
            return rentalRepository.findByRentalStatus(rentalStatus).stream()
                    .map(this::convertToDto)
                    .collect(Collectors.toList());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid rental status: " + status +
                    ". Accepted values: " + java.util.Arrays.toString(RentalStatus.values()));
        }
    }

    private void validateRentalData(RentalDto rentalDto) {
        if (rentalDto == null) {
            throw new MissingFieldException("rentalData", "Rental data is required");
        }
        if (rentalDto.getClientId() == null) {
            throw new MissingFieldException("clientId", "Client ID is required");
        }
        if (rentalDto.getVehicleId() == null) {
            throw new MissingFieldException("vehicleId", "Vehicle ID is required");
        }
        if (rentalDto.getRentalStatus() == null || rentalDto.getRentalStatus().trim().isEmpty()) {
            throw new MissingFieldException("rentalStatus", "Rental status is required");
        }
        if (rentalDto.getPaymentStatus() == null || rentalDto.getPaymentStatus().trim().isEmpty()) {
            throw new MissingFieldException("paymentStatus", "Payment status is required");
        }
    }

    public RentalDetailDto getRentalDetailById(Long id) {
        Rental rental = rentalRepository.findById(id)
                .orElseThrow(() -> new RentalNotFoundException("Rental not found with ID: " + id));
        return convertToDetailDto(rental);
    }

    public RentalDto cancelRental(Long rentalId, String cancellationReason) {
        Rental rental = rentalRepository.findById(rentalId)
                .orElseThrow(() -> new RentalNotFoundException("Rental not found with ID: " + rentalId));

        RentalStatus oldStatus = rental.getRentalStatus();

        if (rental.getRentalStatus() != RentalStatus.CONFIRMED &&
                rental.getRentalStatus() != RentalStatus.IN_PROGRESS &&
                rental.getRentalStatus() != RentalStatus.OVERDUE) {
            throw new RentalCancellationException("Only confirmed, in-progress, or overdue rentals can be cancelled");
        }
        if (cancellationReason == null || cancellationReason.trim().isEmpty()) {
            throw new RentalCancellationException("Cancellation reason is required");
        }

        rental.setRentalStatus(RentalStatus.CANCELLED);
        rental.setCancellationReason(cancellationReason);
        Rental savedRental = rentalRepository.save(rental);
        vehicleRentalSyncService.synchronizeVehicleStatusOnRentalUpdate(savedRental, oldStatus);

        try {
            invoiceService.cancelInvoicesForRental(rentalId, cancellationReason, rental.getResponsible());
        } catch (Exception e) {
            log.warn("Failed to cancel invoices for cancelled rental ID {}: {}", rentalId, e.getMessage());
        }

        try {
            contractService.cancelContractsForRental(savedRental.getId());
        } catch (Exception ignored) {}

        RentalDto rentalDto = convertToDto(savedRental);
        emailService.sendCancellationEmail(rentalDto, cancellationReason);
        return rentalDto;
    }

    public RentalDto updateRentalStatus(StatusUpdateRequest request) {
        Long rentalId = request.getRentalId();
        Rental rental = rentalRepository.findById(rentalId)
                .orElseThrow(() -> new RentalNotFoundException("Rental not found with ID: " + rentalId));

        RentalStatus current = rental.getRentalStatus();
        RentalStatus target = request.getNewStatus();
        if (target == null) {
            throw new IllegalArgumentException("New status is required");
        }

        LocalDateTime now = LocalDateTime.now();
        switch (current) {
            case CONFIRMED:
                if (target == RentalStatus.CANCELLED) {
                    if (rental.getStartDate() == null || rental.getStartDate().minusHours(48).isBefore(now)) {
                        throw new RuntimeException("Cancellation allowed only 48 hours before start date");
                    }
                } else if (target != RentalStatus.IN_PROGRESS) {
                    throw new RuntimeException("Only transitions from CONFIRMED to CANCELLED (48h) or IN_PROGRESS are allowed");
                }
                break;
            case IN_PROGRESS:
                if (target != RentalStatus.COMPLETED) {
                    throw new RuntimeException("Only transition from IN_PROGRESS to COMPLETED is allowed");
                }
                rental.setActualEndDate(now);
                break;
            case OVERDUE:
                if (target == RentalStatus.IN_PROGRESS) {
                    if (rental.getEndDate() != null && rental.getEndDate().isBefore(now)) {
                        throw new RuntimeException("Cannot transition OVERDUE to IN_PROGRESS after end date has passed");
                    }
                } else if (target == RentalStatus.CANCELLED) {
                } else {
                    throw new RuntimeException("Allowed transitions from OVERDUE are IN_PROGRESS (if end date not elapsed) or CANCELLED");
                }
                break;
            default:
                throw new RuntimeException("Status change not allowed from " + current);
        }

        rental.setRentalStatus(target);
        Rental saved = rentalRepository.save(rental);
        vehicleRentalSyncService.synchronizeVehicleStatusOnRentalUpdate(saved, current);

        if (target == RentalStatus.CONFIRMED) {
            try {
                contractService.generateForRental(saved.getId());
            } catch (Exception ignored) {}
        }

        return convertToDto(saved);
    }

    private void validateRentalDates(RentalDto rentalDto) {
        if (rentalDto.getStartDate() == null || rentalDto.getEndDate() == null) {
            throw new InvalidRentalDatesException("Start date and end date are required");
        }

        if (rentalDto.getStartDate().isAfter(rentalDto.getEndDate())) {
            throw new InvalidRentalDatesException("Start date must be before end date");
        }

        LocalDateTime minimumStartTime = LocalDateTime.now().minusHours(1);
        if (rentalDto.getStartDate().isBefore(minimumStartTime)) {
            throw new InvalidRentalDatesException("Start date cannot be too far in the past");
        }
    }

    private void validateRentalUpdateByStatus(Rental existingRental, RentalDto rentalDto) {
        RentalStatus newStatus = RentalStatus.valueOf(rentalDto.getRentalStatus());

        if (existingRental.getRentalStatus() == RentalStatus.IN_PROGRESS) {
            if (!Objects.equals(existingRental.getClient().getId(), rentalDto.getClientId())) {
                throw new RuntimeException("Cannot modify client of an in-progress rental");
            }
            if (!Objects.equals(existingRental.getVehicle().getId(), rentalDto.getVehicleId())) {
                throw new RuntimeException("Cannot modify vehicle of an in-progress rental");
            }
        }

        if (existingRental.getRentalStatus() == RentalStatus.CANCELLED) {
            throw new RuntimeException("Cannot modify a cancelled rental");
        }

        if (existingRental.getRentalStatus() == RentalStatus.COMPLETED && newStatus != RentalStatus.COMPLETED) {
            throw new RuntimeException("Cannot modify status of a completed rental");
        }
    }

    private void validateAuthorizedDrivers(List<AuthorizedDriverDto> drivers) {
        if (drivers == null || drivers.isEmpty()) return;

        for (AuthorizedDriverDto driver : drivers) {
            if (driver.getDriverName() == null || driver.getDriverName().trim().isEmpty()) {
                throw new MissingFieldException("driverName", "Driver name is required");
            }

            if (driver.getDriverLicenseNumber() == null || driver.getDriverLicenseNumber().trim().isEmpty()) {
                throw new MissingFieldException("driverLicenseNumber", "Driver license number is required");
            }

            if (driver.getDriverLicenseNumber().length() < 8) {
                throw new IllegalArgumentException("Driver license number must contain at least 8 characters");
            }

            if (driver.getDriverLicenseExpiryDate() == null) {
                throw new MissingFieldException("driverLicenseExpiryDate", "Driver license expiry date is required");
            }

            if (driver.getDriverLicenseExpiryDate().isBefore(LocalDate.now())) {
                throw new IllegalArgumentException("Driver license cannot be expired");
            }

            if (driver.getDriverPhone() != null && !driver.getDriverPhone().trim().isEmpty()) {
                if (!driver.getDriverPhone().matches("^[+]?[0-9]{8,15}$")) {
                    throw new IllegalArgumentException("Driver phone number must be valid");
                }
            }

            if (driver.getDriverEmail() != null && !driver.getDriverEmail().trim().isEmpty()) {
                if (!driver.getDriverEmail().matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
                    throw new IllegalArgumentException("Driver email must be valid");
                }
            }
        }
    }

    private void checkVehicleAvailability(RentalDto rentalDto) {
        validateRentalDateOverlap(rentalDto, null);
    }

    private void validateRentalDateOverlap(RentalDto rentalDto, Long excludeRentalId) {
        List<Rental> overlappingRentals;

        if (excludeRentalId != null) {
            overlappingRentals = rentalRepository.findOverlappingRentals(
                    rentalDto.getVehicleId(),
                    rentalDto.getStartDate(),
                    rentalDto.getEndDate(),
                    excludeRentalId
            );
        } else {
            overlappingRentals = rentalRepository.findOverlappingRentalsForCreation(
                    rentalDto.getVehicleId(),
                    rentalDto.getStartDate(),
                    rentalDto.getEndDate()
            );
        }

        if (!overlappingRentals.isEmpty()) {
            StringBuilder errorMessage = new StringBuilder();
            errorMessage.append("The vehicle is not available for this period. ");
            errorMessage.append("Already booked periods: ");

            for (Rental rental : overlappingRentals) {
                errorMessage.append(String.format(
                        "du %s au %s, ",
                        rental.getStartDate().toLocalDate(),
                        rental.getEndDate().toLocalDate()
                ));
            }

            errorMessage.setLength(errorMessage.length() - 2);

            throw new RentalDateOverlapException(errorMessage.toString());
        }
    }

    private BigDecimal calculateTotalAmount(RentalDto rentalDto, Vehicle vehicle) {
        if (rentalDto.getTotalAmount() != null && rentalDto.getTotalAmount().compareTo(BigDecimal.ZERO) > 0) {
            return rentalDto.getTotalAmount();
        }

        long days = ChronoUnit.DAYS.between(
                rentalDto.getStartDate().toLocalDate(),
                rentalDto.getEndDate().toLocalDate()
        );

        if (days == 0) {
            days = 1;
        }

        BigDecimal dailyPrice = BigDecimal.valueOf(vehicle.getDailyRentalPrice());
        return dailyPrice.multiply(BigDecimal.valueOf(days));
    }

    private RentalDto convertToDto(Rental rental) {
        RentalDto dto = new RentalDto();
        dto.setId(rental.getId());
        dto.setClientId(rental.getClient().getId());
        dto.setVehicleId(rental.getVehicle().getId());
        dto.setStartDate(rental.getStartDate());
        dto.setEndDate(rental.getEndDate());
        dto.setActualEndDate(rental.getActualEndDate());
        dto.setResponsibleId(rental.getResponsible() != null ? (long) rental.getResponsible().getId() : null);
        dto.setInternalNotes(rental.getInternalNotes());
        dto.setCustomerRating(rental.getCustomerRating());
        dto.setCustomerComment(rental.getCustomerComment());
        dto.setRentalStatus(rental.getRentalStatus().name());
        dto.setPaymentStatus(rental.getPaymentStatus().name());
        dto.setTotalAmount(rental.getTotalAmount());
        dto.setRemainingAmount(rental.getRemainingAmount());
        dto.setPaymentMethod(rental.getPaymentMethod() != null ? rental.getPaymentMethod().name() : null);
        dto.setPaymentProof(rental.getPaymentProof());
        dto.setDepositAmount(rental.getDepositAmount());
        dto.setDepositReturned(rental.getDepositReturned());
        dto.setCancellationReason(rental.getCancellationReason());
        dto.setCreatedAt(rental.getCreatedAt());
        dto.setUpdatedAt(rental.getUpdatedAt());

        if (rental.getClient() instanceof Individual) {
            Individual individual = (Individual) rental.getClient();
            dto.setClientName(individual.getFirstName() + " " + individual.getLastName());
            dto.setClientEmail(individual.getEmail());
            dto.setClientPhone(individual.getPhone());
        } else if (rental.getClient() instanceof LegalEntity) {
            LegalEntity legalEntity = (LegalEntity) rental.getClient();
            dto.setClientName(legalEntity.getCompanyName());
            dto.setClientEmail(legalEntity.getBusinessEmail());
            dto.setClientPhone(legalEntity.getBusinessPhone());
        }

        dto.setVehicleBrand(rental.getVehicle().getBrand());
        dto.setVehicleModel(String.valueOf(rental.getVehicle().getModel()));

        dto.setResponsibleName(rental.getResponsible() != null ?
                rental.getResponsible().getFirstName() + " " + rental.getResponsible().getLastName() : null);
        dto.setIsArchived(rental.getIsArchived());

        if (rental.getAuthorizedDrivers() != null) {
            List<AuthorizedDriverDto> driverDtos = rental.getAuthorizedDrivers().stream()
                    .map(this::convertToDriverDto)
                    .collect(Collectors.toList());
            dto.setAuthorizedDrivers(driverDtos);
        }

        return dto;
    }

    private AuthorizedDriverDto convertToDriverDto(AuthorizedDriver driver) {
        AuthorizedDriverDto dto = new AuthorizedDriverDto();
        dto.setId(driver.getId());
        dto.setDriverName(driver.getDriverName());
        dto.setDriverLicenseNumber(driver.getDriverLicenseNumber());

        if (driver.getDriverLicenseExpiryDate() != null) {
            dto.setDriverLicenseExpiryDate(driver.getDriverLicenseExpiryDate().toLocalDate());
        }

        dto.setDriverPhone(driver.getDriverPhone());
        dto.setDriverEmail(driver.getDriverEmail());
        return dto;
    }

    private AuthorizedDriver convertToAuthorizedDriver(AuthorizedDriverDto driverDto, Rental rental) {
        AuthorizedDriver driver = new AuthorizedDriver();
        driver.setRental(rental);
        driver.setDriverName(driverDto.getDriverName());
        driver.setDriverLicenseNumber(driverDto.getDriverLicenseNumber());

        if (driverDto.getDriverLicenseExpiryDate() != null) {
            driver.setDriverLicenseExpiryDate(driverDto.getDriverLicenseExpiryDate().atStartOfDay());
        }

        driver.setDriverPhone(driverDto.getDriverPhone());
        driver.setDriverEmail(driverDto.getDriverEmail());
        return driver;
    }

    public void archiveRental(Long rentalId) {
        Rental rental = rentalRepository.findById(rentalId)
                .orElseThrow(() -> new RentalNotFoundException("Rental not found with ID: " + rentalId));
        rental.setIsArchived(true);
        rentalRepository.save(rental);
        vehicleRentalSyncService.forceSyncVehicleStatus(rental.getVehicle().getId());
    }

    public RentalDto restoreRental(Long rentalId) {
        Rental rental = rentalRepository.findByIdAndIsArchivedTrue(rentalId)
                .orElseThrow(() -> new RentalNotFoundException("Archived rental not found with ID: " + rentalId));
        rental.setIsArchived(false);
        Rental savedRental = rentalRepository.save(rental);
        vehicleRentalSyncService.forceSyncVehicleStatus(savedRental.getVehicle().getId());

        return convertToDto(savedRental);
    }

    public List<RentalDto> getArchivedRentals() {
        List<Rental> archivedRentals = rentalRepository.findByIsArchivedTrue();
        return archivedRentals.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    public List<RentalDto> getCurrentRentals() {
        List<Rental> currentRentals = rentalRepository.findByIsArchivedFalse();
        return currentRentals.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    public Long getArchivedRentalsCount() {
        return rentalRepository.countByIsArchivedTrue();
    }

    public Long getCurrentRentalsCount() {
        return rentalRepository.countByIsArchivedFalse();
    }

    private RentalDetailDto convertToDetailDto(Rental rental) {
        ClientListDto clientDto = null;
        if (rental.getClient() instanceof Individual) {
            Individual ind = (Individual) rental.getClient();
            clientDto = ClientListDto.builder()
                    .id(ind.getId())
                    .legalStatus("INDIVIDUAL")
                    .cin(ind.getCin())
                    .passport(ind.getPassport())
                    .firstName(ind.getFirstName())
                    .lastName(ind.getLastName())
                    .phone(ind.getPhone())
                    .email(ind.getEmail())
                    .archived(ind.getArchived())
                    .archivedAt(ind.getArchivedAt())
                    .build();
        } else if (rental.getClient() instanceof LegalEntity) {
            LegalEntity le = (LegalEntity) rental.getClient();
            clientDto = ClientListDto.builder()
                    .id(le.getId())
                    .legalStatus("LEGAL_ENTITY")
                    .taxId(le.getTaxId())
                    .tradeRegister(le.getTradeRegister())
                    .companyName(le.getCompanyName())
                    .businessPhone(le.getBusinessPhone())
                    .businessEmail(le.getBusinessEmail())
                    .archived(le.getArchived())
                    .archivedAt(le.getArchivedAt())
                    .build();
        }

        Vehicle vehicle = rental.getVehicle();
        VehicleDto vehicleDto = VehicleDto.builder()
                .id(vehicle.getId())
                .plateNumber(vehicle.getPlateNumber())
                .brand(vehicle.getBrand())
                .model(vehicle.getModel())
                .type(vehicle.getType())
                .annualTax(vehicle.getAnnualTax())
                .color(vehicle.getColor())
                .seatsNumber(vehicle.getSeatsNumber())
                .doorsNumber(vehicle.getDoorsNumber())
                .engineType(vehicle.getEngineType())
                .bodyType(vehicle.getBodyType())
                .fiscalHorsePower(vehicle.getFiscalHorsePower())
                .transmissionType(vehicle.getTransmissionType())
                .consumption(vehicle.getConsumption())
                .dailyRentalPrice(vehicle.getDailyRentalPrice())
                .weeklyRentalPrice(vehicle.getWeeklyRentalPrice())
                .monthlyRentalPrice(vehicle.getMonthlyRentalPrice())
                .acquisitionDate(vehicle.getAcquisitionDate())
                .agencyRegistrationDate(vehicle.getAgencyRegistrationDate())
                .status(vehicle.getStatus())
                .build();

        UserDto responsibleDto = null;
        if (rental.getResponsible() != null) {
            var responsible = rental.getResponsible();
            responsibleDto = new UserDto();
            responsibleDto.setKeycloakId(responsible.getKeycloakId());
            responsibleDto.setUsername(null);
            responsibleDto.setEmail(responsible.getEmail());
            responsibleDto.setRoles(null);
            responsibleDto.setAddress(responsible.getAddress());
            responsibleDto.setBirthDate(responsible.getBirthDate());
            responsibleDto.setPhoneNumber(responsible.getPhoneNumber());
            responsibleDto.setFirstName(responsible.getFirstName());
            responsibleDto.setLastName(responsible.getLastName());
            responsibleDto.setProfilePicture(responsible.getProfilePicture());
        }

        List<AuthorizedDriverDto> driverDtos = null;
        if (rental.getAuthorizedDrivers() != null) {
            driverDtos = rental.getAuthorizedDrivers().stream()
                    .map(this::convertToDriverDto)
                    .collect(Collectors.toList());
        }

        long durationDays = ChronoUnit.DAYS.between(rental.getStartDate(), rental.getEndDate());
        BigDecimal dailyRate = durationDays > 0 ?
                rental.getTotalAmount().divide(BigDecimal.valueOf(durationDays), 2, java.math.RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        BigDecimal totalDeposit = rental.getDepositAmount() != null ? rental.getDepositAmount() : BigDecimal.ZERO;
        BigDecimal depositBalance = (rental.getDepositAmount() != null && rental.getDepositReturned() != null) ?
                rental.getDepositAmount().subtract(rental.getDepositReturned()) :
                (rental.getDepositAmount() != null ? rental.getDepositAmount() : BigDecimal.ZERO);
        LocalDateTime now = LocalDateTime.now();
        boolean isOverdue = rental.getEndDate().isBefore(now) &&
                (rental.getActualEndDate() == null || rental.getActualEndDate().isAfter(rental.getEndDate()));
        Long overdueDays = null;
        BigDecimal overduePenalty = null;
        if (isOverdue) {
            overdueDays = ChronoUnit.DAYS.between(rental.getEndDate(),
                    rental.getActualEndDate() != null ? rental.getActualEndDate() : now);
            overduePenalty = dailyRate.multiply(BigDecimal.valueOf(0.2)).multiply(BigDecimal.valueOf(overdueDays));
        }

        return RentalDetailDto.builder()
                .id(rental.getId())
                .startDate(rental.getStartDate())
                .endDate(rental.getEndDate())
                .actualEndDate(rental.getActualEndDate())
                .rentalStatus(rental.getRentalStatus())
                .paymentStatus(rental.getPaymentStatus())
                .totalAmount(rental.getTotalAmount())
                .remainingAmount(rental.getRemainingAmount())
                .paymentMethod(rental.getPaymentMethod() != null ? rental.getPaymentMethod().name() : null)
                .paymentProof(rental.getPaymentProof())
                .depositAmount(rental.getDepositAmount())
                .depositReturned(rental.getDepositReturned())
                .internalNotes(rental.getInternalNotes())
                .customerRating(rental.getCustomerRating())
                .customerComment(rental.getCustomerComment())
                .cancellationReason(rental.getCancellationReason())
                .createdAt(rental.getCreatedAt())
                .updatedAt(rental.getUpdatedAt())
                .client(clientDto)
                .vehicle(vehicleDto)
                .responsible(responsibleDto)
                .authorizedDrivers(driverDtos)
                .rentalDurationDays(durationDays)
                .dailyRate(dailyRate)
                .totalDeposit(totalDeposit)
                .depositBalance(depositBalance)
                .isOverdue(isOverdue)
                .overdueDays(overdueDays)
                .overduePenalty(overduePenalty)
                .build();
    }

    public RentalExtensionResponse extendRental(Long rentalId, RentalExtensionRequest extensionRequest) {
        Rental existingRental = rentalRepository.findById(rentalId)
                .orElseThrow(() -> new RentalNotFoundException("Rental not found with ID: " + rentalId));

        if (existingRental.getRentalStatus() != RentalStatus.CONFIRMED &&
                existingRental.getRentalStatus() != RentalStatus.IN_PROGRESS) {
            throw new InvalidRentalDatesException("Only confirmed or in-progress rentals can be extended");
        }

        if (extensionRequest == null || extensionRequest.getNewEndDate() == null) {
            throw new InvalidRentalDatesException("New end date is required");
        }

        if (!extensionRequest.getNewEndDate().isAfter(existingRental.getEndDate())) {
            throw new InvalidRentalDatesException("New end date must be after the current end date");
        }

        List<Rental> overlaps = rentalRepository.findOverlappingRentals(
                existingRental.getVehicle().getId(),
                existingRental.getStartDate(),
                extensionRequest.getNewEndDate(),
                existingRental.getId()
        );

        boolean hasConflict = overlaps.stream()
                .anyMatch(r -> !Objects.equals(r.getId(), existingRental.getId())
                        && Boolean.FALSE.equals(r.getIsArchived())
                        && (r.getRentalStatus() == RentalStatus.CONFIRMED || r.getRentalStatus() == RentalStatus.IN_PROGRESS));

        if (hasConflict) {
            throw new VehicleNotAvailableException("Vehicle is not available for the requested period. Conflict with existing rental.");
        }

        LocalDateTime oldEndDate = existingRental.getEndDate();

        long additionalDays = ChronoUnit.DAYS.between(oldEndDate.toLocalDate(), extensionRequest.getNewEndDate().toLocalDate());
        if (additionalDays == 0) additionalDays = 1;

        long initialDays = Math.max(1, ChronoUnit.DAYS.between(existingRental.getStartDate().toLocalDate(), oldEndDate.toLocalDate()));
        BigDecimal dailyRate = initialDays > 0
                ? existingRental.getTotalAmount().divide(BigDecimal.valueOf(initialDays), 2, java.math.RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        BigDecimal additionalAmount = dailyRate.multiply(BigDecimal.valueOf(additionalDays));

        BigDecimal oldTotal = existingRental.getTotalAmount() != null ? existingRental.getTotalAmount() : BigDecimal.ZERO;
        BigDecimal oldRemaining = existingRental.getRemainingAmount();

        existingRental.setEndDate(extensionRequest.getNewEndDate());
        existingRental.setTotalAmount(oldTotal.add(additionalAmount));
        existingRental.setRemainingAmount((oldRemaining != null ? oldRemaining : oldTotal).add(additionalAmount));
        existingRental.setUpdatedAt(LocalDateTime.now());

        Rental updated = rentalRepository.save(existingRental);

        try {
            emailService.sendRentalExtensionEmail(updated, oldEndDate, extensionRequest.getNewEndDate(), additionalAmount);
        } catch (Exception e) {
        }

        return RentalExtensionResponse.builder()
                .rentalId(updated.getId())
                .message("Rental extended successfully")
                .oldEndDate(oldEndDate)
                .newEndDate(extensionRequest.getNewEndDate())
                .additionalDays(additionalDays)
                .additionalAmount(additionalAmount)
                .newTotalAmount(updated.getTotalAmount())
                .remainingAmount(updated.getRemainingAmount())
                .extendedAt(LocalDateTime.now())
                .build();
    }

    @Scheduled(fixedDelay = 300000)
    public void cleanupStatusInconsistencies() {
        try {
            log.debug("Starting periodic status consistency cleanup");
            vehicleRentalSyncService.validateStatusConsistency();
        } catch (Exception e) {
            log.error("Error during periodic status cleanup", e);
        }
    }

    public boolean checkRentalOverlap(RentalDto rentalDto) {
        List<Rental> overlappingRentals;
        Long excludeRentalId = rentalDto.getId();
        if (excludeRentalId != null) {
            overlappingRentals = rentalRepository.findOverlappingRentals(
                rentalDto.getVehicleId(),
                rentalDto.getStartDate(),
                rentalDto.getEndDate(),
                excludeRentalId
            );
        } else {
            overlappingRentals = rentalRepository.findOverlappingRentalsForCreation(
                rentalDto.getVehicleId(),
                rentalDto.getStartDate(),
                rentalDto.getEndDate()
            );
        }
        return !overlappingRentals.isEmpty();
    }

    public Long getActiveRentalsCount() {
        LocalDateTime now = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0).withNano(0);
        return rentalRepository.countActiveRentals(now);
    }

    @Autowired
    private ExcelExportService excelExportService;

    public byte[] exportRentalsToExcel() {
        List<RentalDto> rentals = getAllRentals();
        return excelExportService.exportRentalsToExcel(rentals);
    }
}