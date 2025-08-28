package fr.norsys.renthub.backend.clients.service;

import fr.norsys.renthub.backend.clients.dtos.IndividualDto;
import fr.norsys.renthub.backend.clients.dtos.LegalEntityDto;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import fr.norsys.renthub.backend.clients.exceptions.ClientNotFoundException;
import fr.norsys.renthub.backend.clients.exceptions.ClientAlreadyArchivedException;
import fr.norsys.renthub.backend.clients.model.Client;
import fr.norsys.renthub.backend.clients.dtos.ClientListDto;
import java.util.Collections;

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

    private IndividualDto individualDto;
    private LegalEntityDto legalEntityDto;
    private Individual individual;
    private LegalEntity legalEntity;
    private LocalDateTime testDateTime;
    private Client client;

    @BeforeEach
    void setUp() {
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
                .archived(false)
                .build();

        individualDto = IndividualDto.builder()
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
                .archived(false)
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
                .archived(false)
                .build();

        legalEntityDto = LegalEntityDto.builder()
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
                .archived(false)
                .build();

        client = Individual.builder()
                .id(1L)
                .legalStatus(LegalStatus.INDIVIDUAL)
                .firstName("Mohamed")
                .lastName("Alami")
                .archived(false)
                .build();
    }

    @Test
    void saveIndividual_shouldReturnIndividualDto_whenValidInput() {
        when(individualRepository.save(any(Individual.class))).thenReturn(individual);
        when(modelMapper.map(individual, IndividualDto.class)).thenReturn(individualDto);

        IndividualDto result = clientService.saveIndividual(individualDto);

        assertNotNull(result);
        assertEquals(LegalStatus.INDIVIDUAL, result.getLegalStatus());
        assertEquals("Mohamed", result.getFirstName());
        assertEquals("Alami", result.getLastName());
        assertEquals("AB123456", result.getCin());

        verify(individualRepository).save(any(Individual.class));
        verify(modelMapper).map(individual, IndividualDto.class);
    }

    @Test
    void saveLegalEntity_shouldReturnLegalEntityDto_whenValidInput() {
        when(legalEntityRepository.save(any(LegalEntity.class))).thenReturn(legalEntity);
        when(modelMapper.map(legalEntity, LegalEntityDto.class)).thenReturn(legalEntityDto);

        LegalEntityDto result = clientService.saveLegalEntity(legalEntityDto);

        assertNotNull(result);
        assertEquals(LegalStatus.LEGAL_ENTITY, result.getLegalStatus());
        assertEquals("Atlas Tech SARL", result.getCompanyName());
        assertEquals("98765432", result.getTaxId());
        assertEquals("RC987654", result.getTradeRegister());

        verify(legalEntityRepository).save(any(LegalEntity.class));
        verify(modelMapper).map(legalEntity, LegalEntityDto.class);
    }

    @Test
    void getAllIndividuals_shouldReturnListOfIndividuals() {
        Individual individual1 = Individual.builder()
                .id(1L)
                .firstName("Mohamed")
                .lastName("Alami")
                .cin("AB123456")
                .archived(false)
                .build();

        Individual individual2 = Individual.builder()
                .id(2L)
                .firstName("Ahmed")
                .lastName("Benali")
                .cin("CD789012")
                .archived(false)
                .build();

        IndividualDto individualDto1 = IndividualDto.builder()
                .id(1L)
                .firstName("Mohamed")
                .lastName("Alami")
                .cin("AB123456")
                .archived(false)
                .build();

        IndividualDto individualDto2 = IndividualDto.builder()
                .id(2L)
                .firstName("Ahmed")
                .lastName("Benali")
                .cin("CD789012")
                .archived(false)
                .build();

        List<Individual> individuals = Arrays.asList(individual1, individual2);

        when(individualRepository.findByArchivedFalse()).thenReturn(individuals);
        when(modelMapper.map(individual1, IndividualDto.class)).thenReturn(individualDto1);
        when(modelMapper.map(individual2, IndividualDto.class)).thenReturn(individualDto2);

        List<IndividualDto> result = clientService.getAllIndividuals();

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals("Mohamed", result.get(0).getFirstName());
        assertEquals("Ahmed", result.get(1).getFirstName());

        verify(individualRepository).findByArchivedFalse();
        verify(modelMapper).map(individual1, IndividualDto.class);
        verify(modelMapper).map(individual2, IndividualDto.class);
    }

    @Test
    void getAllLegalEntities_shouldReturnListOfLegalEntities() {
        LegalEntity entity1 = LegalEntity.builder()
                .id(1L)
                .companyName("Atlas Tech SARL")
                .taxId("98765432")
                .archived(false)
                .build();

        LegalEntity entity2 = LegalEntity.builder()
                .id(2L)
                .companyName("Norsys Maroc")
                .taxId("12345678")
                .archived(false)
                .build();

        LegalEntityDto entityDto1 = LegalEntityDto.builder()
                .id(1L)
                .companyName("Atlas Tech SARL")
                .taxId("98765432")
                .archived(false)
                .build();

        LegalEntityDto entityDto2 = LegalEntityDto.builder()
                .id(2L)
                .companyName("Norsys Maroc")
                .taxId("12345678")
                .archived(false)
                .build();

        List<LegalEntity> entities = Arrays.asList(entity1, entity2);

        when(legalEntityRepository.findByArchivedFalse()).thenReturn(entities);
        when(modelMapper.map(entity1, LegalEntityDto.class)).thenReturn(entityDto1);
        when(modelMapper.map(entity2, LegalEntityDto.class)).thenReturn(entityDto2);

        List<LegalEntityDto> result = clientService.getAllLegalEntities();

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals("Atlas Tech SARL", result.get(0).getCompanyName());
        assertEquals("Norsys Maroc", result.get(1).getCompanyName());

        verify(legalEntityRepository).findByArchivedFalse();
        verify(modelMapper).map(entity1, LegalEntityDto.class);
        verify(modelMapper).map(entity2, LegalEntityDto.class);
    }

    @Test
    void getClientsByLegalStatus_shouldReturnIndividualClients_whenIndividualStatusRequested() {
        Individual individual1 = Individual.builder()
                .id(1L)
                .firstName("Mohamed")
                .lastName("Alami")
                .archived(false)
                .build();

        IndividualDto individualDto1 = IndividualDto.builder()
                .id(1L)
                .firstName("Mohamed")
                .lastName("Alami")
                .archived(false)
                .build();

        when(individualRepository.findByArchivedFalse()).thenReturn(Arrays.asList(individual1));
        when(modelMapper.map(individual1, IndividualDto.class)).thenReturn(individualDto1);

        Map<String, Object> result = clientService.getClientsByLegalStatus(LegalStatus.INDIVIDUAL);

        assertNotNull(result);
        assertTrue(result.get("clients") instanceof List);

        @SuppressWarnings("unchecked")
        List<IndividualDto> clients = (List<IndividualDto>) result.get("clients");
        assertEquals(1, clients.size());
        assertEquals("Mohamed", clients.get(0).getFirstName());

        verify(individualRepository).findByArchivedFalse();
        verify(modelMapper).map(individual1, IndividualDto.class);
    }

    @Test
    void getClientsByLegalStatus_shouldReturnLegalEntityClients_whenLegalEntityStatusRequested() {
        LegalEntity entity1 = LegalEntity.builder()
                .id(1L)
                .companyName("Atlas Tech SARL")
                .archived(false)
                .build();

        LegalEntityDto entityDto1 = LegalEntityDto.builder()
                .id(1L)
                .companyName("Atlas Tech SARL")
                .archived(false)
                .build();

        when(legalEntityRepository.findByArchivedFalse()).thenReturn(Arrays.asList(entity1));
        when(modelMapper.map(entity1, LegalEntityDto.class)).thenReturn(entityDto1);

        Map<String, Object> result = clientService.getClientsByLegalStatus(LegalStatus.LEGAL_ENTITY);

        assertNotNull(result);
        assertTrue(result.get("clients") instanceof List);

        @SuppressWarnings("unchecked")
        List<LegalEntityDto> clients = (List<LegalEntityDto>) result.get("clients");
        assertEquals(1, clients.size());
        assertEquals("Atlas Tech SARL", clients.get(0).getCompanyName());

        verify(legalEntityRepository).findByArchivedFalse();
        verify(modelMapper).map(entity1, LegalEntityDto.class);
    }

    @Test
    void getAllIndividuals_shouldReturnEmptyList_whenNoIndividualsFound() {
        when(individualRepository.findByArchivedFalse()).thenReturn(Arrays.asList());

        List<IndividualDto> result = clientService.getAllIndividuals();

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(individualRepository).findByArchivedFalse();
    }

    @Test
    void getAllLegalEntities_shouldReturnEmptyList_whenNoLegalEntitiesFound() {
        when(legalEntityRepository.findByArchivedFalse()).thenReturn(Arrays.asList());

        List<LegalEntityDto> result = clientService.getAllLegalEntities();

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(legalEntityRepository).findByArchivedFalse();
    }

    @Test
    void saveIndividual_shouldSetLegalStatusToIndividual() {
        IndividualDto inputDto = IndividualDto.builder()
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
                .archived(false)
                .build();

        IndividualDto expectedDto = IndividualDto.builder()
                .id(1L)
                .legalStatus(LegalStatus.INDIVIDUAL)
                .firstName("Test")
                .lastName("User")
                .email("test@email.com")
                .archived(false)
                .build();

        when(individualRepository.save(any(Individual.class))).thenReturn(savedIndividual);
        when(modelMapper.map(savedIndividual, IndividualDto.class)).thenReturn(expectedDto);

        IndividualDto result = clientService.saveIndividual(inputDto);

        assertNotNull(result);
        assertEquals(LegalStatus.INDIVIDUAL, result.getLegalStatus());
        verify(individualRepository).save(any(Individual.class));
    }

    @Test
    void saveLegalEntity_shouldSetLegalStatusToLegalEntity() {
        LegalEntityDto inputDto = LegalEntityDto.builder()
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
                .archived(false)
                .build();

        LegalEntityDto expectedDto = LegalEntityDto.builder()
                .id(5L)
                .legalStatus(LegalStatus.LEGAL_ENTITY)
                .companyName("Test Company")
                .taxId("11111111")
                .businessEmail("test@company.ma")
                .archived(false)
                .build();

        when(legalEntityRepository.save(any(LegalEntity.class))).thenReturn(savedEntity);
        when(modelMapper.map(savedEntity, LegalEntityDto.class)).thenReturn(expectedDto);

        LegalEntityDto result = clientService.saveLegalEntity(inputDto);

        assertNotNull(result);
        assertEquals(LegalStatus.LEGAL_ENTITY, result.getLegalStatus());
        verify(legalEntityRepository).save(any(LegalEntity.class));
    }

    @Test
    void saveIndividual_shouldThrowException_whenDuplicateCin() {
        when(individualRepository.save(any(Individual.class)))
                .thenThrow(new DataIntegrityViolationException("Duplicate CIN"));

        assertThrows(DataIntegrityViolationException.class, () -> {
            clientService.saveIndividual(individualDto);
        });

        verify(individualRepository).save(any(Individual.class));
        verify(modelMapper, never()).map(any(), eq(IndividualDto.class));
    }

    @Test
    void saveLegalEntity_shouldThrowException_whenDuplicateTaxId() {
        when(legalEntityRepository.save(any(LegalEntity.class)))
                .thenThrow(new DataIntegrityViolationException("Duplicate Tax ID"));

        assertThrows(DataIntegrityViolationException.class, () -> {
            clientService.saveLegalEntity(legalEntityDto);
        });

        verify(legalEntityRepository).save(any(LegalEntity.class));
        verify(modelMapper, never()).map(any(), eq(LegalEntityDto.class));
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
    void isTaxIdAvailable_shouldReturnTrue_whenTaxIdDoesNotExist() {
        when(legalEntityRepository.existsByTaxId("12345678")).thenReturn(false);

        boolean result = clientService.isTaxIdAvailable("12345678");

        assertTrue(result);
        verify(legalEntityRepository).existsByTaxId("12345678");
    }

    @Test
    void isTradeRegisterAvailable_shouldReturnFalse_whenTradeRegisterExists() {
        when(legalEntityRepository.existsByTradeRegister("RC123456")).thenReturn(true);

        boolean result = clientService.isTradeRegisterAvailable("RC123456");

        assertFalse(result);
        verify(legalEntityRepository).existsByTradeRegister("RC123456");
    }

    @Test
    void getIndividualById_shouldReturnIndividualDto_whenIdExists() {
        when(individualRepository.findById(1L)).thenReturn(Optional.of(individual));
        when(modelMapper.map(individual, IndividualDto.class)).thenReturn(individualDto);

        IndividualDto result = clientService.getIndividualById(1L);

        assertNotNull(result);
        assertEquals(individualDto.getId(), result.getId());
        assertEquals(individualDto.getFirstName(), result.getFirstName());
        verify(individualRepository).findById(1L);
        verify(modelMapper).map(individual, IndividualDto.class);
    }

    @Test
    void getIndividualById_shouldThrowException_whenIdDoesNotExist() {
        when(individualRepository.findById(99L)).thenReturn(Optional.empty());

        ClientNotFoundException exception = assertThrows(ClientNotFoundException.class, () -> {
            clientService.getIndividualById(99L);
        });

        assertTrue(exception.getMessage().contains("Individual client not found with ID: 99"));
        verify(individualRepository).findById(99L);
    }

    @Test
    void getLegalEntityById_shouldReturnLegalEntityDto_whenIdExists() {
        when(legalEntityRepository.findById(2L)).thenReturn(Optional.of(legalEntity));
        when(modelMapper.map(legalEntity, LegalEntityDto.class)).thenReturn(legalEntityDto);

        LegalEntityDto result = clientService.getLegalEntityById(2L);

        assertNotNull(result);
        assertEquals(legalEntityDto.getId(), result.getId());
        assertEquals(legalEntityDto.getCompanyName(), result.getCompanyName());
        verify(legalEntityRepository).findById(2L);
        verify(modelMapper).map(legalEntity, LegalEntityDto.class);
    }

    @Test
    void getLegalEntityById_shouldThrowException_whenIdDoesNotExist() {
        when(legalEntityRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ClientNotFoundException.class, () -> clientService.getLegalEntityById(999L));
        verify(legalEntityRepository).findById(999L);
    }


    @Test
    void archiveClient_shouldReturnSuccessResponse_whenClientExists() {
        when(clientRepository.findById(1L)).thenReturn(Optional.of(client));
        when(clientRepository.save(any(Client.class))).thenReturn(client);

        Map<String, Object> result = clientService.archiveClient(1L);

        assertNotNull(result);
        assertTrue((Boolean) result.get("success"));
        assertEquals("Client archived successfully", result.get("message"));
        assertEquals(1L, result.get("clientId"));
        assertNotNull(result.get("archivedAt"));

        verify(clientRepository).findById(1L);
        verify(clientRepository).save(any(Client.class));
    }

    @Test
    void archiveClient_shouldThrowClientNotFoundException_whenClientDoesNotExist() {
        when(clientRepository.findById(999L)).thenReturn(Optional.empty());

        ClientNotFoundException exception = assertThrows(ClientNotFoundException.class, () -> {
            clientService.archiveClient(999L);
        });

        assertTrue(exception.getMessage().contains("Client not found with ID: 999"));
        verify(clientRepository).findById(999L);
        verify(clientRepository, never()).save(any(Client.class));
    }

    @Test
    void archiveClient_shouldThrowClientAlreadyArchivedException_whenClientAlreadyArchived() {
        Client archivedClient = Individual.builder()
                .id(1L)
                .archived(true)
                .archivedAt(LocalDateTime.now())
                .build();

        when(clientRepository.findById(1L)).thenReturn(Optional.of(archivedClient));

        ClientAlreadyArchivedException exception = assertThrows(ClientAlreadyArchivedException.class, () -> {
            clientService.archiveClient(1L);
        });

        assertTrue(exception.getMessage().contains("Client with ID 1 is already archived"));
        verify(clientRepository).findById(1L);
        verify(clientRepository, never()).save(any(Client.class));
    }

    @Test
    void unarchiveClient_shouldReturnSuccessResponse_whenArchivedClientExists() {
        Client archivedClient = Individual.builder()
                .id(1L)
                .archived(true)
                .archivedAt(LocalDateTime.now())
                .build();

        when(clientRepository.findById(1L)).thenReturn(Optional.of(archivedClient));
        when(clientRepository.save(any(Client.class))).thenReturn(archivedClient);

        Map<String, Object> result = clientService.unarchiveClient(1L);

        assertNotNull(result);
        assertTrue((Boolean) result.get("success"));
        assertEquals("Client unarchived successfully", result.get("message"));
        assertEquals(1L, result.get("clientId"));

        verify(clientRepository).findById(1L);
        verify(clientRepository).save(any(Client.class));
    }

    @Test
    void unarchiveClient_shouldThrowClientNotFoundException_whenClientDoesNotExist() {
        when(clientRepository.findById(999L)).thenReturn(Optional.empty());

        ClientNotFoundException exception = assertThrows(ClientNotFoundException.class, () -> {
            clientService.unarchiveClient(999L);
        });

        assertTrue(exception.getMessage().contains("Client not found with ID: 999"));
        verify(clientRepository).findById(999L);
        verify(clientRepository, never()).save(any(Client.class));
    }

    @Test
    void unarchiveClient_shouldThrowRuntimeException_whenClientNotArchived() {
        Client activeClient = Individual.builder()
                .id(1L)
                .archived(false)
                .build();

        when(clientRepository.findById(1L)).thenReturn(Optional.of(activeClient));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            clientService.unarchiveClient(1L);
        });

        assertEquals("Client is not archived", exception.getMessage());
        verify(clientRepository).findById(1L);
        verify(clientRepository, never()).save(any(Client.class));
    }

    @Test
    void getArchivedIndividuals_shouldReturnListOfArchivedIndividuals() {
        Individual archivedIndividual1 = Individual.builder()
                .id(1L)
                .firstName("Mohamed")
                .lastName("Alami")
                .archived(true)
                .archivedAt(LocalDateTime.now())
                .build();

        Individual archivedIndividual2 = Individual.builder()
                .id(2L)
                .firstName("Ahmed")
                .lastName("Benali")
                .archived(true)
                .archivedAt(LocalDateTime.now())
                .build();

        IndividualDto archivedDto1 = IndividualDto.builder()
                .id(1L)
                .firstName("Mohamed")
                .lastName("Alami")
                .archived(true)
                .build();

        IndividualDto archivedDto2 = IndividualDto.builder()
                .id(2L)
                .firstName("Ahmed")
                .lastName("Benali")
                .archived(true)
                .build();

        List<Individual> archivedIndividuals = Arrays.asList(archivedIndividual1, archivedIndividual2);

        when(individualRepository.findByArchivedTrue()).thenReturn(archivedIndividuals);
        when(modelMapper.map(archivedIndividual1, IndividualDto.class)).thenReturn(archivedDto1);
        when(modelMapper.map(archivedIndividual2, IndividualDto.class)).thenReturn(archivedDto2);

        List<IndividualDto> result = clientService.getArchivedIndividuals();

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals("Mohamed", result.get(0).getFirstName());
        assertEquals("Ahmed", result.get(1).getFirstName());

        verify(individualRepository).findByArchivedTrue();
        verify(modelMapper).map(archivedIndividual1, IndividualDto.class);
        verify(modelMapper).map(archivedIndividual2, IndividualDto.class);
    }

    @Test
    void getArchivedLegalEntities_shouldReturnListOfArchivedLegalEntities() {
        LegalEntity archivedEntity = LegalEntity.builder()
                .id(1L)
                .companyName("Atlas Tech SARL")
                .archived(true)
                .archivedAt(LocalDateTime.now())
                .build();

        LegalEntityDto archivedDto = LegalEntityDto.builder()
                .id(1L)
                .companyName("Atlas Tech SARL")
                .archived(true)
                .build();

        when(legalEntityRepository.findByArchivedTrue()).thenReturn(Arrays.asList(archivedEntity));
        when(modelMapper.map(archivedEntity, LegalEntityDto.class)).thenReturn(archivedDto);

        List<LegalEntityDto> result = clientService.getArchivedLegalEntities();

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Atlas Tech SARL", result.get(0).getCompanyName());

        verify(legalEntityRepository).findByArchivedTrue();
        verify(modelMapper).map(archivedEntity, LegalEntityDto.class);
    }

    @Test
    void getArchivedClients_shouldReturnMixedListOfArchivedClients() {
        Individual archivedIndividual = Individual.builder()
                .id(1L)
                .firstName("Mohamed")
                .lastName("Alami")
                .cin("AB123456")
                .archived(true)
                .archivedAt(LocalDateTime.now())
                .build();

        LegalEntity archivedEntity = LegalEntity.builder()
                .id(2L)
                .companyName("Atlas Tech SARL")
                .taxId("98765432")
                .archived(true)
                .archivedAt(LocalDateTime.now())
                .build();

        when(individualRepository.findByArchivedTrue()).thenReturn(Arrays.asList(archivedIndividual));
        when(legalEntityRepository.findByArchivedTrue()).thenReturn(Arrays.asList(archivedEntity));

        List<ClientListDto> result = clientService.getArchivedClients();

        assertNotNull(result);
        assertEquals(2, result.size());

        ClientListDto individualClient = result.stream()
                .filter(c -> "INDIVIDUAL".equals(c.getLegalStatus()))
                .findFirst()
                .orElse(null);
        assertNotNull(individualClient);
        assertEquals("Mohamed", individualClient.getFirstName());
        assertEquals("AB123456", individualClient.getCin());
        assertTrue(individualClient.getArchived());

        ClientListDto legalEntityClient = result.stream()
                .filter(c -> "LEGAL_ENTITY".equals(c.getLegalStatus()))
                .findFirst()
                .orElse(null);
        assertNotNull(legalEntityClient);
        assertEquals("Atlas Tech SARL", legalEntityClient.getCompanyName());
        assertEquals("98765432", legalEntityClient.getTaxId());
        assertTrue(legalEntityClient.getArchived());

        verify(individualRepository).findByArchivedTrue();
        verify(legalEntityRepository).findByArchivedTrue();
    }

    @Test
    void getArchivedIndividuals_shouldReturnEmptyList_whenNoArchivedIndividualsFound() {
        when(individualRepository.findByArchivedTrue()).thenReturn(Collections.emptyList());

        List<IndividualDto> result = clientService.getArchivedIndividuals();

        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(individualRepository).findByArchivedTrue();
    }

    @Test
    void getArchivedLegalEntities_shouldReturnEmptyList_whenNoArchivedLegalEntitiesFound() {
        when(legalEntityRepository.findByArchivedTrue()).thenReturn(Collections.emptyList());

        List<LegalEntityDto> result = clientService.getArchivedLegalEntities();

        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(legalEntityRepository).findByArchivedTrue();
    }

    @Test
    void getArchivedClients_shouldReturnEmptyList_whenNoArchivedClientsFound() {
        when(individualRepository.findByArchivedTrue()).thenReturn(Collections.emptyList());
        when(legalEntityRepository.findByArchivedTrue()).thenReturn(Collections.emptyList());

        List<ClientListDto> result = clientService.getArchivedClients();

        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(individualRepository).findByArchivedTrue();
        verify(legalEntityRepository).findByArchivedTrue();
    }

    @Test
    void getAllIndividuals_shouldReturnOnlyActiveIndividuals() {
        Individual activeIndividual = Individual.builder()
                .id(1L)
                .firstName("Mohamed")
                .lastName("Alami")
                .archived(false)
                .build();

        IndividualDto activeDto = IndividualDto.builder()
                .id(1L)
                .firstName("Mohamed")
                .lastName("Alami")
                .archived(false)
                .build();

        when(individualRepository.findByArchivedFalse()).thenReturn(Arrays.asList(activeIndividual));
        when(modelMapper.map(activeIndividual, IndividualDto.class)).thenReturn(activeDto);

        List<IndividualDto> result = clientService.getAllIndividuals();

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Mohamed", result.get(0).getFirstName());
        assertFalse(result.get(0).getArchived());

        verify(individualRepository).findByArchivedFalse();
        verify(modelMapper).map(activeIndividual, IndividualDto.class);
    }

    @Test
    void getAllLegalEntities_shouldReturnOnlyActiveLegalEntities() {
        LegalEntity activeEntity = LegalEntity.builder()
                .id(1L)
                .companyName("Atlas Tech SARL")
                .archived(false)
                .build();

        LegalEntityDto activeDto = LegalEntityDto.builder()
                .id(1L)
                .companyName("Atlas Tech SARL")
                .archived(false)
                .build();

        when(legalEntityRepository.findByArchivedFalse()).thenReturn(Arrays.asList(activeEntity));
        when(modelMapper.map(activeEntity, LegalEntityDto.class)).thenReturn(activeDto);

        List<LegalEntityDto> result = clientService.getAllLegalEntities();

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Atlas Tech SARL", result.get(0).getCompanyName());
        assertFalse(result.get(0).getArchived());

        verify(legalEntityRepository).findByArchivedFalse();
        verify(modelMapper).map(activeEntity, LegalEntityDto.class);
    }

    @Test
    void getAllClients_shouldReturnOnlyActiveClients() {
        Individual activeIndividual = Individual.builder()
                .id(1L)
                .firstName("Mohamed")
                .lastName("Alami")
                .cin("AB123456")
                .archived(false)
                .build();

        LegalEntity activeEntity = LegalEntity.builder()
                .id(2L)
                .companyName("Atlas Tech SARL")
                .taxId("98765432")
                .archived(false)
                .build();

        when(individualRepository.findByArchivedFalse()).thenReturn(Arrays.asList(activeIndividual));
        when(legalEntityRepository.findByArchivedFalse()).thenReturn(Arrays.asList(activeEntity));

        List<ClientListDto> result = clientService.getAllClients();

        assertNotNull(result);
        assertEquals(2, result.size());

        result.forEach(client -> assertFalse(client.getArchived()));

        verify(individualRepository).findByArchivedFalse();
        verify(legalEntityRepository).findByArchivedFalse();
    }


    @Test
    void updateIndividual_shouldReturnUpdatedIndividualDto_whenValidInput() {
        IndividualDto updateDto = IndividualDto.builder()
                .firstName("Jean-Pierre")
                .lastName("Dupont")
                .birthDate(LocalDate.of(1990, 1, 1))
                .phone("+212612345679")
                .email("jean-pierre.dupont@email.com")
                .clientType(ClientType.LOCAL_RESIDENT)
                .cin("AB123456")
                .address("456 Avenue Mohammed V, Rabat")
                .drivingLicense(true)
                .licenseExpiryDate(LocalDate.of(2026, 12, 31))
                .build();

        Individual updatedIndividual = Individual.builder()
                .id(1L)
                .legalStatus(LegalStatus.INDIVIDUAL)
                .firstName("Jean-Pierre")
                .lastName("Dupont")
                .birthDate(LocalDate.of(1990, 1, 1))
                .phone("+212612345679")
                .email("jean-pierre.dupont@email.com")
                .clientType(ClientType.LOCAL_RESIDENT)
                .cin("AB123456")
                .address("456 Avenue Mohammed V, Rabat")
                .drivingLicense(true)
                .licenseExpiryDate(LocalDate.of(2026, 12, 31))
                .archived(false)
                .build();

        when(individualRepository.findById(1L)).thenReturn(Optional.of(individual));
        when(individualRepository.existsByCinAndIdNot("AB123456", 1L)).thenReturn(false);
        when(individualRepository.save(any(Individual.class))).thenReturn(updatedIndividual);
        when(modelMapper.map(updatedIndividual, IndividualDto.class)).thenReturn(updateDto);

        IndividualDto result = clientService.updateIndividual(1L, updateDto);

        assertNotNull(result);
        assertEquals("Jean-Pierre", result.getFirstName());
        assertEquals("+212612345679", result.getPhone());
        assertEquals("jean-pierre.dupont@email.com", result.getEmail());
        assertEquals("456 Avenue Mohammed V, Rabat", result.getAddress());

        verify(individualRepository).findById(1L);
        verify(individualRepository).existsByCinAndIdNot("AB123456", 1L);
        verify(individualRepository).save(any(Individual.class));
        verify(modelMapper).map(updatedIndividual, IndividualDto.class);
    }

    @Test
    void updateLegalEntity_shouldReturnUpdatedLegalEntityDto_whenValidInput() {
        LegalEntityDto updateDto = LegalEntityDto.builder()
                .companyName("Entreprise SARL Modifiée")
                .taxId("12345678")
                .tradeRegister("RC12345")
                .headquartersAddress("999 Rue Atlas, Fès")
                .businessPhone("+212522345679")
                .businessEmail("nouveau@entreprise.ma")
                .legalRepresentativeName("Fatima Zahra")
                .representativePosition("Présidente")
                .contactPhone("+212612345679")
                .contactEmail("fatima.zahra@entreprise.ma")
                .build();

        LegalEntity updatedLegalEntity = LegalEntity.builder()
                .id(2L)
                .legalStatus(LegalStatus.LEGAL_ENTITY)
                .companyName("Entreprise SARL Modifiée")
                .taxId("12345678")
                .tradeRegister("RC12345")
                .headquartersAddress("999 Rue Atlas, Fès")
                .businessPhone("+212522345679")
                .businessEmail("nouveau@entreprise.ma")
                .legalRepresentativeName("Fatima Zahra")
                .representativePosition("Présidente")
                .contactPhone("+212612345679")
                .contactEmail("fatima.zahra@entreprise.ma")
                .archived(false)
                .build();

        when(legalEntityRepository.findById(2L)).thenReturn(Optional.of(legalEntity));
        when(legalEntityRepository.existsByTaxIdAndIdNot("12345678", 2L)).thenReturn(false);
        when(legalEntityRepository.existsByTradeRegisterAndIdNot("RC12345", 2L)).thenReturn(false);
        when(legalEntityRepository.save(any(LegalEntity.class))).thenReturn(updatedLegalEntity);
        when(modelMapper.map(updatedLegalEntity, LegalEntityDto.class)).thenReturn(updateDto);

        LegalEntityDto result = clientService.updateLegalEntity(2L, updateDto);

        assertNotNull(result);
        assertEquals("Entreprise SARL Modifiée", result.getCompanyName());
        assertEquals("999 Rue Atlas, Fès", result.getHeadquartersAddress());
        assertEquals("+212522345679", result.getBusinessPhone());
        assertEquals("nouveau@entreprise.ma", result.getBusinessEmail());
        assertEquals("Fatima Zahra", result.getLegalRepresentativeName());
        assertEquals("Présidente", result.getRepresentativePosition());

        verify(legalEntityRepository).findById(2L);
        verify(legalEntityRepository).existsByTaxIdAndIdNot("12345678", 2L);
        verify(legalEntityRepository).existsByTradeRegisterAndIdNot("RC12345", 2L);
        verify(legalEntityRepository).save(any(LegalEntity.class));
        verify(modelMapper).map(updatedLegalEntity, LegalEntityDto.class);
    }

    @Test
    void updateIndividual_shouldThrowException_whenIdDoesNotExist() {
        IndividualDto updateDto = IndividualDto.builder()
                .firstName("Jean-Pierre")
                .lastName("Dupont")
                .cin("AB123456")
                .build();

        when(individualRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ClientNotFoundException.class, () -> clientService.updateIndividual(999L, updateDto));
        verify(individualRepository).findById(999L);
        verify(individualRepository, never()).save(any(Individual.class));
    }

    @Test
    void updateLegalEntity_shouldThrowException_whenIdDoesNotExist() {
        LegalEntityDto updateDto = LegalEntityDto.builder()
                .companyName("Entreprise SARL Modifiée")
                .taxId("12345678")
                .build();

        when(legalEntityRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ClientNotFoundException.class, () -> clientService.updateLegalEntity(999L, updateDto));
        verify(legalEntityRepository).findById(999L);
        verify(legalEntityRepository, never()).save(any(LegalEntity.class));
    }


    @Test
    void isCinAvailableExcludingId_shouldReturnTrue_whenCinDoesNotExist() {
        when(individualRepository.existsByCinAndIdNot("AB123456", 1L)).thenReturn(false);

        boolean result = clientService.isCinAvailableExcludingId("AB123456", 1L);

        assertTrue(result);
        verify(individualRepository).existsByCinAndIdNot("AB123456", 1L);
    }

    @Test
    void isCinAvailableExcludingId_shouldReturnFalse_whenCinExists() {
        when(individualRepository.existsByCinAndIdNot("AB123456", 1L)).thenReturn(true);

        boolean result = clientService.isCinAvailableExcludingId("AB123456", 1L);

        assertFalse(result);
        verify(individualRepository).existsByCinAndIdNot("AB123456", 1L);
    }

    @Test
    void isPassportAvailableExcludingId_shouldReturnTrue_whenPassportDoesNotExist() {
        when(individualRepository.existsByPassportAndIdNot("CD789012", 1L)).thenReturn(false);

        boolean result = clientService.isPassportAvailableExcludingId("CD789012", 1L);

        assertTrue(result);
        verify(individualRepository).existsByPassportAndIdNot("CD789012", 1L);
    }

    @Test
    void isTaxIdAvailableExcludingId_shouldReturnTrue_whenTaxIdDoesNotExist() {
        when(legalEntityRepository.existsByTaxIdAndIdNot("12345678", 2L)).thenReturn(false);

        boolean result = clientService.isTaxIdAvailableExcludingId("12345678", 2L);

        assertTrue(result);
        verify(legalEntityRepository).existsByTaxIdAndIdNot("12345678", 2L);
    }

    @Test
    void isTradeRegisterAvailableExcludingId_shouldReturnTrue_whenTradeRegisterDoesNotExist() {
        when(legalEntityRepository.existsByTradeRegisterAndIdNot("RC12345", 2L)).thenReturn(false);

        boolean result = clientService.isTradeRegisterAvailableExcludingId("RC12345", 2L);

        assertTrue(result);
        verify(legalEntityRepository).existsByTradeRegisterAndIdNot("RC12345", 2L);
    }

    @Test
    void getTotalActiveClientsCount_shouldReturnCorrectCount() {
        when(clientRepository.countActiveClients()).thenReturn(10L);

        long result = clientService.getTotalActiveClientsCount();

        assertEquals(10L, result);
        verify(clientRepository).countActiveClients();
    }

    @Test
    void getActiveIndividualsCount_shouldReturnCorrectCount() {
        when(clientRepository.countActiveIndividuals()).thenReturn(7L);

        long result = clientService.getActiveIndividualsCount();

        assertEquals(7L, result);
        verify(clientRepository).countActiveIndividuals();
    }

    @Test
    void getActiveLegalEntitiesCount_shouldReturnCorrectCount() {
        when(clientRepository.countActiveLegalEntities()).thenReturn(3L);

        long result = clientService.getActiveLegalEntitiesCount();

        assertEquals(3L, result);
        verify(clientRepository).countActiveLegalEntities();
    }

    @Test
    void getClientsCountSummary_shouldReturnCompleteCountSummary() {
        when(clientRepository.countActiveClients()).thenReturn(15L);
        when(clientRepository.countActiveIndividuals()).thenReturn(9L);
        when(clientRepository.countActiveLegalEntities()).thenReturn(6L);

        Map<String, Long> result = clientService.getClientsCountSummary();

        assertNotNull(result);
        assertEquals(15L, result.get("totalClients"));
        assertEquals(9L, result.get("individuals"));
        assertEquals(6L, result.get("legalEntities"));
        verify(clientRepository).countActiveClients();
        verify(clientRepository).countActiveIndividuals();
        verify(clientRepository).countActiveLegalEntities();
    }

    @Test
    void getTotalActiveClientsCount_shouldReturnZero_whenNoActiveClients() {
        when(clientRepository.countActiveClients()).thenReturn(0L);

        long result = clientService.getTotalActiveClientsCount();

        assertEquals(0L, result);
        verify(clientRepository).countActiveClients();
    }
}