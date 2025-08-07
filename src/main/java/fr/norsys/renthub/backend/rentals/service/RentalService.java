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
import fr.norsys.renthub.backend.rentals.exceptions.RentalNotFoundException;
import fr.norsys.renthub.backend.rentals.exceptions.VehicleNotAvailableException;
import fr.norsys.renthub.backend.rentals.exceptions.InvalidRentalDatesException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@Transactional
public class RentalService {

    @Autowired
    private RentalRepository rentalRepository;

    @Autowired
    private ClientRepository clientRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private UserRepository userRepository;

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
        validateRentalDates(rentalDto);
        checkVehicleAvailability(rentalDto);
        
        Client client = clientRepository.findById(rentalDto.getClientId())
                .orElseThrow(() -> new RuntimeException("Client non trouvé"));
        
        Vehicle vehicle = vehicleRepository.findById(rentalDto.getVehicleId())
                .orElseThrow(() -> new RuntimeException("Véhicule non trouvé"));
        
        User responsible = null;
        if (rentalDto.getResponsibleId() != null) {
            responsible = userRepository.findById(rentalDto.getResponsibleId())
                    .orElseThrow(() -> new RuntimeException("Utilisateur responsable non trouvé"));
        }

        Rental rental = new Rental();
        rental.setClient(client);
        rental.setVehicle(vehicle);
        rental.setStartDate(rentalDto.getStartDate());
        rental.setEndDate(rentalDto.getEndDate());
        rental.setResponsible(responsible);
        rental.setInternalNotes(rentalDto.getInternalNotes());
        rental.setRentalStatus(RentalStatus.valueOf(rentalDto.getRentalStatus()));
        rental.setPaymentStatus(PaymentStatus.valueOf(rentalDto.getPaymentStatus()));
        rental.setTotalAmount(calculateTotalAmount(rentalDto));
        rental.setRemainingAmount(rental.getTotalAmount());
        rental.setPaymentMethod(rentalDto.getPaymentMethod());
        rental.setDepositAmount(rentalDto.getDepositAmount());
        rental.setIsArchived(rentalDto.getIsArchived() != null ? rentalDto.getIsArchived() : false);

        if (rentalDto.getAuthorizedDrivers() != null && !rentalDto.getAuthorizedDrivers().isEmpty()) {
            List<AuthorizedDriver> authorizedDrivers = rentalDto.getAuthorizedDrivers().stream()
                    .map(driverDto -> convertToAuthorizedDriver(driverDto, rental))
                    .collect(Collectors.toList());
            rental.setAuthorizedDrivers(authorizedDrivers);
        }

        Rental savedRental = rentalRepository.save(rental);
        return convertToDto(savedRental);
    }

    public RentalDto updateRental(Long id, RentalDto rentalDto) {
        Rental existingRental = rentalRepository.findById(id)
                .orElseThrow(() -> new RentalNotFoundException("Location non trouvée avec l'ID: " + id));

        validateRentalDates(rentalDto);
        
        if (!Objects.equals(existingRental.getVehicle().getId(), rentalDto.getVehicleId()) ||
            !Objects.equals(existingRental.getStartDate(), rentalDto.getStartDate()) ||
            !Objects.equals(existingRental.getEndDate(), rentalDto.getEndDate())) {
            checkVehicleAvailability(rentalDto);
        }

        Client client = clientRepository.findById(rentalDto.getClientId())
                .orElseThrow(() -> new RuntimeException("Client non trouvé"));
        
        Vehicle vehicle = vehicleRepository.findById(rentalDto.getVehicleId())
                .orElseThrow(() -> new RuntimeException("Véhicule non trouvé"));
        
        User responsible = null;
        if (rentalDto.getResponsibleId() != null) {
            responsible = userRepository.findById(rentalDto.getResponsibleId())
                    .orElseThrow(() -> new RuntimeException("Utilisateur responsable non trouvé"));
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
        existingRental.setRentalStatus(RentalStatus.valueOf(rentalDto.getRentalStatus()));
        existingRental.setPaymentStatus(PaymentStatus.valueOf(rentalDto.getPaymentStatus()));
        existingRental.setTotalAmount(calculateTotalAmount(rentalDto));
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
        return rentalRepository.findByRentalStatus(RentalStatus.valueOf(status)).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    private void validateRentalDates(RentalDto rentalDto) {
        if (rentalDto.getStartDate() == null || rentalDto.getEndDate() == null) {
            throw new InvalidRentalDatesException("Les dates de début et de fin sont obligatoires");
        }
        
        if (rentalDto.getStartDate().isAfter(rentalDto.getEndDate())) {
            throw new InvalidRentalDatesException("La date de début doit être antérieure à la date de fin");
        }
        
        if (rentalDto.getStartDate().isBefore(LocalDateTime.now())) {
            throw new InvalidRentalDatesException("La date de début ne peut pas être dans le passé");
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

    private BigDecimal calculateTotalAmount(RentalDto rentalDto) {
        if (rentalDto.getTotalAmount() != null) {
            return rentalDto.getTotalAmount();
        }
        
        long days = ChronoUnit.DAYS.between(rentalDto.getStartDate(), rentalDto.getEndDate());
        Vehicle vehicle = vehicleRepository.findById(rentalDto.getVehicleId())
                .orElseThrow(() -> new RuntimeException("Véhicule non trouvé"));
        
        return BigDecimal.valueOf(vehicle.getDailyRentalPrice()).multiply(BigDecimal.valueOf(days));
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
        dto.setDriverLicenseExpiryDate(driver.getDriverLicenseExpiryDate());
        dto.setDriverPhone(driver.getDriverPhone());
        dto.setDriverEmail(driver.getDriverEmail());
        return dto;
    }

    private AuthorizedDriver convertToAuthorizedDriver(AuthorizedDriverDto driverDto, Rental rental) {
        AuthorizedDriver driver = new AuthorizedDriver();
        driver.setRental(rental);
        driver.setDriverName(driverDto.getDriverName());
        driver.setDriverLicenseNumber(driverDto.getDriverLicenseNumber());
        driver.setDriverLicenseExpiryDate(driverDto.getDriverLicenseExpiryDate());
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
} 