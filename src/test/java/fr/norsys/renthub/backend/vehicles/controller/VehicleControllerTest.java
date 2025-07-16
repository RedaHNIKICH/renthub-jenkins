package fr.norsys.renthub.backend.vehicles.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.enums.VehicleBodyType;
import fr.norsys.renthub.backend.vehicles.enums.VehicleTransmissionType;
import fr.norsys.renthub.backend.vehicles.enums.VehiculeEngineType;
import fr.norsys.renthub.backend.vehicles.service.VehicleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Date;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class VehicleControllerTest {

    @Mock
    private VehicleService vehicleService;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    private VehicleDto vehicleDto;
    private VehicleDto archivedVehicleDto;
    private VehicleDto restoredVehicleDto;
    private Date testDate;

    @BeforeEach
    void setUp() {
        VehicleController vehicleController = new VehicleController(vehicleService);
        mockMvc = MockMvcBuilders.standaloneSetup(vehicleController).build();

        objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();

        testDate = new Date();

        vehicleDto = new VehicleDto(
                1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black",
                5L, 4L, VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L,
                VehicleTransmissionType.AUTOMATIC, 7L, 300L, 1800L, 7000L,
                testDate, testDate, false
        );

        archivedVehicleDto = new VehicleDto(
                1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black",
                5L, 4L, VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L,
                VehicleTransmissionType.AUTOMATIC, 7L, 300L, 1800L, 7000L,
                testDate, testDate, true
        );

        restoredVehicleDto = new VehicleDto(
                1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black",
                5L, 4L, VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L,
                VehicleTransmissionType.AUTOMATIC, 7L, 300L, 1800L, 7000L,
                testDate, testDate, false
        );
    }

    @Test
    void should_save_vehicle() throws Exception {
        when(vehicleService.saveVehicle(vehicleDto)).thenReturn(vehicleDto);
        mockMvc.perform(post("/v1/api/vehicle/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(vehicleDto)))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(content().json(objectMapper.writeValueAsString(vehicleDto)));
    }
    @Test
    void should_return_vehicle_by_id() throws Exception {
        when(vehicleService.getVehicleById(1L)).thenReturn(vehicleDto);

        mockMvc.perform(get("/v1/api/vehicle/1"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().json(objectMapper.writeValueAsString(vehicleDto)));
    }

    @Test
    void should_save_vehicle_successfully() throws Exception {
        when(vehicleService.saveVehicle(any(VehicleDto.class))).thenReturn(vehicleDto);

        mockMvc.perform(post("/v1/api/vehicle/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(vehicleDto)))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.plateNumber").value("ABC-1234"))
                .andExpect(jsonPath("$.brand").value("Toyota"))
                .andExpect(jsonPath("$.model").value(2023L))
                .andExpect(jsonPath("$.isArchived").value(false));

        verify(vehicleService).saveVehicle(any(VehicleDto.class));
    }

    @Test
    void should_save_vehicle_with_minimal_data() throws Exception {
        VehicleDto minimalDto = new VehicleDto();
        minimalDto.setId(2L);
        minimalDto.setPlateNumber("XYZ-5678");
        minimalDto.setBrand("Honda");
        minimalDto.setArchived(false);

        when(vehicleService.saveVehicle(any(VehicleDto.class))).thenReturn(minimalDto);

        mockMvc.perform(post("/v1/api/vehicle/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(minimalDto)))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(2L))
                .andExpect(jsonPath("$.plateNumber").value("XYZ-5678"))
                .andExpect(jsonPath("$.brand").value("Honda"))
                .andExpect(jsonPath("$.isArchived").value(false));

        verify(vehicleService).saveVehicle(any(VehicleDto.class));
    }

    @Test
    void should_save_archived_vehicle() throws Exception {
        when(vehicleService.saveVehicle(any(VehicleDto.class))).thenReturn(archivedVehicleDto);

        mockMvc.perform(post("/v1/api/vehicle/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(archivedVehicleDto)))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.plateNumber").value("ABC-1234"))
                .andExpect(jsonPath("$.isArchived").value(true));

        verify(vehicleService).saveVehicle(any(VehicleDto.class));
    }

    @Test
    void should_handle_save_vehicle_with_empty_body() throws Exception {
        mockMvc.perform(post("/v1/api/vehicle/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(""))
                .andDo(print())
                .andExpect(status().isBadRequest());

        verify(vehicleService, never()).saveVehicle(any(VehicleDto.class));
    }

    @Test
    void should_handle_save_vehicle_without_content_type() throws Exception {
        mockMvc.perform(post("/v1/api/vehicle/save")
                        .content(objectMapper.writeValueAsString(vehicleDto)))
                .andDo(print())
                .andExpect(status().isUnsupportedMediaType());

        verify(vehicleService, never()).saveVehicle(any(VehicleDto.class));
    }

    @Test
    void should_restore_archived_vehicle_successfully() throws Exception {
        Long vehicleId = 1L;
        when(vehicleService.restoreVehicle(vehicleId)).thenReturn(restoredVehicleDto);

        mockMvc.perform(put("/v1/api/vehicle/{id}/restore", vehicleId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.plateNumber").value("ABC-1234"))
                .andExpect(jsonPath("$.brand").value("Toyota"))
                .andExpect(jsonPath("$.model").value(2023L))
                .andExpect(jsonPath("$.isArchived").value(false));

        verify(vehicleService).restoreVehicle(vehicleId);
    }

    @Test
    void should_handle_restore_vehicle_not_found() throws Exception {
        Long vehicleId = 99L;
        when(vehicleService.restoreVehicle(vehicleId))
                .thenThrow(new IllegalArgumentException("Archived vehicle not found with the given ID: " + vehicleId));

        mockMvc.perform(put("/v1/api/vehicle/{id}/restore", vehicleId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isNotFound());

        verify(vehicleService).restoreVehicle(vehicleId);
    }

    @Test
    void should_handle_restore_vehicle_with_invalid_id_format() throws Exception {
        mockMvc.perform(put("/v1/api/vehicle/{id}/restore", "invalid-id")
                        .contentType(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isBadRequest());

        verify(vehicleService, never()).restoreVehicle(any());
    }

    @Test
    void should_restore_vehicle_with_zero_id() throws Exception {
        Long vehicleId = 0L;
        when(vehicleService.restoreVehicle(vehicleId))
                .thenThrow(new IllegalArgumentException("Archived vehicle not found with the given ID: " + vehicleId));

        mockMvc.perform(put("/v1/api/vehicle/{id}/restore", vehicleId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isNotFound());

        verify(vehicleService).restoreVehicle(vehicleId);
    }

    @Test
    void should_restore_vehicle_with_negative_id() throws Exception {
        Long vehicleId = -1L;
        when(vehicleService.restoreVehicle(vehicleId))
                .thenThrow(new IllegalArgumentException("Archived vehicle not found with the given ID: " + vehicleId));

        mockMvc.perform(put("/v1/api/vehicle/{id}/restore", vehicleId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isNotFound());

        verify(vehicleService).restoreVehicle(vehicleId);
    }

    @Test
    void should_restore_vehicle_without_content_type() throws Exception {
        Long vehicleId = 1L;
        when(vehicleService.restoreVehicle(vehicleId)).thenReturn(restoredVehicleDto);

        mockMvc.perform(put("/v1/api/vehicle/{id}/restore", vehicleId))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.isArchived").value(false));

        verify(vehicleService).restoreVehicle(vehicleId);
    }

    @Test
    void should_verify_restore_vehicle_response_structure() throws Exception {
        Long vehicleId = 1L;
        when(vehicleService.restoreVehicle(vehicleId)).thenReturn(restoredVehicleDto);

        mockMvc.perform(put("/v1/api/vehicle/{id}/restore", vehicleId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.plateNumber").exists())
                .andExpect(jsonPath("$.brand").exists())
                .andExpect(jsonPath("$.model").exists())
                .andExpect(jsonPath("$.isArchived").exists())
                .andExpect(jsonPath("$.isArchived").value(false));

        verify(vehicleService).restoreVehicle(vehicleId);
    }
}