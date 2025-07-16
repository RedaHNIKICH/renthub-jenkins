package fr.norsys.renthub.backend.vehicles.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.enums.VehicleBodyType;
import fr.norsys.renthub.backend.vehicles.enums.VehicleTransmissionType;
import fr.norsys.renthub.backend.vehicles.enums.VehiculeEngineType;
import fr.norsys.renthub.backend.vehicles.service.VehicleService;
import java.util.Date;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import java.util.Date;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
    @WithMockUser(username = "admin", roles = {"ADMIN", "GERANT"})
    void should_uploadVehicleImages_Success() throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "images",
                "car_front.png",
                "image/png",
                "test image content".getBytes()
        );


        doNothing().when(vehicleService).addImagesToVehicle(anyLong(), any(), anyString());


        mockMvc.perform(multipart("/v1/api/vehicle/1/images")
                        .file(file)
                        .param("type", "avant"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().string("Images ajoutées avec succès"));
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN", "GERANT"})
    void should_uploadVehicleImages_Failure() throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "images",
                "car_front.png",
                "image/png",
                "test image content".getBytes()
        );


        doThrow(new RuntimeException("Vehicle not found"))
                .when(vehicleService).addImagesToVehicle(anyLong(), any(), anyString());


        mockMvc.perform(multipart("/v1/api/vehicle/1/images")
                        .file(file)
                        .param("type", "avant"))
                .andDo(print())
                .andExpect(status().isInternalServerError())
                .andExpect(content().string("Erreur lors de l'ajout des images : Vehicle not found"));
    }
}

