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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;

import java.util.Date;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;


@ExtendWith(MockitoExtension.class)
class VehicleControllerTest {

    @Mock
    private VehicleService vehicleService;
    private VehicleDto vehicleDto;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        VehicleController vehicleController = new VehicleController(vehicleService);
        mockMvc = MockMvcBuilders.standaloneSetup(vehicleController).build();
        vehicleDto = new VehicleDto(1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black", 5L, 4L, VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L, VehicleTransmissionType.AUTOMATIC, 7L, 300L, 1800L, 7000L, new Date(), new Date());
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
    void should_delete_vehicle_by_id() throws Exception {
        mockMvc.perform(delete("/v1/api/vehicle/1"))
                .andDo(print())
                .andExpect(status().isNoContent());
    }
}
