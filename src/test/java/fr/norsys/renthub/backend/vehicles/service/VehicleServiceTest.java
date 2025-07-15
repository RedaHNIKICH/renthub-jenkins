package fr.norsys.renthub.backend.vehicles.service;

import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.enums.VehicleBodyType;
import fr.norsys.renthub.backend.vehicles.enums.VehicleTransmissionType;
import fr.norsys.renthub.backend.vehicles.enums.VehiculeEngineType;
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import fr.norsys.renthub.backend.vehicles.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;


@ExtendWith(MockitoExtension.class)
class VehicleServiceTest {

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private ModelMapper modelMapper;

    @InjectMocks
    private VehicleService vehicleService;

    private Vehicle vehicle;
    private VehicleDto vehicleDto;
    private Date now;

    @BeforeEach
    void setUp() {
        vehicleService = new VehicleService(vehicleRepository, modelMapper);
        vehicle = new Vehicle(1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black", 5L, 4L, VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L, VehicleTransmissionType.AUTOMATIC, 7L, 300L, 1800L, 7000L, new Date(), new Date());
        vehicleDto = new VehicleDto(1L,"ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black", 5L, 4L, VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L, VehicleTransmissionType.AUTOMATIC, 7L, 300L, 1800L, 7000L, new Date(), new Date());
    }

    @Test
    @DisplayName("Sauvegarder un véhicule - Doit retourner le DTO du véhicule sauvegardé")
    void saveVehicle_shouldReturnSavedVehicleDto() {

        when(modelMapper.map(eq(vehicleDto), eq(Vehicle.class))).thenReturn(vehicle);
        when(vehicleRepository.save(vehicle)).thenReturn(vehicle);
        when(modelMapper.map(eq(vehicle), eq(VehicleDto.class))).thenReturn(vehicleDto);


        VehicleDto saved = vehicleService.saveVehicle(vehicleDto);
        assertNotNull(saved);
        verify(vehicleRepository).save(vehicle);

        assertNotNull(saved, "Le véhicule sauvegardé ne devrait pas être null");
        assertEquals(vehicleDto.getId(), saved.getId(), "L'ID ne correspond pas");
        assertEquals(vehicleDto.getBrand(), saved.getBrand(), "La marque ne correspond pas");
        assertEquals(vehicleDto.getPlateNumber(), saved.getPlateNumber(), "La plaque ne correspond pas");

        verify(modelMapper, times(1)).map(vehicleDto, Vehicle.class);
        verify(vehicleRepository, times(1)).save(vehicle);
        verify(modelMapper, times(1)).map(vehicle, VehicleDto.class);
    }



    @Test
    @DisplayName("Récupérer tous les véhicules - Doit retourner une liste vide quand aucun véhicule existe")
    void getAllVehicle_shouldReturnEmptyListWhenNoVehicles() {

        when(vehicleRepository.findAll()).thenReturn(Collections.emptyList());


        List<Vehicle> actualVehicles = vehicleService.getAllVehicle();


        assertNotNull(actualVehicles, "La liste ne devrait pas être null");
        assertTrue(actualVehicles.isEmpty(), "La liste devrait être vide");

        verify(vehicleRepository, times(1)).findAll();
        verifyNoMoreInteractions(vehicleRepository);
        verifyNoInteractions(modelMapper);
    }
}

