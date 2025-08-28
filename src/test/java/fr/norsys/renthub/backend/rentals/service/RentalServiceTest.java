package fr.norsys.renthub.backend.rentals.service;

import fr.norsys.renthub.backend.rentals.dto.RentalDetailDto;
import fr.norsys.renthub.backend.rentals.dto.RentalExtensionRequest;
import fr.norsys.renthub.backend.rentals.dto.RentalExtensionResponse;
import fr.norsys.renthub.backend.rentals.dto.RentalDto;
import fr.norsys.renthub.backend.rentals.model.Rental;
import fr.norsys.renthub.backend.rentals.enums.RentalStatus;
import fr.norsys.renthub.backend.rentals.enums.PaymentStatus;
import fr.norsys.renthub.backend.rentals.repository.RentalRepository;
import fr.norsys.renthub.backend.clients.model.Individual;
import fr.norsys.renthub.backend.clients.repositories.ClientRepository;
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import fr.norsys.renthub.backend.vehicles.repository.VehicleRepository;
import fr.norsys.renthub.backend.vehicles.enums.VehicleStatus;
import fr.norsys.renthub.backend.auth.models.User;
import fr.norsys.renthub.backend.auth.repositories.UserRepository;
import fr.norsys.renthub.backend.notifications.service.EmailService;
import fr.norsys.renthub.backend.rentals.exceptions.RentalNotFoundException;
import fr.norsys.renthub.backend.rentals.exceptions.VehicleNotAvailableException;
import fr.norsys.renthub.backend.rentals.exceptions.InvalidRentalDatesException;
import fr.norsys.renthub.backend.rentals.exceptions.RentalDateOverlapException;
import fr.norsys.renthub.backend.rentals.dto.StatusUpdateRequest;
import fr.norsys.renthub.backend.invoices.service.InvoiceService;
import fr.norsys.renthub.backend.invoices.dto.InvoiceDto;
import fr.norsys.renthub.backend.contracts.service.ContractService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Collections;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;

@ExtendWith(MockitoExtension.class)
class RentalServiceTest {

    @Mock
    private RentalRepository rentalRepository;

    @Mock
    private ClientRepository clientRepository;

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private PaymentService paymentService;

    @Mock
    private InvoiceService invoiceService;

    @Mock
    private ContractService contractService;

    @Mock
    private VehicleRentalSyncService vehicleRentalSyncService;

    @Mock
    private ExcelExportService excelExportService;

    @InjectMocks
    private RentalService rentalService;

    private RentalDto rentalDto;
    private Rental rental;
    private Individual client;
    private Vehicle vehicle;
    private User user;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private StatusUpdateRequest statusUpdateRequest;
    private InvoiceDto invoiceDto;
    private RentalExtensionRequest extensionRequest;

    @BeforeEach
    void setUp() {
        startDate = LocalDateTime.now().plusDays(1);
        endDate = LocalDateTime.now().plusDays(5);

        client = new Individual();
        client.setId(1L);
        client.setFirstName("John");
        client.setLastName("Doe");
        client.setEmail("john.doe@example.com");

        vehicle = new Vehicle();
        vehicle.setId(1L);
        vehicle.setDailyRentalPrice(100L);
        vehicle.setBrand("Toyota");
        vehicle.setModel(2020L);
        vehicle.setStatus(VehicleStatus.AVAILABLE);
        vehicle.setPlateNumber("ABC-123");

        user = new User();
        user.setId(1L);
        user.setEmail("test@example.com");
        user.setFirstName("Test");
        user.setLastName("User");

        rentalDto = new RentalDto();
        rentalDto.setId(1L);
        rentalDto.setClientId(1L);
        rentalDto.setVehicleId(1L);
        rentalDto.setStartDate(startDate);
        rentalDto.setEndDate(endDate);
        rentalDto.setResponsibleId(1L);
        rentalDto.setRentalStatus("CONFIRMED");
        rentalDto.setPaymentStatus("UNPAID");
        rentalDto.setTotalAmount(new BigDecimal("400.00"));

        rental = new Rental();
        rental.setId(1L);
        rental.setClient(client);
        rental.setVehicle(vehicle);
        rental.setStartDate(startDate);
        rental.setEndDate(endDate);
        rental.setResponsible(user);
        rental.setRentalStatus(RentalStatus.CONFIRMED);
        rental.setPaymentStatus(PaymentStatus.UNPAID);
        rental.setTotalAmount(new BigDecimal("400.00"));
        rental.setIsArchived(false);

        statusUpdateRequest = new StatusUpdateRequest();
        statusUpdateRequest.setNewStatus(RentalStatus.CANCELLED);

        invoiceDto = InvoiceDto.builder()
                .id(1L)
                .invoiceReference("INV-20250101-0001")
                .rentalId(1L)
                .build();

        extensionRequest = new RentalExtensionRequest(endDate.plusDays(2));
    }

    @Test
    void getAllRentals_shouldReturnListOfRentals() {
        List<Rental> rentals = Arrays.asList(rental);
        when(rentalRepository.findByIsArchivedFalse()).thenReturn(rentals);

        List<RentalDto> result = rentalService.getAllRentals();

        assertNotNull(result);
        assertEquals(1, result.size());
        verify(rentalRepository).findByIsArchivedFalse();
    }

    @Test
    void getRentalById_shouldReturnRentalDto_whenIdExists() {
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));

        RentalDto result = rentalService.getRentalById(1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        verify(rentalRepository).findById(1L);
    }

    @Test
    void getRentalById_shouldThrowException_whenIdDoesNotExist() {
        when(rentalRepository.findById(999L)).thenReturn(Optional.empty());

        RentalNotFoundException exception = assertThrows(RentalNotFoundException.class, () -> {
            rentalService.getRentalById(999L);
        });

        assertTrue(exception.getMessage().contains("Rental not found with ID: 999"));
        verify(rentalRepository).findById(999L);
    }

    @Test
    void createRental_shouldReturnRentalDto_whenValidInput() {
        when(clientRepository.findById(1L)).thenReturn(Optional.of(client));
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        doNothing().when(vehicleRentalSyncService).validateVehicleAvailability(1L);
        when(rentalRepository.findOverlappingRentalsForCreationWithLock(1L, startDate, endDate)).thenReturn(Collections.emptyList());
        when(rentalRepository.save(any(Rental.class))).thenReturn(rental);
        doNothing().when(vehicleRentalSyncService).synchronizeVehicleStatusOnRentalCreation(any(Rental.class));
        when(invoiceService.generateInvoiceForRental(eq(1L), eq(user))).thenReturn(invoiceDto);
        when(contractService.generateForRental(eq(1L))).thenReturn(null);
        doNothing().when(emailService).sendRentalConfirmationEmail(any(Rental.class));

        RentalDto result = rentalService.createRental(rentalDto);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        verify(clientRepository).findById(1L);
        verify(vehicleRepository).findById(1L);
        verify(userRepository).findById(1L);
        verify(vehicleRentalSyncService).validateVehicleAvailability(1L);
        verify(rentalRepository).findOverlappingRentalsForCreationWithLock(1L, startDate, endDate);
        verify(rentalRepository).save(any(Rental.class));
        verify(vehicleRentalSyncService).synchronizeVehicleStatusOnRentalCreation(any(Rental.class));
        verify(invoiceService).generateInvoiceForRental(1L, user);
        verify(contractService).generateForRental(1L);
        verify(emailService).sendRentalConfirmationEmail(any(Rental.class));
    }

    @Test
    void createRental_shouldReturnRentalDto_evenWhenEmailFails() {
        when(clientRepository.findById(1L)).thenReturn(Optional.of(client));
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        doNothing().when(vehicleRentalSyncService).validateVehicleAvailability(1L);
        when(rentalRepository.findOverlappingRentalsForCreationWithLock(1L, startDate, endDate)).thenReturn(Collections.emptyList());
        when(rentalRepository.save(any(Rental.class))).thenReturn(rental);
        doNothing().when(vehicleRentalSyncService).synchronizeVehicleStatusOnRentalCreation(any(Rental.class));
        when(invoiceService.generateInvoiceForRental(eq(1L), eq(user))).thenReturn(invoiceDto);
        when(contractService.generateForRental(eq(1L))).thenReturn(null);
        doThrow(new RuntimeException("Email service failed")).when(emailService).sendRentalConfirmationEmail(any(Rental.class));

        RentalDto result = rentalService.createRental(rentalDto);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        verify(emailService).sendRentalConfirmationEmail(any(Rental.class));
        verify(invoiceService).generateInvoiceForRental(1L, user);
        verify(contractService).generateForRental(1L);
    }

    @Test
    void createRental_shouldThrowException_whenClientNotFound() {
        when(clientRepository.findById(999L)).thenReturn(Optional.empty());
        doNothing().when(vehicleRentalSyncService).validateVehicleAvailability(1L);
        when(rentalRepository.findOverlappingRentalsForCreationWithLock(1L, startDate, endDate)).thenReturn(Collections.emptyList());
        rentalDto.setClientId(999L);

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            rentalService.createRental(rentalDto);
        });

        assertEquals("Client not found with ID: 999", exception.getMessage());
        verify(clientRepository).findById(999L);
        verify(vehicleRepository, never()).findById(any());
        verify(rentalRepository, never()).save(any(Rental.class));
        verify(emailService, never()).sendRentalConfirmationEmail(any(Rental.class));
        verify(invoiceService, never()).generateInvoiceForRental(anyLong(), any());
        verify(contractService, never()).generateForRental(anyLong());
    }

    @Test
    void createRental_shouldThrowException_whenVehicleNotFound() {
        when(clientRepository.findById(1L)).thenReturn(Optional.of(client));
        when(vehicleRepository.findById(999L)).thenReturn(Optional.empty());
        doNothing().when(vehicleRentalSyncService).validateVehicleAvailability(999L);
        when(rentalRepository.findOverlappingRentalsForCreationWithLock(999L, startDate, endDate)).thenReturn(Collections.emptyList());
        rentalDto.setVehicleId(999L);

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            rentalService.createRental(rentalDto);
        });

        assertEquals("Vehicle not found with ID: 999", exception.getMessage());
        verify(clientRepository).findById(1L);
        verify(vehicleRepository).findById(999L);
        verify(rentalRepository, never()).save(any(Rental.class));
        verify(emailService, never()).sendRentalConfirmationEmail(any(Rental.class));
        verify(invoiceService, never()).generateInvoiceForRental(anyLong(), any());
        verify(contractService, never()).generateForRental(anyLong());
    }

    @Test
    void createRental_shouldThrowException_whenVehicleNotAvailable() {
        doThrow(new VehicleNotAvailableException("Vehicle is not available")).when(vehicleRentalSyncService).validateVehicleAvailability(1L);
        doNothing().when(vehicleRentalSyncService).forceSyncVehicleStatus(1L);

        VehicleNotAvailableException exception = assertThrows(VehicleNotAvailableException.class, () -> {
            rentalService.createRental(rentalDto);
        });

        assertTrue(exception.getMessage().contains("Vehicle is not available"));
        verify(vehicleRentalSyncService).validateVehicleAvailability(1L);
        verify(vehicleRentalSyncService).forceSyncVehicleStatus(1L);
        verify(clientRepository, never()).findById(any());
        verify(vehicleRepository, never()).findById(any());
        verify(rentalRepository, never()).save(any(Rental.class));
        verify(emailService, never()).sendRentalConfirmationEmail(any(Rental.class));
        verify(invoiceService, never()).generateInvoiceForRental(anyLong(), any());
        verify(contractService, never()).generateForRental(anyLong());
    }

    @Test
    void createRental_shouldThrowException_whenOverlappingRentals() {
        doNothing().when(vehicleRentalSyncService).validateVehicleAvailability(1L);
        when(rentalRepository.findOverlappingRentalsForCreationWithLock(1L, startDate, endDate)).thenReturn(Arrays.asList(rental));
        doNothing().when(vehicleRentalSyncService).forceSyncVehicleStatus(1L);

        RentalDateOverlapException exception = assertThrows(RentalDateOverlapException.class, () -> {
            rentalService.createRental(rentalDto);
        });

        assertTrue(exception.getMessage().contains("Vehicle is not available for this period"));
        verify(rentalRepository).findOverlappingRentalsForCreationWithLock(1L, startDate, endDate);
        verify(vehicleRentalSyncService).forceSyncVehicleStatus(1L);
        verify(clientRepository, never()).findById(any());
        verify(vehicleRepository, never()).findById(any());
        verify(rentalRepository, never()).save(any(Rental.class));
        verify(emailService, never()).sendRentalConfirmationEmail(any(Rental.class));
        verify(invoiceService, never()).generateInvoiceForRental(anyLong(), any());
        verify(contractService, never()).generateForRental(anyLong());
    }

    @Test
    void createRental_shouldThrowException_whenStartDateAfterEndDate() {
        rentalDto.setStartDate(endDate);
        rentalDto.setEndDate(startDate);

        InvalidRentalDatesException exception = assertThrows(InvalidRentalDatesException.class, () -> {
            rentalService.createRental(rentalDto);
        });

        assertEquals("Start date must be before end date", exception.getMessage());
        verify(rentalRepository, never()).save(any(Rental.class));
        verify(emailService, never()).sendRentalConfirmationEmail(any(Rental.class));
        verify(invoiceService, never()).generateInvoiceForRental(anyLong(), any());
        verify(contractService, never()).generateForRental(anyLong());
    }

    @Test
    void createRental_shouldThrowException_whenStartDateInPast() {
        rentalDto.setStartDate(LocalDateTime.now().minusDays(1));

        InvalidRentalDatesException exception = assertThrows(InvalidRentalDatesException.class, () -> {
            rentalService.createRental(rentalDto);
        });

        assertEquals("Start date cannot be too far in the past", exception.getMessage());
        verify(rentalRepository, never()).save(any(Rental.class));
        verify(emailService, never()).sendRentalConfirmationEmail(any(Rental.class));
        verify(invoiceService, never()).generateInvoiceForRental(anyLong(), any());
        verify(contractService, never()).generateForRental(anyLong());
    }

    @Test
    void extendRental_shouldSucceed_whenValidAndNoConflict() {
        rental.setRentalStatus(RentalStatus.CONFIRMED);
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        when(rentalRepository.findOverlappingRentals(1L, startDate, endDate.plusDays(2), 1L))
                .thenReturn(Collections.emptyList());
        when(rentalRepository.save(any(Rental.class))).thenAnswer(invocation -> invocation.getArgument(0));
        doNothing().when(emailService).sendRentalExtensionEmail(any(Rental.class), any(LocalDateTime.class), any(LocalDateTime.class), any(BigDecimal.class));

        RentalExtensionResponse response = rentalService.extendRental(1L, extensionRequest);

        assertNotNull(response);
        assertEquals(1L, response.getRentalId());
        assertEquals(endDate, response.getOldEndDate());
        assertEquals(endDate.plusDays(2), response.getNewEndDate());
        verify(emailService).sendRentalExtensionEmail(any(Rental.class), any(LocalDateTime.class), any(LocalDateTime.class), any(BigDecimal.class));
    }

    @Test
    void extendRental_shouldThrow_whenNewEndDateInvalid() {
        rental.setRentalStatus(RentalStatus.CONFIRMED);
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));

        RentalExtensionRequest invalid = new RentalExtensionRequest(endDate);
        assertThrows(InvalidRentalDatesException.class, () -> rentalService.extendRental(1L, invalid));
        verify(rentalRepository, never()).save(any(Rental.class));
    }

    @Test
    void extendRental_shouldThrow_whenStatusNotEligible() {
        rental.setRentalStatus(RentalStatus.COMPLETED);
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));

        assertThrows(InvalidRentalDatesException.class, () -> rentalService.extendRental(1L, extensionRequest));
        verify(rentalRepository, never()).save(any(Rental.class));
    }

    @Test
    void extendRental_shouldThrow_whenConflictDetected() {
        rental.setRentalStatus(RentalStatus.CONFIRMED);
        Rental conflictingRental = new Rental();
        conflictingRental.setId(2L);
        conflictingRental.setIsArchived(false);
        conflictingRental.setRentalStatus(RentalStatus.CONFIRMED);

        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        when(rentalRepository.findOverlappingRentals(1L, startDate, endDate.plusDays(2), 1L))
                .thenReturn(Arrays.asList(conflictingRental));

        assertThrows(VehicleNotAvailableException.class, () -> rentalService.extendRental(1L, extensionRequest));
        verify(rentalRepository, never()).save(any(Rental.class));
    }

    @Test
    void updateRental_shouldThrow_whenConflictDetected() {
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        Rental overlapping = new Rental();
        overlapping.setId(2L);
        overlapping.setStartDate(startDate.plusDays(1));
        overlapping.setEndDate(endDate.minusDays(1));
        when(rentalRepository.findOverlappingRentals(1L, startDate, endDate, 1L))
                .thenReturn(Arrays.asList(overlapping));

        assertThrows(RentalDateOverlapException.class, () -> rentalService.updateRental(1L, rentalDto));
        verify(rentalRepository, never()).save(any(Rental.class));
    }

    @Test
    void updateRental_shouldReturnUpdatedRentalDto_whenValidInput() {
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        when(clientRepository.findById(1L)).thenReturn(Optional.of(client));
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(rentalRepository.findOverlappingRentals(1L, startDate, endDate, 1L)).thenReturn(Collections.emptyList());
        when(rentalRepository.save(any(Rental.class))).thenReturn(rental);
        doNothing().when(vehicleRentalSyncService).synchronizeVehicleStatusOnRentalUpdate(any(Rental.class), any(RentalStatus.class));
        doNothing().when(paymentService).recomputeRentalPaymentStatus(1L);
        doNothing().when(emailService).sendRentalUpdateEmail(any(RentalDto.class), any(RentalDto.class));

        RentalDto result = rentalService.updateRental(1L, rentalDto);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        verify(rentalRepository).findById(1L);
        verify(rentalRepository).save(any(Rental.class));
        verify(vehicleRentalSyncService).synchronizeVehicleStatusOnRentalUpdate(any(Rental.class), any(RentalStatus.class));
        verify(paymentService).recomputeRentalPaymentStatus(1L);
        verify(emailService).sendRentalUpdateEmail(any(RentalDto.class), any(RentalDto.class));
    }

    @Test
    void updateRental_shouldGenerateInvoice_whenStatusChangesToConfirmed() {
        rental.setRentalStatus(RentalStatus.IN_PROGRESS);
        rentalDto.setRentalStatus("CONFIRMED");

        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        when(clientRepository.findById(1L)).thenReturn(Optional.of(client));
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(rentalRepository.findOverlappingRentals(1L, startDate, endDate, 1L)).thenReturn(Collections.emptyList());
        when(rentalRepository.save(any(Rental.class))).thenReturn(rental);
        when(invoiceService.generateInvoiceForRental(eq(1L), eq(user))).thenReturn(invoiceDto);
        doNothing().when(vehicleRentalSyncService).synchronizeVehicleStatusOnRentalUpdate(any(Rental.class), any(RentalStatus.class));
        when(contractService.generateForRental(eq(1L))).thenReturn(null);
        doNothing().when(paymentService).recomputeRentalPaymentStatus(1L);
        doNothing().when(emailService).sendRentalUpdateEmail(any(RentalDto.class), any(RentalDto.class));

        RentalDto result = rentalService.updateRental(1L, rentalDto);

        assertNotNull(result);
        verify(invoiceService).generateInvoiceForRental(1L, user);
        verify(contractService).generateForRental(1L);
    }

    @Test
    void updateRental_shouldCancelInvoices_whenStatusChangesToCancelled() {
        rentalDto.setRentalStatus("CANCELLED");
        rentalDto.setCancellationReason("Customer request");

        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        when(clientRepository.findById(1L)).thenReturn(Optional.of(client));
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(rentalRepository.findOverlappingRentals(1L, startDate, endDate, 1L)).thenReturn(Collections.emptyList());
        when(rentalRepository.save(any(Rental.class))).thenReturn(rental);
        doNothing().when(invoiceService).cancelInvoicesForRental(eq(1L), eq("Customer request"), eq(user));
        doNothing().when(vehicleRentalSyncService).synchronizeVehicleStatusOnRentalUpdate(any(Rental.class), any(RentalStatus.class));
        doNothing().when(paymentService).recomputeRentalPaymentStatus(1L);
        doNothing().when(emailService).sendRentalUpdateEmail(any(RentalDto.class), any(RentalDto.class));

        RentalDto result = rentalService.updateRental(1L, rentalDto);

        assertNotNull(result);
        verify(invoiceService).cancelInvoicesForRental(1L, "Customer request", user);
    }

    @Test
    void updateRental_shouldHandleInvoiceCancellationFailure() {
        rentalDto.setRentalStatus("CANCELLED");
        rentalDto.setCancellationReason("Customer request");

        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        when(clientRepository.findById(1L)).thenReturn(Optional.of(client));
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(rentalRepository.findOverlappingRentals(1L, startDate, endDate, 1L)).thenReturn(Collections.emptyList());
        when(rentalRepository.save(any(Rental.class))).thenReturn(rental);
        doThrow(new RuntimeException("Invoice cancellation failed"))
                .when(invoiceService).cancelInvoicesForRental(eq(1L), anyString(), eq(user));
        doNothing().when(vehicleRentalSyncService).synchronizeVehicleStatusOnRentalUpdate(any(Rental.class), any(RentalStatus.class));
        doNothing().when(paymentService).recomputeRentalPaymentStatus(1L);
        doNothing().when(emailService).sendRentalUpdateEmail(any(RentalDto.class), any(RentalDto.class));

        RentalDto result = rentalService.updateRental(1L, rentalDto);

        assertNotNull(result);
        verify(invoiceService).cancelInvoicesForRental(1L, "Customer request", user);
    }

    @Test
    void updateRental_shouldThrowException_whenRentalNotFound() {
        when(rentalRepository.findById(999L)).thenReturn(Optional.empty());

        RentalNotFoundException exception = assertThrows(RentalNotFoundException.class, () -> {
            rentalService.updateRental(999L, rentalDto);
        });

        assertTrue(exception.getMessage().contains("Rental not found with ID: 999"));
        verify(rentalRepository).findById(999L);
        verify(rentalRepository, never()).save(any(Rental.class));
        verify(invoiceService, never()).generateInvoiceForRental(anyLong(), any());
        verify(invoiceService, never()).cancelInvoicesForRental(anyLong(), anyString(), any());
    }

    @Test
    void deleteRental_shouldDeleteRental_whenIdExists() {
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        doNothing().when(vehicleRentalSyncService).synchronizeVehicleStatusOnRentalDeletion(any(Rental.class));
        doNothing().when(rentalRepository).deleteById(1L);

        rentalService.deleteRental(1L);

        verify(rentalRepository).findById(1L);
        verify(vehicleRentalSyncService).synchronizeVehicleStatusOnRentalDeletion(rental);
        verify(rentalRepository).deleteById(1L);
    }

    @Test
    void deleteRental_shouldThrowException_whenIdDoesNotExist() {
        when(rentalRepository.findById(999L)).thenReturn(Optional.empty());

        RentalNotFoundException exception = assertThrows(RentalNotFoundException.class, () -> {
            rentalService.deleteRental(999L);
        });

        assertTrue(exception.getMessage().contains("Rental not found with ID: 999"));
        verify(rentalRepository).findById(999L);
        verify(rentalRepository, never()).deleteById(anyLong());
    }

    @Test
    void getRentalsByClientId_shouldReturnListOfRentals() {
        List<Rental> rentals = Arrays.asList(rental);
        when(rentalRepository.findByClientId(1L)).thenReturn(rentals);

        List<RentalDto> result = rentalService.getRentalsByClientId(1L);

        assertNotNull(result);
        assertEquals(1, result.size());
        verify(rentalRepository).findByClientId(1L);
    }

    @Test
    void getRentalsByVehicleId_shouldReturnListOfRentals() {
        List<Rental> rentals = Arrays.asList(rental);
        when(rentalRepository.findByVehicleId(1L)).thenReturn(rentals);

        List<RentalDto> result = rentalService.getRentalsByVehicleId(1L);

        assertNotNull(result);
        assertEquals(1, result.size());
        verify(rentalRepository).findByVehicleId(1L);
    }

    @Test
    void getRentalsByStatus_shouldReturnListOfRentals() {
        List<Rental> rentals = Arrays.asList(rental);
        when(rentalRepository.findByRentalStatus(RentalStatus.CONFIRMED)).thenReturn(rentals);

        List<RentalDto> result = rentalService.getRentalsByStatus("CONFIRMED");

        assertNotNull(result);
        assertEquals(1, result.size());
        verify(rentalRepository).findByRentalStatus(RentalStatus.CONFIRMED);
    }

    @Test
    void getRentalDetailById_shouldReturnRentalDetailDto_whenIdExists() {
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));

        RentalDetailDto result = rentalService.getRentalDetailById(1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        verify(rentalRepository).findById(1L);
    }

    @Test
    void getRentalDetailById_shouldThrowException_whenIdDoesNotExist() {
        when(rentalRepository.findById(999L)).thenReturn(Optional.empty());

        RentalNotFoundException exception = assertThrows(RentalNotFoundException.class, () -> {
            rentalService.getRentalDetailById(999L);
        });

        assertTrue(exception.getMessage().contains("Rental not found with ID: 999"));
        verify(rentalRepository).findById(999L);
    }

    @Test
    void cancelRental_shouldCancelInvoices() {
        rental.setRentalStatus(RentalStatus.CONFIRMED);
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        when(rentalRepository.save(any(Rental.class))).thenReturn(rental);
        doNothing().when(invoiceService).cancelInvoicesForRental(eq(1L), eq("Customer request"), eq(user));
        doNothing().when(vehicleRentalSyncService).synchronizeVehicleStatusOnRentalUpdate(any(Rental.class), any(RentalStatus.class));
        doNothing().when(contractService).cancelContractsForRental(eq(1L));
        doNothing().when(emailService).sendCancellationEmail(any(RentalDto.class), eq("Customer request"));

        RentalDto result = rentalService.cancelRental(1L, "Customer request");

        assertNotNull(result);
        verify(invoiceService).cancelInvoicesForRental(1L, "Customer request", user);
        verify(vehicleRentalSyncService).synchronizeVehicleStatusOnRentalUpdate(any(Rental.class), any(RentalStatus.class));
        verify(contractService).cancelContractsForRental(1L);
        verify(emailService).sendCancellationEmail(any(RentalDto.class), eq("Customer request"));
    }

    @Test
    void cancelRental_shouldHandleInvoiceCancellationFailure() {
        rental.setRentalStatus(RentalStatus.CONFIRMED);
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        when(rentalRepository.save(any(Rental.class))).thenReturn(rental);
        doThrow(new RuntimeException("Invoice cancellation failed"))
                .when(invoiceService).cancelInvoicesForRental(eq(1L), anyString(), any());
        doNothing().when(vehicleRentalSyncService).synchronizeVehicleStatusOnRentalUpdate(any(Rental.class), any(RentalStatus.class));
        doNothing().when(contractService).cancelContractsForRental(eq(1L));
        doNothing().when(emailService).sendCancellationEmail(any(RentalDto.class), eq("Customer request"));

        RentalDto result = rentalService.cancelRental(1L, "Customer request");

        assertNotNull(result);
        verify(invoiceService).cancelInvoicesForRental(1L, "Customer request", user);
        verify(vehicleRentalSyncService).synchronizeVehicleStatusOnRentalUpdate(any(Rental.class), any(RentalStatus.class));
        verify(contractService).cancelContractsForRental(1L);
    }

    @Test
    void updateRentalStatus_shouldUpdateFromConfirmedToCancelled_whenMoreThan48HoursBeforeStart() {
        rental.setRentalStatus(RentalStatus.CONFIRMED);
        rental.setStartDate(LocalDateTime.now().plusDays(3));
        statusUpdateRequest.setRentalId(1L);
        statusUpdateRequest.setNewStatus(RentalStatus.CANCELLED);

        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        when(rentalRepository.save(any(Rental.class))).thenReturn(rental);
        doNothing().when(vehicleRentalSyncService).synchronizeVehicleStatusOnRentalUpdate(any(Rental.class), any(RentalStatus.class));

        RentalDto result = rentalService.updateRentalStatus(statusUpdateRequest);

        assertNotNull(result);
        verify(rentalRepository).findById(1L);
        verify(rentalRepository).save(any(Rental.class));
        verify(vehicleRentalSyncService).synchronizeVehicleStatusOnRentalUpdate(any(Rental.class), eq(RentalStatus.CONFIRMED));
    }

    @Test
    void updateRentalStatus_shouldThrowException_whenCancellingLessThan48HoursBeforeStart() {
        rental.setRentalStatus(RentalStatus.CONFIRMED);
        rental.setStartDate(LocalDateTime.now().plusHours(24));
        statusUpdateRequest.setRentalId(1L);
        statusUpdateRequest.setNewStatus(RentalStatus.CANCELLED);

        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            rentalService.updateRentalStatus(statusUpdateRequest);
        });

        assertEquals("Cancellation allowed only 48 hours before start date", exception.getMessage());
        verify(rentalRepository).findById(1L);
        verify(rentalRepository, never()).save(any(Rental.class));
    }

    @Test
    void updateRentalStatus_shouldUpdateFromConfirmedToInProgress() {
        rental.setRentalStatus(RentalStatus.CONFIRMED);
        statusUpdateRequest.setRentalId(1L);
        statusUpdateRequest.setNewStatus(RentalStatus.IN_PROGRESS);

        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        when(rentalRepository.save(any(Rental.class))).thenReturn(rental);
        doNothing().when(vehicleRentalSyncService).synchronizeVehicleStatusOnRentalUpdate(any(Rental.class), any(RentalStatus.class));

        RentalDto result = rentalService.updateRentalStatus(statusUpdateRequest);

        assertNotNull(result);
        verify(rentalRepository).findById(1L);
        verify(rentalRepository).save(any(Rental.class));
        verify(vehicleRentalSyncService).synchronizeVehicleStatusOnRentalUpdate(any(Rental.class), eq(RentalStatus.CONFIRMED));
    }

    @Test
    void updateRentalStatus_shouldThrowException_whenInvalidTransitionFromConfirmed() {
        rental.setRentalStatus(RentalStatus.CONFIRMED);
        statusUpdateRequest.setRentalId(1L);
        statusUpdateRequest.setNewStatus(RentalStatus.COMPLETED);

        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            rentalService.updateRentalStatus(statusUpdateRequest);
        });

        assertEquals("Only transitions from CONFIRMED to CANCELLED (48h) or IN_PROGRESS are allowed", exception.getMessage());
        verify(rentalRepository).findById(1L);
        verify(rentalRepository, never()).save(any(Rental.class));
    }

    @Test
    void updateRentalStatus_shouldUpdateFromInProgressToCompleted_andSetActualEndDate() {
        rental.setRentalStatus(RentalStatus.IN_PROGRESS);
        statusUpdateRequest.setRentalId(1L);
        statusUpdateRequest.setNewStatus(RentalStatus.COMPLETED);

        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        when(rentalRepository.save(any(Rental.class))).thenReturn(rental);
        doNothing().when(vehicleRentalSyncService).synchronizeVehicleStatusOnRentalUpdate(any(Rental.class), any(RentalStatus.class));

        RentalDto result = rentalService.updateRentalStatus(statusUpdateRequest);

        assertNotNull(result);
        verify(rentalRepository).findById(1L);
        verify(rentalRepository).save(any(Rental.class));
        verify(vehicleRentalSyncService).synchronizeVehicleStatusOnRentalUpdate(any(Rental.class), eq(RentalStatus.IN_PROGRESS));
    }

    @Test
    void updateRentalStatus_shouldThrowException_whenInvalidTransitionFromInProgress() {
        rental.setRentalStatus(RentalStatus.IN_PROGRESS);
        statusUpdateRequest.setRentalId(1L);
        statusUpdateRequest.setNewStatus(RentalStatus.CANCELLED);

        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            rentalService.updateRentalStatus(statusUpdateRequest);
        });

        assertEquals("Only transition from IN_PROGRESS to COMPLETED is allowed", exception.getMessage());
        verify(rentalRepository).findById(1L);
        verify(rentalRepository, never()).save(any(Rental.class));
    }

    @Test
    void updateRentalStatus_shouldUpdateFromOverdueToInProgress_whenEndDateNotPassed() {
        rental.setRentalStatus(RentalStatus.OVERDUE);
        rental.setEndDate(LocalDateTime.now().plusDays(1));
        statusUpdateRequest.setRentalId(1L);
        statusUpdateRequest.setNewStatus(RentalStatus.IN_PROGRESS);

        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        when(rentalRepository.save(any(Rental.class))).thenReturn(rental);
        doNothing().when(vehicleRentalSyncService).synchronizeVehicleStatusOnRentalUpdate(any(Rental.class), any(RentalStatus.class));

        RentalDto result = rentalService.updateRentalStatus(statusUpdateRequest);

        assertNotNull(result);
        verify(rentalRepository).findById(1L);
        verify(rentalRepository).save(any(Rental.class));
        verify(vehicleRentalSyncService).synchronizeVehicleStatusOnRentalUpdate(any(Rental.class), eq(RentalStatus.OVERDUE));
    }

    @Test
    void updateRentalStatus_shouldThrowException_whenTransitioningOverdueToInProgressAfterEndDate() {
        rental.setRentalStatus(RentalStatus.OVERDUE);
        rental.setEndDate(LocalDateTime.now().minusDays(1));
        statusUpdateRequest.setRentalId(1L);
        statusUpdateRequest.setNewStatus(RentalStatus.IN_PROGRESS);

        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            rentalService.updateRentalStatus(statusUpdateRequest);
        });

        assertEquals("Cannot transition OVERDUE to IN_PROGRESS after end date has passed", exception.getMessage());
        verify(rentalRepository).findById(1L);
        verify(rentalRepository, never()).save(any(Rental.class));
    }

    @Test
    void updateRentalStatus_shouldUpdateFromOverdueToCancelled() {
        rental.setRentalStatus(RentalStatus.OVERDUE);
        statusUpdateRequest.setRentalId(1L);
        statusUpdateRequest.setNewStatus(RentalStatus.CANCELLED);

        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        when(rentalRepository.save(any(Rental.class))).thenReturn(rental);
        doNothing().when(vehicleRentalSyncService).synchronizeVehicleStatusOnRentalUpdate(any(Rental.class), any(RentalStatus.class));

        RentalDto result = rentalService.updateRentalStatus(statusUpdateRequest);

        assertNotNull(result);
        verify(rentalRepository).findById(1L);
        verify(rentalRepository).save(any(Rental.class));
        verify(vehicleRentalSyncService).synchronizeVehicleStatusOnRentalUpdate(any(Rental.class), eq(RentalStatus.OVERDUE));
    }

    @Test
    void updateRentalStatus_shouldThrowException_whenInvalidTransitionFromOverdue() {
        rental.setRentalStatus(RentalStatus.OVERDUE);
        statusUpdateRequest.setRentalId(1L);
        statusUpdateRequest.setNewStatus(RentalStatus.COMPLETED);

        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            rentalService.updateRentalStatus(statusUpdateRequest);
        });

        assertEquals("Allowed transitions from OVERDUE are IN_PROGRESS (if end date not elapsed) or CANCELLED", exception.getMessage());
        verify(rentalRepository).findById(1L);
        verify(rentalRepository, never()).save(any(Rental.class));
    }

    @Test
    void updateRentalStatus_shouldThrowException_whenRentalNotFound() {
        statusUpdateRequest.setRentalId(999L);
        statusUpdateRequest.setNewStatus(RentalStatus.CANCELLED);

        when(rentalRepository.findById(999L)).thenReturn(Optional.empty());

        RentalNotFoundException exception = assertThrows(RentalNotFoundException.class, () -> {
            rentalService.updateRentalStatus(statusUpdateRequest);
        });

        assertTrue(exception.getMessage().contains("Rental not found with ID: 999"));
        verify(rentalRepository).findById(999L);
        verify(rentalRepository, never()).save(any(Rental.class));
    }

    @Test
    void updateRentalStatus_shouldThrowException_whenNewStatusIsNull() {
        statusUpdateRequest.setRentalId(1L);
        statusUpdateRequest.setNewStatus(null);
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            rentalService.updateRentalStatus(statusUpdateRequest);
        });

        assertEquals("New status is required", exception.getMessage());
        verify(rentalRepository).findById(1L);
        verify(rentalRepository, never()).save(any(Rental.class));
    }

    @Test
    void updateRentalStatus_shouldThrowException_whenInvalidCurrentStatus() {
        rental.setRentalStatus(RentalStatus.COMPLETED);
        statusUpdateRequest.setRentalId(1L);
        statusUpdateRequest.setNewStatus(RentalStatus.CANCELLED);

        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            rentalService.updateRentalStatus(statusUpdateRequest);
        });

        assertEquals("Status change not allowed from COMPLETED", exception.getMessage());
        verify(rentalRepository).findById(1L);
        verify(rentalRepository, never()).save(any(Rental.class));
    }

    @Test
    void archiveRental_shouldArchiveRental_whenRentalExists() {
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        when(rentalRepository.save(any(Rental.class))).thenReturn(rental);
        doNothing().when(vehicleRentalSyncService).forceSyncVehicleStatus(1L);

        rentalService.archiveRental(1L);

        verify(rentalRepository).findById(1L);
        verify(rentalRepository).save(any(Rental.class));
        verify(vehicleRentalSyncService).forceSyncVehicleStatus(1L);
    }

    @Test
    void archiveRental_shouldThrowException_whenRentalNotFound() {
        when(rentalRepository.findById(999L)).thenReturn(Optional.empty());

        RentalNotFoundException exception = assertThrows(RentalNotFoundException.class, () -> {
            rentalService.archiveRental(999L);
        });

        assertTrue(exception.getMessage().contains("Rental not found with ID: 999"));
        verify(rentalRepository).findById(999L);
        verify(rentalRepository, never()).save(any(Rental.class));
    }

    @Test
    void restoreRental_shouldRestoreRental_whenRentalExists() {
        when(rentalRepository.findByIdAndIsArchivedTrue(1L)).thenReturn(Optional.of(rental));
        when(rentalRepository.save(any(Rental.class))).thenReturn(rental);
        doNothing().when(vehicleRentalSyncService).forceSyncVehicleStatus(1L);

        RentalDto result = rentalService.restoreRental(1L);

        assertNotNull(result);
        verify(rentalRepository).findByIdAndIsArchivedTrue(1L);
        verify(rentalRepository).save(any(Rental.class));
        verify(vehicleRentalSyncService).forceSyncVehicleStatus(1L);
    }

    @Test
    void restoreRental_shouldThrowException_whenRentalNotFound() {
        when(rentalRepository.findByIdAndIsArchivedTrue(999L)).thenReturn(Optional.empty());

        RentalNotFoundException exception = assertThrows(RentalNotFoundException.class, () -> {
            rentalService.restoreRental(999L);
        });

        assertTrue(exception.getMessage().contains("Archived rental not found with ID: 999"));
        verify(rentalRepository).findByIdAndIsArchivedTrue(999L);
        verify(rentalRepository, never()).save(any(Rental.class));
    }

    @Test
    void getArchivedRentals_shouldReturnArchivedRentals() {
        List<Rental> archivedRentals = Arrays.asList(rental);
        when(rentalRepository.findByIsArchivedTrue()).thenReturn(archivedRentals);

        List<RentalDto> result = rentalService.getArchivedRentals();

        assertNotNull(result);
        assertEquals(1, result.size());
        verify(rentalRepository).findByIsArchivedTrue();
    }

    @Test
    void getCurrentRentals_shouldReturnCurrentRentals() {
        List<Rental> currentRentals = Arrays.asList(rental);
        when(rentalRepository.findByIsArchivedFalse()).thenReturn(currentRentals);

        List<RentalDto> result = rentalService.getCurrentRentals();

        assertNotNull(result);
        assertEquals(1, result.size());
        verify(rentalRepository).findByIsArchivedFalse();
    }

    @Test
    void getArchivedRentalsCount_shouldReturnCount() {
        when(rentalRepository.countByIsArchivedTrue()).thenReturn(5L);

        Long result = rentalService.getArchivedRentalsCount();

        assertEquals(5L, result);
        verify(rentalRepository).countByIsArchivedTrue();
    }

    @Test
    void getCurrentRentalsCount_shouldReturnCount() {
        when(rentalRepository.countByIsArchivedFalse()).thenReturn(10L);

        Long result = rentalService.getCurrentRentalsCount();

        assertEquals(10L, result);
        verify(rentalRepository).countByIsArchivedFalse();
    }

    @Test
    void checkRentalOverlap_shouldReturnTrue_whenOverlappingRentalsExist_withExcludeId() {
        RentalDto rentalDto = new RentalDto();
        rentalDto.setId(1L);
        rentalDto.setVehicleId(1L);
        rentalDto.setStartDate(LocalDateTime.now());
        rentalDto.setEndDate(LocalDateTime.now().plusDays(5));

        List<Rental> overlappingRentals = Arrays.asList(new Rental());
        when(rentalRepository.findOverlappingRentals(
            eq(1L), 
            eq(rentalDto.getStartDate()), 
            eq(rentalDto.getEndDate()), 
            eq(1L)
        )).thenReturn(overlappingRentals);

        boolean result = rentalService.checkRentalOverlap(rentalDto);

        assertTrue(result);
        verify(rentalRepository).findOverlappingRentals(
            eq(1L), 
            eq(rentalDto.getStartDate()), 
            eq(rentalDto.getEndDate()), 
            eq(1L)
        );
    }

    @Test
    void checkRentalOverlap_shouldReturnFalse_whenNoOverlappingRentals_withExcludeId() {
        RentalDto rentalDto = new RentalDto();
        rentalDto.setId(1L);
        rentalDto.setVehicleId(1L);
        rentalDto.setStartDate(LocalDateTime.now());
        rentalDto.setEndDate(LocalDateTime.now().plusDays(5));

        List<Rental> overlappingRentals = Collections.emptyList();
        when(rentalRepository.findOverlappingRentals(
            eq(1L), 
            eq(rentalDto.getStartDate()), 
            eq(rentalDto.getEndDate()), 
            eq(1L)
        )).thenReturn(overlappingRentals);

        boolean result = rentalService.checkRentalOverlap(rentalDto);

        assertFalse(result);
        verify(rentalRepository).findOverlappingRentals(
            eq(1L), 
            eq(rentalDto.getStartDate()), 
            eq(rentalDto.getEndDate()), 
            eq(1L)
        );
    }

    @Test
    void checkRentalOverlap_shouldReturnTrue_whenOverlappingRentalsExist_withoutExcludeId() {
        RentalDto rentalDto = new RentalDto();
        rentalDto.setVehicleId(1L);
        rentalDto.setStartDate(LocalDateTime.now());
        rentalDto.setEndDate(LocalDateTime.now().plusDays(5));

        List<Rental> overlappingRentals = Arrays.asList(new Rental());
        when(rentalRepository.findOverlappingRentalsForCreation(
            eq(1L), 
            eq(rentalDto.getStartDate()), 
            eq(rentalDto.getEndDate())
        )).thenReturn(overlappingRentals);

        boolean result = rentalService.checkRentalOverlap(rentalDto);

        assertTrue(result);
        verify(rentalRepository).findOverlappingRentalsForCreation(
            eq(1L), 
            eq(rentalDto.getStartDate()), 
            eq(rentalDto.getEndDate())
        );
    }

    @Test
    void checkRentalOverlap_shouldReturnFalse_whenNoOverlappingRentals_withoutExcludeId() {
        RentalDto rentalDto = new RentalDto();
        rentalDto.setVehicleId(1L);
        rentalDto.setStartDate(LocalDateTime.now());
        rentalDto.setEndDate(LocalDateTime.now().plusDays(5));

        List<Rental> overlappingRentals = Collections.emptyList();
        when(rentalRepository.findOverlappingRentalsForCreation(
            eq(1L), 
            eq(rentalDto.getStartDate()), 
            eq(rentalDto.getEndDate())
        )).thenReturn(overlappingRentals);

        boolean result = rentalService.checkRentalOverlap(rentalDto);

        assertFalse(result);
        verify(rentalRepository).findOverlappingRentalsForCreation(
            eq(1L), 
            eq(rentalDto.getStartDate()), 
            eq(rentalDto.getEndDate())
        );
    }

    @Test
    void getActiveRentalsCount_shouldReturnCount() {
        LocalDateTime now = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0).withNano(0);
        when(rentalRepository.countActiveRentals(now)).thenReturn(3L);

        Long result = rentalService.getActiveRentalsCount();

        assertEquals(3L, result);
        verify(rentalRepository).countActiveRentals(now);
    }

    @Test
    void exportRentalsToExcel_shouldReturnExcelBytes() {
        List<RentalDto> rentals = Arrays.asList(rentalDto);
        byte[] mockExcelBytes = "mock excel content".getBytes();
        when(rentalRepository.findByIsArchivedFalse()).thenReturn(Arrays.asList(rental));
        when(excelExportService.exportRentalsToExcel(any())).thenReturn(mockExcelBytes);

        byte[] result = rentalService.exportRentalsToExcel();

        assertNotNull(result);
        assertEquals(mockExcelBytes, result);
        verify(excelExportService).exportRentalsToExcel(any());
    }
}
