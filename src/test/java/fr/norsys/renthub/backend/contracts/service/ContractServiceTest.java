package fr.norsys.renthub.backend.contracts.service;

import fr.norsys.renthub.backend.contracts.dto.ContractListDto;
import fr.norsys.renthub.backend.contracts.model.Contract;
import fr.norsys.renthub.backend.contracts.repository.ContractRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

class ContractServiceTest {

    @Mock
    private ContractRepository contractRepository;

    @InjectMocks
    private ContractService contractService;

    private AutoCloseable closeable;

    private Path tempFile;

    @BeforeEach
    void setUp() throws IOException {
        closeable = MockitoAnnotations.openMocks(this);
        tempFile = Files.createTempFile("contract-test-", ".pdf");
        Files.writeString(tempFile, "dummy");
    }

    @AfterEach
    void tearDown() throws Exception {
        closeable.close();
        if (tempFile != null) {
            Files.deleteIfExists(tempFile);
        }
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
}


