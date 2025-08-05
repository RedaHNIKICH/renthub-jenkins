package fr.norsys.renthub.backend.maintenances.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.norsys.renthub.backend.maintenances.dto.MaintenanceDto;
import fr.norsys.renthub.backend.maintenances.enums.MaintenanceStatus;
import fr.norsys.renthub.backend.maintenances.exceptions.MaintenanceNotFoundException;
import fr.norsys.renthub.backend.maintenances.exceptions.NoProvidersAssociatedException;
import fr.norsys.renthub.backend.maintenances.service.MaintenanceService;
import fr.norsys.renthub.backend.providers.exceptions.ProviderNotFoundException;
import fr.norsys.renthub.backend.providers.dto.ProviderDto;
import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.exceptions.VehicleNotFoundException;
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
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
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

@ExtendWith(MockitoExtension.class)
@DisplayName("Maintenance Controller Tests")
class MaintenanceControllerTest {

    private MockMvc mockMvc;

    @Mock
    private MaintenanceService maintenanceService;

    @Mock
    private ModelMapper modelMapper;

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
}