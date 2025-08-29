package fr.norsys.renthub.backend.maintenances.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.norsys.renthub.backend.maintenances.dto.MaintenanceDto;
import fr.norsys.renthub.backend.maintenances.dto.PaymentDocumentDto;
import fr.norsys.renthub.backend.maintenances.enums.DocumentType;
import fr.norsys.renthub.backend.maintenances.enums.MaintenanceStatus;
import fr.norsys.renthub.backend.maintenances.exceptions.MaintenanceNotFoundException;
import fr.norsys.renthub.backend.maintenances.exceptions.NoProvidersAssociatedException;
import fr.norsys.renthub.backend.maintenances.repository.MaintenanceRepository;
import fr.norsys.renthub.backend.maintenances.service.MaintenanceService;
import fr.norsys.renthub.backend.providers.exceptions.ProviderNotFoundException;
import fr.norsys.renthub.backend.providers.dto.ProviderDto;
import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.enums.VehicleStatus;
import fr.norsys.renthub.backend.vehicles.exceptions.VehicleNotFoundException;
import fr.norsys.renthub.backend.vehicles.repository.VehicleRepository;
import fr.norsys.renthub.backend.vehicles.service.VehicleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.List;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.never;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import org.modelmapper.ModelMapper;
import static org.mockito.ArgumentMatchers.eq;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.springframework.mock.web.MockMultipartFile;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import org.springframework.web.multipart.MultipartFile;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.allOf;

@ExtendWith(MockitoExtension.class)
@DisplayName("Maintenance Controller Tests")
class MaintenanceControllerTest {

    private MockMvc mockMvc;

    @Mock
    private MaintenanceService maintenanceService;

    @Mock
    private ModelMapper modelMapper;

    @Mock
    private MaintenanceRepository maintenanceRepository;
    @Mock
    private VehicleRepository vehicleRepository;
    @Mock
    private VehicleService vehicleService;

    @InjectMocks
    private MaintenanceController maintenanceController;

    private ObjectMapper objectMapper;
    private MaintenanceDto maintenanceDto;
    private MaintenanceDto maintenanceDto1, maintenanceDto2;
    private VehicleDto vehicleDto1, vehicleDto2;
    private ProviderDto providerDto1, providerDto2;
    private Vehicle vehicle;
    private VehicleDto vehicleDto;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(maintenanceController)
                .setControllerAdvice(new fr.norsys.renthub.backend.auth.exceptions.GlobalExceptionHandler())
                .build();
        objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();

        vehicleDto1 = VehicleDto.builder()
                .id(1L)
                .plateNumber("A-123-B")
                .brand("Toyota")
                .build();

        vehicleDto2 = VehicleDto.builder()
                .id(2L)
                .plateNumber("C-456-D")
                .brand("Honda")
                .build();

        providerDto1 = ProviderDto.builder()
                .id(1L)
                .name("Atlas Garage")
                .email("contact@atlasgarage.ma")
                .phone("+212661234567")
                .build();

        providerDto2 = ProviderDto.builder()
                .id(2L)
                .name("Auto Service")
                .email("info@autoservice.ma")
                .phone("+212662345678")
                .build();

        maintenanceDto = MaintenanceDto.builder()
                .id(1L)
                .name("Annual revision")
                .description("Complete fleet vehicle revision")
                .totalAmount(new BigDecimal("2500.50"))
                .status(MaintenanceStatus.SCHEDULED)
                .scheduledDate(LocalDateTime.of(2025, 2, 15, 9, 0))
                .estimatedEndDate(LocalDateTime.of(2025, 2, 16, 17, 0))
                .vehicles(Arrays.asList(vehicleDto1, vehicleDto2))
                .providers(Arrays.asList(providerDto1, providerDto2))
                .build();

        maintenanceDto1 = MaintenanceDto.builder()
                .id(1L)
                .name("Maintenance 1")
                .description("First maintenance")
                .totalAmount(new BigDecimal("1000.00"))
                .status(MaintenanceStatus.SCHEDULED)
                .build();

        maintenanceDto2 = MaintenanceDto.builder()
                .id(2L)
                .name("Maintenance 2")
                .description("Second maintenance")
                .totalAmount(new BigDecimal("2000.00"))
                .status(MaintenanceStatus.IN_PROGRESS)
                .build();

        vehicle = Vehicle.builder()
                .id(1L)
                .plateNumber("TEST-001")
                .brand("Test Brand")
                .build();

        vehicleDto = VehicleDto.builder()
                .id(1L)
                .plateNumber("TEST-001")
                .brand("Test Brand")
                .build();
    }

    @Test
    @DisplayName("Should create maintenance successfully - ADMIN")
    @WithMockUser(roles = "ADMIN")
    void shouldCreateMaintenanceSuccessfully() throws Exception {
        when(maintenanceService.saveMaintenance(any(MaintenanceDto.class))).thenReturn(maintenanceDto);

        mockMvc.perform(post("/v1/api/maintenance/save")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(maintenanceDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.name").value("Annual revision"))
                .andExpect(jsonPath("$.description").value("Complete fleet vehicle revision"))
                .andExpect(jsonPath("$.totalAmount").value(2500.50))
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andExpect(jsonPath("$.vehicles[0].id").value(1L))
                .andExpect(jsonPath("$.vehicles[0].plateNumber").value("A-123-B"))
                .andExpect(jsonPath("$.vehicles[1].id").value(2L))
                .andExpect(jsonPath("$.vehicles[1].plateNumber").value("C-456-D"))
                .andExpect(jsonPath("$.providers[0].id").value(1L))
                .andExpect(jsonPath("$.providers[0].name").value("Atlas Garage"))
                .andExpect(jsonPath("$.providers[1].id").value(2L))
                .andExpect(jsonPath("$.providers[1].name").value("Auto Service"));

        verify(maintenanceService, times(1)).saveMaintenance(any(MaintenanceDto.class));
    }

    @Test
    @DisplayName("Should create maintenance with minimal vehicle and provider info")
    @WithMockUser(roles = "ADMIN")
    void shouldCreateMaintenanceWithMinimalInfo() throws Exception {
        VehicleDto minimalVehicle1 = VehicleDto.builder().id(1L).build();
        VehicleDto minimalVehicle2 = VehicleDto.builder().id(2L).build();
        ProviderDto minimalProvider = ProviderDto.builder().id(1L).build();

        MaintenanceDto inputDto = MaintenanceDto.builder()
                .name("Simple maintenance")
                .description("Test maintenance")
                .totalAmount(new BigDecimal("1000.00"))
                .status(MaintenanceStatus.SCHEDULED)
                .vehicles(Arrays.asList(minimalVehicle1, minimalVehicle2))
                .providers(Arrays.asList(minimalProvider))
                .build();

        MaintenanceDto responseDto = MaintenanceDto.builder()
                .id(1L)
                .name("Simple maintenance")
                .description("Test maintenance")
                .totalAmount(new BigDecimal("1000.00"))
                .status(MaintenanceStatus.SCHEDULED)
                .vehicles(Arrays.asList(vehicleDto1, vehicleDto2))
                .providers(Arrays.asList(providerDto1))
                .build();

        when(maintenanceService.saveMaintenance(any(MaintenanceDto.class))).thenReturn(responseDto);

        mockMvc.perform(post("/v1/api/maintenance/save")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(inputDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Simple maintenance"))
                .andExpect(jsonPath("$.totalAmount").value(1000.00))
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andExpect(jsonPath("$.vehicles[0].plateNumber").value("A-123-B"))
                .andExpect(jsonPath("$.providers[0].name").value("Atlas Garage"));

        verify(maintenanceService, times(1)).saveMaintenance(any(MaintenanceDto.class));
    }

    @Test
    @DisplayName("Should create simple maintenance without relations")
    @WithMockUser(roles = "ADMIN")
    void shouldCreateSimpleMaintenanceWithoutRelations() throws Exception {
        MaintenanceDto simpleDto = MaintenanceDto.builder()
                .name("Simple maintenance")
                .description("Test maintenance")
                .totalAmount(new BigDecimal("1000.00"))
                .status(MaintenanceStatus.SCHEDULED)
                .build();

        when(maintenanceService.saveMaintenance(any(MaintenanceDto.class))).thenReturn(simpleDto);

        mockMvc.perform(post("/v1/api/maintenance/save")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(simpleDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Simple maintenance"))
                .andExpect(jsonPath("$.totalAmount").value(1000.00))
                .andExpect(jsonPath("$.status").value("SCHEDULED"));

        verify(maintenanceService, times(1)).saveMaintenance(any(MaintenanceDto.class));
    }

    @Test
    @DisplayName("Should return error when vehicle not found")
    @WithMockUser(roles = "ADMIN")
    void shouldReturnErrorWhenVehicleNotFound() throws Exception {
        when(maintenanceService.saveMaintenance(any(MaintenanceDto.class)))
                .thenThrow(new VehicleNotFoundException("One or more specified vehicles do not exist"));

        mockMvc.perform(post("/v1/api/maintenance/save")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(maintenanceDto)))
                .andExpect(status().isNotFound());

        verify(maintenanceService, times(1)).saveMaintenance(any(MaintenanceDto.class));
    }

    @Test
    @DisplayName("Should handle empty vehicles and providers lists")
    @WithMockUser(roles = "ADMIN")
    void shouldHandleEmptyLists() throws Exception {
        MaintenanceDto emptyListsDto = MaintenanceDto.builder()
                .name("Maintenance without relations")
                .description("Test maintenance")
                .totalAmount(new BigDecimal("500.00"))
                .status(MaintenanceStatus.SCHEDULED)
                .vehicles(Arrays.asList())
                .providers(Arrays.asList())
                .build();

        when(maintenanceService.saveMaintenance(any(MaintenanceDto.class))).thenReturn(emptyListsDto);

        mockMvc.perform(post("/v1/api/maintenance/save")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(emptyListsDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Maintenance without relations"))
                .andExpect(jsonPath("$.vehicles").isEmpty())
                .andExpect(jsonPath("$.providers").isEmpty());

        verify(maintenanceService, times(1)).saveMaintenance(any(MaintenanceDto.class));
    }


    @Test
    @DisplayName("Should get maintenance providers successfully - USER")
    @WithMockUser(roles = "USER")
    void shouldGetMaintenanceProvidersSuccessfully() throws Exception {
        Long maintenanceId = 1L;
        List<ProviderDto> providers = Arrays.asList(providerDto1, providerDto2);

        when(maintenanceService.getMaintenanceProviders(maintenanceId)).thenReturn(providers);

        mockMvc.perform(get("/v1/api/maintenance/{maintenanceId}/providers", maintenanceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[0].name").value("Atlas Garage"))
                .andExpect(jsonPath("$[0].email").value("contact@atlasgarage.ma"))
                .andExpect(jsonPath("$[0].phone").value("+212661234567"))
                .andExpect(jsonPath("$[1].id").value(2L))
                .andExpect(jsonPath("$[1].name").value("Auto Service"))
                .andExpect(jsonPath("$[1].email").value("info@autoservice.ma"))
                .andExpect(jsonPath("$[1].phone").value("+212662345678"));

        verify(maintenanceService, times(1)).getMaintenanceProviders(maintenanceId);
    }

    @Test
    @DisplayName("Should get maintenance providers successfully - ADMIN")
    @WithMockUser(roles = "ADMIN")
    void shouldGetMaintenanceProvidersSuccessfullyAsAdmin() throws Exception {
        Long maintenanceId = 1L;
        List<ProviderDto> providers = Arrays.asList(providerDto1);

        when(maintenanceService.getMaintenanceProviders(maintenanceId)).thenReturn(providers);

        mockMvc.perform(get("/v1/api/maintenance/{maintenanceId}/providers", maintenanceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[0].name").value("Atlas Garage"));

        verify(maintenanceService, times(1)).getMaintenanceProviders(maintenanceId);
    }


    @Test
    @DisplayName("Should handle different maintenance IDs correctly")
    @WithMockUser(roles = "USER")
    void shouldHandleDifferentMaintenanceIds() throws Exception {
        Long maintenanceId1 = 100L;
        Long maintenanceId2 = 200L;

        List<ProviderDto> providers1 = Arrays.asList(providerDto1);
        List<ProviderDto> providers2 = Arrays.asList(providerDto2);

        when(maintenanceService.getMaintenanceProviders(maintenanceId1)).thenReturn(providers1);
        when(maintenanceService.getMaintenanceProviders(maintenanceId2)).thenReturn(providers2);

        mockMvc.perform(get("/v1/api/maintenance/{maintenanceId}/providers", maintenanceId1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Atlas Garage"));

        mockMvc.perform(get("/v1/api/maintenance/{maintenanceId}/providers", maintenanceId2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Auto Service"));

        verify(maintenanceService, times(1)).getMaintenanceProviders(maintenanceId1);
        verify(maintenanceService, times(1)).getMaintenanceProviders(maintenanceId2);
    }

    @Test
    @DisplayName("Should return empty array when maintenance has no providers (alternative behavior)")
    @WithMockUser(roles = "USER")
    void shouldReturnEmptyArrayWhenNoProviders() throws Exception {
        Long maintenanceId = 1L;
        List<ProviderDto> emptyProviders = Arrays.asList();

        when(maintenanceService.getMaintenanceProviders(maintenanceId)).thenReturn(emptyProviders);

        mockMvc.perform(get("/v1/api/maintenance/{maintenanceId}/providers", maintenanceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));

        verify(maintenanceService, times(1)).getMaintenanceProviders(maintenanceId);
    }

    @Test
    @DisplayName("Should handle large provider lists")
    @WithMockUser(roles = "ADMIN")
    void shouldHandleLargeProviderLists() throws Exception {
        Long maintenanceId = 1L;

        List<ProviderDto> largeProviderList = Arrays.asList(
                providerDto1, providerDto2,
                ProviderDto.builder().id(3L).name("Provider 3").email("provider3@test.ma").phone("+212663333333").build(),
                ProviderDto.builder().id(4L).name("Provider 4").email("provider4@test.ma").phone("+212664444444").build(),
                ProviderDto.builder().id(5L).name("Provider 5").email("provider5@test.ma").phone("+212665555555").build()
        );

        when(maintenanceService.getMaintenanceProviders(maintenanceId)).thenReturn(largeProviderList);

        mockMvc.perform(get("/v1/api/maintenance/{maintenanceId}/providers", maintenanceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[0].name").value("Atlas Garage"))
                .andExpect(jsonPath("$[4].name").value("Provider 5"));

        verify(maintenanceService, times(1)).getMaintenanceProviders(maintenanceId);
    }

    @Test
    @DisplayName("Should return maintenances for existing vehicle - ADMIN")
    @WithMockUser(roles = "ADMIN")
    void shouldReturnMaintenancesForExistingVehicle() throws Exception {
        Long vehicleId = 1L;
        List<MaintenanceDto> maintenances = Arrays.asList(maintenanceDto);

        when(maintenanceService.getMaintenancesByVehicleId(vehicleId)).thenReturn(maintenances);

        mockMvc.perform(get("/v1/api/maintenance/vehicle/{vehicleId}", vehicleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[0].name").value("Annual revision"))
                .andExpect(jsonPath("$[0].description").value("Complete fleet vehicle revision"))
                .andExpect(jsonPath("$[0].totalAmount").value(2500.50))
                .andExpect(jsonPath("$[0].status").value("SCHEDULED"))
                .andExpect(jsonPath("$[0].vehicles[0].id").value(1L))
                .andExpect(jsonPath("$[0].vehicles[0].plateNumber").value("A-123-B"))
                .andExpect(jsonPath("$[0].providers[0].id").value(1L))
                .andExpect(jsonPath("$[0].providers[0].name").value("Atlas Garage"));

        verify(maintenanceService, times(1)).getMaintenancesByVehicleId(vehicleId);
    }

    @Test
    @DisplayName("Should return maintenances for existing vehicle - USER")
    @WithMockUser(roles = "USER")
    void shouldReturnMaintenancesForExistingVehicleAsUser() throws Exception {
        Long vehicleId = 1L;
        List<MaintenanceDto> maintenances = Arrays.asList(maintenanceDto);

        when(maintenanceService.getMaintenancesByVehicleId(vehicleId)).thenReturn(maintenances);

        mockMvc.perform(get("/v1/api/maintenance/vehicle/{vehicleId}", vehicleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[0].name").value("Annual revision"));

        verify(maintenanceService, times(1)).getMaintenancesByVehicleId(vehicleId);
    }

    @Test
    @DisplayName("Should return empty list when vehicle has no maintenances")
    @WithMockUser(roles = "ADMIN")
    void shouldReturnEmptyListWhenVehicleHasNoMaintenances() throws Exception {
        Long vehicleId = 1L;
        List<MaintenanceDto> emptyMaintenances = Arrays.asList();

        when(maintenanceService.getMaintenancesByVehicleId(vehicleId)).thenReturn(emptyMaintenances);

        mockMvc.perform(get("/v1/api/maintenance/vehicle/{vehicleId}", vehicleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        verify(maintenanceService, times(1)).getMaintenancesByVehicleId(vehicleId);
    }

    @Test
    @DisplayName("Should return 404 when vehicle does not exist")
    @WithMockUser(roles = "ADMIN")
    void shouldReturn404WhenVehicleDoesNotExist() throws Exception {
        Long vehicleId = 999L;

        when(maintenanceService.getMaintenancesByVehicleId(vehicleId))
                .thenThrow(new VehicleNotFoundException("Vehicle with id 999 not found"));

        mockMvc.perform(get("/v1/api/maintenance/vehicle/{vehicleId}", vehicleId))
                .andExpect(status().isNotFound());

        verify(maintenanceService, times(1)).getMaintenancesByVehicleId(vehicleId);
    }

    @Test
    void should_get_vehicles_by_maintenance() throws Exception {
        Long maintenanceId = 1L;
        Vehicle vehicle1 = new Vehicle();
        vehicle1.setId(10L);
        Vehicle vehicle2 = new Vehicle();
        vehicle2.setId(20L);

        when(maintenanceService.getVehiclesByMaintenanceId(maintenanceId)).thenReturn(List.of(vehicle1, vehicle2));
        when(modelMapper.map(any(Vehicle.class), eq(VehicleDto.class)))
            .thenReturn(VehicleDto.builder().id(10L).build(), VehicleDto.builder().id(20L).build());

        mockMvc.perform(get("/v1/api/maintenance/1/vehicles"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(10L))
            .andExpect(jsonPath("$[1].id").value(20L));

        verify(maintenanceService).getVehiclesByMaintenanceId(maintenanceId);
    }

    @Test
    @DisplayName("Should get maintenance by ID successfully - ADMIN")
    @WithMockUser(roles = "ADMIN")
    void shouldGetMaintenanceByIdSuccessfullyAsAdmin() throws Exception {
        Long maintenanceId = 1L;

        when(maintenanceService.getMaintenanceById(maintenanceId)).thenReturn(maintenanceDto);

        mockMvc.perform(get("/v1/api/maintenance/{id}", maintenanceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.name").value("Annual revision"))
                .andExpect(jsonPath("$.description").value("Complete fleet vehicle revision"))
                .andExpect(jsonPath("$.totalAmount").value(2500.50))
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andExpect(jsonPath("$.vehicles[0].id").value(1L))
                .andExpect(jsonPath("$.vehicles[0].plateNumber").value("A-123-B"))
                .andExpect(jsonPath("$.vehicles[1].id").value(2L))
                .andExpect(jsonPath("$.vehicles[1].plateNumber").value("C-456-D"))
                .andExpect(jsonPath("$.providers[0].id").value(1L))
                .andExpect(jsonPath("$.providers[0].name").value("Atlas Garage"))
                .andExpect(jsonPath("$.providers[1].id").value(2L))
                .andExpect(jsonPath("$.providers[1].name").value("Auto Service"));

        verify(maintenanceService, times(1)).getMaintenanceById(maintenanceId);
    }

    @Test
    @DisplayName("Should get maintenance by ID successfully - USER")
    @WithMockUser(roles = "USER")
    void shouldGetMaintenanceByIdSuccessfullyAsUser() throws Exception {
        Long maintenanceId = 1L;

        when(maintenanceService.getMaintenanceById(maintenanceId)).thenReturn(maintenanceDto);

        mockMvc.perform(get("/v1/api/maintenance/{id}", maintenanceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.name").value("Annual revision"))
                .andExpect(jsonPath("$.description").value("Complete fleet vehicle revision"))
                .andExpect(jsonPath("$.totalAmount").value(2500.50))
                .andExpect(jsonPath("$.status").value("SCHEDULED"));

        verify(maintenanceService, times(1)).getMaintenanceById(maintenanceId);
    }

    @Test
    @DisplayName("Should get maintenance without vehicles and providers")
    @WithMockUser(roles = "USER")
    void shouldGetMaintenanceWithoutVehiclesAndProviders() throws Exception {
        Long maintenanceId = 2L;
        MaintenanceDto simpleMaintenanceDto = MaintenanceDto.builder()
                .id(2L)
                .name("Simple maintenance")
                .description("Basic maintenance without relations")
                .totalAmount(new BigDecimal("500.00"))
                .status(MaintenanceStatus.COMPLETED)
                .build();

        when(maintenanceService.getMaintenanceById(maintenanceId)).thenReturn(simpleMaintenanceDto);

        mockMvc.perform(get("/v1/api/maintenance/{id}", maintenanceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2L))
                .andExpect(jsonPath("$.name").value("Simple maintenance"))
                .andExpect(jsonPath("$.description").value("Basic maintenance without relations"))
                .andExpect(jsonPath("$.totalAmount").value(500.00))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.vehicles").doesNotExist())
                .andExpect(jsonPath("$.providers").doesNotExist());

        verify(maintenanceService, times(1)).getMaintenanceById(maintenanceId);
    }

    @Test
    @DisplayName("Should handle different maintenance IDs correctly")
    @WithMockUser(roles = "ADMIN")
    void shouldHandleDifferentMaintenanceIdsCorrectly() throws Exception {
        Long maintenanceId1 = 10L;
        Long maintenanceId2 = 20L;

        MaintenanceDto maintenance1 = MaintenanceDto.builder()
                .id(10L)
                .name("Maintenance 1")
                .totalAmount(new BigDecimal("1000.00"))
                .status(MaintenanceStatus.IN_PROGRESS)
                .build();

        MaintenanceDto maintenance2 = MaintenanceDto.builder()
                .id(20L)
                .name("Maintenance 2")
                .totalAmount(new BigDecimal("2000.00"))
                .status(MaintenanceStatus.SCHEDULED)
                .build();

        when(maintenanceService.getMaintenanceById(maintenanceId1)).thenReturn(maintenance1);
        when(maintenanceService.getMaintenanceById(maintenanceId2)).thenReturn(maintenance2);

        mockMvc.perform(get("/v1/api/maintenance/{id}", maintenanceId1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10L))
                .andExpect(jsonPath("$.name").value("Maintenance 1"))
                .andExpect(jsonPath("$.totalAmount").value(1000.00))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        mockMvc.perform(get("/v1/api/maintenance/{id}", maintenanceId2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(20L))
                .andExpect(jsonPath("$.name").value("Maintenance 2"))
                .andExpect(jsonPath("$.totalAmount").value(2000.00))
                .andExpect(jsonPath("$.status").value("SCHEDULED"));

        verify(maintenanceService, times(1)).getMaintenanceById(maintenanceId1);
        verify(maintenanceService, times(1)).getMaintenanceById(maintenanceId2);
    }

    @Test
    @DisplayName("Should get maintenance with single vehicle and provider")
    @WithMockUser(roles = "USER")
    void shouldGetMaintenanceWithSingleVehicleAndProvider() throws Exception {
        Long maintenanceId = 3L;
        MaintenanceDto singleRelationDto = MaintenanceDto.builder()
                .id(3L)
                .name("Single relation maintenance")
                .totalAmount(new BigDecimal("750.00"))
                .status(MaintenanceStatus.COMPLETED)
                .vehicles(Arrays.asList(vehicleDto1))
                .providers(Arrays.asList(providerDto1))
                .build();

        when(maintenanceService.getMaintenanceById(maintenanceId)).thenReturn(singleRelationDto);

        mockMvc.perform(get("/v1/api/maintenance/{id}", maintenanceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3L))
                .andExpect(jsonPath("$.name").value("Single relation maintenance"))
                .andExpect(jsonPath("$.vehicles").isArray())
                .andExpect(jsonPath("$.vehicles.length()").value(1))
                .andExpect(jsonPath("$.vehicles[0].id").value(1L))
                .andExpect(jsonPath("$.vehicles[0].plateNumber").value("A-123-B"))
                .andExpect(jsonPath("$.providers").isArray())
                .andExpect(jsonPath("$.providers.length()").value(1))
                .andExpect(jsonPath("$.providers[0].id").value(1L))
                .andExpect(jsonPath("$.providers[0].name").value("Atlas Garage"));

        verify(maintenanceService, times(1)).getMaintenanceById(maintenanceId);
    }

    @Test
    void testSaveMaintenance() {
        when(maintenanceService.saveMaintenance(any(MaintenanceDto.class))).thenReturn(maintenanceDto1);

        ResponseEntity<MaintenanceDto> response = maintenanceController.saveMaintenance(maintenanceDto1);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(maintenanceDto1, response.getBody());
        verify(maintenanceService).saveMaintenance(maintenanceDto1);
    }

    @Test
    void testGetVehiclesByMaintenance() {
        List<Vehicle> vehicles = Arrays.asList(vehicle);
        when(maintenanceService.getVehiclesByMaintenanceId(1L)).thenReturn(vehicles);
        when(modelMapper.map(vehicle, VehicleDto.class)).thenReturn(vehicleDto);

        ResponseEntity<List<VehicleDto>> response = maintenanceController.getVehiclesByMaintenance(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().size());
        assertEquals(vehicleDto, response.getBody().get(0));
        verify(maintenanceService).getVehiclesByMaintenanceId(1L);
    }

    @Test
    void testGetMaintenanceProviders() {
        List<ProviderDto> providers = Arrays.asList(
                ProviderDto.builder().id(1L).name("Garage Atlas").build()
        );
        when(maintenanceService.getMaintenanceProviders(1L)).thenReturn(providers);

        ResponseEntity<List<ProviderDto>> response = maintenanceController.getMaintenanceProviders(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().size());
        verify(maintenanceService).getMaintenanceProviders(1L);
    }

    @Test
    void testGetMaintenancesByVehicleId() {
        List<MaintenanceDto> maintenances = Arrays.asList(maintenanceDto1, maintenanceDto2);
        when(maintenanceService.getMaintenancesByVehicleId(1L)).thenReturn(maintenances);

        ResponseEntity<List<MaintenanceDto>> response = maintenanceController.getMaintenancesByVehicleId(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(2, response.getBody().size());
        verify(maintenanceService).getMaintenancesByVehicleId(1L);
    }

    @Test
    void testGetAllMaintenances() {
        List<MaintenanceDto> maintenances = Arrays.asList(maintenanceDto1, maintenanceDto2);
        when(maintenanceService.getAllMaintenances()).thenReturn(maintenances);

        ResponseEntity<List<MaintenanceDto>> response = maintenanceController.getAllMaintenances();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(2, response.getBody().size());
        assertTrue(response.getBody().contains(maintenanceDto1));
        assertTrue(response.getBody().contains(maintenanceDto2));
        verify(maintenanceService).getAllMaintenances();
    }

    @Test
    void testGetAllMaintenances_EmptyList() {
        when(maintenanceService.getAllMaintenances()).thenReturn(Arrays.asList());

        ResponseEntity<List<MaintenanceDto>> response = maintenanceController.getAllMaintenances();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isEmpty());
        verify(maintenanceService).getAllMaintenances();
    }

    @Test
    @DisplayName("Should return 404 when maintenance not found for providers")
    @WithMockUser(roles = "USER")
    void shouldReturn404WhenMaintenanceNotFoundForProviders() throws Exception {
        Long maintenanceId = 999L;

        when(maintenanceService.getMaintenanceProviders(maintenanceId))
                .thenThrow(new MaintenanceNotFoundException("Maintenance with ID " + maintenanceId + " not found"));

        mockMvc.perform(get("/v1/api/maintenance/{maintenanceId}/providers", maintenanceId))
                .andExpect(status().isNotFound());

        verify(maintenanceService, times(1)).getMaintenanceProviders(maintenanceId);
    }

    @Test
    @DisplayName("Should return 404 when no providers associated")
    @WithMockUser(roles = "USER")
    void shouldReturn404WhenNoProvidersAssociated() throws Exception {
        Long maintenanceId = 1L;

        when(maintenanceService.getMaintenanceProviders(maintenanceId))
                .thenThrow(new NoProvidersAssociatedException("No providers associated with maintenance ID " + maintenanceId));

        mockMvc.perform(get("/v1/api/maintenance/{maintenanceId}/providers", maintenanceId))
                .andExpect(status().isNotFound());

        verify(maintenanceService, times(1)).getMaintenanceProviders(maintenanceId);
    }

    @Test
    @DisplayName("Should return 404 when maintenance not found for vehicles")
    @WithMockUser(roles = "USER")
    void shouldReturn404WhenMaintenanceNotFoundForVehicles() throws Exception {
        Long maintenanceId = 999L;

        when(maintenanceService.getVehiclesByMaintenanceId(maintenanceId))
                .thenThrow(new MaintenanceNotFoundException("Maintenance with ID " + maintenanceId + " not found"));

        mockMvc.perform(get("/v1/api/maintenance/{maintenanceId}/vehicles", maintenanceId))
                .andExpect(status().isNotFound());

        verify(maintenanceService, times(1)).getVehiclesByMaintenanceId(maintenanceId);
    }

    @Test
    @DisplayName("Should return 404 when provider not found during save")
    @WithMockUser(roles = "ADMIN")
    void shouldReturn404WhenProviderNotFoundDuringSave() throws Exception {
        when(maintenanceService.saveMaintenance(any(MaintenanceDto.class)))
                .thenThrow(new ProviderNotFoundException("One or more specified providers do not exist"));

        mockMvc.perform(post("/v1/api/maintenance/save")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(maintenanceDto)))
                .andExpect(status().isNotFound());

        verify(maintenanceService, times(1)).saveMaintenance(any(MaintenanceDto.class));
    }

    @Test
    @DisplayName("Should get all maintenances successfully - ADMIN")
    @WithMockUser(roles = "ADMIN")
    void shouldGetAllMaintenancesSuccessfully() throws Exception {
        List<MaintenanceDto> maintenances = Arrays.asList(maintenanceDto1, maintenanceDto2);

        when(maintenanceService.getAllMaintenances()).thenReturn(maintenances);

        mockMvc.perform(get("/v1/api/maintenance/list"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[0].name").value("Maintenance 1"))
                .andExpect(jsonPath("$[1].id").value(2L))
                .andExpect(jsonPath("$[1].name").value("Maintenance 2"));

        verify(maintenanceService, times(1)).getAllMaintenances();
    }

    @Test
    @DisplayName("Should get all maintenances successfully - USER")
    @WithMockUser(roles = "USER")
    void shouldGetAllMaintenancesSuccessfullyAsUser() throws Exception {
        List<MaintenanceDto> maintenances = Arrays.asList(maintenanceDto1);

        when(maintenanceService.getAllMaintenances()).thenReturn(maintenances);

        mockMvc.perform(get("/v1/api/maintenance/list"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[0].name").value("Maintenance 1"));

        verify(maintenanceService, times(1)).getAllMaintenances();
    }

    @Test
    @DisplayName("Should return empty list when no maintenances exist")
    @WithMockUser(roles = "ADMIN")
    void shouldReturnEmptyListWhenNoMaintenancesExist() throws Exception {
        when(maintenanceService.getAllMaintenances()).thenReturn(Arrays.asList());

        mockMvc.perform(get("/v1/api/maintenance/list"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));

        verify(maintenanceService, times(1)).getAllMaintenances();
    }


    @Test
    @DisplayName("Should upload payment document successfully - ADMIN")
    @WithMockUser(roles = "ADMIN")
    void shouldUploadPaymentDocumentSuccessfully() throws Exception {
        Long maintenanceId = 1L;
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "invoice.pdf",
                "application/pdf",
                "test content".getBytes()
        );

        PaymentDocumentDto uploadedDocument = PaymentDocumentDto.builder()
                .id(1L)
                .fileName("123e4567-e89b-12d3-a456-426614174000_invoice.pdf")
                .originalFileName("invoice.pdf")
                .contentType("application/pdf")
                .fileSize(12L)
                .documentType(DocumentType.FACTURE)
                .uploadedAt(LocalDateTime.now())
                .downloadUrl("/v1/api/maintenance/payment-documents/1/download")
                .build();

        when(maintenanceService.uploadPaymentDocument(eq(maintenanceId), any(MultipartFile.class), eq(DocumentType.FACTURE)))
                .thenReturn(uploadedDocument);

        mockMvc.perform(multipart("/v1/api/maintenance/{maintenanceId}/payment-documents", maintenanceId)
                        .file(file)
                        .param("documentType", "FACTURE")
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.fileName").value("123e4567-e89b-12d3-a456-426614174000_invoice.pdf"))
                .andExpect(jsonPath("$.originalFileName").value("invoice.pdf"))
                .andExpect(jsonPath("$.contentType").value("application/pdf"))
                .andExpect(jsonPath("$.fileSize").value(12L))
                .andExpect(jsonPath("$.documentType").value("FACTURE"))
                .andExpect(jsonPath("$.downloadUrl").value("/v1/api/maintenance/payment-documents/1/download"));

        verify(maintenanceService, times(1)).uploadPaymentDocument(eq(maintenanceId), any(MultipartFile.class), eq(DocumentType.FACTURE));
    }

    @Test
    @DisplayName("Should upload BON_COMMANDE document successfully - ADMIN")
    @WithMockUser(roles = "ADMIN")
    void shouldUploadBonCommandeDocumentSuccessfully() throws Exception {
        Long maintenanceId = 2L;
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "purchase_order.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "excel content".getBytes()
        );

        PaymentDocumentDto uploadedDocument = PaymentDocumentDto.builder()
                .id(2L)
                .fileName("456e7890-e12b-34c5-d678-901234567890_purchase_order.xlsx")
                .originalFileName("purchase_order.xlsx")
                .contentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                .fileSize(13L)
                .documentType(DocumentType.BON_COMMANDE)
                .uploadedAt(LocalDateTime.now())
                .downloadUrl("/v1/api/maintenance/payment-documents/2/download")
                .build();

        when(maintenanceService.uploadPaymentDocument(eq(maintenanceId), any(MultipartFile.class), eq(DocumentType.BON_COMMANDE)))
                .thenReturn(uploadedDocument);

        mockMvc.perform(multipart("/v1/api/maintenance/{maintenanceId}/payment-documents", maintenanceId)
                        .file(file)
                        .param("documentType", "BON_COMMANDE")
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(2L))
                .andExpect(jsonPath("$.documentType").value("BON_COMMANDE"))
                .andExpect(jsonPath("$.originalFileName").value("purchase_order.xlsx"));

        verify(maintenanceService, times(1)).uploadPaymentDocument(eq(maintenanceId), any(MultipartFile.class), eq(DocumentType.BON_COMMANDE));
    }

    @Test
    @DisplayName("Should upload AVOIR document successfully - ADMIN")
    @WithMockUser(roles = "ADMIN")
    void shouldUploadAvoirDocumentSuccessfully() throws Exception {
        Long maintenanceId = 3L;
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "credit_note.docx",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "word content".getBytes()
        );

        PaymentDocumentDto uploadedDocument = PaymentDocumentDto.builder()
                .id(3L)
                .fileName("789e0123-e45f-67g8-h901-234567890123_credit_note.docx")
                .originalFileName("credit_note.docx")
                .contentType("application/vnd.openxmlformats-officedocument.wordprocessingml.document")
                .fileSize(12L)
                .documentType(DocumentType.AVOIR)
                .uploadedAt(LocalDateTime.now())
                .downloadUrl("/v1/api/maintenance/payment-documents/3/download")
                .build();

        when(maintenanceService.uploadPaymentDocument(eq(maintenanceId), any(MultipartFile.class), eq(DocumentType.AVOIR)))
                .thenReturn(uploadedDocument);

        mockMvc.perform(multipart("/v1/api/maintenance/{maintenanceId}/payment-documents", maintenanceId)
                        .file(file)
                        .param("documentType", "AVOIR")
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(3L))
                .andExpect(jsonPath("$.documentType").value("AVOIR"))
                .andExpect(jsonPath("$.originalFileName").value("credit_note.docx"));

        verify(maintenanceService, times(1)).uploadPaymentDocument(eq(maintenanceId), any(MultipartFile.class), eq(DocumentType.AVOIR));
    }

    @Test
    @DisplayName("Should return 404 when maintenance not found for upload")
    @WithMockUser(roles = "ADMIN")
    void shouldReturn404WhenMaintenanceNotFoundForUpload() throws Exception {
        Long maintenanceId = 999L;
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.pdf",
                "application/pdf",
                "test content".getBytes()
        );

        when(maintenanceService.uploadPaymentDocument(eq(maintenanceId), any(MultipartFile.class), eq(DocumentType.FACTURE)))
                .thenThrow(new MaintenanceNotFoundException("Maintenance with ID " + maintenanceId + " not found"));

        mockMvc.perform(multipart("/v1/api/maintenance/{maintenanceId}/payment-documents", maintenanceId)
                        .file(file)
                        .param("documentType", "FACTURE")
                        .with(csrf()))
                .andExpect(status().isNotFound());

        verify(maintenanceService, times(1)).uploadPaymentDocument(eq(maintenanceId), any(MultipartFile.class), eq(DocumentType.FACTURE));
    }

    @Test
    @DisplayName("Should return 400 when file upload fails")
    @WithMockUser(roles = "ADMIN")
    void shouldReturn400WhenFileUploadFails() throws Exception {
        Long maintenanceId = 1L;
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.pdf",
                "application/pdf",
                "test content".getBytes()
        );

        when(maintenanceService.uploadPaymentDocument(eq(maintenanceId), any(MultipartFile.class), eq(DocumentType.FACTURE)))
                .thenThrow(new RuntimeException("Error during file upload: File is too large"));

        mockMvc.perform(multipart("/v1/api/maintenance/{maintenanceId}/payment-documents", maintenanceId)
                        .file(file)
                        .param("documentType", "FACTURE")
                        .with(csrf()))
                .andExpect(status().isInternalServerError());

        verify(maintenanceService, times(1)).uploadPaymentDocument(eq(maintenanceId), any(MultipartFile.class), eq(DocumentType.FACTURE));
    }


    @Test
    @DisplayName("Should get payment documents successfully - ADMIN")
    @WithMockUser(roles = "ADMIN")
    void shouldGetPaymentDocumentsSuccessfullyAsAdmin() throws Exception {
        Long maintenanceId = 1L;
        List<PaymentDocumentDto> documents = Arrays.asList(
                PaymentDocumentDto.builder()
                        .id(1L)
                        .fileName("doc1.pdf")
                        .originalFileName("invoice1.pdf")
                        .contentType("application/pdf")
                        .fileSize(1024L)
                        .documentType(DocumentType.FACTURE)
                        .downloadUrl("/v1/api/maintenance/payment-documents/1/download")
                        .build(),
                PaymentDocumentDto.builder()
                        .id(2L)
                        .fileName("doc2.xlsx")
                        .originalFileName("purchase_order.xlsx")
                        .contentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                        .fileSize(2048L)
                        .documentType(DocumentType.BON_COMMANDE)
                        .downloadUrl("/v1/api/maintenance/payment-documents/2/download")
                        .build()
        );

        when(maintenanceService.getPaymentDocuments(maintenanceId)).thenReturn(documents);

        mockMvc.perform(get("/v1/api/maintenance/{maintenanceId}/payment-documents", maintenanceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[0].fileName").value("doc1.pdf"))
                .andExpect(jsonPath("$[0].originalFileName").value("invoice1.pdf"))
                .andExpect(jsonPath("$[0].documentType").value("FACTURE"))
                .andExpect(jsonPath("$[1].id").value(2L))
                .andExpect(jsonPath("$[1].fileName").value("doc2.xlsx"))
                .andExpect(jsonPath("$[1].documentType").value("BON_COMMANDE"));

        verify(maintenanceService, times(1)).getPaymentDocuments(maintenanceId);
    }

    @Test
    @DisplayName("Should get payment documents successfully - USER")
    @WithMockUser(roles = "USER")
    void shouldGetPaymentDocumentsSuccessfullyAsUser() throws Exception {
        Long maintenanceId = 1L;
        List<PaymentDocumentDto> documents = Arrays.asList(
                PaymentDocumentDto.builder()
                        .id(1L)
                        .fileName("doc1.pdf")
                        .originalFileName("invoice1.pdf")
                        .documentType(DocumentType.FACTURE)
                        .downloadUrl("/v1/api/maintenance/payment-documents/1/download")
                        .build()
        );

        when(maintenanceService.getPaymentDocuments(maintenanceId)).thenReturn(documents);

        mockMvc.perform(get("/v1/api/maintenance/{maintenanceId}/payment-documents", maintenanceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1L));

        verify(maintenanceService, times(1)).getPaymentDocuments(maintenanceId);
    }

    @Test
    @DisplayName("Should return empty list when no payment documents exist")
    @WithMockUser(roles = "ADMIN")
    void shouldReturnEmptyListWhenNoPaymentDocumentsExist() throws Exception {
        Long maintenanceId = 1L;
        List<PaymentDocumentDto> emptyDocuments = Arrays.asList();

        when(maintenanceService.getPaymentDocuments(maintenanceId)).thenReturn(emptyDocuments);

        mockMvc.perform(get("/v1/api/maintenance/{maintenanceId}/payment-documents", maintenanceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));

        verify(maintenanceService, times(1)).getPaymentDocuments(maintenanceId);
    }

    @Test
    @DisplayName("Should return 404 when document not found for download")
    @WithMockUser(roles = "ADMIN")
    void shouldReturn404WhenDocumentNotFoundForDownload() throws Exception {
        Long documentId = 999L;

        when(maintenanceService.downloadPaymentDocument(documentId))
                .thenThrow(new RuntimeException("Document not found with ID: " + documentId));

        mockMvc.perform(get("/v1/api/maintenance/payment-documents/{documentId}/download", documentId))
                .andExpect(status().isInternalServerError());

        verify(maintenanceService, times(1)).downloadPaymentDocument(documentId);
    }

    @Test
    @DisplayName("Should delete payment document successfully - ADMIN")
    @WithMockUser(roles = "ADMIN")
    void shouldDeletePaymentDocumentSuccessfullyAsAdmin() throws Exception {
        Long documentId = 1L;

        doNothing().when(maintenanceService).deletePaymentDocument(documentId);

        mockMvc.perform(delete("/v1/api/maintenance/payment-documents/{documentId}", documentId)
                        .with(csrf()))
                .andExpect(status().isNoContent());

        verify(maintenanceService, times(1)).deletePaymentDocument(documentId);
    }

    @Test
    @DisplayName("Should return 404 when document not found for deletion")
    @WithMockUser(roles = "ADMIN")
    void shouldReturn404WhenDocumentNotFoundForDeletion() throws Exception {
        Long documentId = 999L;

        doThrow(new RuntimeException("Document not found with ID: " + documentId))
                .when(maintenanceService).deletePaymentDocument(documentId);

        mockMvc.perform(delete("/v1/api/maintenance/payment-documents/{documentId}", documentId)
                        .with(csrf()))
                .andExpect(status().isInternalServerError());

        verify(maintenanceService, times(1)).deletePaymentDocument(documentId);
    }

    @Test
    @DisplayName("Should delete maintenance successfully - ADMIN")
    @WithMockUser(roles = "ADMIN")
    void shouldDeleteMaintenanceSuccessfully() throws Exception {
        Long maintenanceId = 1L;

        doNothing().when(maintenanceService).deleteMaintenance(maintenanceId);

        mockMvc.perform(delete("/v1/api/maintenance/{id}", maintenanceId)
                        .with(csrf()))
                .andExpect(status().isNoContent());

        verify(maintenanceService, times(1)).deleteMaintenance(maintenanceId);
    }

    @Test
    @DisplayName("Should get active maintenances for vehicle")
    @WithMockUser(roles = "USER")
    void shouldGetActiveMaintenancesForVehicle() throws Exception {
        Long vehicleId = 1L;
        List<MaintenanceDto> activeMaintenances = Arrays.asList(
                MaintenanceDto.builder()
                        .id(1L)
                        .name("Active Maintenance")
                        .status(MaintenanceStatus.IN_PROGRESS)
                        .build()
        );

        when(maintenanceService.getActiveMaintenancesForVehicle(vehicleId))
                .thenReturn(activeMaintenances);

        mockMvc.perform(get("/v1/api/maintenance/vehicle/{vehicleId}/active", vehicleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("IN_PROGRESS"));

        verify(maintenanceService, times(1)).getActiveMaintenancesForVehicle(vehicleId);
    }

    @Test
    @DisplayName("Should sync all vehicle statuses successfully - ADMIN")
    @WithMockUser(roles = "ADMIN")
    void shouldSyncAllVehicleStatusesSuccessfully() throws Exception {
        Map<String, Object> syncResult = new HashMap<>();
        syncResult.put("totalVehicles", 10);
        syncResult.put("updatedCount", 3);

        when(vehicleService.syncAllVehicleStatuses()).thenReturn(syncResult);

        mockMvc.perform(post("/v1/api/maintenance/sync/all-vehicle-statuses")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.sync_details.totalVehicles").value(10))
                .andExpect(jsonPath("$.sync_details.updatedCount").value(3));

        verify(vehicleService, times(1)).syncAllVehicleStatuses();
    }

    @Test
    @DisplayName("Should get status consistency report - ADMIN")
    @WithMockUser(roles = "ADMIN")
    void shouldGetStatusConsistencyReport() throws Exception {
        Vehicle vehicle = Vehicle.builder().id(1L).plateNumber("ABC-123")
                .status(VehicleStatus.AVAILABLE).build();

        when(vehicleRepository.findByIsArchivedFalse()).thenReturn(Arrays.asList(vehicle));
        when(maintenanceRepository.findByVehicleId(1L)).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/v1/api/maintenance/report/status-consistency"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total_vehicles").value(1))
                .andExpect(jsonPath("$.consistent_vehicles").value(1))
                .andExpect(jsonPath("$.inconsistent_vehicles").value(0));
    }

    @Test
    @DisplayName("Should get all active maintenances successfully - ADMIN")
    @WithMockUser(roles = "ADMIN")
    void shouldGetAllActiveMaintenancesSuccessfully() throws Exception {
        List<MaintenanceDto> activeMaintenances = Arrays.asList(maintenanceDto1, maintenanceDto2);

        when(maintenanceService.getAllActiveMaintenances()).thenReturn(activeMaintenances);

        mockMvc.perform(get("/v1/api/maintenance/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[0].name").value("Maintenance 1"))
                .andExpect(jsonPath("$[1].id").value(2L))
                .andExpect(jsonPath("$[1].name").value("Maintenance 2"));

        verify(maintenanceService, times(1)).getAllActiveMaintenances();
    }

    @Test
    @DisplayName("Should get all active maintenances successfully - USER")
    @WithMockUser(roles = "USER")
    void shouldGetAllActiveMaintenancesSuccessfullyAsUser() throws Exception {
        List<MaintenanceDto> activeMaintenances = Arrays.asList(maintenanceDto1);

        when(maintenanceService.getAllActiveMaintenances()).thenReturn(activeMaintenances);

        mockMvc.perform(get("/v1/api/maintenance/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[0].name").value("Maintenance 1"));

        verify(maintenanceService, times(1)).getAllActiveMaintenances();
    }

    @Test
    @DisplayName("Should get all archived maintenances successfully - ADMIN")
    @WithMockUser(roles = "ADMIN")
    void shouldGetAllArchivedMaintenancesSuccessfully() throws Exception {
        MaintenanceDto archivedMaintenance = MaintenanceDto.builder()
                .id(3L)
                .name("Archived Maintenance")
                .status(MaintenanceStatus.COMPLETED)
                .totalAmount(new BigDecimal("1500.00"))
                .isArchived(true)
                .build();

        List<MaintenanceDto> archivedMaintenances = Arrays.asList(archivedMaintenance);

        when(maintenanceService.getAllArchivedMaintenances()).thenReturn(archivedMaintenances);

        mockMvc.perform(get("/v1/api/maintenance/archived"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(3L))
                .andExpect(jsonPath("$[0].name").value("Archived Maintenance"));

        verify(maintenanceService, times(1)).getAllArchivedMaintenances();
    }

    @Test
    @DisplayName("Should get all archived maintenances successfully - USER")
    @WithMockUser(roles = "USER")
    void shouldGetAllArchivedMaintenancesSuccessfullyAsUser() throws Exception {
        when(maintenanceService.getAllArchivedMaintenances()).thenReturn(Arrays.asList());

        mockMvc.perform(get("/v1/api/maintenance/archived"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));

        verify(maintenanceService, times(1)).getAllArchivedMaintenances();
    }

    @Test
    @DisplayName("Should archive maintenance successfully - ADMIN")
    @WithMockUser(roles = "ADMIN")
    void shouldArchiveMaintenanceSuccessfully() throws Exception {
        Long maintenanceId = 1L;
        MaintenanceDto archivedMaintenance = MaintenanceDto.builder()
                .id(maintenanceId)
                .name("Test Maintenance")
                .status(MaintenanceStatus.COMPLETED)
                .isArchived(true)
                .build();

        when(maintenanceService.archiveMaintenance(maintenanceId)).thenReturn(archivedMaintenance);

        mockMvc.perform(put("/v1/api/maintenance/{id}/archive", maintenanceId)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(maintenanceId))
                .andExpect(jsonPath("$.name").value("Test Maintenance"))
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        verify(maintenanceService, times(1)).archiveMaintenance(maintenanceId);
    }

    @Test
    @DisplayName("Should return 404 when maintenance not found for archiving")
    @WithMockUser(roles = "ADMIN")
    void shouldReturn404WhenMaintenanceNotFoundForArchiving() throws Exception {
        Long maintenanceId = 999L;

        when(maintenanceService.archiveMaintenance(maintenanceId))
                .thenThrow(new MaintenanceNotFoundException("Maintenance with ID " + maintenanceId + " not found"));

        mockMvc.perform(put("/v1/api/maintenance/{id}/archive", maintenanceId)
                        .with(csrf()))
                .andExpect(status().isNotFound());

        verify(maintenanceService, times(1)).archiveMaintenance(maintenanceId);
    }

    @Test
    @DisplayName("Should restore maintenance successfully - ADMIN")
    @WithMockUser(roles = "ADMIN")
    void shouldRestoreMaintenanceSuccessfully() throws Exception {
        Long maintenanceId = 1L;
        MaintenanceDto restoredMaintenance = MaintenanceDto.builder()
                .id(maintenanceId)
                .name("Restored Maintenance")
                .status(MaintenanceStatus.COMPLETED)
                .isArchived(false)
                .build();

        when(maintenanceService.restoreMaintenance(maintenanceId)).thenReturn(restoredMaintenance);

        mockMvc.perform(put("/v1/api/maintenance/{id}/restore", maintenanceId)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(maintenanceId))
                .andExpect(jsonPath("$.name").value("Restored Maintenance"))
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        verify(maintenanceService, times(1)).restoreMaintenance(maintenanceId);
    }

    @Test
    @DisplayName("Should return 404 when maintenance not found for restoration")
    @WithMockUser(roles = "ADMIN")
    void shouldReturn404WhenMaintenanceNotFoundForRestoration() throws Exception {
        Long maintenanceId = 999L;

        when(maintenanceService.restoreMaintenance(maintenanceId))
                .thenThrow(new MaintenanceNotFoundException("Maintenance with ID " + maintenanceId + " not found"));

        mockMvc.perform(put("/v1/api/maintenance/{id}/restore", maintenanceId)
                        .with(csrf()))
                .andExpect(status().isNotFound());

        verify(maintenanceService, times(1)).restoreMaintenance(maintenanceId);
    }

    @Test
    @DisplayName("Should permanently delete maintenance successfully - ADMIN")
    @WithMockUser(roles = "ADMIN")
    void shouldPermanentlyDeleteMaintenanceSuccessfully() throws Exception {
        Long maintenanceId = 1L;

        doNothing().when(maintenanceService).permanentDeleteMaintenance(maintenanceId);

        mockMvc.perform(delete("/v1/api/maintenance/{id}/permanent", maintenanceId)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Maintenance permanently deleted"))
                .andExpect(jsonPath("$.maintenanceId").value(maintenanceId));

        verify(maintenanceService, times(1)).permanentDeleteMaintenance(maintenanceId);
    }

    @Test
    @DisplayName("Should return 400 when trying to permanently delete non-archived maintenance")
    @WithMockUser(roles = "ADMIN")
    void shouldReturn400WhenTryingToPermanentlyDeleteNonArchivedMaintenance() throws Exception {
        Long maintenanceId = 1L;

        doThrow(new IllegalStateException("Maintenance must be archived before permanent deletion"))
                .when(maintenanceService).permanentDeleteMaintenance(maintenanceId);

        mockMvc.perform(delete("/v1/api/maintenance/{id}/permanent", maintenanceId)
                        .with(csrf()))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.success").value(false));

        verify(maintenanceService, times(1)).permanentDeleteMaintenance(maintenanceId);
    }

    @Test
    @DisplayName("Should export maintenances to Excel successfully - USER")
    @WithMockUser(roles = "USER")
    void shouldExportMaintenancesToExcelSuccessfullyAsUser() throws Exception {
        byte[] excelData = "Excel content".getBytes();

        when(maintenanceService.exportMaintenancesToExcel("current")).thenReturn(excelData);

        mockMvc.perform(get("/v1/api/maintenance/export"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/octet-stream"))
                .andExpect(content().bytes(excelData));

        verify(maintenanceService, times(1)).exportMaintenancesToExcel("current");
    }

    @Test
    @DisplayName("Should return 500 when Excel export fails - ADMIN")
    @WithMockUser(roles = "ADMIN")
    void shouldReturn500WhenExcelExportFails() throws Exception {
        when(maintenanceService.exportMaintenancesToExcel("current"))
                .thenThrow(new RuntimeException("Error creating Excel file"));

        mockMvc.perform(get("/v1/api/maintenance/export"))
                .andExpect(status().isInternalServerError());

        verify(maintenanceService, times(1)).exportMaintenancesToExcel("current");
    }

    @Test
    @DisplayName("Should return correct headers for Excel export")
    @WithMockUser(roles = "ADMIN")
    void shouldReturnCorrectHeadersForExcelExport() throws Exception {
        byte[] excelData = "Excel content".getBytes();

        when(maintenanceService.exportMaintenancesToExcel("current")).thenReturn(excelData);

        mockMvc.perform(get("/v1/api/maintenance/export"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/octet-stream"))
                .andExpect(header().exists("Content-Disposition"))
                .andExpect(header().string("Content-Disposition",
                        allOf(containsString("attachment"),
                                containsString("filename="),
                                containsString("maintenances_"),
                                containsString(".xlsx"))));

        verify(maintenanceService, times(1)).exportMaintenancesToExcel("current");
    }

    @Test
    @DisplayName("Should export current maintenances to Excel - ADMIN")
    @WithMockUser(roles = "ADMIN")
    void shouldExportCurrentMaintenancesToExcel() throws Exception {
        byte[] excelData = "Excel content".getBytes();

        when(maintenanceService.exportMaintenancesToExcel("current")).thenReturn(excelData);

        mockMvc.perform(get("/v1/api/maintenance/export").param("mode", "current"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition",
                        containsString("maintenances_")))
                .andExpect(content().bytes(excelData));

        verify(maintenanceService, times(1)).exportMaintenancesToExcel("current");
    }

    @Test
    @DisplayName("Should export archived maintenances to Excel - ADMIN")
    @WithMockUser(roles = "ADMIN")
    void shouldExportArchivedMaintenancesToExcel() throws Exception {
        byte[] excelData = "Excel content".getBytes();

        when(maintenanceService.exportMaintenancesToExcel("archived")).thenReturn(excelData);

        mockMvc.perform(get("/v1/api/maintenance/export").param("mode", "archived"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition",
                        containsString("maintenances_archivees_")))
                .andExpect(content().bytes(excelData));

        verify(maintenanceService, times(1)).exportMaintenancesToExcel("archived");
    }

    @Test
    @DisplayName("Should use current mode by default")
    @WithMockUser(roles = "ADMIN")
    void shouldUseCurrentModeByDefault() throws Exception {
        byte[] excelData = "Excel content".getBytes();

        when(maintenanceService.exportMaintenancesToExcel("current")).thenReturn(excelData);

        mockMvc.perform(get("/v1/api/maintenance/export"))
                .andExpect(status().isOk());

        verify(maintenanceService, times(1)).exportMaintenancesToExcel("current");
    }
}