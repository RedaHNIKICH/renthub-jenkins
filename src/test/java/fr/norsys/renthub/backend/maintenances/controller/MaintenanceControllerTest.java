package fr.norsys.renthub.backend.maintenances.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.norsys.renthub.backend.maintenances.dto.MaintenanceDto;
import fr.norsys.renthub.backend.maintenances.enums.MaintenanceStatus;
import fr.norsys.renthub.backend.maintenances.service.MaintenanceService;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("Maintenance Controller Tests")
class MaintenanceControllerTest {

    private MockMvc mockMvc;

    @Mock
    private MaintenanceService maintenanceService;

    @InjectMocks
    private MaintenanceController maintenanceController;

    private ObjectMapper objectMapper;
    private MaintenanceDto maintenanceDto;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(maintenanceController).build();
        objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();

        maintenanceDto = MaintenanceDto.builder()
                .id(1L)
                .name("Annual revision")
                .description("Complete fleet vehicle revision")
                .totalAmount(new BigDecimal("2500.50"))
                .status(MaintenanceStatus.SCHEDULED)
                .scheduledDate(LocalDateTime.of(2025, 2, 15, 9, 0))
                .estimatedEndDate(LocalDateTime.of(2025, 2, 16, 17, 0))
                .vehicleIds(Arrays.asList(1L, 2L))
                .providerIds(Arrays.asList(1L, 2L))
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
                .andExpect(jsonPath("$.vehicleIds[0]").value(1L))
                .andExpect(jsonPath("$.vehicleIds[1]").value(2L))
                .andExpect(jsonPath("$.providerIds[0]").value(1L))
                .andExpect(jsonPath("$.providerIds[1]").value(2L));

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

}