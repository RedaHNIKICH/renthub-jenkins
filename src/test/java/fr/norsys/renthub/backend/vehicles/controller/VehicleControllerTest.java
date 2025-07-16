package fr.norsys.renthub.backend.vehicles.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.enums.VehicleBodyType;
import fr.norsys.renthub.backend.vehicles.enums.VehicleTransmissionType;
import fr.norsys.renthub.backend.vehicles.enums.VehiculeEngineType;
import fr.norsys.renthub.backend.vehicles.service.VehicleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class VehicleControllerTest {

    @Mock
    private VehicleService vehicleService;

    private VehicleDto vehicleDto;
    private VehicleDto vehicleDto2;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        VehicleController vehicleController = new VehicleController(vehicleService);
        mockMvc = MockMvcBuilders.standaloneSetup(vehicleController).build();

        vehicleDto = new VehicleDto(1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black", 5L, 4L,
                VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L, VehicleTransmissionType.AUTOMATIC,
                7L, 300L, 1800L, 7000L, new Date(), new Date());

        vehicleDto2 = new VehicleDto(2L, "XYZ-5678", "Honda", 2022L, "Sedan", 1500L, "White", 4L, 4L,
                VehiculeEngineType.ELECTRIC, VehicleBodyType.SEDAN, 6L, VehicleTransmissionType.MANUAL,
                5L, 250L, 1500L, 6000L, new Date(), new Date());
    }

    @Test
    @DisplayName("Sauvegarder un véhicule - Doit retourner le véhicule sauvegardé avec statut 201")
    void should_save_vehicle() throws Exception {
        // Given
        when(vehicleService.saveVehicle(vehicleDto)).thenReturn(vehicleDto);

        // When & Then
        mockMvc.perform(post("/v1/api/vehicle/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(vehicleDto)))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(content().json(objectMapper.writeValueAsString(vehicleDto)));
    }

    @Test
    @DisplayName("Récupérer tous les véhicules - Doit retourner une liste vide avec statut 200")
    void should_return_empty_list_when_no_vehicles() throws Exception {
        // Given
        when(vehicleService.getAllVehicles()).thenReturn(Collections.emptyList());

        // When & Then
        mockMvc.perform(get("/v1/api/vehicle/vehicles")
                        .contentType(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    @DisplayName("Récupérer tous les véhicules - Doit retourner une liste de véhicules avec statut 200")
    void should_return_list_of_vehicles() throws Exception {
        // Given
        List<VehicleDto> vehicles = Arrays.asList(vehicleDto, vehicleDto2);
        when(vehicleService.getAllVehicles()).thenReturn(vehicles);


        mockMvc.perform(get("/v1/api/vehicle/vehicles")
                        .contentType(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].plateNumber").value("ABC-1234"))
                .andExpect(jsonPath("$[0].brand").value("Toyota"))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].plateNumber").value("XYZ-5678"))
                .andExpect(jsonPath("$[1].brand").value("Honda"));
    }

    @Test
    @DisplayName("Récupérer tous les véhicules - Doit retourner une liste avec un seul véhicule")
    void should_return_single_vehicle_list() throws Exception {
        // Given
        List<VehicleDto> vehicles = Arrays.asList(vehicleDto);
        when(vehicleService.getAllVehicles()).thenReturn(vehicles);

        mockMvc.perform(get("/v1/api/vehicle/vehicles")
                        .contentType(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].plateNumber").value("ABC-1234"))
                .andExpect(jsonPath("$[0].brand").value("Toyota"));
    }
}