package fr.norsys.renthub.backend.rentals.service;

import fr.norsys.renthub.backend.rentals.dto.RentalDto;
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
        return rentalRepository.findAll().stream()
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
                if (responsible == null) {
                }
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

            if (rentalDto.getAuthorizedDrivers() != null && !rentalDto.getAuthorizedDrivers().isEmpty()) {
                List<AuthorizedDriver> authorizedDrivers = rentalDto.getAuthorizedDrivers().stream()
                        .map(driverDto -> convertToAuthorizedDriver(driverDto, rental))
                        .collect(Collectors.toList());
                rental.setAuthorizedDrivers(authorizedDrivers);
            }

            Rental savedRental = rentalRepository.save(rental);

            try {
                emailService.sendRentalConfirmationEmail(savedRental);
            } catch (Exception e) {
            }

            return convertToDto(savedRental);

        } catch (Exception e) {
            throw e;
        }
    }

    public RentalDto updateRental(Long id, RentalDto rentalDto) {

        Rental existingRental = rentalRepository.findById(id)
                .orElseThrow(() -> new RentalNotFoundException("Location non trouvée avec l'ID: " + id));

        validateRentalData(rentalDto);
        validateRentalDates(rentalDto);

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
}