package fr.norsys.renthub.backend.contracts.service;

import com.itextpdf.io.exceptions.IOException;
import fr.norsys.renthub.backend.auth.models.User;
import fr.norsys.renthub.backend.contracts.dto.ContractDto;
import fr.norsys.renthub.backend.contracts.dto.ContractListDto;
import fr.norsys.renthub.backend.contracts.enums.ContractStatus;
import fr.norsys.renthub.backend.contracts.model.Contract;
import fr.norsys.renthub.backend.contracts.repository.ContractRepository;
import fr.norsys.renthub.backend.rentals.model.Rental;
import fr.norsys.renthub.backend.rentals.repository.RentalRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;


@ExtendWith(MockitoExtension.class)
class ContractServiceTest {

    @Mock
    private ContractRepository contractRepository;

    @Mock
    private RentalRepository rentalRepository;

    @InjectMocks
    private ContractService contractService;

    private Contract contract;
    private Rental rental;
    private User author;
    private Path tempFile;



    @BeforeEach
    void setUp() throws IOException, java.io.IOException {
        author = new User();
        author.setId(1L);
        author.setFirstName("John");
        author.setLastName("Doe");
        author.setEmail("john.doe@example.com");

        rental = new Rental();
        rental.setId(1L);
        rental.setStartDate(LocalDateTime.now().plusDays(1));
        rental.setEndDate(LocalDateTime.now().plusDays(5));
        rental.setResponsible(author);

        contract = new Contract();
        contract.setId(1L);
        contract.setReference("RENT-2023-1");
        contract.setVersion(1);
        contract.setAuthor(author);
        contract.setCreatedAt(LocalDateTime.now());
        contract.setFileName("RENT-2023-1.pdf");
        contract.setFilePath("uploads/contracts/RENT-2023-1.pdf");
        contract.setRental(rental);
        contract.setStatus(ContractStatus.ACTIVE);
        contract.setIsArchived(false);

        tempFile = Files.createTempFile("contract-test-", ".pdf");
        Files.writeString(tempFile, "dummy");

    }

    @AfterEach
    void tearDown() throws Exception {
        if (tempFile != null) {
            Files.deleteIfExists(tempFile);
        }
    }

    @Test
    void getById_shouldReturnContractDto_whenIdExists() {
        when(contractRepository.findById(1L)).thenReturn(Optional.of(contract));

        ContractDto result = contractService.getById(1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("RENT-2023-1", result.getReference());
        assertEquals(1, result.getVersion());
        assertEquals("John Doe", result.getAuthorName());
        assertEquals("RENT-2023-1.pdf", result.getFileName());
        verify(contractRepository).findById(1L);
    }

    @Test
    void getById_shouldThrowException_whenIdDoesNotExist() {
        when(contractRepository.findById(999L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            contractService.getById(999L);
        });
        assertEquals("404 NOT_FOUND \"Contract not found\"", exception.getMessage());
        verify(contractRepository).findById(999L);
    }

    @Test
    void generateForRental_shouldThrowException_whenRentalDoesNotExist() {
        when(rentalRepository.findById(999L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            contractService.generateForRental(999L);
        });
        assertEquals("404 NOT_FOUND \"Rental not found\"", exception.getMessage());
        verify(rentalRepository).findById(999L);
        verify(contractRepository, never()).save(any(Contract.class));
    }

    @Test
    void cancelContractsForRental_shouldCancelAllContracts() {
        List<Contract> contracts = Arrays.asList(contract);
        when(contractRepository.findByRentalIdAndIsArchivedFalse(1L)).thenReturn(contracts);
        when(contractRepository.save(any(Contract.class))).thenReturn(contract);

        contractService.cancelContractsForRental(1L);

        verify(contractRepository).findByRentalIdAndIsArchivedFalse(1L);

        ArgumentCaptor<Contract> contractCaptor = ArgumentCaptor.forClass(Contract.class);
        verify(contractRepository).save(contractCaptor.capture());

        Contract savedContract = contractCaptor.getValue();
        assertEquals(ContractStatus.CANCELLED, savedContract.getStatus());
    }

    @Test
    void cancelContractsForRental_shouldDoNothing_whenNoContractsFound() {
        when(contractRepository.findByRentalIdAndIsArchivedFalse(1L)).thenReturn(Collections.emptyList());

        contractService.cancelContractsForRental(1L);

        verify(contractRepository).findByRentalIdAndIsArchivedFalse(1L);
        verify(contractRepository, never()).save(any(Contract.class));
    }

    @Test
    void getCurrentContracts_mapsFields() {
        Contract c = new Contract();
        c.setId(1L);
        c.setReference("CTR-1");
        c.setVersion(3);
        c.setCreatedAt(LocalDateTime.now());
        when(contractRepository.findByIsArchivedFalse()).thenReturn(List.of(c));

        List<ContractListDto> result = contractService.getCurrentContracts();
        assertEquals(1, result.size());
        assertEquals("CTR-1", result.get(0).getReference());
        assertEquals(3, result.get(0).getVersion());
    }

    @Test
    void downloadContractFile_shouldReturnFileBytes_whenContractAndFileExist() throws Exception {
        contract.setFilePath(tempFile.toString());
        when(contractRepository.findById(1L)).thenReturn(Optional.of(contract));

        ResponseEntity<byte[]> response = contractService.downloadContractFile(1L);

        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().length > 0);

        HttpHeaders headers = response.getHeaders();
        assertEquals(MediaType.APPLICATION_PDF, headers.getContentType());
        assertTrue(headers.getContentDisposition().toString().contains(contract.getFileName()));

        verify(contractRepository).findById(1L);
    }

    @Test
    void downloadContractFile_shouldThrowException_whenContractNotFound() {
        when(contractRepository.findById(999L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            contractService.downloadContractFile(999L);
        });

        assertEquals("404 NOT_FOUND \"Contract not found\"", exception.getMessage());
        verify(contractRepository).findById(999L);
    }

    @Test
    void downloadContractFile_shouldThrowException_whenFileNotFound() throws Exception {
        Contract contractWithInvalidPath = new Contract();
        contractWithInvalidPath.setId(2L);
        contractWithInvalidPath.setFileName("non-existent.pdf");
        contractWithInvalidPath.setFilePath("non/existent/path.pdf");

        when(contractRepository.findById(2L)).thenReturn(Optional.of(contractWithInvalidPath));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            contractService.downloadContractFile(2L);
        });

        assertEquals("404 NOT_FOUND \"File not found\"", exception.getMessage());
        verify(contractRepository).findById(2L);
    }

    @Test
    void archiveContract_shouldArchiveContract_whenIdExists() {
        when(contractRepository.findById(1L)).thenReturn(Optional.of(contract));
        contractService.archiveContract(1L);
        assertEquals(true, contract.getIsArchived());
        assertNotNull(contract.getArchivedAt());
        verify(contractRepository).findById(1L);
        verify(contractRepository).save(contract);
    }

    @Test
    void archiveContract_shouldThrowException_whenIdDoesNotExist() {
        when(contractRepository.findById(999L)).thenReturn(Optional.empty());
        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            contractService.archiveContract(999L);
        });
        assertEquals("404 NOT_FOUND \"Contract not found\"", exception.getMessage());
        verify(contractRepository).findById(999L);
    }

    @Test
    void getArchivedContracts_shouldReturnArchivedContractListDto() {
        contract.setIsArchived(true);
        contract.setStatus(ContractStatus.CANCELLED);
        List<Contract> archivedContracts = List.of(contract);
        when(contractRepository.findByIsArchivedTrue()).thenReturn(archivedContracts);
        List<ContractListDto> result = contractService.getArchivedContracts();
        assertEquals(1, result.size());
        ContractListDto dto = result.get(0);
        assertEquals(contract.getId(), dto.getId());
        assertEquals(contract.getReference(), dto.getReference());
        assertEquals(contract.getVersion(), dto.getVersion());
        assertEquals("John Doe", dto.getAuthorName());
        assertEquals(contract.getCreatedAt(), dto.getCreatedAt());
        verify(contractRepository).findByIsArchivedTrue();
    }

    @Test
    void restoreContract_shouldRestoreArchivedContract_whenIdExists() {
        contract.setIsArchived(true);
        contract.setArchivedAt(LocalDateTime.now());
        contract.setStatus(ContractStatus.CANCELLED);
        when(contractRepository.findById(1L)).thenReturn(Optional.of(contract));
        contractService.restoreContract(1L);
        assertEquals(false, contract.getIsArchived());
        assertEquals(null, contract.getArchivedAt());
        assertEquals(ContractStatus.ACTIVE, contract.getStatus());
        verify(contractRepository).findById(1L);
        verify(contractRepository).save(contract);
    }

    @Test
    void restoreContract_shouldThrowException_whenIdDoesNotExist() {
        when(contractRepository.findById(999L)).thenReturn(Optional.empty());
        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            contractService.restoreContract(999L);
        });
        assertEquals("404 NOT_FOUND \"Contract not found\"", exception.getMessage());
        verify(contractRepository).findById(999L);
    }

    @Test
    void deleteContract_shouldDeleteContract_whenIdExists() {
        when(contractRepository.findById(1L)).thenReturn(Optional.of(contract));
        contractService.deleteContract(1L);
        verify(contractRepository).findById(1L);
        verify(contractRepository).delete(contract);
    }

    @Test
    void deleteContract_shouldThrowException_whenIdDoesNotExist() {
        when(contractRepository.findById(999L)).thenReturn(Optional.empty());
        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            contractService.deleteContract(999L);
        });
        assertEquals("404 NOT_FOUND \"Contract not found\"", exception.getMessage());
        verify(contractRepository).findById(999L);
    }

    @Test
    void countContracts_shouldReturnContractCount() {
        when(contractRepository.countByIsArchivedFalse()).thenReturn(5L);
        long count = contractService.countContracts();
        assertEquals(5L, count);
        verify(contractRepository).countByIsArchivedFalse();
    }

    @Test
    void countArchivedContracts_shouldReturnArchivedContractCount() {
        when(contractRepository.countByIsArchivedTrue()).thenReturn(2L);
        long count = contractService.countArchivedContracts();
        assertEquals(2L, count);
        verify(contractRepository).countByIsArchivedTrue();
    }

    @Test
    void getContractDetailById_shouldThrowException_whenIdDoesNotExist() {
        when(contractRepository.findById(999L)).thenReturn(Optional.empty());
        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> contractService.getContractDetailById(999L));
        assertEquals("404 NOT_FOUND \"Contract not found\"", exception.getMessage());
        verify(contractRepository).findById(999L);
    }

    @Test
    void getContractsByRentalId_shouldReturnListWithStatus() {
        Contract contract1 = new Contract();
        contract1.setId(1L);
        contract1.setReference("CTR-1");
        contract1.setVersion(1);
        contract1.setCreatedAt(LocalDateTime.now());
        contract1.setStatus(ContractStatus.ACTIVE);
        contract1.setAuthor(author);

        Contract contract2 = new Contract();
        contract2.setId(2L);
        contract2.setReference("CTR-2");
        contract2.setVersion(2);
        contract2.setCreatedAt(LocalDateTime.now());
        contract2.setStatus(ContractStatus.CANCELLED);
        contract2.setAuthor(author);

        when(contractRepository.findByRentalIdAndIsArchivedFalse(1L)).thenReturn(List.of(contract1, contract2));

        List<ContractListDto> result = contractService.getContractsByRentalId(1L);
        assertEquals(2, result.size());
        assertEquals("CTR-1", result.get(0).getReference());
        assertEquals("ACTIVE", result.get(0).getStatus());
        assertEquals("CTR-2", result.get(1).getReference());
        assertEquals("CANCELLED", result.get(1).getStatus());
        verify(contractRepository).findByRentalIdAndIsArchivedFalse(1L);
    }
}
