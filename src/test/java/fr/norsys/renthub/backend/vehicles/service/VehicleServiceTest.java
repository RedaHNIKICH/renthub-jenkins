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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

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
    private Vehicle vehicle2;
    private VehicleDto vehicleDto2;

    @BeforeEach
    void setUp() {
        vehicleService = new VehicleService(vehicleRepository, modelMapper);

        vehicle = new Vehicle(1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black", 5L, 4L,
                VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L, VehicleTransmissionType.AUTOMATIC,
                7L, 300L, 1800L, 7000L, new Date(), new Date());

        vehicleDto = new VehicleDto(1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black", 5L, 4L,
                VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L, VehicleTransmissionType.AUTOMATIC,
                7L, 300L, 1800L, 7000L, new Date(), new Date());

        vehicle2 = new Vehicle(2L, "XYZ-5678", "Honda", 2022L, "Sedan", 1500L, "White", 4L, 4L,
                VehiculeEngineType.ELECTRIC, VehicleBodyType.SEDAN, 6L, VehicleTransmissionType.MANUAL,
                5L, 250L, 1500L, 6000L, new Date(), new Date());

        vehicleDto2 = new VehicleDto(2L, "XYZ-5678", "Honda", 2022L, "Sedan", 1500L, "White", 4L, 4L,
                VehiculeEngineType.ELECTRIC, VehicleBodyType.SEDAN, 6L, VehicleTransmissionType.MANUAL,
                5L, 250L, 1500L, 6000L, new Date(), new Date());
    }

    @Test
    @DisplayName("Sauvegarder un véhicule - Doit retourner le DTO du véhicule sauvegardé")
    void saveVehicle_shouldReturnSavedVehicleDto() {
        // Given
        when(modelMapper.map(eq(vehicleDto), eq(Vehicle.class))).thenReturn(vehicle);
        when(vehicleRepository.save(vehicle)).thenReturn(vehicle);
        when(modelMapper.map(eq(vehicle), eq(VehicleDto.class))).thenReturn(vehicleDto);

        // When
        VehicleDto saved = vehicleService.saveVehicle(vehicleDto);

        // Then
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
        // Given
        when(vehicleRepository.findAll()).thenReturn(Collections.emptyList());

        // When
        List<Vehicle> actualVehicles = vehicleService.getAllVehicle();

        // Then
        assertNotNull(actualVehicles, "La liste ne devrait pas être null");
        assertTrue(actualVehicles.isEmpty(), "La liste devrait être vide");

        verify(vehicleRepository, times(1)).findAll();
        verifyNoMoreInteractions(vehicleRepository);
        verifyNoInteractions(modelMapper);
    }

    @Test
    @DisplayName("Récupérer tous les véhicules DTO - Doit retourner une liste vide quand aucun véhicule existe")
    void getAllVehicles_shouldReturnEmptyListWhenNoVehicles() {
        // Given
        when(vehicleRepository.findAll()).thenReturn(Collections.emptyList());

        // When
        List<VehicleDto> actualVehicles = vehicleService.getAllVehicles();

        // Then
        assertNotNull(actualVehicles, "La liste ne devrait pas être null");
        assertTrue(actualVehicles.isEmpty(), "La liste devrait être vide");

        verify(vehicleRepository, times(1)).findAll();
        verifyNoMoreInteractions(vehicleRepository);
        verifyNoInteractions(modelMapper);
    }

    @Test
    @DisplayName("Récupérer tous les véhicules DTO - Doit retourner une liste de DTOs quand des véhicules existent")
    void getAllVehicles_shouldReturnListOfVehicleDtos() {
        // Given
        List<Vehicle> vehicles = Arrays.asList(vehicle, vehicle2);
        when(vehicleRepository.findAll()).thenReturn(vehicles);
        when(modelMapper.map(vehicle, VehicleDto.class)).thenReturn(vehicleDto);
        when(modelMapper.map(vehicle2, VehicleDto.class)).thenReturn(vehicleDto2);

        // When
        List<VehicleDto> actualVehicles = vehicleService.getAllVehicles();

        // Then
        assertNotNull(actualVehicles, "La liste ne devrait pas être null");
        assertEquals(2, actualVehicles.size(), "La liste devrait contenir 2 véhicules");

        // Vérifier le premier véhicule
        VehicleDto firstVehicle = actualVehicles.get(0);
        assertEquals(vehicleDto.getId(), firstVehicle.getId());
        assertEquals(vehicleDto.getBrand(), firstVehicle.getBrand());
        assertEquals(vehicleDto.getPlateNumber(), firstVehicle.getPlateNumber());

        // Vérifier le second véhicule
        VehicleDto secondVehicle = actualVehicles.get(1);
        assertEquals(vehicleDto2.getId(), secondVehicle.getId());
        assertEquals(vehicleDto2.getBrand(), secondVehicle.getBrand());
        assertEquals(vehicleDto2.getPlateNumber(), secondVehicle.getPlateNumber());

        verify(vehicleRepository, times(1)).findAll();
        verify(modelMapper, times(1)).map(vehicle, VehicleDto.class);
        verify(modelMapper, times(1)).map(vehicle2, VehicleDto.class);
        verifyNoMoreInteractions(vehicleRepository, modelMapper);
    }

    @Test
    @DisplayName("Récupérer tous les véhicules DTO - Doit retourner une liste avec un seul véhicule")
    void getAllVehicles_shouldReturnListWithSingleVehicle() {
        // Given
        List<Vehicle> vehicles = Arrays.asList(vehicle);
        when(vehicleRepository.findAll()).thenReturn(vehicles);
        when(modelMapper.map(vehicle, VehicleDto.class)).thenReturn(vehicleDto);

        // When
        List<VehicleDto> actualVehicles = vehicleService.getAllVehicles();

        // Then
        assertNotNull(actualVehicles, "La liste ne devrait pas être null");
        assertEquals(1, actualVehicles.size(), "La liste devrait contenir 1 véhicule");

        VehicleDto actualVehicle = actualVehicles.get(0);
        assertEquals(vehicleDto.getId(), actualVehicle.getId());
        assertEquals(vehicleDto.getBrand(), actualVehicle.getBrand());
        assertEquals(vehicleDto.getPlateNumber(), actualVehicle.getPlateNumber());

        verify(vehicleRepository, times(1)).findAll();
        verify(modelMapper, times(1)).map(vehicle, VehicleDto.class);
        verifyNoMoreInteractions(vehicleRepository, modelMapper);
    }
}