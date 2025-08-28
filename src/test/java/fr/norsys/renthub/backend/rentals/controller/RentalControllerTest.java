package fr.norsys.renthub.backend.rentals.controller;

import fr.norsys.renthub.backend.rentals.dto.RentalDetailDto;
import fr.norsys.renthub.backend.rentals.dto.RentalDto;
import fr.norsys.renthub.backend.rentals.service.RentalService;
import fr.norsys.renthub.backend.rentals.exceptions.RentalNotFoundException;
import fr.norsys.renthub.backend.rentals.exceptions.VehicleNotAvailableException;
import fr.norsys.renthub.backend.rentals.exceptions.InvalidRentalDatesException;
import fr.norsys.renthub.backend.rentals.dto.StatusUpdateRequest;
import fr.norsys.renthub.backend.rentals.enums.RentalStatus;
import fr.norsys.renthub.backend.invoices.service.InvoiceService;
import fr.norsys.renthub.backend.invoices.dto.InvoiceDto;
import fr.norsys.renthub.backend.invoices.exceptions.InvoiceGenerationException;
import fr.norsys.renthub.backend.invoices.enums.InvoiceStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import fr.norsys.renthub.backend.rentals.dto.RentalExtensionRequest;
import fr.norsys.renthub.backend.rentals.dto.RentalExtensionResponse;
import fr.norsys.renthub.backend.rentals.exceptions.RentalDateOverlapException;

@ExtendWith(MockitoExtension.class)
class RentalControllerTest {

    @Mock
    private RentalService rentalService;

    @Mock
    private InvoiceService invoiceService;

    @InjectMocks
    private RentalController rentalController;

    private RentalDto rentalDto;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private StatusUpdateRequest statusUpdateRequest;
    private InvoiceDto invoiceDto;

    @BeforeEach
    void setUp() {
        startDate = LocalDateTime.now().plusDays(1);
        endDate = LocalDateTime.now().plusDays(5);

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

        MockHttpServletRequest request = new MockHttpServletRequest();
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        statusUpdateRequest = new StatusUpdateRequest();
        statusUpdateRequest.setNewStatus(RentalStatus.CANCELLED);

        invoiceDto = InvoiceDto.builder()
                .id(1L)
                .invoiceReference("INV-20250101-0001")
                .status(InvoiceStatus.GENERATED)
                .rentalId(1L)
                .totalAmount(new BigDecimal("400.00"))
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    void createRental_shouldReturnBadRequest_whenVehicleNotAvailable() {
        when(rentalService.createRental(any(RentalDto.class)))
                .thenThrow(new VehicleNotAvailableException("Vehicle plate number ABC-123 is not available. Current status: RENTED"));

        ResponseEntity<?> response = rentalController.createRental(rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Vehicle not available: Vehicle plate number ABC-123 is not available. Current status: RENTED", response.getBody());
        verify(rentalService).createRental(rentalDto);
    }

    @Test
    void createRental_shouldReturnBadRequest_whenVehicleStatusConflict() {
        when(rentalService.createRental(any(RentalDto.class)))
                .thenThrow(new VehicleNotAvailableException("Vehicle ABC-123 appears available but has active rentals. Status synchronization needed."));

        ResponseEntity<?> response = rentalController.createRental(rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertTrue(response.getBody().toString().contains("Vehicle ABC-123 appears available but has active rentals"));
        verify(rentalService).createRental(rentalDto);
    }

    @Test
    void createRental_shouldReturnBadRequest_whenDateOverlap() {
        when(rentalService.createRental(any(RentalDto.class)))
                .thenThrow(new RentalDateOverlapException("Vehicle is not available for this period. Conflicting rentals: Rental #2 (2025-01-10 to 2025-01-15, status: CONFIRMED)"));

        ResponseEntity<?> response = rentalController.createRental(rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertTrue(response.getBody().toString().contains("Conflicting rentals"));
        verify(rentalService).createRental(rentalDto);
    }

    @Test
    void updateRental_shouldReturnBadRequest_whenVehicleNotAvailableForChange() {
        RentalDto oldRental = new RentalDto();
        oldRental.setId(1L);
        oldRental.setVehicleId(1L);
        rentalDto.setVehicleId(2L);

        when(rentalService.getRentalById(1L)).thenReturn(oldRental);
        when(rentalService.updateRental(eq(1L), any(RentalDto.class)))
                .thenThrow(new VehicleNotAvailableException("Cannot change to vehicle ABC-456 - it is not available (status: MAINTENANCE)"));

        ResponseEntity<?> response = rentalController.updateRental(1L, rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertTrue(response.getBody().toString().contains("Cannot change to vehicle ABC-456"));
        verify(rentalService).getRentalById(1L);
        verify(rentalService).updateRental(1L, rentalDto);
    }

    @Test
    void updateRental_shouldReturnBadRequest_whenVehicleHasActiveRentals() {
        RentalDto oldRental = new RentalDto();
        oldRental.setId(1L);
        oldRental.setVehicleId(1L);

        rentalDto.setVehicleId(2L);

        when(rentalService.getRentalById(1L)).thenReturn(oldRental);
        when(rentalService.updateRental(eq(1L), any(RentalDto.class)))
                .thenThrow(new VehicleNotAvailableException("Cannot change to this vehicle - it has conflicting rentals: Rental #3 (2025-01-12 to 2025-01-18)"));

        ResponseEntity<?> response = rentalController.updateRental(1L, rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertTrue(response.getBody().toString().contains("conflicting rentals"));
        verify(rentalService).getRentalById(1L);
        verify(rentalService).updateRental(1L, rentalDto);
    }

    @Test
    void getAllRentals_shouldReturnListOfRentals() {
        List<RentalDto> rentals = Arrays.asList(rentalDto);
        when(rentalService.getAllRentals()).thenReturn(rentals);

        ResponseEntity<List<RentalDto>> response = rentalController.getAllRentals();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().size());
        verify(rentalService).getAllRentals();
    }

    @Test
    void getRentalById_shouldReturnRental_whenIdExists() {
        when(rentalService.getRentalById(1L)).thenReturn(rentalDto);

        ResponseEntity<RentalDto> response = rentalController.getRentalById(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1L, response.getBody().getId());
        verify(rentalService).getRentalById(1L);
    }

    @Test
    void getRentalById_shouldReturnNotFound_whenIdDoesNotExist() {
        when(rentalService.getRentalById(999L)).thenThrow(new RentalNotFoundException("Rental not found with ID: 999"));

        ResponseEntity<RentalDto> response = rentalController.getRentalById(999L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody());
        verify(rentalService).getRentalById(999L);
    }

    @Test
    void getRentalDetailById_shouldReturnRentalDetail_whenIdExists() {
        RentalDetailDto detailDto = new RentalDetailDto();
        detailDto.setId(1L);
        when(rentalService.getRentalDetailById(1L)).thenReturn(detailDto);

        ResponseEntity<RentalDetailDto> response = rentalController.getRentalDetailById(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1L, response.getBody().getId());
        verify(rentalService).getRentalDetailById(1L);
    }

    @Test
    void createRental_shouldReturnCreatedRental_whenValidInput() {
        when(rentalService.createRental(any(RentalDto.class))).thenReturn(rentalDto);

        ResponseEntity<?> response = rentalController.createRental(rentalDto);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1L, ((RentalDto) response.getBody()).getId());
        verify(rentalService).createRental(rentalDto);
    }

    @Test
    void createRental_shouldReturnBadRequest_whenClientIdMissing() {
        rentalDto.setClientId(null);

        ResponseEntity<?> response = rentalController.createRental(rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Client ID is required", response.getBody());
    }

    @Test
    void updateRental_shouldReturnUpdatedRental_whenValidInput() {
        RentalDto oldRental = new RentalDto();
        oldRental.setId(1L);
        oldRental.setVehicleId(1L);
        when(rentalService.getRentalById(1L)).thenReturn(oldRental);
        when(rentalService.updateRental(eq(1L), any(RentalDto.class))).thenReturn(rentalDto);

        ResponseEntity<?> response = rentalController.updateRental(1L, rentalDto);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1L, ((RentalDto) response.getBody()).getId());
        verify(rentalService).getRentalById(1L);
        verify(rentalService).updateRental(1L, rentalDto);
    }

    @Test
    void deleteRental_shouldReturnNoContent_whenRentalExists() {
        doNothing().when(rentalService).deleteRental(1L);

        ResponseEntity<?> response = rentalController.deleteRental(1L);

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        assertNull(response.getBody());
        verify(rentalService).deleteRental(1L);
    }

    @Test
    void generateInvoiceForRental_shouldReturnCreatedInvoice_whenValidRentalId() {
        when(rentalService.getRentalById(1L)).thenReturn(rentalDto);
        when(invoiceService.generateInvoiceForRental(eq(1L), isNull())).thenReturn(invoiceDto);

        ResponseEntity<?> response = rentalController.generateInvoiceForRental(1L);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());

        @SuppressWarnings("unchecked")
        Map<String, Object> responseBody = (Map<String, Object>) response.getBody();
        assertTrue((Boolean) responseBody.get("success"));
        assertEquals("Invoice generated successfully for rental", responseBody.get("message"));

        verify(rentalService).getRentalById(1L);
        verify(invoiceService).generateInvoiceForRental(1L, null);
    }

    @Test
    void archiveRental_shouldReturnSuccessResponse_whenRentalExists() {
        doNothing().when(rentalService).archiveRental(1L);

        ResponseEntity<?> response = rentalController.archiveRental(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());

        @SuppressWarnings("unchecked")
        Map<String, Object> responseBody = (Map<String, Object>) response.getBody();
        assertTrue((Boolean) responseBody.get("success"));
        assertEquals("Rental archived successfully", responseBody.get("message"));
        verify(rentalService).archiveRental(1L);
    }

    @Test
    void extendRental_shouldReturnOk_whenValidRequest() {
        Long rentalId = 1L;
        RentalExtensionRequest request = new RentalExtensionRequest(LocalDateTime.now().plusDays(7));
        RentalExtensionResponse responseMock = RentalExtensionResponse.builder()
                .rentalId(rentalId)
                .message("Rental extended successfully")
                .oldEndDate(LocalDateTime.now().plusDays(5))
                .newEndDate(request.getNewEndDate())
                .additionalDays(2L)
                .additionalAmount(new BigDecimal("200.00"))
                .newTotalAmount(new BigDecimal("600.00"))
                .remainingAmount(new BigDecimal("600.00"))
                .extendedAt(LocalDateTime.now())
                .build();

        when(rentalService.extendRental(eq(rentalId), any(RentalExtensionRequest.class))).thenReturn(responseMock);

        ResponseEntity<?> response = rentalController.extendRental(rentalId, request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        RentalExtensionResponse body = (RentalExtensionResponse) response.getBody();
        assertEquals(rentalId, body.getRentalId());
        assertEquals("Rental extended successfully", body.getMessage());
        verify(rentalService).extendRental(eq(rentalId), any(RentalExtensionRequest.class));
    }

    @Test
    void extendRental_shouldReturnBadRequest_whenVehicleNotAvailableForExtension() {
        Long rentalId = 1L;
        RentalExtensionRequest request = new RentalExtensionRequest(LocalDateTime.now().plusDays(10));
        when(rentalService.extendRental(eq(rentalId), any(RentalExtensionRequest.class)))
                .thenThrow(new VehicleNotAvailableException("Vehicle is not available for the requested period. Conflict with existing rental."));

        ResponseEntity<?> response = rentalController.extendRental(rentalId, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        @SuppressWarnings("unchecked")
        Map<String, Object> body = (Map<String, Object>) response.getBody();
        assertEquals(false, body.get("success"));
        assertEquals("Vehicle is not available for the requested period. Conflict with existing rental.", body.get("message"));
        verify(rentalService).extendRental(eq(rentalId), any(RentalExtensionRequest.class));
    }

    @Test
    void updateRentalStatus_shouldReturnSuccessResponse_whenValidRequest() {
        when(rentalService.updateRentalStatus(any(StatusUpdateRequest.class))).thenReturn(rentalDto);

        ResponseEntity<?> response = rentalController.updateRentalStatus(statusUpdateRequest);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());

        @SuppressWarnings("unchecked")
        Map<String, Object> responseBody = (Map<String, Object>) response.getBody();
        assertTrue((Boolean) responseBody.get("success"));
        assertEquals("Status updated successfully", responseBody.get("message"));
        assertNotNull(responseBody.get("rental"));
        verify(rentalService).updateRentalStatus(statusUpdateRequest);
    }

    @Test
    void createRental_shouldReturnBadRequest_whenVehicleSyncIssue() {
        when(rentalService.createRental(any(RentalDto.class)))
                .thenThrow(new RuntimeException("Failed to synchronize vehicle status: Database connection failed"));

        ResponseEntity<?> response = rentalController.createRental(rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertTrue(response.getBody().toString().contains("Failed to synchronize vehicle status"));
        verify(rentalService).createRental(rentalDto);
    }

    @Test
    void updateRental_shouldReturnBadRequest_whenStatusSyncError() {
        RentalDto oldRental = new RentalDto();
        oldRental.setId(1L);
        oldRental.setVehicleId(1L);

        rentalDto.setVehicleId(2L);

        when(rentalService.getRentalById(1L)).thenReturn(oldRental);
        when(rentalService.updateRental(eq(1L), any(RentalDto.class)))
                .thenThrow(new RuntimeException("Error synchronizing vehicle statuses: Vehicle not found"));

        ResponseEntity<?> response = rentalController.updateRental(1L, rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertTrue(response.getBody().toString().contains("Error synchronizing vehicle statuses"));
        verify(rentalService).getRentalById(1L);
        verify(rentalService).updateRental(1L, rentalDto);
    }


    @Test
    void getRentalDetailById_shouldReturnNotFound_whenIdDoesNotExist() {
        when(rentalService.getRentalDetailById(999L)).thenThrow(new RentalNotFoundException("Rental not found with ID: 999"));

        ResponseEntity<RentalDetailDto> response = rentalController.getRentalDetailById(999L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody());
        verify(rentalService).getRentalDetailById(999L);
    }

    @Test
    void createRental_shouldReturnBadRequest_whenVehicleIdMissing() {
        rentalDto.setVehicleId(null);

        ResponseEntity<?> response = rentalController.createRental(rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Vehicle ID is required", response.getBody());
    }

    @Test
    void createRental_shouldReturnBadRequest_whenStartDateMissing() {
        rentalDto.setStartDate(null);

        ResponseEntity<?> response = rentalController.createRental(rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Start date is required", response.getBody());
    }

    @Test
    void createRental_shouldReturnBadRequest_whenEndDateMissing() {
        rentalDto.setEndDate(null);

        ResponseEntity<?> response = rentalController.createRental(rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("End date is required", response.getBody());
    }

    @Test
    void createRental_shouldReturnBadRequest_whenRentalStatusMissing() {
        rentalDto.setRentalStatus(null);

        ResponseEntity<?> response = rentalController.createRental(rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Rental status is required", response.getBody());
    }

    @Test
    void createRental_shouldReturnBadRequest_whenPaymentStatusMissing() {
        rentalDto.setPaymentStatus(null);

        ResponseEntity<?> response = rentalController.createRental(rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Payment status is required", response.getBody());
    }

    @Test
    void createRental_shouldReturnBadRequest_whenInvalidDates() {
        when(rentalService.createRental(any(RentalDto.class)))
                .thenThrow(new InvalidRentalDatesException("Start date must be before end date"));

        ResponseEntity<?> response = rentalController.createRental(rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Invalid dates: Start date must be before end date", response.getBody());
        verify(rentalService).createRental(rentalDto);
    }

    @Test
    void createRental_shouldReturnBadRequest_whenRuntimeException() {
        when(rentalService.createRental(any(RentalDto.class)))
                .thenThrow(new RuntimeException("Service error"));

        ResponseEntity<?> response = rentalController.createRental(rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Error: Service error", response.getBody());
        verify(rentalService).createRental(rentalDto);
    }

    @Test
    void updateRental_shouldReturnBadRequest_whenClientIdMissing() {
        rentalDto.setClientId(null);

        ResponseEntity<?> response = rentalController.updateRental(1L, rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Client ID is required", response.getBody());
    }

    @Test
    void updateRental_shouldReturnBadRequest_whenVehicleIdMissing() {
        rentalDto.setVehicleId(null);

        ResponseEntity<?> response = rentalController.updateRental(1L, rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Vehicle ID is required", response.getBody());
    }

    @Test
    void updateRental_shouldReturnBadRequest_whenStartDateMissing() {
        rentalDto.setStartDate(null);

        ResponseEntity<?> response = rentalController.updateRental(1L, rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Start date is required", response.getBody());
    }

    @Test
    void updateRental_shouldReturnBadRequest_whenEndDateMissing() {
        rentalDto.setEndDate(null);

        ResponseEntity<?> response = rentalController.updateRental(1L, rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("End date is required", response.getBody());
    }

    @Test
    void updateRental_shouldReturnNotFound_whenRentalDoesNotExist() {
        when(rentalService.getRentalById(eq(999L)))
                .thenThrow(new RentalNotFoundException("Rental not found with ID: 999"));

        ResponseEntity<?> response = rentalController.updateRental(999L, rentalDto);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody());
        verify(rentalService).getRentalById(999L);
        verify(rentalService, never()).updateRental(999L, rentalDto);
    }

    @Test
    void updateRental_shouldReturnBadRequest_whenVehicleNotAvailable() {
        RentalDto oldRental = new RentalDto();
        oldRental.setId(1L);
        oldRental.setVehicleId(1L);

        when(rentalService.getRentalById(1L)).thenReturn(oldRental);
        when(rentalService.updateRental(eq(1L), any(RentalDto.class)))
                .thenThrow(new VehicleNotAvailableException("Vehicle is not available"));

        ResponseEntity<?> response = rentalController.updateRental(1L, rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Vehicle not available: Vehicle is not available", response.getBody());
        verify(rentalService).getRentalById(1L);
        verify(rentalService).updateRental(1L, rentalDto);
    }


    @Test
    void updateRental_shouldReturnBadRequest_whenInvalidDates() {
        RentalDto oldRental = new RentalDto();
        oldRental.setId(1L);
        oldRental.setVehicleId(1L);

        when(rentalService.getRentalById(1L)).thenReturn(oldRental);
        when(rentalService.updateRental(eq(1L), any(RentalDto.class)))
                .thenThrow(new InvalidRentalDatesException("Invalid dates"));

        ResponseEntity<?> response = rentalController.updateRental(1L, rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Invalid dates: Invalid dates", response.getBody());
        verify(rentalService).getRentalById(1L);
        verify(rentalService).updateRental(1L, rentalDto);
    }

    @Test
    void updateRental_shouldReturnBadRequest_whenIllegalArgumentException() {
        RentalDto oldRental = new RentalDto();
        oldRental.setId(1L);
        oldRental.setVehicleId(1L);

        when(rentalService.getRentalById(1L)).thenReturn(oldRental);
        when(rentalService.updateRental(eq(1L), any(RentalDto.class)))
                .thenThrow(new IllegalArgumentException("Invalid status"));

        ResponseEntity<?> response = rentalController.updateRental(1L, rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Invalid value: Invalid status", response.getBody());
        verify(rentalService).getRentalById(1L);
        verify(rentalService).updateRental(1L, rentalDto);
    }

    @Test
    void updateRental_shouldReturnBadRequest_whenRuntimeException() {
        RentalDto oldRental = new RentalDto();
        oldRental.setId(1L);
        oldRental.setVehicleId(1L);

        when(rentalService.getRentalById(1L)).thenReturn(oldRental);
        when(rentalService.updateRental(eq(1L), any(RentalDto.class)))
                .thenThrow(new RuntimeException("Update error"));

        ResponseEntity<?> response = rentalController.updateRental(1L, rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Error: Update error", response.getBody());
        verify(rentalService).getRentalById(1L);
        verify(rentalService).updateRental(1L, rentalDto);
    }

    @Test
    void deleteRental_shouldReturnNotFound_whenRentalDoesNotExist() {
        doThrow(new RentalNotFoundException("Rental not found with ID: 999"))
                .when(rentalService).deleteRental(999L);

        ResponseEntity<?> response = rentalController.deleteRental(999L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody());
        verify(rentalService).deleteRental(999L);
    }

    @Test
    void getRentalsByClientId_shouldReturnListOfRentals() {
        List<RentalDto> rentals = Arrays.asList(rentalDto);
        when(rentalService.getRentalsByClientId(1L)).thenReturn(rentals);

        ResponseEntity<List<RentalDto>> response = rentalController.getRentalsByClientId(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().size());
        verify(rentalService).getRentalsByClientId(1L);
    }

    @Test
    void getRentalsByVehicleId_shouldReturnListOfRentals() {
        List<RentalDto> rentals = Arrays.asList(rentalDto);
        when(rentalService.getRentalsByVehicleId(1L)).thenReturn(rentals);

        ResponseEntity<List<RentalDto>> response = rentalController.getRentalsByVehicleId(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().size());
        verify(rentalService).getRentalsByVehicleId(1L);
    }

    @Test
    void getRentalsByStatus_shouldReturnListOfRentals() {
        List<RentalDto> rentals = Arrays.asList(rentalDto);
        when(rentalService.getRentalsByStatus("CONFIRMED")).thenReturn(rentals);

        ResponseEntity<List<RentalDto>> response = rentalController.getRentalsByStatus("CONFIRMED");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().size());
        verify(rentalService).getRentalsByStatus("CONFIRMED");
    }


    @Test
    void updateRentalStatus_shouldReturnBadRequest_whenGenericRuntimeException() {
        when(rentalService.updateRentalStatus(any(StatusUpdateRequest.class)))
                .thenThrow(new RuntimeException("Unexpected error during status update"));

        ResponseEntity<?> response = rentalController.updateRentalStatus(statusUpdateRequest);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());

        @SuppressWarnings("unchecked")
        Map<String, Object> responseBody = (Map<String, Object>) response.getBody();
        assertEquals(false, responseBody.get("success"));
        assertEquals("Unexpected error during status update", responseBody.get("message"));
        verify(rentalService).updateRentalStatus(statusUpdateRequest);
    }

    @Test
    void generateInvoiceForRental_shouldReturnNotFound_whenRentalDoesNotExist() {
        when(rentalService.getRentalById(999L))
                .thenThrow(new RentalNotFoundException("Rental not found with ID: 999"));

        ResponseEntity<?> response = rentalController.generateInvoiceForRental(999L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody());
        verify(rentalService).getRentalById(999L);
        verify(invoiceService, never()).generateInvoiceForRental(any(), any());
    }

    @Test
    void generateInvoiceForRental_shouldReturnBadRequest_whenInvoiceGenerationException() {
        when(rentalService.getRentalById(1L)).thenReturn(rentalDto);
        when(invoiceService.generateInvoiceForRental(eq(1L), isNull()))
                .thenThrow(new InvoiceGenerationException("An active invoice already exists for this rental"));
        ResponseEntity<?> response = rentalController.generateInvoiceForRental(1L);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());

        @SuppressWarnings("unchecked")
        Map<String, Object> responseBody = (Map<String, Object>) response.getBody();
        assertEquals(false, responseBody.get("success"));
        assertEquals("An active invoice already exists for this rental", responseBody.get("message"));

        verify(rentalService).getRentalById(1L);
        verify(invoiceService).generateInvoiceForRental(1L, null);
    }

    @Test
    void generateInvoiceForRental_shouldReturnInternalServerError_whenUnexpectedException() {
        when(rentalService.getRentalById(1L)).thenReturn(rentalDto);
        when(invoiceService.generateInvoiceForRental(eq(1L), isNull()))
                .thenThrow(new RuntimeException("Database connection failed"));

        ResponseEntity<?> response = rentalController.generateInvoiceForRental(1L);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNotNull(response.getBody());

        @SuppressWarnings("unchecked")
        Map<String, Object> responseBody = (Map<String, Object>) response.getBody();
        assertEquals(false, responseBody.get("success"));
        assertEquals("Failed to generate invoice: Database connection failed", responseBody.get("message"));

        verify(rentalService).getRentalById(1L);
        verify(invoiceService).generateInvoiceForRental(1L, null);
    }

    @Test
    void generateInvoiceForRental_shouldReturnCreatedInvoice_withCorrectResponseStructure() {
        when(rentalService.getRentalById(1L)).thenReturn(rentalDto);
        when(invoiceService.generateInvoiceForRental(eq(1L), isNull())).thenReturn(invoiceDto);

        ResponseEntity<?> response = rentalController.generateInvoiceForRental(1L);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());

        @SuppressWarnings("unchecked")
        Map<String, Object> responseBody = (Map<String, Object>) response.getBody();

        assertTrue(responseBody.containsKey("success"));
        assertTrue(responseBody.containsKey("message"));
        assertTrue(responseBody.containsKey("timestamp"));
        assertTrue(responseBody.containsKey("data"));

        assertTrue((Boolean) responseBody.get("success"));
        assertEquals("Invoice generated successfully for rental", responseBody.get("message"));
        assertNotNull(responseBody.get("timestamp"));

        InvoiceDto returnedInvoice = (InvoiceDto) responseBody.get("data");
        assertEquals(invoiceDto.getId(), returnedInvoice.getId());
        assertEquals(invoiceDto.getInvoiceReference(), returnedInvoice.getInvoiceReference());
    }

    @Test
    void archiveRental_shouldReturnNotFound_whenRentalDoesNotExist() {
        doThrow(new RentalNotFoundException("Rental not found with ID: 999"))
                .when(rentalService).archiveRental(999L);

        ResponseEntity<?> response = rentalController.archiveRental(999L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody());
        verify(rentalService).archiveRental(999L);
    }

    @Test
    void archiveRental_shouldReturnBadRequest_whenRuntimeException() {
        doThrow(new RuntimeException("Archive error"))
                .when(rentalService).archiveRental(1L);

        ResponseEntity<?> response = rentalController.archiveRental(1L);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());

        @SuppressWarnings("unchecked")
        Map<String, Object> responseBody = (Map<String, Object>) response.getBody();
        assertEquals(false, responseBody.get("success"));
        assertEquals("Error while archiving: Archive error", responseBody.get("message"));
        verify(rentalService).archiveRental(1L);
    }

    @Test
    void restoreRental_shouldReturnSuccessResponse_whenRentalExists() {
        when(rentalService.restoreRental(1L)).thenReturn(rentalDto);

        ResponseEntity<?> response = rentalController.restoreRental(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());

        @SuppressWarnings("unchecked")
        Map<String, Object> responseBody = (Map<String, Object>) response.getBody();
        assertTrue((Boolean) responseBody.get("success"));
        assertEquals("Rental restored successfully", responseBody.get("message"));
        assertNotNull(responseBody.get("rental"));
        verify(rentalService).restoreRental(1L);
    }

    @Test
    void restoreRental_shouldReturnNotFound_whenRentalDoesNotExist() {
        when(rentalService.restoreRental(999L))
                .thenThrow(new RentalNotFoundException("Rental not found with ID: 999"));

        ResponseEntity<?> response = rentalController.restoreRental(999L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody());
        verify(rentalService).restoreRental(999L);
    }

    @Test
    void restoreRental_shouldReturnBadRequest_whenRuntimeException() {
        when(rentalService.restoreRental(1L))
                .thenThrow(new RuntimeException("Restore error"));

        ResponseEntity<?> response = rentalController.restoreRental(1L);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());

        @SuppressWarnings("unchecked")
        Map<String, Object> responseBody = (Map<String, Object>) response.getBody();
        assertEquals(false, responseBody.get("success"));
        assertEquals("Error while restoring: Restore error", responseBody.get("message"));
        verify(rentalService).restoreRental(1L);
    }

    @Test
    void getArchivedRentals_shouldReturnListOfArchivedRentals() {
        List<RentalDto> archivedRentals = Arrays.asList(rentalDto);
        when(rentalService.getArchivedRentals()).thenReturn(archivedRentals);

        ResponseEntity<List<RentalDto>> response = rentalController.getArchivedRentals();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().size());
        verify(rentalService).getArchivedRentals();
    }

    @Test
    void getCurrentRentals_shouldReturnListOfCurrentRentals() {
        List<RentalDto> currentRentals = Arrays.asList(rentalDto);
        when(rentalService.getCurrentRentals()).thenReturn(currentRentals);

        ResponseEntity<List<RentalDto>> response = rentalController.getCurrentRentals();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().size());
        verify(rentalService).getCurrentRentals();
    }

    @Test
    void getArchivedRentalsCount_shouldReturnCount() {
        when(rentalService.getArchivedRentalsCount()).thenReturn(5L);

        ResponseEntity<Long> response = rentalController.getArchivedRentalsCount();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(5L, response.getBody());
        verify(rentalService).getArchivedRentalsCount();
    }

    @Test
    void getCurrentRentalsCount_shouldReturnCount() {
        when(rentalService.getCurrentRentalsCount()).thenReturn(10L);

        ResponseEntity<Long> response = rentalController.getCurrentRentalsCount();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(10L, response.getBody());
        verify(rentalService).getCurrentRentalsCount();
    }
    @Test
    void updateRentalStatus_shouldReturnNotFound_whenRentalDoesNotExist() {
        when(rentalService.updateRentalStatus(any(StatusUpdateRequest.class)))
                .thenThrow(new RentalNotFoundException("Rental not found with ID: 999"));

        ResponseEntity<?> response = rentalController.updateRentalStatus(statusUpdateRequest);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());

        @SuppressWarnings("unchecked")
        Map<String, Object> responseBody = (Map<String, Object>) response.getBody();
        assertEquals(false, responseBody.get("success"));
        assertEquals("Rental not found with ID: 999", responseBody.get("message"));
        verify(rentalService).updateRentalStatus(statusUpdateRequest);
    }

    @Test
    void updateRentalStatus_shouldReturnBadRequest_whenCancellationTooLate() {
        when(rentalService.updateRentalStatus(any(StatusUpdateRequest.class)))
                .thenThrow(new RuntimeException("Cancellation allowed only 48 hours before start date"));

        ResponseEntity<?> response = rentalController.updateRentalStatus(statusUpdateRequest);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());

        @SuppressWarnings("unchecked")
        Map<String, Object> responseBody = (Map<String, Object>) response.getBody();
        assertEquals(false, responseBody.get("success"));
        assertEquals("Cancellation allowed only 48 hours before start date", responseBody.get("message"));
        verify(rentalService).updateRentalStatus(statusUpdateRequest);
    }

    @Test
    void updateRentalStatus_shouldReturnBadRequest_whenInvalidTransition() {
        when(rentalService.updateRentalStatus(any(StatusUpdateRequest.class)))
                .thenThrow(new RuntimeException("Only transitions from CONFIRMED to CANCELLED (48h) or IN_PROGRESS are allowed"));

        ResponseEntity<?> response = rentalController.updateRentalStatus(statusUpdateRequest);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());

        @SuppressWarnings("unchecked")
        Map<String, Object> responseBody = (Map<String, Object>) response.getBody();
        assertEquals(false, responseBody.get("success"));
        assertEquals("Only transitions from CONFIRMED to CANCELLED (48h) or IN_PROGRESS are allowed", responseBody.get("message"));
        verify(rentalService).updateRentalStatus(statusUpdateRequest);
    }

    @Test
    void updateRentalStatus_shouldReturnBadRequest_whenOverdueTransitionInvalid() {
        when(rentalService.updateRentalStatus(any(StatusUpdateRequest.class)))
                .thenThrow(new RuntimeException("Cannot transition OVERDUE to IN_PROGRESS after end date has passed"));

        ResponseEntity<?> response = rentalController.updateRentalStatus(statusUpdateRequest);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());

        @SuppressWarnings("unchecked")
        Map<String, Object> responseBody = (Map<String, Object>) response.getBody();
        assertEquals(false, responseBody.get("success"));
        assertEquals("Cannot transition OVERDUE to IN_PROGRESS after end date has passed", responseBody.get("message"));
        verify(rentalService).updateRentalStatus(statusUpdateRequest);
    }

    @Test
    void updateRentalStatus_shouldReturnBadRequest_whenStatusChangeNotAllowed() {
        when(rentalService.updateRentalStatus(any(StatusUpdateRequest.class)))
                .thenThrow(new RuntimeException("Status change not allowed from COMPLETED"));

        ResponseEntity<?> response = rentalController.updateRentalStatus(statusUpdateRequest);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());

        @SuppressWarnings("unchecked")
        Map<String, Object> responseBody = (Map<String, Object>) response.getBody();
        assertEquals(false, responseBody.get("success"));
        assertEquals("Status change not allowed from COMPLETED", responseBody.get("message"));
        verify(rentalService).updateRentalStatus(statusUpdateRequest);
    }

    @Test
    void updateRental_shouldSyncVehicleStatus_whenVehicleChanged() {
        RentalDto oldRental = new RentalDto();
        oldRental.setId(1L);
        oldRental.setVehicleId(1L);

        rentalDto.setVehicleId(2L);

        when(rentalService.getRentalById(1L)).thenReturn(oldRental);
        when(rentalService.updateRental(eq(1L), any(RentalDto.class))).thenReturn(rentalDto);
        ResponseEntity<?> response = rentalController.updateRental(1L, rentalDto);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        verify(rentalService).getRentalById(1L);
        verify(rentalService).updateRental(1L, rentalDto);
    }

    @Test
    void updateRental_shouldNotSyncVehicleStatus_whenVehicleNotChanged() {
        RentalDto oldRental = new RentalDto();
        oldRental.setId(1L);
        oldRental.setVehicleId(1L);

        rentalDto.setVehicleId(1L);

        when(rentalService.getRentalById(1L)).thenReturn(oldRental);
        when(rentalService.updateRental(eq(1L), any(RentalDto.class))).thenReturn(rentalDto);

        ResponseEntity<?> response = rentalController.updateRental(1L, rentalDto);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        verify(rentalService).getRentalById(1L);
        verify(rentalService).updateRental(1L, rentalDto);
    }

    @Test
    void checkRentalOverlap_shouldReturnHasOverlapTrue_whenOverlappingRentalsExist() {
        when(rentalService.checkRentalOverlap(any(RentalDto.class))).thenReturn(true);

        ResponseEntity<?> response = rentalController.checkRentalOverlap(rentalDto);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());

        @SuppressWarnings("unchecked")
        Map<String, Object> responseBody = (Map<String, Object>) response.getBody();
        assertEquals(true, responseBody.get("hasOverlap"));
        assertEquals("This vehicle is already rented for this period", responseBody.get("message"));
        verify(rentalService).checkRentalOverlap(rentalDto);
    }

    @Test
    void checkRentalOverlap_shouldReturnHasOverlapFalse_whenNoOverlappingRentals() {
        when(rentalService.checkRentalOverlap(any(RentalDto.class))).thenReturn(false);

        ResponseEntity<?> response = rentalController.checkRentalOverlap(rentalDto);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());

        @SuppressWarnings("unchecked")
        Map<String, Object> responseBody = (Map<String, Object>) response.getBody();
        assertEquals(false, responseBody.get("hasOverlap"));
        assertNull(responseBody.get("message"));
        verify(rentalService).checkRentalOverlap(rentalDto);
    }

    @Test
    void checkRentalOverlap_shouldReturnInternalServerError_whenExceptionOccurs() {
        when(rentalService.checkRentalOverlap(any(RentalDto.class)))
                .thenThrow(new RuntimeException("Test exception"));

        ResponseEntity<?> response = rentalController.checkRentalOverlap(rentalDto);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNotNull(response.getBody());

        @SuppressWarnings("unchecked")
        Map<String, Object> responseBody = (Map<String, Object>) response.getBody();
        assertEquals(false, responseBody.get("hasOverlap"));
        assertEquals("Test exception", responseBody.get("message"));
        verify(rentalService).checkRentalOverlap(rentalDto);
    }

    @Test
    void getActiveRentalsCount_shouldReturnCount() {
        when(rentalService.getActiveRentalsCount()).thenReturn(3L);

        ResponseEntity<Long> response = rentalController.getActiveRentalsCount();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(3L, response.getBody());
        verify(rentalService).getActiveRentalsCount();
    }

    @Test
    void exportRentalsToExcel_shouldReturnExcelFile() {
        byte[] mockExcelBytes = "mock excel content".getBytes();
        when(rentalService.exportRentalsToExcel()).thenReturn(mockExcelBytes);

        ResponseEntity<byte[]> response = rentalController.exportRentalsToExcel();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(mockExcelBytes, response.getBody());
        assertEquals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                response.getHeaders().getContentType().toString());
        verify(rentalService).exportRentalsToExcel();
    }

    @Test
    void exportRentalsToExcel_shouldReturnInternalServerError_whenExceptionThrown() {
        when(rentalService.exportRentalsToExcel()).thenThrow(new RuntimeException("Export failed"));

        ResponseEntity<byte[]> response = rentalController.exportRentalsToExcel();

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        verify(rentalService).exportRentalsToExcel();
    }
}
