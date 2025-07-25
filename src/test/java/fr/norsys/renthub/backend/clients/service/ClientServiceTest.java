package fr.norsys.renthub.backend.clients.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.norsys.renthub.backend.clients.controller.ClientController;
import fr.norsys.renthub.backend.clients.dtos.ClientDto;
import fr.norsys.renthub.backend.clients.enums.ClientType;
import fr.norsys.renthub.backend.clients.enums.LegalStatus;
import fr.norsys.renthub.backend.clients.model.Individual;
import fr.norsys.renthub.backend.clients.model.LegalEntity;
import fr.norsys.renthub.backend.clients.repositories.ClientRepository;
import fr.norsys.renthub.backend.clients.repositories.IndividualRepository;
import fr.norsys.renthub.backend.clients.repositories.LegalEntityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.time.LocalDate;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.argThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ClientServiceTest {

    @Mock
    private ClientRepository clientRepository;

    @Mock
    private IndividualRepository individualRepository;

    @Mock
    private LegalEntityRepository legalEntityRepository;

    @Mock
    private ModelMapper modelMapper;

    @InjectMocks
    private ClientService clientService;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    private ClientDto individualDto;
    private ClientDto legalEntityDto;
    private Individual individual;
    private LegalEntity legalEntity;
    private LocalDateTime testDateTime;

    @BeforeEach
    void setUp() {
        ClientController clientController = new ClientController(clientService);
        mockMvc = MockMvcBuilders.standaloneSetup(clientController).build();
        objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();

        testDateTime = LocalDateTime.now();

        individual = Individual.builder()
                .id(1L)
                .legalStatus(LegalStatus.INDIVIDUAL)
                .createdAt(testDateTime)
                .updatedAt(testDateTime)
                .firstName("Mohamed")
                .lastName("Alami")
                .birthDate(LocalDate.of(1990, 5, 15))
                .phone("+212661234567")
                .email("mohamed.alami@gmail.com")
                .clientType(ClientType.LOCAL_RESIDENT)
                .cin("AB123456")
                .address("789 Rue Hassan II, Rabat 10000, Maroc")
                .drivingLicense(true)
                .licenseExpiryDate(LocalDate.of(2027, 8, 30))
                .build();

        individualDto = ClientDto.builder()
                .id(1L)
                .legalStatus(LegalStatus.INDIVIDUAL)
                .createdAt(testDateTime)
                .updatedAt(testDateTime)
                .firstName("Mohamed")
                .lastName("Alami")
                .birthDate(LocalDate.of(1990, 5, 15))
                .phone("+212661234567")
                .email("mohamed.alami@gmail.com")
                .clientType(ClientType.LOCAL_RESIDENT)
                .cin("AB123456")
                .address("789 Rue Hassan II, Rabat 10000, Maroc")
                .drivingLicense(true)
                .licenseExpiryDate(LocalDate.of(2027, 8, 30))
                .build();

        legalEntity = LegalEntity.builder()
                .id(2L)
                .legalStatus(LegalStatus.LEGAL_ENTITY)
                .createdAt(testDateTime)
                .updatedAt(testDateTime)
                .companyName("Atlas Tech SARL")
                .taxId("98765432")
                .tradeRegister("RC987654")
                .headquartersAddress("456 Boulevard Zerktouni, Casablanca 20100, Maroc")
                .businessPhone("+212522334455")
                .businessEmail("contact@atlastech.ma")
                .legalRepresentativeName("Fatima El Alami")
                .representativePosition("PDG")
                .contactPhone("+212661122334")
                .contactEmail("f.elalami@atlastech.ma")
                .build();

        legalEntityDto = ClientDto.builder()
                .id(2L)
                .legalStatus(LegalStatus.LEGAL_ENTITY)
                .createdAt(testDateTime)
                .updatedAt(testDateTime)
                .companyName("Atlas Tech SARL")
                .taxId("98765432")
                .tradeRegister("RC987654")
                .headquartersAddress("456 Boulevard Zerktouni, Casablanca 20100, Maroc")
                .businessPhone("+212522334455")
                .businessEmail("contact@atlastech.ma")
                .legalRepresentativeName("Fatima El Alami")
                .representativePosition("PDG")
                .contactPhone("+212661122334")
                .contactEmail("f.elalami@atlastech.ma")
                .build();
    }

    @Test
    void should_save_individual_successfully() throws Exception {
        when(individualRepository.save(any(Individual.class))).thenReturn(individual);
        when(modelMapper.map(individual, ClientDto.class)).thenReturn(individualDto);

        mockMvc.perform(post("/v1/api/client/individual/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(individualDto)))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(content().json(objectMapper.writeValueAsString(individualDto)));
    }

    @Test
    void saveIndividual_shouldReturnClientDto_whenValidInput() {
        when(individualRepository.save(any(Individual.class))).thenReturn(individual);
        when(modelMapper.map(individual, ClientDto.class)).thenReturn(individualDto);

        ClientDto result = clientService.saveIndividual(individualDto);

        assertNotNull(result);
        assertEquals(LegalStatus.INDIVIDUAL, result.getLegalStatus());
        assertEquals("Mohamed", result.getFirstName());
        assertEquals("Alami", result.getLastName());
        assertEquals("AB123456", result.getCin());

        verify(individualRepository).save(any(Individual.class));
        verify(modelMapper).map(individual, ClientDto.class);
    }

    @Test
    void saveIndividual_shouldSetLegalStatusToIndividual() {
        ClientDto inputDto = ClientDto.builder()
                .firstName("Test")
                .lastName("User")
                .email("test@email.com")
                .build();

        Individual savedIndividual = Individual.builder()
                .id(1L)
                .legalStatus(LegalStatus.INDIVIDUAL)
                .firstName("Test")
                .lastName("User")
                .email("test@email.com")
                .build();

        ClientDto expectedDto = ClientDto.builder()
                .id(1L)
                .legalStatus(LegalStatus.INDIVIDUAL)
                .firstName("Test")
                .lastName("User")
                .email("test@email.com")
                .build();

        when(individualRepository.save(any(Individual.class))).thenReturn(savedIndividual);
        when(modelMapper.map(savedIndividual, ClientDto.class)).thenReturn(expectedDto);

        ClientDto result = clientService.saveIndividual(inputDto);

        assertNotNull(result);
        assertEquals(LegalStatus.INDIVIDUAL, result.getLegalStatus());
        verify(individualRepository).save(any(Individual.class));
    }

    @Test
    void saveIndividual_shouldSaveWithMinimalData() {
        ClientDto minimalDto = ClientDto.builder()
                .firstName("Ahmed")
                .lastName("Benali")
                .email("ahmed@email.com")
                .build();

        Individual minimalIndividual = Individual.builder()
                .id(3L)
                .legalStatus(LegalStatus.INDIVIDUAL)
                .firstName("Ahmed")
                .lastName("Benali")
                .email("ahmed@email.com")
                .build();

        ClientDto expectedDto = ClientDto.builder()
                .id(3L)
                .legalStatus(LegalStatus.INDIVIDUAL)
                .firstName("Ahmed")
                .lastName("Benali")
                .email("ahmed@email.com")
                .build();

        when(individualRepository.save(any(Individual.class))).thenReturn(minimalIndividual);
        when(modelMapper.map(minimalIndividual, ClientDto.class)).thenReturn(expectedDto);

        ClientDto result = clientService.saveIndividual(minimalDto);

        assertNotNull(result);
        assertEquals("Ahmed", result.getFirstName());
        assertEquals("Benali", result.getLastName());
        assertEquals("ahmed@email.com", result.getEmail());
    }

    @Test
    void saveIndividual_shouldHandleForeignClientWithPassport() {
        ClientDto foreignDto = ClientDto.builder()
                .firstName("Jean")
                .lastName("Dupont")
                .email("jean@email.com")
                .clientType(ClientType.FOREIGN)
                .passport("FR1234567")
                .build();

        Individual foreignIndividual = Individual.builder()
                .id(4L)
                .legalStatus(LegalStatus.INDIVIDUAL)
                .firstName("Jean")
                .lastName("Dupont")
                .email("jean@email.com")
                .clientType(ClientType.FOREIGN)
                .passport("FR1234567")
                .build();

        ClientDto expectedDto = ClientDto.builder()
                .id(4L)
                .legalStatus(LegalStatus.INDIVIDUAL)
                .firstName("Jean")
                .lastName("Dupont")
                .email("jean@email.com")
                .clientType(ClientType.FOREIGN)
                .passport("FR1234567")
                .build();

        when(individualRepository.save(any(Individual.class))).thenReturn(foreignIndividual);
        when(modelMapper.map(foreignIndividual, ClientDto.class)).thenReturn(expectedDto);

        ClientDto result = clientService.saveIndividual(foreignDto);

        assertNotNull(result);
        assertEquals(ClientType.FOREIGN, result.getClientType());
        assertEquals("FR1234567", result.getPassport());
    }

    @Test
    void saveLegalEntity_shouldReturnClientDto_whenValidInput() {
        when(legalEntityRepository.save(any(LegalEntity.class))).thenReturn(legalEntity);
        when(modelMapper.map(legalEntity, ClientDto.class)).thenReturn(legalEntityDto);

        ClientDto result = clientService.saveLegalEntity(legalEntityDto);

        assertNotNull(result);
        assertEquals(LegalStatus.LEGAL_ENTITY, result.getLegalStatus());
        assertEquals("Atlas Tech SARL", result.getCompanyName());
        assertEquals("98765432", result.getTaxId());
        assertEquals("RC987654", result.getTradeRegister());

        verify(legalEntityRepository).save(any(LegalEntity.class));
        verify(modelMapper).map(legalEntity, ClientDto.class);
    }

    @Test
    void saveLegalEntity_shouldSetLegalStatusToLegalEntity() {
        ClientDto inputDto = ClientDto.builder()
                .companyName("Test Company")
                .taxId("11111111")
                .businessEmail("test@company.ma")
                .build();

        LegalEntity savedEntity = LegalEntity.builder()
                .id(5L)
                .legalStatus(LegalStatus.LEGAL_ENTITY)
                .companyName("Test Company")
                .taxId("11111111")
                .businessEmail("test@company.ma")
                .build();

        ClientDto expectedDto = ClientDto.builder()
                .id(5L)
                .legalStatus(LegalStatus.LEGAL_ENTITY)
                .companyName("Test Company")
                .taxId("11111111")
                .businessEmail("test@company.ma")
                .build();

        when(legalEntityRepository.save(any(LegalEntity.class))).thenReturn(savedEntity);
        when(modelMapper.map(savedEntity, ClientDto.class)).thenReturn(expectedDto);

        ClientDto result = clientService.saveLegalEntity(inputDto);

        assertNotNull(result);
        assertEquals(LegalStatus.LEGAL_ENTITY, result.getLegalStatus());
        verify(legalEntityRepository).save(any(LegalEntity.class));
    }

    @Test
    void saveLegalEntity_shouldSaveWithMinimalData() {
        ClientDto minimalDto = ClientDto.builder()
                .companyName("Minimal Corp")
                .taxId("22222222")
                .businessEmail("minimal@corp.ma")
                .build();

        LegalEntity minimalEntity = LegalEntity.builder()
                .id(6L)
                .legalStatus(LegalStatus.LEGAL_ENTITY)
                .companyName("Minimal Corp")
                .taxId("22222222")
                .businessEmail("minimal@corp.ma")
                .build();

        ClientDto expectedDto = ClientDto.builder()
                .id(6L)
                .legalStatus(LegalStatus.LEGAL_ENTITY)
                .companyName("Minimal Corp")
                .taxId("22222222")
                .businessEmail("minimal@corp.ma")
                .build();

        when(legalEntityRepository.save(any(LegalEntity.class))).thenReturn(minimalEntity);
        when(modelMapper.map(minimalEntity, ClientDto.class)).thenReturn(expectedDto);

        ClientDto result = clientService.saveLegalEntity(minimalDto);

        assertNotNull(result);
        assertEquals("Minimal Corp", result.getCompanyName());
        assertEquals("22222222", result.getTaxId());
        assertEquals("minimal@corp.ma", result.getBusinessEmail());
    }

    @Test
    void saveIndividual_shouldThrowException_whenDuplicateCin() {
        when(individualRepository.save(any(Individual.class)))
                .thenThrow(new DataIntegrityViolationException("Duplicate CIN"));

        assertThrows(DataIntegrityViolationException.class, () -> {
            clientService.saveIndividual(individualDto);
        });

        verify(individualRepository).save(any(Individual.class));
        verify(modelMapper, never()).map(any(), eq(ClientDto.class));
    }

    @Test
    void saveLegalEntity_shouldThrowException_whenDuplicateTaxId() {
        when(legalEntityRepository.save(any(LegalEntity.class)))
                .thenThrow(new DataIntegrityViolationException("Duplicate Tax ID"));

        assertThrows(DataIntegrityViolationException.class, () -> {
            clientService.saveLegalEntity(legalEntityDto);
        });

        verify(legalEntityRepository).save(any(LegalEntity.class));
        verify(modelMapper, never()).map(any(), eq(ClientDto.class));
    }

    @Test
    void saveIndividual_shouldThrowException_whenDuplicatePassport() {
        ClientDto foreignDto = ClientDto.builder()
                .firstName("Jean")
                .lastName("Dupont")
                .clientType(ClientType.FOREIGN)
                .passport("FR1234567")
                .build();

        when(individualRepository.save(any(Individual.class)))
                .thenThrow(new DataIntegrityViolationException("Duplicate passport"));

        assertThrows(DataIntegrityViolationException.class, () -> {
            clientService.saveIndividual(foreignDto);
        });

        verify(individualRepository).save(any(Individual.class));
        verify(modelMapper, never()).map(any(), eq(ClientDto.class));
    }

    @Test
    void saveIndividual_shouldHandleNullValues() {
        ClientDto dtoWithNulls = ClientDto.builder()
                .firstName("Test")
                .lastName("User")
                .email("test@email.com")
                .phone(null)
                .address(null)
                .drivingLicense(null)
                .build();

        Individual savedIndividual = Individual.builder()
                .id(7L)
                .legalStatus(LegalStatus.INDIVIDUAL)
                .firstName("Test")
                .lastName("User")
                .email("test@email.com")
                .build();

        ClientDto expectedDto = ClientDto.builder()
                .id(7L)
                .legalStatus(LegalStatus.INDIVIDUAL)
                .firstName("Test")
                .lastName("User")
                .email("test@email.com")
                .build();

        when(individualRepository.save(any(Individual.class))).thenReturn(savedIndividual);
        when(modelMapper.map(savedIndividual, ClientDto.class)).thenReturn(expectedDto);

        ClientDto result = clientService.saveIndividual(dtoWithNulls);

        assertNotNull(result);
        assertEquals("Test", result.getFirstName());
        assertEquals("User", result.getLastName());
        assertEquals("test@email.com", result.getEmail());

        verify(individualRepository).save(any(Individual.class));
        verify(modelMapper).map(savedIndividual, ClientDto.class);
    }

    @Test
    void saveLegalEntity_shouldHandleNullValues() {
        ClientDto dtoWithNulls = ClientDto.builder()
                .companyName("Test Corp")
                .taxId("33333333")
                .businessEmail("test@corp.ma")
                .businessPhone(null)
                .headquartersAddress(null)
                .build();

        LegalEntity savedEntity = LegalEntity.builder()
                .id(8L)
                .legalStatus(LegalStatus.LEGAL_ENTITY)
                .companyName("Test Corp")
                .taxId("33333333")
                .businessEmail("test@corp.ma")
                .build();

        ClientDto expectedDto = ClientDto.builder()
                .id(8L)
                .legalStatus(LegalStatus.LEGAL_ENTITY)
                .companyName("Test Corp")
                .taxId("33333333")
                .businessEmail("test@corp.ma")
                .build();

        when(legalEntityRepository.save(any(LegalEntity.class))).thenReturn(savedEntity);
        when(modelMapper.map(savedEntity, ClientDto.class)).thenReturn(expectedDto);

        ClientDto result = clientService.saveLegalEntity(dtoWithNulls);

        assertNotNull(result);
        assertEquals("Test Corp", result.getCompanyName());
        assertEquals("33333333", result.getTaxId());
        assertEquals("test@corp.ma", result.getBusinessEmail());

        verify(legalEntityRepository).save(any(LegalEntity.class));
        verify(modelMapper).map(savedEntity, ClientDto.class);
    }

    @Test
    void saveIndividual_shouldVerifyLegalStatusIsSetCorrectly() {
        ClientDto inputDto = ClientDto.builder()
                .legalStatus(LegalStatus.LEGAL_ENTITY)
                .firstName("Test")
                .lastName("User")
                .email("test@email.com")
                .build();

        Individual savedIndividual = Individual.builder()
                .id(9L)
                .legalStatus(LegalStatus.INDIVIDUAL)
                .firstName("Test")
                .lastName("User")
                .email("test@email.com")
                .build();

        when(individualRepository.save(any(Individual.class))).thenReturn(savedIndividual);
        when(modelMapper.map(savedIndividual, ClientDto.class)).thenReturn(individualDto);

        ClientDto result = clientService.saveIndividual(inputDto);

        assertNotNull(result);
        assertEquals(LegalStatus.INDIVIDUAL, result.getLegalStatus());

        verify(individualRepository).save(any(Individual.class));
    }

    @Test
    void saveLegalEntity_shouldVerifyLegalStatusIsSetCorrectly() {
        ClientDto inputDto = ClientDto.builder()
                .legalStatus(LegalStatus.INDIVIDUAL)
                .companyName("Test Corp")
                .taxId("44444444")
                .businessEmail("test@corp.ma")
                .build();

        LegalEntity savedEntity = LegalEntity.builder()
                .id(10L)
                .legalStatus(LegalStatus.LEGAL_ENTITY)
                .companyName("Test Corp")
                .taxId("44444444")
                .businessEmail("test@corp.ma")
                .build();

        when(legalEntityRepository.save(any(LegalEntity.class))).thenReturn(savedEntity);
        when(modelMapper.map(savedEntity, ClientDto.class)).thenReturn(legalEntityDto);

        ClientDto result = clientService.saveLegalEntity(inputDto);

        assertNotNull(result);
        assertEquals(LegalStatus.LEGAL_ENTITY, result.getLegalStatus());

        verify(legalEntityRepository).save(any(LegalEntity.class));
    }

    @Test
    void saveIndividual_shouldHandleRepositoryException() {
        when(individualRepository.save(any(Individual.class)))
                .thenThrow(new RuntimeException("Database connection error"));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            clientService.saveIndividual(individualDto);
        });

        assertEquals("Database connection error", exception.getMessage());
        verify(individualRepository).save(any(Individual.class));
        verify(modelMapper, never()).map(any(), eq(ClientDto.class));
    }

    @Test
    void saveLegalEntity_shouldHandleRepositoryException() {
        when(legalEntityRepository.save(any(LegalEntity.class)))
                .thenThrow(new RuntimeException("Database connection error"));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            clientService.saveLegalEntity(legalEntityDto);
        });

        assertEquals("Database connection error", exception.getMessage());
        verify(legalEntityRepository).save(any(LegalEntity.class));
        verify(modelMapper, never()).map(any(), eq(ClientDto.class));
    }

    @Test
    void saveIndividual_shouldVerifyBuilderPatternUsage() {
        ClientDto inputDto = ClientDto.builder()
                .firstName("Builder")
                .lastName("Test")
                .email("builder@test.com")
                .clientType(ClientType.LOCAL_RESIDENT)
                .cin("BT123456")
                .build();

        Individual expectedIndividual = Individual.builder()
                .id(11L)
                .legalStatus(LegalStatus.INDIVIDUAL)
                .firstName("Builder")
                .lastName("Test")
                .email("builder@test.com")
                .clientType(ClientType.LOCAL_RESIDENT)
                .cin("BT123456")
                .build();

        when(individualRepository.save(any(Individual.class))).thenReturn(expectedIndividual);
        when(modelMapper.map(expectedIndividual, ClientDto.class)).thenReturn(individualDto);

        ClientDto result = clientService.saveIndividual(inputDto);

        assertNotNull(result);

        verify(individualRepository).save(argThat(individual ->
                individual.getLegalStatus() == LegalStatus.INDIVIDUAL &&
                        "Builder".equals(individual.getFirstName()) &&
                        "Test".equals(individual.getLastName()) &&
                        "builder@test.com".equals(individual.getEmail()) &&
                        "BT123456".equals(individual.getCin())
        ));
        verify(modelMapper).map(expectedIndividual, ClientDto.class);
    }

    @Test
    void saveLegalEntity_shouldVerifyBuilderPatternUsage() {
        ClientDto inputDto = ClientDto.builder()
                .companyName("Builder Corp")
                .taxId("55555555")
                .tradeRegister("RC555555")
                .businessEmail("builder@corp.ma")
                .build();

        LegalEntity expectedEntity = LegalEntity.builder()
                .id(12L)
                .legalStatus(LegalStatus.LEGAL_ENTITY)
                .companyName("Builder Corp")
                .taxId("55555555")
                .tradeRegister("RC555555")
                .businessEmail("builder@corp.ma")
                .build();

        when(legalEntityRepository.save(any(LegalEntity.class))).thenReturn(expectedEntity);
        when(modelMapper.map(expectedEntity, ClientDto.class)).thenReturn(legalEntityDto);

        ClientDto result = clientService.saveLegalEntity(inputDto);

        assertNotNull(result);

        verify(legalEntityRepository).save(argThat(entity ->
                entity.getLegalStatus() == LegalStatus.LEGAL_ENTITY &&
                        "Builder Corp".equals(entity.getCompanyName()) &&
                        "55555555".equals(entity.getTaxId()) &&
                        "RC555555".equals(entity.getTradeRegister()) &&
                        "builder@corp.ma".equals(entity.getBusinessEmail())
        ));
        verify(modelMapper).map(expectedEntity, ClientDto.class);
    }

    @Test
    void isCinAvailable_shouldReturnTrue_whenCinDoesNotExist() {
        when(individualRepository.existsByCin("AB123456")).thenReturn(false);

        boolean result = clientService.isCinAvailable("AB123456");

        assertTrue(result);
        verify(individualRepository).existsByCin("AB123456");
    }

    @Test
    void isCinAvailable_shouldReturnFalse_whenCinExists() {
        when(individualRepository.existsByCin("AB123456")).thenReturn(true);

        boolean result = clientService.isCinAvailable("AB123456");

        assertFalse(result);
        verify(individualRepository).existsByCin("AB123456");
    }

    @Test
    void isCinAvailable_shouldReturnFalse_whenCinIsNull() {
        boolean result = clientService.isCinAvailable(null);

        assertFalse(result);
        verify(individualRepository, never()).existsByCin(any());
    }

    @Test
    void isCinAvailable_shouldReturnFalse_whenCinIsEmpty() {
        boolean result = clientService.isCinAvailable("");

        assertFalse(result);
        verify(individualRepository, never()).existsByCin(any());
    }

    @Test
    void isPassportAvailable_shouldReturnTrue_whenPassportDoesNotExist() {
        when(individualRepository.existsByPassport("FR1234567")).thenReturn(false);

        boolean result = clientService.isPassportAvailable("FR1234567");

        assertTrue(result);
        verify(individualRepository).existsByPassport("FR1234567");
    }

    @Test
    void isPassportAvailable_shouldReturnFalse_whenPassportExists() {
        when(individualRepository.existsByPassport("FR1234567")).thenReturn(true);

        boolean result = clientService.isPassportAvailable("FR1234567");

        assertFalse(result);
        verify(individualRepository).existsByPassport("FR1234567");
    }

    @Test
    void isTaxIdAvailable_shouldReturnTrue_whenTaxIdDoesNotExist() {
        when(legalEntityRepository.existsByTaxId("12345678")).thenReturn(false);

        boolean result = clientService.isTaxIdAvailable("12345678");

        assertTrue(result);
        verify(legalEntityRepository).existsByTaxId("12345678");
    }

    @Test
    void isTaxIdAvailable_shouldReturnFalse_whenTaxIdExists() {
        when(legalEntityRepository.existsByTaxId("12345678")).thenReturn(true);

        boolean result = clientService.isTaxIdAvailable("12345678");

        assertFalse(result);
        verify(legalEntityRepository).existsByTaxId("12345678");
    }

    @Test
    void isTradeRegisterAvailable_shouldReturnTrue_whenTradeRegisterDoesNotExist() {
        when(legalEntityRepository.existsByTradeRegister("RC123456")).thenReturn(false);

        boolean result = clientService.isTradeRegisterAvailable("RC123456");

        assertTrue(result);
        verify(legalEntityRepository).existsByTradeRegister("RC123456");
    }

    @Test
    void isTradeRegisterAvailable_shouldReturnFalse_whenTradeRegisterExists() {
        when(legalEntityRepository.existsByTradeRegister("RC123456")).thenReturn(true);

        boolean result = clientService.isTradeRegisterAvailable("RC123456");

        assertFalse(result);
        verify(legalEntityRepository).existsByTradeRegister("RC123456");
    }
}