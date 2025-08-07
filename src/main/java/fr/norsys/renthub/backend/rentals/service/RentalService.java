package fr.norsys.renthub.backend.rentals.service;

import fr.norsys.renthub.backend.clients.dtos.ClientListDto;
import fr.norsys.renthub.backend.rentals.dto.RentalDto;
import fr.norsys.renthub.backend.rentals.dto.RentalDetailDto;
import fr.norsys.renthub.backend.rentals.dto.AuthorizedDriverDto;
import fr.norsys.renthub.backend.rentals.model.Rental;
import fr.norsys.renthub.backend.rentals.model.AuthorizedDriver;
import fr.norsys.renthub.backend.rentals.enums.RentalStatus;
import fr.norsys.renthub.backend.rentals.enums.PaymentStatus;
import fr.norsys.renthub.backend.rentals.repository.RentalRepository;
import fr.norsys.renthub.backend.clients.model.Client;
import fr.norsys.renthub.backend.clients.model.Individual;
import fr.norsys.renthub.backend.clients.model.LegalEntity;
import fr.norsys.renthub.backend.clients.repositories.ClientRepository;
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import fr.norsys.renthub.backend.vehicles.repository.VehicleRepository;
import fr.norsys.renthub.backend.auth.models.User;
import fr.norsys.renthub.backend.auth.repositories.UserRepository;
import fr.norsys.renthub.backend.notifications.service.EmailService;
import fr.norsys.renthub.backend.rentals.exceptions.RentalNotFoundException;
import fr.norsys.renthub.backend.rentals.exceptions.VehicleNotAvailableException;
import fr.norsys.renthub.backend.rentals.exceptions.InvalidRentalDatesException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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

    public List<RentalDto> getAllRentals() {
        return rentalRepository.findByIsArchivedFalse().stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    public RentalDto getRentalById(Long id) {
        Rental rental = rentalRepository.findById(id)
                .orElseThrow(() -> new RentalNotFoundException("Location non trouvée avec l'ID: " + id));
        return convertToDto(rental);
    }

    public RentalDto createRental(RentalDto rentalDto) {
        try {
            validateRentalData(rentalDto);
            validateRentalDates(rentalDto);
            checkVehicleAvailability(rentalDto);

            Client client = clientRepository.findById(rentalDto.getClientId())
                    .orElseThrow(() -> new RuntimeException("Client non trouvé avec l'ID: " + rentalDto.getClientId()));

            Vehicle vehicle = vehicleRepository.findById(rentalDto.getVehicleId())
                    .orElseThrow(() -> new RuntimeException("Véhicule non trouvé avec l'ID: " + rentalDto.getVehicleId()));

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

            try {
                rental.setRentalStatus(RentalStatus.valueOf(rentalDto.getRentalStatus().toUpperCase()));
            } catch (IllegalArgumentException e) {
                throw new RuntimeException("Statut de location invalide: " + rentalDto.getRentalStatus() +
                        ". Valeurs acceptées: " + java.util.Arrays.toString(RentalStatus.values()));
            }

            try {
                rental.setPaymentStatus(PaymentStatus.valueOf(rentalDto.getPaymentStatus().toUpperCase()));
            } catch (IllegalArgumentException e) {
                throw new RuntimeException("Statut de paiement invalide: " + rentalDto.getPaymentStatus() +
                        ". Valeurs acceptées: " + java.util.Arrays.toString(PaymentStatus.values()));
            }

            rental.setTotalAmount(calculateTotalAmount(rentalDto, vehicle));
            rental.setRemainingAmount(rentalDto.getRemainingAmount() != null ?
                    rentalDto.getRemainingAmount() : rental.getTotalAmount());
            rental.setPaymentMethod(rentalDto.getPaymentMethod());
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

            try {
                emailService.sendRentalConfirmationEmail(savedRental);
            } catch (Exception e) {
                log.warn("Erreur lors de l'envoi de l'email de confirmation: {}", e.getMessage());
            }

            return convertToDto(savedRental);

        } catch (Exception e) {
            log.error("Erreur lors de la création de la location: {}", e.getMessage());
            throw e;
        }
    }

    public RentalDto updateRental(Long id, RentalDto rentalDto) {
        Rental existingRental = rentalRepository.findById(id)
                .orElseThrow(() -> new RentalNotFoundException("Location non trouvée avec l'ID: " + id));

        validateRentalData(rentalDto);
        validateRentalDates(rentalDto);
        validateRentalUpdateByStatus(existingRental, rentalDto);

        if (!Objects.equals(existingRental.getVehicle().getId(), rentalDto.getVehicleId()) ||
                !Objects.equals(existingRental.getStartDate(), rentalDto.getStartDate()) ||
                !Objects.equals(existingRental.getEndDate(), rentalDto.getEndDate())) {
            checkVehicleAvailability(rentalDto);
        }

        Client client = clientRepository.findById(rentalDto.getClientId())
                .orElseThrow(() -> new RuntimeException("Client non trouvé avec l'ID: " + rentalDto.getClientId()));
        Vehicle vehicle = vehicleRepository.findById(rentalDto.getVehicleId())
                .orElseThrow(() -> new RuntimeException("Véhicule non trouvé avec l'ID: " + rentalDto.getVehicleId()));

        User responsible = null;
        if (rentalDto.getResponsibleId() != null) {
            responsible = userRepository.findById(rentalDto.getResponsibleId()).orElse(null);
        }

        existingRental.setClient(client);
        existingRental.setVehicle(vehicle);
        existingRental.setStartDate(rentalDto.getStartDate());
        existingRental.setEndDate(rentalDto.getEndDate());
        existingRental.setActualEndDate(rentalDto.getActualEndDate());
        existingRental.setResponsible(responsible);
        existingRental.setInternalNotes(rentalDto.getInternalNotes());
        existingRental.setCustomerRating(rentalDto.getCustomerRating());
        existingRental.setCustomerComment(rentalDto.getCustomerComment());

        if (rentalDto.getRentalStatus() != null && !rentalDto.getRentalStatus().trim().isEmpty()) {
            existingRental.setRentalStatus(RentalStatus.valueOf(rentalDto.getRentalStatus().toUpperCase()));
        }

        if (rentalDto.getPaymentStatus() != null && !rentalDto.getPaymentStatus().trim().isEmpty()) {
            existingRental.setPaymentStatus(PaymentStatus.valueOf(rentalDto.getPaymentStatus().toUpperCase()));
        }

        existingRental.setTotalAmount(calculateTotalAmount(rentalDto, vehicle));
        existingRental.setRemainingAmount(rentalDto.getRemainingAmount());
        existingRental.setPaymentMethod(rentalDto.getPaymentMethod());
        existingRental.setPaymentProof(rentalDto.getPaymentProof());
        existingRental.setDepositAmount(rentalDto.getDepositAmount());
        existingRental.setDepositReturned(rentalDto.getDepositReturned());

        if (rentalDto.getAuthorizedDrivers() != null && !rentalDto.getAuthorizedDrivers().isEmpty()) {
            try {
                validateAuthorizedDrivers(rentalDto.getAuthorizedDrivers());
            } catch (RuntimeException e) {
                log.warn("Driver validation ignored for frontend compatibility: {}", e.getMessage());
            }
            List<AuthorizedDriver> authorizedDrivers = rentalDto.getAuthorizedDrivers().stream()
                    .map(driverDto -> convertToAuthorizedDriver(driverDto, existingRental))
                    .collect(Collectors.toList());
            existingRental.setAuthorizedDrivers(authorizedDrivers);
        } else {
            existingRental.setAuthorizedDrivers(null);
        }

        logRentalChanges(existingRental, rentalDto);

        Rental savedRental = rentalRepository.save(existingRental);
        return convertToDto(savedRental);
    }

    public void deleteRental(Long id) {
        if (!rentalRepository.existsById(id)) {
            throw new RentalNotFoundException("Location non trouvée avec l'ID: " + id);
        }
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
            throw new IllegalArgumentException("Statut de location invalide: " + status +
                    ". Valeurs acceptées: " + java.util.Arrays.toString(RentalStatus.values()));
        }
    }

    private void validateRentalData(RentalDto rentalDto) {
        if (rentalDto == null) {
            throw new IllegalArgumentException("Les données de location sont obligatoires");
        }
        if (rentalDto.getClientId() == null) {
            throw new IllegalArgumentException("L'ID du client est obligatoire");
        }
        if (rentalDto.getVehicleId() == null) {
            throw new IllegalArgumentException("L'ID du véhicule est obligatoire");
        }
        if (rentalDto.getRentalStatus() == null || rentalDto.getRentalStatus().trim().isEmpty()) {
            throw new IllegalArgumentException("Le statut de location est obligatoire");
        }
        if (rentalDto.getPaymentStatus() == null || rentalDto.getPaymentStatus().trim().isEmpty()) {
            throw new IllegalArgumentException("Le statut de paiement est obligatoire");
        }
    }

    public RentalDetailDto getRentalDetailById(Long id) {
        Rental rental = rentalRepository.findById(id)
                .orElseThrow(() -> new RentalNotFoundException("Location non trouvée avec l'ID: " + id));
        return convertToDetailDto(rental);
    }

    private void validateRentalDates(RentalDto rentalDto) {
        if (rentalDto.getStartDate() == null || rentalDto.getEndDate() == null) {
            throw new InvalidRentalDatesException("Les dates de début et de fin sont obligatoires");
        }

        if (rentalDto.getStartDate().isAfter(rentalDto.getEndDate())) {
            throw new InvalidRentalDatesException("La date de début doit être antérieure à la date de fin");
        }

        LocalDateTime minimumStartTime = LocalDateTime.now().minusHours(1);
        if (rentalDto.getStartDate().isBefore(minimumStartTime)) {
            throw new InvalidRentalDatesException("La date de début ne peut pas être trop ancienne");
        }
    }

    private void validateRentalUpdateByStatus(Rental existingRental, RentalDto rentalDto) {
        RentalStatus newStatus = RentalStatus.valueOf(rentalDto.getRentalStatus());

        if (newStatus == RentalStatus.COMPLETED && rentalDto.getActualEndDate() == null) {
            log.warn("Actual end date missing for COMPLETED status - validation ignored for frontend compatibility");
        }

        if (existingRental.getRentalStatus() == RentalStatus.IN_PROGRESS) {
            if (!Objects.equals(existingRental.getClient().getId(), rentalDto.getClientId())) {
                throw new RuntimeException("Impossible de modifier le client d'une location en cours");
            }
            if (!Objects.equals(existingRental.getVehicle().getId(), rentalDto.getVehicleId())) {
                throw new RuntimeException("Impossible de modifier le véhicule d'une location en cours");
            }
        }

        if (existingRental.getRentalStatus() == RentalStatus.CANCELLED) {
            throw new RuntimeException("Impossible de modifier une location annulée");
        }

        if (existingRental.getRentalStatus() == RentalStatus.COMPLETED && newStatus != RentalStatus.COMPLETED) {
            throw new RuntimeException("Impossible de modifier le statut d'une location terminée");
        }
    }

    private void validateAuthorizedDrivers(List<AuthorizedDriverDto> drivers) {
        if (drivers == null || drivers.isEmpty()) return;

        for (AuthorizedDriverDto driver : drivers) {
            if (driver.getDriverName() == null || driver.getDriverName().trim().isEmpty()) {
                throw new RuntimeException("Le nom du conducteur est obligatoire");
            }

            if (driver.getDriverLicenseNumber() == null || driver.getDriverLicenseNumber().trim().isEmpty()) {
                throw new RuntimeException("Le numéro de permis de conduire est obligatoire");
            }

            if (driver.getDriverLicenseNumber().length() < 8) {
                throw new RuntimeException("Le numéro de permis doit contenir au moins 8 caractères");
            }

            if (driver.getDriverLicenseExpiryDate() == null) {
                throw new RuntimeException("La date d'expiration du permis est obligatoire");
            }

            if (driver.getDriverLicenseExpiryDate().isBefore(LocalDate.now())) {
                throw new RuntimeException("Le permis de conduire ne peut pas être expiré");
            }

            if (driver.getDriverPhone() != null && !driver.getDriverPhone().trim().isEmpty()) {
                if (!driver.getDriverPhone().matches("^[+]?[0-9]{8,15}$")) {
                    throw new RuntimeException("Le numéro de téléphone du conducteur doit être valide");
                }
            }

            if (driver.getDriverEmail() != null && !driver.getDriverEmail().trim().isEmpty()) {
                if (!driver.getDriverEmail().matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
                    throw new RuntimeException("L'email du conducteur doit être valide");
                }
            }
        }
    }

    private void logRentalChanges(Rental existingRental, RentalDto rentalDto) {
        StringBuilder changes = new StringBuilder();
        changes.append("Rental modifications ID ").append(existingRental.getId()).append(": ");

        if (!Objects.equals(existingRental.getClient().getId(), rentalDto.getClientId())) {
            changes.append("Client changed from ").append(existingRental.getClient().getId())
                    .append(" to ").append(rentalDto.getClientId()).append("; ");
        }

        if (!Objects.equals(existingRental.getVehicle().getId(), rentalDto.getVehicleId())) {
            changes.append("Vehicle changed from ").append(existingRental.getVehicle().getId())
                    .append(" to ").append(rentalDto.getVehicleId()).append("; ");
        }

        if (!Objects.equals(existingRental.getStartDate(), rentalDto.getStartDate())) {
            changes.append("Start date changed from ").append(existingRental.getStartDate())
                    .append(" to ").append(rentalDto.getStartDate()).append("; ");
        }

        if (!Objects.equals(existingRental.getEndDate(), rentalDto.getEndDate())) {
            changes.append("End date changed from ").append(existingRental.getEndDate())
                    .append(" to ").append(rentalDto.getEndDate()).append("; ");
        }

        if (!Objects.equals(existingRental.getRentalStatus().name(), rentalDto.getRentalStatus())) {
            changes.append("Status changed from ").append(existingRental.getRentalStatus())
                    .append(" to ").append(rentalDto.getRentalStatus()).append("; ");
        }

        if (!Objects.equals(existingRental.getPaymentStatus().name(), rentalDto.getPaymentStatus())) {
            changes.append("Payment status changed from ").append(existingRental.getPaymentStatus())
                    .append(" to ").append(rentalDto.getPaymentStatus()).append("; ");
        }

        BigDecimal newTotalAmount = calculateTotalAmount(rentalDto, existingRental.getVehicle());
        if (!Objects.equals(existingRental.getTotalAmount(), newTotalAmount)) {
            changes.append("Total amount changed from ").append(existingRental.getTotalAmount())
                    .append(" to ").append(newTotalAmount).append("; ");
        }

        if (!Objects.equals(existingRental.getInternalNotes(), rentalDto.getInternalNotes())) {
            changes.append("Internal notes modified; ");
        }

        if (!Objects.equals(existingRental.getCustomerRating(), rentalDto.getCustomerRating())) {
            changes.append("Customer rating changed from ").append(existingRental.getCustomerRating())
                    .append(" to ").append(rentalDto.getCustomerRating()).append("; ");
        }

        if (!Objects.equals(existingRental.getCustomerComment(), rentalDto.getCustomerComment())) {
            changes.append("Customer comment modified; ");
        }

        if (!Objects.equals(existingRental.getPaymentMethod(), rentalDto.getPaymentMethod())) {
            changes.append("Payment method changed from ").append(existingRental.getPaymentMethod())
                    .append(" to ").append(rentalDto.getPaymentMethod()).append("; ");
        }

        if (!Objects.equals(existingRental.getDepositAmount(), rentalDto.getDepositAmount())) {
            changes.append("Deposit amount changed from ").append(existingRental.getDepositAmount())
                    .append(" to ").append(rentalDto.getDepositAmount()).append("; ");
        }

        if (!Objects.equals(existingRental.getDepositReturned(), rentalDto.getDepositReturned())) {
            changes.append("Deposit returned changed from ").append(existingRental.getDepositReturned())
                    .append(" to ").append(rentalDto.getDepositReturned()).append("; ");
        }

        if (changes.toString().contains("; ")) {
            log.info(changes.toString());
        }
    }

    private void checkVehicleAvailability(RentalDto rentalDto) {
        List<Rental> overlappingRentals = rentalRepository.findOverlappingRentals(
                rentalDto.getVehicleId(),
                rentalDto.getStartDate(),
                rentalDto.getEndDate()
        );

        if (!overlappingRentals.isEmpty()) {
            throw new VehicleNotAvailableException("Le véhicule n'est pas disponible pour cette période");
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
        dto.setPaymentMethod(rental.getPaymentMethod());
        dto.setPaymentProof(rental.getPaymentProof());
        dto.setDepositAmount(rental.getDepositAmount());
        dto.setDepositReturned(rental.getDepositReturned());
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
                .orElseThrow(() -> new RentalNotFoundException("Location non trouvée avec l'ID: " + rentalId));
        rental.setIsArchived(true);
        rentalRepository.save(rental);
    }

    public RentalDto restoreRental(Long rentalId) {
        Rental rental = rentalRepository.findByIdAndIsArchivedTrue(rentalId)
                .orElseThrow(() -> new RentalNotFoundException("Location archivée non trouvée avec l'ID: " + rentalId));
        rental.setIsArchived(false);
        Rental savedRental = rentalRepository.save(rental);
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
        BigDecimal dailyRate = durationDays > 0 ? rental.getTotalAmount().divide(BigDecimal.valueOf(durationDays), 2, BigDecimal.ROUND_HALF_UP) : BigDecimal.ZERO;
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
                .paymentMethod(rental.getPaymentMethod())
                .paymentProof(rental.getPaymentProof())
                .depositAmount(rental.getDepositAmount())
                .depositReturned(rental.getDepositReturned())
                .internalNotes(rental.getInternalNotes())
                .customerRating(rental.getCustomerRating())
                .customerComment(rental.getCustomerComment())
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
}