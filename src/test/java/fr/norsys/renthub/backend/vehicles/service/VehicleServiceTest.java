package fr.norsys.renthub.backend.vehicles.service;

import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.enums.VehicleBodyType;
import fr.norsys.renthub.backend.vehicles.enums.VehicleTransmissionType;
import fr.norsys.renthub.backend.vehicles.enums.VehiculeEngineType;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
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
    private Vehicle archivedVehicle;
    private VehicleDto archivedVehicleDto;
    private Date testDate;

    @BeforeEach
    void setUp() {
        testDate = new Date();

        vehicle = Vehicle.builder()
                .id(1L)
                .plateNumber("ABC-1234")
                .brand("Toyota")
                .model(2023L)
                .type("SUV")
                .annualTax(2000L)
                .color("Black")
                .seatsNumber(5L)
                .doorsNumber(4L)
                .engineType(VehiculeEngineType.HYBRID)
                .bodyType(VehicleBodyType.SUV)
                .fiscalHorsePower(8L)
                .transmissionType(VehicleTransmissionType.AUTOMATIC)
                .consumption(7L)
                .dailyRentalPrice(300L)
                .weeklyRentalPrice(1800L)
                .monthlyRentalPrice(7000L)
                .acquisitionDate(testDate)
                .agencyRegistrationDate(testDate)
                .isArchived(false)
                .build();

        vehicleDto = new VehicleDto(
                1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black",
                5L, 4L, VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L,
                VehicleTransmissionType.AUTOMATIC, 7L, 300L, 1800L, 7000L,
                testDate, testDate, false
        );

        archivedVehicle = Vehicle.builder()
                .id(1L)
                .plateNumber("ABC-1234")
                .brand("Toyota")
                .model(2023L)
                .type("SUV")
                .annualTax(2000L)
                .color("Black")
                .seatsNumber(5L)
                .doorsNumber(4L)
                .engineType(VehiculeEngineType.HYBRID)
                .bodyType(VehicleBodyType.SUV)
                .fiscalHorsePower(8L)
                .transmissionType(VehicleTransmissionType.AUTOMATIC)
                .consumption(7L)
                .dailyRentalPrice(300L)
                .weeklyRentalPrice(1800L)
                .monthlyRentalPrice(7000L)
                .acquisitionDate(testDate)
                .agencyRegistrationDate(testDate)
                .isArchived(true)
                .build();

        archivedVehicleDto = new VehicleDto(
                1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black",
                5L, 4L, VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L,
                VehicleTransmissionType.AUTOMATIC, 7L, 300L, 1800L, 7000L,
                testDate, testDate, true
        );
    }

    @Test
    void should_save_vehicle_successfully() {
        when(modelMapper.map(vehicleDto, Vehicle.class)).thenReturn(vehicle);
        when(vehicleRepository.save(vehicle)).thenReturn(vehicle);
        when(modelMapper.map(vehicle, VehicleDto.class)).thenReturn(vehicleDto);

        VehicleDto result = vehicleService.saveVehicle(vehicleDto);

        assertNotNull(result);
        assertEquals(vehicleDto.getId(), result.getId());
        assertEquals(vehicleDto.getPlateNumber(), result.getPlateNumber());
        assertEquals(vehicleDto.getBrand(), result.getBrand());
        assertFalse(result.isArchived());

        verify(modelMapper).map(vehicleDto, Vehicle.class);
        verify(vehicleRepository).save(vehicle);
        verify(modelMapper).map(vehicle, VehicleDto.class);
    }

    @Test
    void should_save_vehicle_with_null_dto() {
        VehicleDto nullDto = null;
        when(modelMapper.map(nullDto, Vehicle.class)).thenReturn(null);
        when(vehicleRepository.save(null)).thenReturn(null);
        when(modelMapper.map(null, VehicleDto.class)).thenReturn(null);

        VehicleDto result = vehicleService.saveVehicle(nullDto);

        assertNull(result);
        verify(modelMapper).map(nullDto, Vehicle.class);
        verify(vehicleRepository).save(null);
        verify(modelMapper).map(null, VehicleDto.class);
    }

    @Test
    void should_save_vehicle_with_archived_flag_true() {
        VehicleDto archivedDto = new VehicleDto(
                null, "XYZ-5678", "Honda", 2022L, "Sedan", 1500L, "White",
                4L, 4L, VehiculeEngineType.DIESEL, VehicleBodyType.SEDAN, 6L,
                VehicleTransmissionType.MANUAL, 8L, 250L, 1500L, 6000L,
                testDate, testDate, true
        );

        Vehicle archivedVehicleToSave = Vehicle.builder()
                .plateNumber("XYZ-5678")
                .brand("Honda")
                .isArchived(true)
                .build();

        when(modelMapper.map(archivedDto, Vehicle.class)).thenReturn(archivedVehicleToSave);
        when(vehicleRepository.save(archivedVehicleToSave)).thenReturn(archivedVehicleToSave);
        when(modelMapper.map(archivedVehicleToSave, VehicleDto.class)).thenReturn(archivedDto);

        VehicleDto result = vehicleService.saveVehicle(archivedDto);

        assertNotNull(result);
        assertTrue(result.isArchived());
        verify(vehicleRepository).save(archivedVehicleToSave);
    }

    @Test
    void should_restore_archived_vehicle_successfully() {
        Long vehicleId = 1L;
        Vehicle restoredVehicle = Vehicle.builder()
                .id(1L)
                .plateNumber("ABC-1234")
                .brand("Toyota")
                .isArchived(false)
                .build();

        VehicleDto restoredDto = new VehicleDto();
        restoredDto.setId(1L);
        restoredDto.setArchived(false);

        when(vehicleRepository.findByIdAndIsArchivedTrue(vehicleId)).thenReturn(Optional.of(archivedVehicle));
        when(vehicleRepository.save(any(Vehicle.class))).thenReturn(restoredVehicle);
        when(modelMapper.map(restoredVehicle, VehicleDto.class)).thenReturn(restoredDto);

        VehicleDto result = vehicleService.restoreVehicle(vehicleId);

        assertNotNull(result);
        assertFalse(result.isArchived());
        assertEquals(vehicleId, result.getId());
        assertFalse(archivedVehicle.getIsArchived());

        verify(vehicleRepository).findByIdAndIsArchivedTrue(vehicleId);
        verify(vehicleRepository).save(archivedVehicle);
        verify(modelMapper).map(restoredVehicle, VehicleDto.class);
    }

    @Test
    void should_throw_exception_when_archived_vehicle_not_found() {
        Long vehicleId = 99L;
        when(vehicleRepository.findByIdAndIsArchivedTrue(vehicleId)).thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> vehicleService.restoreVehicle(vehicleId)
        );

        assertEquals("Archived vehicle not found with the given ID: " + vehicleId, exception.getMessage());
        verify(vehicleRepository).findByIdAndIsArchivedTrue(vehicleId);
        verify(vehicleRepository, never()).save(any(Vehicle.class));
        verify(modelMapper, never()).map(any(), eq(VehicleDto.class));
    }

    @Test
    void should_throw_exception_when_vehicle_id_is_null() {
        Long vehicleId = null;

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> vehicleService.restoreVehicle(vehicleId)
        );

        assertEquals("Archived vehicle not found with the given ID: " + vehicleId, exception.getMessage());
        verify(vehicleRepository).findByIdAndIsArchivedTrue(vehicleId);
        verify(vehicleRepository, never()).save(any(Vehicle.class));
        verify(modelMapper, never()).map(any(), eq(VehicleDto.class));
    }

    @Test
    void should_throw_exception_when_vehicle_id_is_zero() {
        Long vehicleId = 0L;
        when(vehicleRepository.findByIdAndIsArchivedTrue(vehicleId)).thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> vehicleService.restoreVehicle(vehicleId)
        );

        assertEquals("Archived vehicle not found with the given ID: " + vehicleId, exception.getMessage());
        verify(vehicleRepository).findByIdAndIsArchivedTrue(vehicleId);
    }

    @Test
    void should_throw_exception_when_vehicle_id_is_negative() {
        Long vehicleId = -1L;
        when(vehicleRepository.findByIdAndIsArchivedTrue(vehicleId)).thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> vehicleService.restoreVehicle(vehicleId)
        );

        assertEquals("Archived vehicle not found with the given ID: " + vehicleId, exception.getMessage());
        verify(vehicleRepository).findByIdAndIsArchivedTrue(vehicleId);
    }

    @Test
    void should_restore_vehicle_and_verify_archived_flag_changed() {
        Long vehicleId = 1L;
        Vehicle originalArchivedVehicle = Vehicle.builder()
                .id(1L)
                .plateNumber("ABC-1234")
                .brand("Toyota")
                .isArchived(true)
                .build();

        Vehicle restoredVehicle = Vehicle.builder()
                .id(1L)
                .plateNumber("ABC-1234")
                .brand("Toyota")
                .isArchived(false)
                .build();

        VehicleDto restoredDto = new VehicleDto();
        restoredDto.setId(1L);
        restoredDto.setArchived(false);

        when(vehicleRepository.findByIdAndIsArchivedTrue(vehicleId)).thenReturn(Optional.of(originalArchivedVehicle));
        when(vehicleRepository.save(originalArchivedVehicle)).thenReturn(restoredVehicle);
        when(modelMapper.map(restoredVehicle, VehicleDto.class)).thenReturn(restoredDto);

        VehicleDto result = vehicleService.restoreVehicle(vehicleId);

        assertNotNull(result);
        assertFalse(result.isArchived());
        assertFalse(originalArchivedVehicle.getIsArchived());

        verify(vehicleRepository).findByIdAndIsArchivedTrue(vehicleId);
        verify(vehicleRepository).save(originalArchivedVehicle);
        verify(modelMapper).map(restoredVehicle, VehicleDto.class);
    }

    @Test
    void should_handle_repository_save_failure_gracefully() {
        Long vehicleId = 1L;
        when(vehicleRepository.findByIdAndIsArchivedTrue(vehicleId)).thenReturn(Optional.of(archivedVehicle));
        when(vehicleRepository.save(any(Vehicle.class))).thenThrow(new RuntimeException("Database error"));

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> vehicleService.restoreVehicle(vehicleId)
        );

        assertEquals("Database error", exception.getMessage());
        verify(vehicleRepository).findByIdAndIsArchivedTrue(vehicleId);
        verify(vehicleRepository).save(archivedVehicle);
        verify(modelMapper, never()).map(any(), eq(VehicleDto.class));
    }
}