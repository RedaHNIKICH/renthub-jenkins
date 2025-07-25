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
                .build();

        IndividualDto expectedDto = IndividualDto.builder()
                .id(1L)
                .legalStatus(LegalStatus.INDIVIDUAL)
                .firstName("Test")
                .lastName("User")
                .email("test@email.com")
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
                .build();

        LegalEntityDto expectedDto = LegalEntityDto.builder()
                .id(5L)
                .legalStatus(LegalStatus.LEGAL_ENTITY)
                .companyName("Test Company")
                .taxId("11111111")
                .businessEmail("test@company.ma")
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

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            clientService.getIndividualById(99L);
        });

        assertTrue(exception.getMessage().contains("Client individuel non trouvé"));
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
        when(legalEntityRepository.findById(99L)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            clientService.getLegalEntityById(99L);
        });

        assertTrue(exception.getMessage().contains("Entité légale non trouvée"));
        verify(legalEntityRepository).findById(99L);
    }
}