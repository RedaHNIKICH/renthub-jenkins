package fr.norsys.renthub.backend.contracts.controller;

import fr.norsys.renthub.backend.contracts.dto.ContractDto;
import fr.norsys.renthub.backend.contracts.service.ContractService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContractControllerTest {

    @Mock
    private ContractService contractService;

    @InjectMocks
    private ContractController contractController;

    private ContractDto contractDto;

    @BeforeEach
    void setUp() {
        contractDto = new ContractDto();
        contractDto.setId(1L);
        contractDto.setReference("RENT-2023-1");
        contractDto.setVersion(1);
        contractDto.setAuthorName("John Doe");
        contractDto.setCreatedAt(LocalDateTime.now());
        contractDto.setFileName("RENT-2023-1.pdf");
    }

    @Test
    void getById_shouldReturnContract_whenIdExists() {
        when(contractService.getById(1L)).thenReturn(contractDto);

        ResponseEntity<ContractDto> response = contractController.getById(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1L, response.getBody().getId());
        verify(contractService).getById(1L);
    }

    @Test
    void getById_shouldThrowNotFound_whenIdDoesNotExist() {
        when(contractService.getById(999L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Contract not found"));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            contractController.getById(999L);
        });

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Contract not found", exception.getReason());
        verify(contractService).getById(999L);
    }

    @Test
    void generate_shouldReturnCreatedContract_whenRentalIdExists() {
        when(contractService.generateForRental(1L)).thenReturn(contractDto);

        ResponseEntity<ContractDto> response = contractController.generate(1L);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1L, response.getBody().getId());
        verify(contractService).generateForRental(1L);
    }

    @Test
    void generate_shouldThrowNotFound_whenRentalIdDoesNotExist() {
        when(contractService.generateForRental(999L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Rental not found"));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            contractController.generate(999L);
        });

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Rental not found", exception.getReason());
        verify(contractService).generateForRental(999L);
    }
}
