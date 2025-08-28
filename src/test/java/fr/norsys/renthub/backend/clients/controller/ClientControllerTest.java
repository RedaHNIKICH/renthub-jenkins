package fr.norsys.renthub.backend.clients.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.norsys.renthub.backend.clients.dtos.IndividualDto;
import fr.norsys.renthub.backend.clients.dtos.LegalEntityDto;
import fr.norsys.renthub.backend.clients.enums.ClientType;
import fr.norsys.renthub.backend.clients.enums.LegalStatus;
import fr.norsys.renthub.backend.clients.exceptions.ClientDocumentConflictException;
import fr.norsys.renthub.backend.clients.service.ClientService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import fr.norsys.renthub.backend.clients.exceptions.ClientNotFoundException;
import fr.norsys.renthub.backend.clients.exceptions.ClientAlreadyArchivedException;
import fr.norsys.renthub.backend.clients.dtos.ClientListDto;
import java.util.Collections;

@ExtendWith(MockitoExtension.class)
class ClientControllerTest {

    @Mock
    private ClientService clientService;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    private IndividualDto individualDto;
    private LegalEntityDto legalEntityDto;
    private LocalDateTime testDateTime;

    @BeforeEach
    void setUp() {
        ClientController clientController = new ClientController(clientService);
        mockMvc = MockMvcBuilders.standaloneSetup(clientController).build();

        objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();

        testDateTime = LocalDateTime.now();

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
    }

    @Test
    void should_save_individual_successfully() throws Exception {
        when(clientService.saveIndividual(any(IndividualDto.class))).thenReturn(individualDto);

        mockMvc.perform(post("/v1/api/client/individual/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(individualDto)))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.legalStatus").value("INDIVIDUAL"))
                .andExpect(jsonPath("$.firstName").value("Mohamed"))
                .andExpect(jsonPath("$.lastName").value("Alami"))
                .andExpect(jsonPath("$.cin").value("AB123456"));

        verify(clientService).saveIndividual(any(IndividualDto.class));
    }

    @Test
    void should_save_legal_entity_successfully() throws Exception {
        when(clientService.saveLegalEntity(any(LegalEntityDto.class))).thenReturn(legalEntityDto);

        mockMvc.perform(post("/v1/api/client/legal-entity/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(legalEntityDto)))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(2L))
                .andExpect(jsonPath("$.legalStatus").value("LEGAL_ENTITY"))
                .andExpect(jsonPath("$.companyName").value("Atlas Tech SARL"))
                .andExpect(jsonPath("$.taxId").value("98765432"))
                .andExpect(jsonPath("$.tradeRegister").value("RC987654"));

        verify(clientService).saveLegalEntity(any(LegalEntityDto.class));
    }

    @Test
    void should_get_all_individuals_successfully() throws Exception {
        IndividualDto individual1 = IndividualDto.builder()
                .id(1L)
                .legalStatus(LegalStatus.INDIVIDUAL)
                .firstName("Mohamed")
                .lastName("Alami")
                .cin("AB123456")
                .email("mohamed.alami@gmail.com")
                .archived(false)
                .build();

        IndividualDto individual2 = IndividualDto.builder()
                .id(2L)
                .legalStatus(LegalStatus.INDIVIDUAL)
                .firstName("Ahmed")
                .lastName("Benali")
                .cin("CD789012")
                .email("ahmed.benali@gmail.com")
                .archived(false)
                .build();

        List<IndividualDto> individuals = Arrays.asList(individual1, individual2);
        when(clientService.getAllIndividuals()).thenReturn(individuals);

        mockMvc.perform(get("/v1/api/client/individuals"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.size()").value(2))
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[0].firstName").value("Mohamed"))
                .andExpect(jsonPath("$[0].lastName").value("Alami"))
                .andExpect(jsonPath("$[1].id").value(2L))
                .andExpect(jsonPath("$[1].firstName").value("Ahmed"))
                .andExpect(jsonPath("$[1].lastName").value("Benali"));

        verify(clientService).getAllIndividuals();
    }

    @Test
    void should_get_all_legal_entities_successfully() throws Exception {
        LegalEntityDto entity1 = LegalEntityDto.builder()
                .id(1L)
                .legalStatus(LegalStatus.LEGAL_ENTITY)
                .companyName("Atlas Tech SARL")
                .taxId("98765432")
                .tradeRegister("RC987654")
                .archived(false)
                .build();

        LegalEntityDto entity2 = LegalEntityDto.builder()
                .id(2L)
                .legalStatus(LegalStatus.LEGAL_ENTITY)
                .companyName("Norsys Maroc")
                .taxId("12345678")
                .tradeRegister("RC123456")
                .archived(false)
                .build();

        List<LegalEntityDto> legalEntities = Arrays.asList(entity1, entity2);
        when(clientService.getAllLegalEntities()).thenReturn(legalEntities);

        mockMvc.perform(get("/v1/api/client/legal-entities"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.size()").value(2))
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[0].companyName").value("Atlas Tech SARL"))
                .andExpect(jsonPath("$[1].id").value(2L))
                .andExpect(jsonPath("$[1].companyName").value("Norsys Maroc"));

        verify(clientService).getAllLegalEntities();
    }


    @Test
    void should_archive_client_successfully() throws Exception {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Client archived successfully");
        response.put("clientId", 1L);
        response.put("archivedAt", testDateTime);

        when(clientService.archiveClient(1L)).thenReturn(response);

        mockMvc.perform(put("/v1/api/client/archive/1"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Client archived successfully"))
                .andExpect(jsonPath("$.clientId").value(1L))
                .andExpect(jsonPath("$.archivedAt").exists());

        verify(clientService).archiveClient(1L);
    }

    @Test
    void should_unarchive_client_successfully() throws Exception {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Client unarchived successfully");
        response.put("clientId", 1L);

        when(clientService.unarchiveClient(1L)).thenReturn(response);

        mockMvc.perform(put("/v1/api/client/unarchive/1"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Client unarchived successfully"))
                .andExpect(jsonPath("$.clientId").value(1L));

        verify(clientService).unarchiveClient(1L);
    }

    @Test
    void should_return_client_not_found_when_archiving_non_existing_client() throws Exception {
        when(clientService.archiveClient(999L))
                .thenThrow(new ClientNotFoundException("Client not found with ID: 999"));

        mockMvc.perform(put("/v1/api/client/archive/999"))
                .andDo(print())
                .andExpect(status().isNotFound());

        verify(clientService).archiveClient(999L);
    }

    @Test
    void should_return_conflict_when_archiving_already_archived_client() throws Exception {
        when(clientService.archiveClient(1L))
                .thenThrow(new ClientAlreadyArchivedException(1L));

        mockMvc.perform(put("/v1/api/client/archive/1"))
                .andDo(print())
                .andExpect(status().isConflict());

        verify(clientService).archiveClient(1L);
    }

    @Test
    void should_return_error_when_unarchiving_non_existing_client() throws Exception {
        when(clientService.unarchiveClient(999L))
                .thenThrow(new ClientNotFoundException("Client not found with ID: 999"));

        mockMvc.perform(put("/v1/api/client/unarchive/999"))
                .andDo(print())
                .andExpect(status().isNotFound());

        verify(clientService).unarchiveClient(999L);
    }

    @Test
    void should_get_archived_individuals_successfully() throws Exception {
        IndividualDto archivedIndividual = IndividualDto.builder()
                .id(1L)
                .legalStatus(LegalStatus.INDIVIDUAL)
                .firstName("Mohamed")
                .lastName("Alami")
                .cin("AB123456")
                .archived(true)
                .archivedAt(testDateTime)
                .build();

        List<IndividualDto> archivedIndividuals = Arrays.asList(archivedIndividual);
        when(clientService.getArchivedIndividuals()).thenReturn(archivedIndividuals);

        mockMvc.perform(get("/v1/api/client/archived/individuals"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.size()").value(1))
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[0].firstName").value("Mohamed"))
                .andExpect(jsonPath("$[0].archived").value(true))
                .andExpect(jsonPath("$[0].archivedAt").exists());

        verify(clientService).getArchivedIndividuals();
    }

    @Test
    void should_get_archived_legal_entities_successfully() throws Exception {
        LegalEntityDto archivedEntity = LegalEntityDto.builder()
                .id(2L)
                .legalStatus(LegalStatus.LEGAL_ENTITY)
                .companyName("Atlas Tech SARL")
                .taxId("98765432")
                .archived(true)
                .archivedAt(testDateTime)
                .build();

        List<LegalEntityDto> archivedEntities = Arrays.asList(archivedEntity);
        when(clientService.getArchivedLegalEntities()).thenReturn(archivedEntities);

        mockMvc.perform(get("/v1/api/client/archived/legal-entities"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.size()").value(1))
                .andExpect(jsonPath("$[0].id").value(2L))
                .andExpect(jsonPath("$[0].companyName").value("Atlas Tech SARL"))
                .andExpect(jsonPath("$[0].archived").value(true))
                .andExpect(jsonPath("$[0].archivedAt").exists());

        verify(clientService).getArchivedLegalEntities();
    }

    @Test
    void should_get_all_archived_clients_successfully() throws Exception {
        ClientListDto archivedIndividual = ClientListDto.builder()
                .id(1L)
                .legalStatus("INDIVIDUAL")
                .firstName("Mohamed")
                .lastName("Alami")
                .cin("AB123456")
                .archived(true)
                .archivedAt(testDateTime)
                .build();

        ClientListDto archivedEntity = ClientListDto.builder()
                .id(2L)
                .legalStatus("LEGAL_ENTITY")
                .companyName("Atlas Tech SARL")
                .taxId("98765432")
                .archived(true)
                .archivedAt(testDateTime)
                .build();

        List<ClientListDto> archivedClients = Arrays.asList(archivedIndividual, archivedEntity);
        when(clientService.getArchivedClients()).thenReturn(archivedClients);

        mockMvc.perform(get("/v1/api/client/archived/all"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.size()").value(2))
                .andExpect(jsonPath("$[0].legalStatus").value("INDIVIDUAL"))
                .andExpect(jsonPath("$[0].archived").value(true))
                .andExpect(jsonPath("$[1].legalStatus").value("LEGAL_ENTITY"))
                .andExpect(jsonPath("$[1].archived").value(true));

        verify(clientService).getArchivedClients();
    }

    @Test
    void should_return_empty_list_when_no_archived_individuals_found() throws Exception {
        when(clientService.getArchivedIndividuals()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/v1/api/client/archived/individuals"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.size()").value(0));

        verify(clientService).getArchivedIndividuals();
    }

    @Test
    void should_return_empty_list_when_no_archived_legal_entities_found() throws Exception {
        when(clientService.getArchivedLegalEntities()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/v1/api/client/archived/legal-entities"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.size()").value(0));

        verify(clientService).getArchivedLegalEntities();
    }

    @Test
    void should_return_empty_list_when_no_archived_clients_found() throws Exception {
        when(clientService.getArchivedClients()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/v1/api/client/archived/all"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.size()").value(0));

        verify(clientService).getArchivedClients();
    }

    @Test
    void should_handle_archive_client_with_invalid_id_format() throws Exception {
        mockMvc.perform(put("/v1/api/client/archive/invalid"))
                .andDo(print())
                .andExpect(status().isBadRequest());
    }

    @Test
    void should_handle_unarchive_client_with_invalid_id_format() throws Exception {
        mockMvc.perform(put("/v1/api/client/unarchive/invalid"))
                .andDo(print())
                .andExpect(status().isBadRequest());
    }

    @Test
    void should_get_clients_by_individual_legal_status() throws Exception {
        List<IndividualDto> individuals = Arrays.asList(
                IndividualDto.builder()
                        .id(1L)
                        .firstName("Mohamed")
                        .lastName("Alami")
                        .cin("AB123456")
                        .archived(false)
                        .build()
        );

        Map<String, Object> response = new HashMap<>();
        response.put("clients", individuals);

        when(clientService.getClientsByLegalStatus(LegalStatus.INDIVIDUAL)).thenReturn(response);

        mockMvc.perform(get("/v1/api/client/by-legal-status/INDIVIDUAL"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.clients").isArray())
                .andExpect(jsonPath("$.clients.size()").value(1))
                .andExpect(jsonPath("$.clients[0].firstName").value("Mohamed"));

        verify(clientService).getClientsByLegalStatus(LegalStatus.INDIVIDUAL);
    }

    @Test
    void should_get_clients_by_legal_entity_status() throws Exception {
        List<LegalEntityDto> legalEntities = Arrays.asList(
                LegalEntityDto.builder()
                        .id(1L)
                        .companyName("Atlas Tech SARL")
                        .taxId("98765432")
                        .archived(false)
                        .build()
        );

        Map<String, Object> response = new HashMap<>();
        response.put("clients", legalEntities);

        when(clientService.getClientsByLegalStatus(LegalStatus.LEGAL_ENTITY)).thenReturn(response);

        mockMvc.perform(get("/v1/api/client/by-legal-status/LEGAL_ENTITY"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.clients").isArray())
                .andExpect(jsonPath("$.clients.size()").value(1))
                .andExpect(jsonPath("$.clients[0].companyName").value("Atlas Tech SARL"));

        verify(clientService).getClientsByLegalStatus(LegalStatus.LEGAL_ENTITY);
    }

    @Test
    void should_return_empty_list_when_no_individuals_found() throws Exception {
        when(clientService.getAllIndividuals()).thenReturn(Arrays.asList());

        mockMvc.perform(get("/v1/api/client/individuals"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.size()").value(0));

        verify(clientService).getAllIndividuals();
    }

    @Test
    void should_return_empty_list_when_no_legal_entities_found() throws Exception {
        when(clientService.getAllLegalEntities()).thenReturn(Arrays.asList());

        mockMvc.perform(get("/v1/api/client/legal-entities"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.size()").value(0));

        verify(clientService).getAllLegalEntities();
    }

    @Test
    void should_save_individual_with_minimal_data() throws Exception {
        IndividualDto minimalIndividualDto = IndividualDto.builder()
                .id(3L)
                .legalStatus(LegalStatus.INDIVIDUAL)
                .firstName("Ahmed")
                .lastName("Benali")
                .email("ahmed.benali@email.com")
                .archived(false)
                .build();

        when(clientService.saveIndividual(any(IndividualDto.class))).thenReturn(minimalIndividualDto);

        mockMvc.perform(post("/v1/api/client/individual/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(minimalIndividualDto)))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(3L))
                .andExpect(jsonPath("$.firstName").value("Ahmed"))
                .andExpect(jsonPath("$.lastName").value("Benali"));

        verify(clientService).saveIndividual(any(IndividualDto.class));
    }

    @Test
    void should_check_cin_availability_when_available() throws Exception {
        when(clientService.isCinAvailable("AB123456")).thenReturn(true);

        mockMvc.perform(get("/v1/api/client/individual/check-cin/AB123456"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.cin").value("AB123456"))
                .andExpect(jsonPath("$.message").value("CIN is available"));

        verify(clientService).isCinAvailable("AB123456");
    }

    @Test
    void should_check_cin_availability_when_not_available() throws Exception {
        when(clientService.isCinAvailable("AB123456")).thenReturn(false);

        mockMvc.perform(get("/v1/api/client/individual/check-cin/AB123456"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false))
                .andExpect(jsonPath("$.cin").value("AB123456"))
                .andExpect(jsonPath("$.message").value("CIN already exists"));

        verify(clientService).isCinAvailable("AB123456");
    }

    @Test
    void should_check_passport_availability_when_available() throws Exception {
        when(clientService.isPassportAvailable("FR1234567")).thenReturn(true);

        mockMvc.perform(get("/v1/api/client/individual/check-passport/FR1234567"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.passport").value("FR1234567"))
                .andExpect(jsonPath("$.message").value("Passport is available"));

        verify(clientService).isPassportAvailable("FR1234567");
    }

    @Test
    void should_check_tax_id_availability_when_available() throws Exception {
        when(clientService.isTaxIdAvailable("12345678")).thenReturn(true);

        mockMvc.perform(get("/v1/api/client/legal-entity/check-tax-id/12345678"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.taxId").value("12345678"))
                .andExpect(jsonPath("$.message").value("Tax ID is available"));

        verify(clientService).isTaxIdAvailable("12345678");
    }

    @Test
    void should_check_trade_register_availability_when_not_available() throws Exception {
        when(clientService.isTradeRegisterAvailable("RC123456")).thenReturn(false);

        mockMvc.perform(get("/v1/api/client/legal-entity/check-trade-register/RC123456"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false))
                .andExpect(jsonPath("$.tradeRegister").value("RC123456"))
                .andExpect(jsonPath("$.message").value("Trade Register already exists"));

        verify(clientService).isTradeRegisterAvailable("RC123456");
    }

    @Test
    void should_handle_save_individual_with_empty_body() throws Exception {
        mockMvc.perform(post("/v1/api/client/individual/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(""))
                .andDo(print())
                .andExpect(status().isBadRequest());

        verify(clientService, never()).saveIndividual(any(IndividualDto.class));
    }

    @Test
    void should_handle_save_legal_entity_with_empty_body() throws Exception {
        mockMvc.perform(post("/v1/api/client/legal-entity/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(""))
                .andDo(print())
                .andExpect(status().isBadRequest());

        verify(clientService, never()).saveLegalEntity(any(LegalEntityDto.class));
    }

    @Test
    void should_handle_individual_document_conflict() throws Exception {
        when(clientService.saveIndividual(any(IndividualDto.class)))
                .thenThrow(new ClientDocumentConflictException("CIN AB123456 already exists"));

        mockMvc.perform(post("/v1/api/client/individual/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(individualDto)))
                .andDo(print())
                .andExpect(status().isConflict());

        verify(clientService).saveIndividual(any(IndividualDto.class));
    }

    @Test
    void should_handle_legal_entity_document_conflict() throws Exception {
        when(clientService.saveLegalEntity(any(LegalEntityDto.class)))
                .thenThrow(new ClientDocumentConflictException("Tax ID 98765432 already exists"));

        mockMvc.perform(post("/v1/api/client/legal-entity/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(legalEntityDto)))
                .andDo(print())
                .andExpect(status().isConflict());

        verify(clientService).saveLegalEntity(any(LegalEntityDto.class));
    }

    @Test
    void should_save_foreign_individual_with_passport() throws Exception {
        IndividualDto foreignIndividualDto = IndividualDto.builder()
                .id(5L)
                .legalStatus(LegalStatus.INDIVIDUAL)
                .firstName("Jean")
                .lastName("Dupont")
                .birthDate(LocalDate.of(1985, 12, 10))
                .phone("+212522445566")
                .email("jean.dupont@email.com")
                .clientType(ClientType.FOREIGN)
                .passport("FR1234567")
                .address("123 Avenue des FAR, Casablanca 20000, Maroc")
                .drivingLicense(false)
                .archived(false)
                .build();

        when(clientService.saveIndividual(any(IndividualDto.class))).thenReturn(foreignIndividualDto);

        mockMvc.perform(post("/v1/api/client/individual/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(foreignIndividualDto)))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.clientType").value("FOREIGN"))
                .andExpect(jsonPath("$.passport").value("FR1234567"))
                .andExpect(jsonPath("$.drivingLicense").value(false));

        verify(clientService).saveIndividual(any(IndividualDto.class));
    }

    @Test
    void should_get_total_clients_count_successfully() throws Exception {
        when(clientService.getTotalActiveClientsCount()).thenReturn(25L);

        mockMvc.perform(get("/v1/api/client/count/total"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.total").value(25L))
                .andExpect(jsonPath("$.message").value("Total active clients count retrieved successfully"));

        verify(clientService).getTotalActiveClientsCount();
    }

    @Test
    void should_get_individuals_count_successfully() throws Exception {
        when(clientService.getActiveIndividualsCount()).thenReturn(15L);

        mockMvc.perform(get("/v1/api/client/count/individuals"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.count").value(15L))
                .andExpect(jsonPath("$.type").value("INDIVIDUAL"))
                .andExpect(jsonPath("$.message").value("Active individuals count retrieved successfully"));

        verify(clientService).getActiveIndividualsCount();
    }

    @Test
    void should_get_legal_entities_count_successfully() throws Exception {
        when(clientService.getActiveLegalEntitiesCount()).thenReturn(10L);

        mockMvc.perform(get("/v1/api/client/count/legal-entities"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.count").value(10L))
                .andExpect(jsonPath("$.type").value("LEGAL_ENTITY"))
                .andExpect(jsonPath("$.message").value("Active legal entities count retrieved successfully"));

        verify(clientService).getActiveLegalEntitiesCount();
    }

    @Test
    void should_get_clients_count_summary_successfully() throws Exception {
        Map<String, Long> summary = new HashMap<>();
        summary.put("totalClients", 50L);
        summary.put("individuals", 30L);
        summary.put("legalEntities", 20L);

        when(clientService.getClientsCountSummary()).thenReturn(summary);

        mockMvc.perform(get("/v1/api/client/count/summary"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.totalClients").value(50L))
                .andExpect(jsonPath("$.individuals").value(30L))
                .andExpect(jsonPath("$.legalEntities").value(20L));

        verify(clientService).getClientsCountSummary();
    }

    @Test
    void should_return_zero_count_when_no_active_clients() throws Exception {
        when(clientService.getTotalActiveClientsCount()).thenReturn(0L);

        mockMvc.perform(get("/v1/api/client/count/total"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.total").value(0L));

        verify(clientService).getTotalActiveClientsCount();
    }
}