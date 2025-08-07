package fr.norsys.renthub.backend.rentals.controller;

import fr.norsys.renthub.backend.rentals.dto.RentalDetailDto;
import fr.norsys.renthub.backend.rentals.dto.RentalDto;
import fr.norsys.renthub.backend.rentals.service.RentalService;
import fr.norsys.renthub.backend.rentals.exceptions.RentalNotFoundException;
import fr.norsys.renthub.backend.rentals.exceptions.VehicleNotAvailableException;
import fr.norsys.renthub.backend.rentals.exceptions.InvalidRentalDatesException;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doThrow;


@ExtendWith(MockitoExtension.class)
class RentalControllerTest {

    @Mock
    private RentalService rentalService;

    @InjectMocks
    private RentalController rentalController;

    private RentalDto rentalDto;
    private LocalDateTime startDate;
    private LocalDateTime endDate;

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
    void getAllRentals_shouldReturnInternalServerError_whenExceptionOccurs() {
        when(rentalService.getAllRentals()).thenThrow(new RuntimeException("Database error"));

        ResponseEntity<List<RentalDto>> response = rentalController.getAllRentals();

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNull(response.getBody());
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
        when(rentalService.getRentalById(999L)).thenThrow(new RentalNotFoundException("Location non trouvée avec l'ID: 999"));

        ResponseEntity<RentalDto> response = rentalController.getRentalById(999L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody());
        verify(rentalService).getRentalById(999L);
    }

    @Test
    void getRentalById_shouldReturnInternalServerError_whenUnexpectedExceptionOccurs() {
        when(rentalService.getRentalById(1L)).thenThrow(new RuntimeException("Database error"));

        ResponseEntity<RentalDto> response = rentalController.getRentalById(1L);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNull(response.getBody());
        verify(rentalService).getRentalById(1L);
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
        assertEquals("L'ID du client est obligatoire", response.getBody());
    }

    @Test
    void createRental_shouldReturnBadRequest_whenVehicleIdMissing() {
        rentalDto.setVehicleId(null);

        ResponseEntity<?> response = rentalController.createRental(rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("L'ID du véhicule est obligatoire", response.getBody());
    }

    @Test
    void createRental_shouldReturnBadRequest_whenStartDateMissing() {
        rentalDto.setStartDate(null);

        ResponseEntity<?> response = rentalController.createRental(rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("La date de début est obligatoire", response.getBody());
    }

    @Test
    void createRental_shouldReturnBadRequest_whenEndDateMissing() {
        rentalDto.setEndDate(null);

        ResponseEntity<?> response = rentalController.createRental(rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("La date de fin est obligatoire", response.getBody());
    }

    @Test
    void createRental_shouldReturnBadRequest_whenRentalStatusMissing() {
        rentalDto.setRentalStatus(null);

        ResponseEntity<?> response = rentalController.createRental(rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Le statut de location est obligatoire", response.getBody());
    }

    @Test
    void createRental_shouldReturnBadRequest_whenPaymentStatusMissing() {
        rentalDto.setPaymentStatus(null);

        ResponseEntity<?> response = rentalController.createRental(rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Le statut de paiement est obligatoire", response.getBody());
    }

    @Test
    void createRental_shouldReturnBadRequest_whenVehicleNotAvailable() {
        when(rentalService.createRental(any(RentalDto.class)))
                .thenThrow(new VehicleNotAvailableException("Le véhicule n'est pas disponible pour cette période"));

        ResponseEntity<?> response = rentalController.createRental(rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Véhicule non disponible: Le véhicule n'est pas disponible pour cette période", response.getBody());
        verify(rentalService).createRental(rentalDto);
    }

    @Test
    void createRental_shouldReturnBadRequest_whenInvalidDates() {
        when(rentalService.createRental(any(RentalDto.class)))
                .thenThrow(new InvalidRentalDatesException("La date de début doit être antérieure à la date de fin"));

        ResponseEntity<?> response = rentalController.createRental(rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Dates invalides: La date de début doit être antérieure à la date de fin", response.getBody());
        verify(rentalService).createRental(rentalDto);
    }

    @Test
    void createRental_shouldReturnBadRequest_whenIllegalArgumentException() {
        when(rentalService.createRental(any(RentalDto.class)))
                .thenThrow(new IllegalArgumentException("Statut invalide"));

        ResponseEntity<?> response = rentalController.createRental(rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Valeur invalide: Statut invalide", response.getBody());
        verify(rentalService).createRental(rentalDto);
    }

    @Test
    void createRental_shouldReturnBadRequest_whenRuntimeException() {
        when(rentalService.createRental(any(RentalDto.class)))
                .thenThrow(new RuntimeException("Erreur de service"));

        ResponseEntity<?> response = rentalController.createRental(rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Erreur: Erreur de service", response.getBody());
        verify(rentalService).createRental(rentalDto);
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
    void updateRental_shouldReturnBadRequest_whenClientIdMissing() {
        rentalDto.setClientId(null);

        ResponseEntity<?> response = rentalController.updateRental(1L, rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("L'ID du client est obligatoire", response.getBody());
    }

    @Test
    void updateRental_shouldReturnNotFound_whenRentalDoesNotExist() {
        when(rentalService.updateRental(eq(999L), any(RentalDto.class)))
                .thenThrow(new RentalNotFoundException("Location non trouvée avec l'ID: 999"));

        ResponseEntity<?> response = rentalController.updateRental(999L, rentalDto);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody());
        verify(rentalService).updateRental(999L, rentalDto);
    }

    @Test
    void updateRental_shouldReturnBadRequest_whenVehicleNotAvailable() {
        when(rentalService.updateRental(eq(1L), any(RentalDto.class)))
                .thenThrow(new VehicleNotAvailableException("Le véhicule n'est pas disponible"));

        ResponseEntity<?> response = rentalController.updateRental(1L, rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Véhicule non disponible: Le véhicule n'est pas disponible", response.getBody());
        verify(rentalService).updateRental(1L, rentalDto);
    }

    @Test
    void updateRental_shouldReturnBadRequest_whenInvalidDates() {
        when(rentalService.updateRental(eq(1L), any(RentalDto.class)))
                .thenThrow(new InvalidRentalDatesException("Dates invalides"));

        ResponseEntity<?> response = rentalController.updateRental(1L, rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Dates invalides: Dates invalides", response.getBody());
        verify(rentalService).updateRental(1L, rentalDto);
    }

    @Test
    void updateRental_shouldReturnBadRequest_whenRuntimeException() {
        when(rentalService.updateRental(eq(1L), any(RentalDto.class)))
                .thenThrow(new RuntimeException("Erreur de mise à jour"));

        ResponseEntity<?> response = rentalController.updateRental(1L, rentalDto);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Erreur: Erreur de mise à jour", response.getBody());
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
    void deleteRental_shouldReturnNotFound_whenRentalDoesNotExist() {
        doThrow(new RentalNotFoundException("Location non trouvée avec l'ID: 999"))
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
    void getRentalsByClientId_shouldReturnInternalServerError_whenExceptionOccurs() {
        when(rentalService.getRentalsByClientId(1L)).thenThrow(new RuntimeException("Database error"));

        ResponseEntity<List<RentalDto>> response = rentalController.getRentalsByClientId(1L);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNull(response.getBody());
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
    void getRentalsByVehicleId_shouldReturnInternalServerError_whenExceptionOccurs() {
        when(rentalService.getRentalsByVehicleId(1L)).thenThrow(new RuntimeException("Database error"));

        ResponseEntity<List<RentalDto>> response = rentalController.getRentalsByVehicleId(1L);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNull(response.getBody());
        verify(rentalService).getRentalsByVehicleId(1L);
    }

    @Test
    void getRentalsByStatus_shouldReturnListOfRentals() {
        List<RentalDto> rentals = Arrays.asList(rentalDto);
        when(rentalService.getRentalsByStatus("CONFIRMED")).thenReturn(rentals);

        ResponseEntity<?> response = rentalController.getRentalsByStatus("CONFIRMED");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        @SuppressWarnings("unchecked")
        List<RentalDto> responseBody = (List<RentalDto>) response.getBody();
        assertEquals(1, responseBody.size());
        verify(rentalService).getRentalsByStatus("CONFIRMED");
    }

    @Test
    void getRentalsByStatus_shouldReturnBadRequest_whenInvalidStatus() {
        when(rentalService.getRentalsByStatus("INVALID_STATUS"))
                .thenThrow(new IllegalArgumentException("Statut invalide: INVALID_STATUS"));

        ResponseEntity<?> response = rentalController.getRentalsByStatus("INVALID_STATUS");

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Statut invalide: Statut invalide: INVALID_STATUS", response.getBody());
        verify(rentalService).getRentalsByStatus("INVALID_STATUS");
    }

    @Test
    void getRentalsByStatus_shouldReturnInternalServerError_whenUnexpectedException() {
        when(rentalService.getRentalsByStatus("CONFIRMED"))
                .thenThrow(new RuntimeException("Database error"));

        ResponseEntity<?> response = rentalController.getRentalsByStatus("CONFIRMED");

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals("Erreur interne du serveur", response.getBody());
        verify(rentalService).getRentalsByStatus("CONFIRMED");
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
    void getRentalDetailById_shouldReturnNotFound_whenIdDoesNotExist() {
        when(rentalService.getRentalDetailById(999L)).thenThrow(new RentalNotFoundException("Location non trouvée avec l'ID: 999"));

        ResponseEntity<RentalDetailDto> response = rentalController.getRentalDetailById(999L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody());
        verify(rentalService).getRentalDetailById(999L);
    }
}