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
        when(rentalService.updateRental(eq(1L), any(RentalDto.class)))
                .thenThrow(new VehicleNotAvailableException("Cannot change to vehicle ABC-456 - it is not available (status: MAINTENANCE)"));

        ResponseEntity<?> response = rentalController.updateRental(1L, rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertTrue(response.getBody().toString().contains("Cannot change to vehicle ABC-456"));
        verify(rentalService).updateRental(1L, rentalDto);
    }

    @Test
    void updateRental_shouldReturnBadRequest_whenVehicleHasActiveRentals() {
        when(rentalService.updateRental(eq(1L), any(RentalDto.class)))
                .thenThrow(new VehicleNotAvailableException("Cannot change to this vehicle - it has conflicting rentals: Rental #3 (2025-01-12 to 2025-01-18)"));

        ResponseEntity<?> response = rentalController.updateRental(1L, rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertTrue(response.getBody().toString().contains("conflicting rentals"));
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
        when(rentalService.updateRental(eq(1L), any(RentalDto.class))).thenReturn(rentalDto);

        ResponseEntity<?> response = rentalController.updateRental(1L, rentalDto);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1L, ((RentalDto) response.getBody()).getId());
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
        when(rentalService.updateRental(eq(1L), any(RentalDto.class)))
                .thenThrow(new RuntimeException("Error synchronizing vehicle statuses: Vehicle not found"));

        ResponseEntity<?> response = rentalController.updateRental(1L, rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertTrue(response.getBody().toString().contains("Error synchronizing vehicle statuses"));
        verify(rentalService).updateRental(1L, rentalDto);
    }
}