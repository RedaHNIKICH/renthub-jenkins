package fr.norsys.renthub.backend.vehicles.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.norsys.renthub.backend.maintenances.dto.MaintenanceDto;
import fr.norsys.renthub.backend.maintenances.exceptions.VehicleInMaintenanceException;
import fr.norsys.renthub.backend.maintenances.service.MaintenanceService;
import fr.norsys.renthub.backend.rentals.service.VehicleRentalSyncService;
import fr.norsys.renthub.backend.vehicles.dto.FleetStatisticsDto;
import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.enums.VehicleBodyType;
import fr.norsys.renthub.backend.vehicles.enums.VehicleStatus;
import fr.norsys.renthub.backend.vehicles.enums.VehicleTransmissionType;
import fr.norsys.renthub.backend.vehicles.enums.VehiculeEngineType;
import fr.norsys.renthub.backend.vehicles.exceptions.VehicleNotFoundException;
import fr.norsys.renthub.backend.vehicles.exceptions.VehiclePlateNumberConflictException;
import fr.norsys.renthub.backend.vehicles.service.VehicleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.never;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class VehicleControllerTest {

    @Mock
    private VehicleService vehicleService;

    @Mock
    private VehicleRentalSyncService vehicleRentalSyncService;

    @Mock
    private MaintenanceService maintenanceService;
    @InjectMocks
    private VehicleController vehicleController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    private VehicleDto vehicleDto;
    private VehicleDto vehicleDto2;
    private VehicleDto restoredVehicleDto;
    private Date testDate;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(vehicleController).build();

        objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();

        testDate = new Date();

        vehicleDto = new VehicleDto(
                1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black",
                5L, 4L, VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L,
                VehicleTransmissionType.AUTOMATIC, 7L, 300L, 1800L, 7000L,
                testDate, testDate, VehicleStatus.AVAILABLE
        );

        restoredVehicleDto = new VehicleDto(
                1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black",
                5L, 4L, VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L,
                VehicleTransmissionType.AUTOMATIC, 7L, 300L, 1800L, 7000L,
                testDate, testDate, VehicleStatus.AVAILABLE
        );

        vehicleDto2 = new VehicleDto(2L, "XYZ-5678", "Honda", 2022L, "Sedan", 1500L, "White", 4L, 4L,
                VehiculeEngineType.ELECTRIC, VehicleBodyType.SEDAN, 6L, VehicleTransmissionType.MANUAL,
                5L, 250L, 1500L, 6000L, new Date(), new Date(), VehicleStatus.AVAILABLE);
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
    void should_return_empty_list_when_no_vehicles() throws Exception {
        when(vehicleService.getAllVehicles()).thenReturn(Collections.emptyList());
        mockMvc.perform(get("/v1/api/vehicle/vehicles")
                        .contentType(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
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
    void should_delete_vehicle_by_id() throws Exception {
        mockMvc.perform(delete("/v1/api/vehicle/1"))
                .andDo(print())
                .andExpect(status().isNoContent());

        verify(vehicleService).deleteVehicleById(1L);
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
                .andExpect(jsonPath("$.model").value(2023L));

        verify(vehicleService).saveVehicle(any(VehicleDto.class));
    }

    @Test
    void should_save_vehicle_with_minimal_data() throws Exception {
        VehicleDto minimalDto = new VehicleDto();
        minimalDto.setId(2L);
        minimalDto.setPlateNumber("XYZ-5678");
        minimalDto.setBrand("Honda");

        when(vehicleService.saveVehicle(any(VehicleDto.class))).thenReturn(minimalDto);

        mockMvc.perform(post("/v1/api/vehicle/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(minimalDto)))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(2L))
                .andExpect(jsonPath("$.plateNumber").value("XYZ-5678"))
                .andExpect(jsonPath("$.brand").value("Honda"));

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
                .andExpect(jsonPath("$.model").value(2023L));

        verify(vehicleService).restoreVehicle(vehicleId);
    }

    @Test
    void should_return_single_vehicle_list() throws Exception {
        List<VehicleDto> vehicles = Arrays.asList(vehicleDto);
        when(vehicleService.getAllVehicles()).thenReturn(vehicles);

        mockMvc.perform(get("/v1/api/vehicle/vehicles")
                        .contentType(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[0].plateNumber").value("ABC-1234"))
                .andExpect(jsonPath("$[0].brand").value("Toyota"))
                .andExpect(jsonPath("$[0].model").value(2023L));

        verify(vehicleService).getAllVehicles();
    }

    @Test
    void should_handle_restore_vehicle_not_found() throws Exception {
        Long vehicleId = 99L;
        when(vehicleService.restoreVehicle(vehicleId))
                .thenThrow(new VehicleNotFoundException("Archived vehicle not found with the given ID: " + vehicleId));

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
                .thenThrow(new VehicleNotFoundException("Archived vehicle not found with the given ID: " + vehicleId));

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
                .thenThrow(new VehicleNotFoundException("Archived vehicle not found with the given ID: " + vehicleId));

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
                .andExpect(jsonPath("$.id").value(1L));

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
                .andExpect(jsonPath("$.model").exists());

        verify(vehicleService).restoreVehicle(vehicleId);
    }

    @Test
    void should_upload_images_to_vehicle_successfully() throws Exception {
        Long vehicleId = 1L;

        MockMultipartFile image = new MockMultipartFile(
                "images",
                "image1.png",
                "image/png",
                "dummy content".getBytes()
        );

        mockMvc.perform(MockMvcRequestBuilders.multipart("/v1/api/vehicle/{id}/images", vehicleId)
                        .file(image)
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().string("Images uploaded successfully"));

        verify(vehicleService).addImagesToVehicle(eq(vehicleId), anyList(), eq(null));
    }

    @Test
    void should_archive_vehicle_successfully() throws Exception {
        Long vehicleId = 1L;
        VehicleDto archiveDto = new VehicleDto();
        archiveDto.setId(vehicleId);

        doNothing().when(vehicleService).archiveVehicle(vehicleId);
        doNothing().when(vehicleRentalSyncService).forceSyncVehicleStatus(vehicleId);

        mockMvc.perform(post("/v1/api/vehicle/vehicles/archive")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(archiveDto)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().string("Vehicle archived successfully"));

        verify(vehicleService).archiveVehicle(vehicleId);
        verify(vehicleRentalSyncService).forceSyncVehicleStatus(vehicleId);
    }

    @Test
    void should_return_404_when_vehicle_not_found_for_archive() throws Exception {
        Long vehicleId = 999L;
        VehicleDto archiveDto = new VehicleDto();
        archiveDto.setId(vehicleId);
        doThrow(new VehicleNotFoundException("Vehicle not found with ID " + vehicleId)).when(vehicleService).archiveVehicle(vehicleId);

        mockMvc.perform(post("/v1/api/vehicle/vehicles/archive")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(archiveDto)))
                .andDo(print())
                .andExpect(status().isNotFound());

        verify(vehicleService).archiveVehicle(vehicleId);
    }

    @Test
    void should_update_vehicle_successfully() throws Exception {
        Long vehicleId = 1L;
        VehicleDto updateDto = new VehicleDto(1L, "XYZ-5678", "Honda", 2024L, "Sedan", 1500L, "White", 4L, 4L,
                VehiculeEngineType.ELECTRIC, VehicleBodyType.SEDAN, 6L, VehicleTransmissionType.MANUAL,
                5L, 250L, 1500L, 6000L, testDate, testDate, VehicleStatus.AVAILABLE);

        VehicleDto updatedVehicleDto = new VehicleDto(1L, "XYZ-5678", "Honda", 2024L, "Sedan", 1500L, "White", 4L, 4L,
                VehiculeEngineType.ELECTRIC, VehicleBodyType.SEDAN, 6L, VehicleTransmissionType.MANUAL,
                5L, 250L, 1500L, 6000L, testDate, testDate, VehicleStatus.AVAILABLE);

        when(vehicleService.getVehicleById(vehicleId)).thenReturn(vehicleDto);
        when(vehicleService.updateVehicle(vehicleId, updateDto)).thenReturn(updatedVehicleDto);
        doNothing().when(vehicleRentalSyncService).forceSyncVehicleStatus(vehicleId);

        mockMvc.perform(put("/v1/api/vehicle/{id}", vehicleId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDto)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.plateNumber").exists())
                .andExpect(jsonPath("$.brand").exists())
                .andExpect(jsonPath("$.model").exists())
                .andExpect(jsonPath("$.type").exists())
                .andExpect(jsonPath("$.color").exists());

        verify(vehicleService).updateVehicle(vehicleId, updateDto);
        verify(vehicleRentalSyncService).forceSyncVehicleStatus(vehicleId);
    }

    @Test
    void should_return_true_when_plate_number_exists() throws Exception {
        String plateNumber = "ABC-1234";
        when(vehicleService.isPlateNumberExists(plateNumber)).thenReturn(true);

        mockMvc.perform(get("/v1/api/vehicle/check-plate-number")
                        .param("plateNumber", plateNumber))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().string("true"));

        verify(vehicleService).isPlateNumberExists(plateNumber);
    }

    @Test
    void should_return_false_when_plate_number_does_not_exist() throws Exception {
        String plateNumber = "XYZ-5678";
        when(vehicleService.isPlateNumberExists(plateNumber)).thenReturn(false);

        mockMvc.perform(get("/v1/api/vehicle/check-plate-number")
                        .param("plateNumber", plateNumber))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().string("false"));

        verify(vehicleService).isPlateNumberExists(plateNumber);
    }

    @Test
    void should_handle_empty_plate_number() throws Exception {
        String plateNumber = "";
        when(vehicleService.isPlateNumberExists(plateNumber)).thenReturn(false);

        mockMvc.perform(get("/v1/api/vehicle/check-plate-number")
                        .param("plateNumber", plateNumber))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().string("false"));

        verify(vehicleService).isPlateNumberExists(plateNumber);
    }

    @Test
    void should_handle_plate_number_with_spaces() throws Exception {
        String plateNumber = "  ABC-1234  ";
        when(vehicleService.isPlateNumberExists(plateNumber)).thenReturn(true);

        mockMvc.perform(get("/v1/api/vehicle/check-plate-number")
                        .param("plateNumber", plateNumber))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().string("true"));

        verify(vehicleService).isPlateNumberExists(plateNumber);
    }

    @Test
    void should_return_true_when_plate_number_exists_for_other_vehicle() throws Exception {
        String plateNumber = "ABC-1234";
        Long vehicleId = 1L;
        when(vehicleService.isPlateNumberExistsForOtherVehicle(plateNumber, vehicleId)).thenReturn(true);

        mockMvc.perform(get("/v1/api/vehicle/check-plate-number/{vehicleId}", vehicleId)
                        .param("plateNumber", plateNumber))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().string("true"));

        verify(vehicleService).isPlateNumberExistsForOtherVehicle(plateNumber, vehicleId);
    }

    @Test
    void should_return_false_when_plate_number_does_not_exist_for_other_vehicle() throws Exception {
        String plateNumber = "XYZ-5678";
        Long vehicleId = 1L;
        when(vehicleService.isPlateNumberExistsForOtherVehicle(plateNumber, vehicleId)).thenReturn(false);

        mockMvc.perform(get("/v1/api/vehicle/check-plate-number/{vehicleId}", vehicleId)
                        .param("plateNumber", plateNumber))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().string("false"));

        verify(vehicleService).isPlateNumberExistsForOtherVehicle(plateNumber, vehicleId);
    }

    @Test
    void should_handle_empty_plate_number_for_other_vehicle() throws Exception {
        String plateNumber = "";
        Long vehicleId = 1L;
        when(vehicleService.isPlateNumberExistsForOtherVehicle(plateNumber, vehicleId)).thenReturn(false);

        mockMvc.perform(get("/v1/api/vehicle/check-plate-number/{vehicleId}", vehicleId)
                        .param("plateNumber", plateNumber))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().string("false"));

        verify(vehicleService).isPlateNumberExistsForOtherVehicle(plateNumber, vehicleId);
    }

    @Test
    void should_handle_invalid_vehicle_id_format() throws Exception {
        String plateNumber = "ABC-1234";

        mockMvc.perform(get("/v1/api/vehicle/check-plate-number/{vehicleId}", "invalid-id")
                        .param("plateNumber", plateNumber))
                .andDo(print())
                .andExpect(status().isBadRequest());

        verify(vehicleService, never()).isPlateNumberExistsForOtherVehicle(any(), any());
    }

    @Test
    void should_handle_zero_vehicle_id() throws Exception {
        String plateNumber = "ABC-1234";
        Long vehicleId = 0L;
        when(vehicleService.isPlateNumberExistsForOtherVehicle(plateNumber, vehicleId)).thenReturn(false);

        mockMvc.perform(get("/v1/api/vehicle/check-plate-number/{vehicleId}", vehicleId)
                        .param("plateNumber", plateNumber))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().string("false"));

        verify(vehicleService).isPlateNumberExistsForOtherVehicle(plateNumber, vehicleId);
    }

    @Test
    void should_handle_negative_vehicle_id() throws Exception {
        String plateNumber = "ABC-1234";
        Long vehicleId = -1L;
        when(vehicleService.isPlateNumberExistsForOtherVehicle(plateNumber, vehicleId)).thenReturn(false);

        mockMvc.perform(get("/v1/api/vehicle/check-plate-number/{vehicleId}", vehicleId)
                        .param("plateNumber", plateNumber))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().string("false"));

        verify(vehicleService).isPlateNumberExistsForOtherVehicle(plateNumber, vehicleId);
    }

    @Test
    void should_handle_plate_number_with_spaces_for_other_vehicle() throws Exception {
        String plateNumber = "  ABC-1234  ";
        Long vehicleId = 1L;
        when(vehicleService.isPlateNumberExistsForOtherVehicle(plateNumber, vehicleId)).thenReturn(true);

        mockMvc.perform(get("/v1/api/vehicle/check-plate-number/{vehicleId}", vehicleId)
                        .param("plateNumber", plateNumber))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().string("true"));

        verify(vehicleService).isPlateNumberExistsForOtherVehicle(plateNumber, vehicleId);
    }

    @Test
    void should_verify_plate_number_check_response_structure() throws Exception {
        String plateNumber = "ABC-1234";
        when(vehicleService.isPlateNumberExists(plateNumber)).thenReturn(true);

        mockMvc.perform(get("/v1/api/vehicle/check-plate-number")
                        .param("plateNumber", plateNumber))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isBoolean());

        verify(vehicleService).isPlateNumberExists(plateNumber);
    }

    @Test
    void should_verify_plate_number_check_for_other_vehicle_response_structure() throws Exception {
        String plateNumber = "ABC-1234";
        Long vehicleId = 1L;
        when(vehicleService.isPlateNumberExistsForOtherVehicle(plateNumber, vehicleId)).thenReturn(false);

        mockMvc.perform(get("/v1/api/vehicle/check-plate-number/{vehicleId}", vehicleId)
                        .param("plateNumber", plateNumber))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isBoolean());

        verify(vehicleService).isPlateNumberExistsForOtherVehicle(plateNumber, vehicleId);
    }

    @Test
    void shouldReturnArchivedVehicles() throws Exception {
        VehicleDto v1 = new VehicleDto();
        v1.setId(1L);
        v1.setPlateNumber("AB-123-CD");

        VehicleDto v2 = new VehicleDto();
        v2.setId(2L);
        v2.setPlateNumber("EF-456-GH");

        List<VehicleDto> archivedVehicles = Arrays.asList(v1, v2);
        when(vehicleService.getArchivedVehicles()).thenReturn(archivedVehicles);

        mockMvc.perform(get("/v1/api/vehicle/archived")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].plateNumber").value("AB-123-CD"))
                .andExpect(jsonPath("$[1].plateNumber").value("EF-456-GH"));
    }

    @Test
    void should_return_current_vehicles_successfully() throws Exception {
        List<VehicleDto> currentVehicles = Arrays.asList(vehicleDto, vehicleDto2);
        when(vehicleService.getCurrentVehicles()).thenReturn(currentVehicles);

        mockMvc.perform(get("/v1/api/vehicle/current")
                        .contentType(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].plateNumber").value("ABC-1234"))
                .andExpect(jsonPath("$[0].brand").value("Toyota"))
                .andExpect(jsonPath("$[1].plateNumber").value("XYZ-5678"))
                .andExpect(jsonPath("$[1].brand").value("Honda"));

        verify(vehicleService).getCurrentVehicles();
    }

    @Test
    void should_return_empty_list_when_no_current_vehicles_exist() throws Exception {
        when(vehicleService.getCurrentVehicles()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/v1/api/vehicle/current")
                        .contentType(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(vehicleService).getCurrentVehicles();
    }

    @Test
    void should_return_fleet_vehicle_count() throws Exception {
        Long expectedCount = 5L;
        when(vehicleService.getFleetVehicleCount()).thenReturn(expectedCount);

        mockMvc.perform(get("/v1/api/vehicle/fleet/count")
                        .contentType(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().string("5"));

        verify(vehicleService).getFleetVehicleCount();
    }

    @Test
    void should_return_total_vehicles_count() throws Exception {
        Long expectedCount = 8L;
        when(vehicleService.getTotalVehiclesCount()).thenReturn(expectedCount);

        mockMvc.perform(get("/v1/api/vehicle/total")
                        .contentType(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().string("8"));

        verify(vehicleService).getTotalVehiclesCount();
    }

    @Test
    void should_return_vehicle_count_by_status() throws Exception {
        VehicleStatus status = VehicleStatus.AVAILABLE;
        Long expectedCount = 3L;
        when(vehicleService.getVehicleCountByStatus(status)).thenReturn(expectedCount);

        mockMvc.perform(get("/v1/api/vehicle/fleet/count/status/{status}", status)
                        .contentType(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().string("3"));

        verify(vehicleService).getVehicleCountByStatus(status);
    }

    @Test
    void should_return_fleet_statistics() throws Exception {
        FleetStatisticsDto statistics = FleetStatisticsDto.builder()
                .totalVehicles(10L)
                .availableVehicles(6L)
                .rentedVehicles(3L)
                .maintenanceVehicles(1L)
                .archivedVehicles(2L)
                .build();

        when(vehicleService.getFleetStatistics()).thenReturn(statistics);

        mockMvc.perform(get("/v1/api/vehicle/fleet/statistics")
                        .contentType(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.totalVehicles").value(10))
                .andExpect(jsonPath("$.availableVehicles").value(6))
                .andExpect(jsonPath("$.rentedVehicles").value(3))
                .andExpect(jsonPath("$.maintenanceVehicles").value(1))
                .andExpect(jsonPath("$.archivedVehicles").value(2));

        verify(vehicleService).getFleetStatistics();
    }

    @Test
    void should_handle_invalid_status_format() throws Exception {
        mockMvc.perform(get("/v1/api/vehicle/fleet/count/status/{status}", "INVALID_STATUS")
                        .contentType(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isBadRequest());

        verify(vehicleService, never()).getVehicleCountByStatus(any());
    }
@Test
void should_update_vehicle_with_same_plate_number() throws Exception {
    Long vehicleId = 1L;
    VehicleDto updateDto = new VehicleDto(1L, "ABC-1234", "Toyota", 2025L, "SUV", 2500L, "Red", 7L, 5L,
            VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 10L, VehicleTransmissionType.AUTOMATIC,
            8L, 400L, 2000L, 8000L, testDate, testDate, VehicleStatus.AVAILABLE);

    VehicleDto updatedVehicleDto = new VehicleDto(1L, "ABC-1234", "Toyota", 2025L, "SUV", 2500L, "Red", 7L, 5L,
            VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 10L, VehicleTransmissionType.AUTOMATIC,
            8L, 400L, 2000L, 8000L, testDate, testDate, VehicleStatus.AVAILABLE);

    when(vehicleService.getVehicleById(vehicleId)).thenReturn(vehicleDto);
    when(vehicleService.updateVehicle(vehicleId, updateDto)).thenReturn(updatedVehicleDto);
    doNothing().when(vehicleRentalSyncService).forceSyncVehicleStatus(vehicleId);

    mockMvc.perform(put("/v1/api/vehicle/{id}", vehicleId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(updateDto)))
            .andDo(print())
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").value(1L))
            .andExpect(jsonPath("$.plateNumber").value("ABC-1234"))
            .andExpect(jsonPath("$.brand").value("Toyota"))
            .andExpect(jsonPath("$.model").value(2025L))
            .andExpect(jsonPath("$.color").value("Red"));

    verify(vehicleService).updateVehicle(vehicleId, updateDto);
    verify(vehicleRentalSyncService).forceSyncVehicleStatus(vehicleId);
}

@Test
void should_handle_update_vehicle_not_found() throws Exception {
    Long vehicleId = 999L;
    VehicleDto updateDto = new VehicleDto(999L, "XYZ-5678", "Honda", 2024L, "Sedan", 1500L, "White", 4L, 4L,
            VehiculeEngineType.ELECTRIC, VehicleBodyType.SEDAN, 6L, VehicleTransmissionType.MANUAL,
            5L, 250L, 1500L, 6000L, testDate, testDate, VehicleStatus.AVAILABLE);

    when(vehicleService.getVehicleById(vehicleId))
            .thenThrow(new VehicleNotFoundException("Vehicle with ID " + vehicleId + " not found"));

    mockMvc.perform(put("/v1/api/vehicle/{id}", vehicleId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(updateDto)))
            .andDo(print())
            .andExpect(status().isBadRequest());

    verify(vehicleService).getVehicleById(vehicleId);
    verify(vehicleService, never()).updateVehicle(any(), any());
}

@Test
void should_handle_update_vehicle_plate_number_conflict() throws Exception {
    Long vehicleId = 1L;
    VehicleDto updateDto = new VehicleDto(1L, "XYZ-5678", "Honda", 2024L, "Sedan", 1500L, "White", 4L, 4L,
            VehiculeEngineType.ELECTRIC, VehicleBodyType.SEDAN, 6L, VehicleTransmissionType.MANUAL,
            5L, 250L, 1500L, 6000L, testDate, testDate, VehicleStatus.AVAILABLE);

    when(vehicleService.getVehicleById(vehicleId)).thenReturn(vehicleDto);
    when(vehicleService.updateVehicle(vehicleId, updateDto))
            .thenThrow(new VehiclePlateNumberConflictException("Vehicle with plate number XYZ-5678 already exists"));

    mockMvc.perform(put("/v1/api/vehicle/{id}", vehicleId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(updateDto)))
            .andDo(print())
            .andExpect(status().isBadRequest());

    verify(vehicleService).updateVehicle(vehicleId, updateDto);
}

@Test
void should_handle_update_vehicle_with_invalid_id_format() throws Exception {
    VehicleDto updateDto = new VehicleDto(1L, "XYZ-5678", "Honda", 2024L, "Sedan", 1500L, "White", 4L, 4L,
            VehiculeEngineType.ELECTRIC, VehicleBodyType.SEDAN, 6L, VehicleTransmissionType.MANUAL,
            5L, 250L, 1500L, 6000L, testDate, testDate, VehicleStatus.AVAILABLE);

    mockMvc.perform(put("/v1/api/vehicle/{id}", "invalid-id")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(updateDto)))
            .andDo(print())
            .andExpect(status().isBadRequest());

    verify(vehicleService, never()).updateVehicle(any(), any());
}

@Test
void should_handle_update_vehicle_with_empty_body() throws Exception {
    Long vehicleId = 1L;

    mockMvc.perform(put("/v1/api/vehicle/{id}", vehicleId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(""))
            .andDo(print())
            .andExpect(status().isBadRequest());

    verify(vehicleService, never()).updateVehicle(any(), any());
}

@Test
void should_handle_update_vehicle_without_content_type() throws Exception {
    Long vehicleId = 1L;
    VehicleDto updateDto = new VehicleDto(1L, "XYZ-5678", "Honda", 2024L, "Sedan", 1500L, "White", 4L, 4L,
            VehiculeEngineType.ELECTRIC, VehicleBodyType.SEDAN, 6L, VehicleTransmissionType.MANUAL,
            5L, 250L, 1500L, 6000L, testDate, testDate, VehicleStatus.AVAILABLE);

    mockMvc.perform(put("/v1/api/vehicle/{id}", vehicleId)
                    .content(objectMapper.writeValueAsString(updateDto)))
            .andDo(print())
            .andExpect(status().isUnsupportedMediaType());

    verify(vehicleService, never()).updateVehicle(any(), any());
}

@Test
void should_verify_update_vehicle_response_structure() throws Exception {
    Long vehicleId = 1L;
    VehicleDto updateDto = new VehicleDto(1L, "XYZ-5678", "Honda", 2024L, "Sedan", 1500L, "White", 4L, 4L,
            VehiculeEngineType.ELECTRIC, VehicleBodyType.SEDAN, 6L, VehicleTransmissionType.MANUAL,
            5L, 250L, 1500L, 6000L, testDate, testDate, VehicleStatus.AVAILABLE);

    VehicleDto updatedVehicleDto = new VehicleDto(1L, "XYZ-5678", "Honda", 2024L, "Sedan", 1500L, "White", 4L, 4L,
            VehiculeEngineType.ELECTRIC, VehicleBodyType.SEDAN, 6L, VehicleTransmissionType.MANUAL,
            5L, 250L, 1500L, 6000L, testDate, testDate, VehicleStatus.AVAILABLE);

    when(vehicleService.getVehicleById(vehicleId)).thenReturn(vehicleDto);
    when(vehicleService.updateVehicle(vehicleId, updateDto)).thenReturn(updatedVehicleDto);
    doNothing().when(vehicleRentalSyncService).forceSyncVehicleStatus(vehicleId);

    mockMvc.perform(put("/v1/api/vehicle/{id}", vehicleId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(updateDto)))
            .andDo(print())
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").exists())
            .andExpect(jsonPath("$.plateNumber").exists())
            .andExpect(jsonPath("$.brand").exists())
            .andExpect(jsonPath("$.model").exists())
            .andExpect(jsonPath("$.type").exists())
            .andExpect(jsonPath("$.color").exists());

    verify(vehicleService).updateVehicle(vehicleId, updateDto);
    verify(vehicleRentalSyncService).forceSyncVehicleStatus(vehicleId);
}
    @Test
    void should_update_vehicle_with_minimal_data() throws Exception {
        Long vehicleId = 1L;
        VehicleDto updateDto = new VehicleDto();
        updateDto.setId(1L);
        updateDto.setPlateNumber("ABC-1234");
        updateDto.setBrand("Toyota");

        VehicleDto updatedVehicleDto = new VehicleDto();
        updatedVehicleDto.setId(1L);
        updatedVehicleDto.setPlateNumber("ABC-1234");
        updatedVehicleDto.setBrand("Toyota");

        when(vehicleService.updateVehicle(vehicleId, updateDto)).thenReturn(updatedVehicleDto);

        mockMvc.perform(put("/v1/api/vehicle/{id}", vehicleId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDto)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.plateNumber").value("ABC-1234"))
                .andExpect(jsonPath("$.brand").value("Toyota"));

        verify(vehicleService).updateVehicle(vehicleId, updateDto);
    }

    @Test
    @DisplayName("Should validate vehicle for rental successfully")
    @WithMockUser(roles = "USER")
    void shouldValidateVehicleForRentalSuccessfully() throws Exception {
        Long vehicleId = 1L;

        doNothing().when(maintenanceService).validateVehicleAvailableForRental(vehicleId);

        mockMvc.perform(get("/v1/api/vehicle/{vehicleId}/validate-for-rental", vehicleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.blocked_by_maintenance").value(false));

        verify(maintenanceService, times(1)).validateVehicleAvailableForRental(vehicleId);
    }

    @Test
    @DisplayName("Should return blocked when vehicle in maintenance")
    @WithMockUser(roles = "USER")
    void shouldReturnBlockedWhenVehicleInMaintenance() throws Exception {
        Long vehicleId = 1L;
        List<MaintenanceDto> activeMaintenances = Arrays.asList(
                MaintenanceDto.builder().id(1L).name("Active Maintenance").build()
        );

        doThrow(new VehicleInMaintenanceException("Vehicle in maintenance"))
                .when(maintenanceService).validateVehicleAvailableForRental(vehicleId);
        when(maintenanceService.getActiveMaintenancesForVehicle(vehicleId))
                .thenReturn(activeMaintenances);

        mockMvc.perform(get("/v1/api/vehicle/{vehicleId}/validate-for-rental", vehicleId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.available").value(false))
                .andExpect(jsonPath("$.blocked_by_maintenance").value(true))
                .andExpect(jsonPath("$.maintenance_count").value(1));
    }

    @Test
    @DisplayName("Should sync vehicle maintenance status successfully - ADMIN")
    @WithMockUser(roles = "ADMIN")
    void shouldSyncVehicleMaintenanceStatusSuccessfully() throws Exception {
        Long vehicleId = 1L;
        VehicleDto vehicleBefore = VehicleDto.builder().id(vehicleId)
                .status(VehicleStatus.AVAILABLE).build();
        VehicleDto vehicleAfter = VehicleDto.builder().id(vehicleId)
                .status(VehicleStatus.MAINTENANCE).build();

        when(vehicleService.getVehicleById(vehicleId))
                .thenReturn(vehicleBefore)
                .thenReturn(vehicleAfter);
        doNothing().when(vehicleService).recalculateVehicleStatus(vehicleId);

        mockMvc.perform(post("/v1/api/vehicle/{vehicleId}/sync-maintenance-status", vehicleId)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.status_changed").value(true))
                .andExpect(jsonPath("$.status_before").value("AVAILABLE"))
                .andExpect(jsonPath("$.status_after").value("MAINTENANCE"));

        verify(vehicleService, times(1)).recalculateVehicleStatus(vehicleId);
    }
}