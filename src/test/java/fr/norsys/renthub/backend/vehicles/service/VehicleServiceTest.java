package fr.norsys.renthub.backend.vehicles.service;

import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.enums.VehicleBodyType;
import fr.norsys.renthub.backend.vehicles.enums.VehicleTransmissionType;
import fr.norsys.renthub.backend.vehicles.enums.VehiculeEngineType;
import fr.norsys.renthub.backend.vehicles.exceptions.VehicleNotFoundException;
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import fr.norsys.renthub.backend.vehicles.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;


import java.util.Date;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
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
    @BeforeEach
    void setUp() {
         vehicleService = new VehicleService(vehicleRepository, modelMapper);
         vehicle = new Vehicle(1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black", 5L, 4L, VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L, VehicleTransmissionType.AUTOMATIC, 7L, 300L, 1800L, 7000L, new Date(), new Date());
         vehicleDto = new VehicleDto(1L,"ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black", 5L, 4L, VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L, VehicleTransmissionType.AUTOMATIC, 7L, 300L, 1800L, 7000L, new Date(), new Date());
    }
    @Test
     void should_save_vehicle() {
        when(modelMapper.map(eq(vehicleDto), eq(Vehicle.class))).thenReturn(vehicle);
        when(vehicleRepository.save(vehicle)).thenReturn(vehicle);
        when(modelMapper.map(eq(vehicle), eq(VehicleDto.class))).thenReturn(vehicleDto);
        VehicleDto saved = vehicleService.saveVehicle(vehicleDto);
        assertNotNull(saved);
        verify(vehicleRepository).save(vehicle);
    }

    @Test
    void should_return_vehicleDto_when_vehicle_exists() {
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        when(modelMapper.map(eq(vehicle), eq(VehicleDto.class))).thenReturn(vehicleDto);
        VehicleDto result = vehicleService.getVehicleById(1L);
        assertNotNull(result);
        assertEquals(vehicleDto.getId(), result.getId());
        verify(vehicleRepository).findById(1L);
    }
    @Test
    void should_throw_exception_when_vehicle_not_found() {
        when(vehicleRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(VehicleNotFoundException.class, () -> vehicleService.getVehicleById(999L));
    }
    @Test
    void should_delete_vehicle_when_exists() {
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        vehicleService.deleteVehicleById(1L);
        verify(vehicleRepository).delete(vehicle);
    }
    @Test
    void should_throw_exception_when_deleting_non_existing_vehicle() {
        when(vehicleRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(VehicleNotFoundException.class, () -> vehicleService.deleteVehicleById(999L));
    }
}
