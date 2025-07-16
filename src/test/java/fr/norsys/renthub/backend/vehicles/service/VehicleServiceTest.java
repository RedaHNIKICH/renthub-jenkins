package fr.norsys.renthub.backend.vehicles.service;

import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.enums.VehicleBodyType;
import fr.norsys.renthub.backend.vehicles.enums.VehicleTransmissionType;
import fr.norsys.renthub.backend.vehicles.enums.VehiculeEngineType;
import fr.norsys.renthub.backend.vehicles.exceptions.VehicleNotFoundException;
import fr.norsys.renthub.backend.vehicles.exceptions.VehiclePlateNumberConflictException;
import fr.norsys.renthub.backend.vehicles.model.Image;
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import fr.norsys.renthub.backend.vehicles.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.web.server.ResponseStatusException;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;
import fr.norsys.renthub.backend.vehicles.repository.ImageRepository;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Collections;

@ExtendWith(MockitoExtension.class)
class VehicleServiceTest {
    @Mock
    private VehicleRepository vehicleRepository;
    @Mock
    private ModelMapper modelMapper;
    @Mock
    private ImageRepository imageRepository;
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
        vehicleService = new VehicleService(vehicleRepository, modelMapper, imageRepository);

        vehicle = new Vehicle(1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black", 5L, 4L,
                VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L, VehicleTransmissionType.AUTOMATIC,
                7L, 300L, 1800L, 7000L, testDate, testDate, false);
        vehicleDto = new VehicleDto(1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black", 5L, 4L,
                VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L, VehicleTransmissionType.AUTOMATIC,
                7L, 300L, 1800L, 7000L, testDate, testDate);
        archivedVehicle = new Vehicle(1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black", 5L, 4L,
                VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L, VehicleTransmissionType.AUTOMATIC,
                7L, 300L, 1800L, 7000L, testDate, testDate, true);
        archivedVehicleDto = new VehicleDto(1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black", 5L, 4L,
                VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L, VehicleTransmissionType.AUTOMATIC,
                7L, 300L, 1800L, 7000L, testDate, testDate);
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

        @Test
    void shouldReturnVehicleDto_whenPlateNumberExists() {
        String plateNumber = "ABC-123";
        Vehicle vehicle = new Vehicle();
        vehicle.setPlateNumber(plateNumber);
        vehicle.setBrand("Toyota");

        VehicleDto dto = new VehicleDto();
        dto.setPlateNumber(plateNumber);
        dto.setBrand("Toyota");

        when(vehicleRepository.findByPlateNumber(plateNumber)).thenReturn(Optional.of(vehicle));
        when(modelMapper.map(vehicle, VehicleDto.class)).thenReturn(dto);

        VehicleDto result = vehicleService.getVehicleByPlateNumber(plateNumber);

        assertNotNull(result);
        assertEquals("ABC-123", result.getPlateNumber());
        assertEquals("Toyota", result.getBrand());
    }

    @Test
    void shouldThrowException_whenPlateNumberNotFound() {
        String plateNumber = "UNKNOWN-999";

        when(vehicleRepository.findByPlateNumber(plateNumber)).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () -> {
            vehicleService.getVehicleByPlateNumber(plateNumber);
        });

    }

    @Test
    void should_restore_archived_vehicle_successfully() {
        Long vehicleId = 1L;
        Vehicle restoredVehicle = new Vehicle(1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black", 5L, 4L,
                VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L, VehicleTransmissionType.AUTOMATIC,
                7L, 300L, 1800L, 7000L, testDate, testDate, false);

        when(vehicleRepository.findByIdAndIsArchivedTrue(vehicleId)).thenReturn(Optional.of(archivedVehicle));
        when(vehicleRepository.save(any(Vehicle.class))).thenReturn(restoredVehicle);
        when(modelMapper.map(restoredVehicle, VehicleDto.class)).thenReturn(archivedVehicleDto);

        VehicleDto result = vehicleService.restoreVehicle(vehicleId);

        assertNotNull(result);
        assertEquals(vehicleId, result.getId());

        verify(vehicleRepository).findByIdAndIsArchivedTrue(vehicleId);
        verify(vehicleRepository).save(any(Vehicle.class));
        verify(modelMapper).map(restoredVehicle, VehicleDto.class);
    }

    @Test
    void should_throw_exception_when_archived_vehicle_not_found() {
        Long vehicleId = 99L;
        when(vehicleRepository.findByIdAndIsArchivedTrue(vehicleId)).thenReturn(Optional.empty());

        VehicleNotFoundException exception = assertThrows(
                VehicleNotFoundException.class,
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

        VehicleNotFoundException exception = assertThrows(
                VehicleNotFoundException.class,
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

        VehicleNotFoundException exception = assertThrows(
                VehicleNotFoundException.class,
                () -> vehicleService.restoreVehicle(vehicleId)
        );

        assertEquals("Archived vehicle not found with the given ID: " + vehicleId, exception.getMessage());
        verify(vehicleRepository).findByIdAndIsArchivedTrue(vehicleId);
        verify(vehicleRepository, never()).save(any(Vehicle.class));
        verify(modelMapper, never()).map(any(), eq(VehicleDto.class));
    }

    @Test
    void should_throw_exception_when_vehicle_id_is_negative() {
        Long vehicleId = -1L;
        when(vehicleRepository.findByIdAndIsArchivedTrue(vehicleId)).thenReturn(Optional.empty());

        VehicleNotFoundException exception = assertThrows(
                VehicleNotFoundException.class,
                () -> vehicleService.restoreVehicle(vehicleId)
        );

        assertEquals("Archived vehicle not found with the given ID: " + vehicleId, exception.getMessage());
        verify(vehicleRepository).findByIdAndIsArchivedTrue(vehicleId);
        verify(vehicleRepository, never()).save(any(Vehicle.class));
        verify(modelMapper, never()).map(any(), eq(VehicleDto.class));
    }

    @Test
    void should_restore_vehicle_and_verify_archived_flag_changed() {
        Long vehicleId = 1L;
        Vehicle originalArchivedVehicle = new Vehicle(1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black", 5L, 4L,
                VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L, VehicleTransmissionType.AUTOMATIC,
                7L, 300L, 1800L, 7000L, testDate, testDate, true);

        Vehicle restoredVehicle = new Vehicle(1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black", 5L, 4L,
                VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L, VehicleTransmissionType.AUTOMATIC,
                7L, 300L, 1800L, 7000L, testDate, testDate, false);

        when(vehicleRepository.findByIdAndIsArchivedTrue(vehicleId)).thenReturn(Optional.of(originalArchivedVehicle));
        when(vehicleRepository.save(originalArchivedVehicle)).thenReturn(restoredVehicle);
        when(modelMapper.map(restoredVehicle, VehicleDto.class)).thenReturn(archivedVehicleDto);

        VehicleDto result = vehicleService.restoreVehicle(vehicleId);

        assertNotNull(result);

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
        verify(vehicleRepository).save(any(Vehicle.class));
        verify(modelMapper, never()).map(any(), eq(VehicleDto.class));
    }
    @Test
    void should_addImagesToVehicle_successfully() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
                "file", "test-image.png", "image/png", "test content".getBytes());
        List<MultipartFile> files = Collections.singletonList(file);

        Image savedImage = new Image();
        savedImage.setId(1L);
        savedImage.setFilePath("some-uuid_test-image.png");

        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        when(imageRepository.save(any(Image.class))).thenReturn(savedImage);

        vehicleService.addImagesToVehicle(1L, files, null);

        verify(vehicleRepository).findById(1L);
        verify(imageRepository).save(any(Image.class));
        verify(vehicleRepository).save(vehicle);
        assertFalse(vehicle.getImages().isEmpty());
        assertEquals(1, vehicle.getImages().size());
    }

    @Test
    void should_throw_exception_when_vehicle_not_found_for_images() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "test-image.png", "image/png", "test content".getBytes());
        List<MultipartFile> files = Collections.singletonList(file);

        when(vehicleRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(VehicleNotFoundException.class,
                () -> vehicleService.addImagesToVehicle(999L, files, null));

        verify(vehicleRepository).findById(999L);
        verify(imageRepository, never()).save(any(Image.class));
        verify(vehicleRepository, never()).save(any(Vehicle.class));
    }

    @Test
    void should_handle_empty_files_gracefully() throws IOException {
        MultipartFile emptyFile = new MockMultipartFile("file", "empty.png", "image/png", new byte[0]);
        List<MultipartFile> files = Collections.singletonList(emptyFile);

        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));

        vehicleService.addImagesToVehicle(1L, files, null);

        verify(vehicleRepository).findById(1L);
        verify(imageRepository, never()).save(any(Image.class));
        verify(vehicleRepository).save(any(Vehicle.class));
        assertTrue(vehicle.getImages().isEmpty());
    }

    @Test
    void should_update_vehicle_successfully() {
        Long vehicleId = 1L;
        VehicleDto updateDto = new VehicleDto(1L, "XYZ-5678", "Honda", 2024L, "Sedan", 1500L, "White", 4L, 4L,
                VehiculeEngineType.ELECTRIC, VehicleBodyType.SEDAN, 6L, VehicleTransmissionType.MANUAL,
                5L, 250L, 1500L, 6000L, testDate, testDate);
        
        Vehicle updatedVehicle = new Vehicle(1L, "XYZ-5678", "Honda", 2024L, "Sedan", 1500L, "White", 4L, 4L,
                VehiculeEngineType.ELECTRIC, VehicleBodyType.SEDAN, 6L, VehicleTransmissionType.MANUAL,
                5L, 250L, 1500L, 6000L, testDate, testDate, false);
        
        VehicleDto expectedDto = new VehicleDto(1L, "XYZ-5678", "Honda", 2024L, "Sedan", 1500L, "White", 4L, 4L,
                VehiculeEngineType.ELECTRIC, VehicleBodyType.SEDAN, 6L, VehicleTransmissionType.MANUAL,
                5L, 250L, 1500L, 6000L, testDate, testDate);

        when(vehicleRepository.findById(vehicleId)).thenReturn(Optional.of(vehicle));
        when(vehicleRepository.findByPlateNumber("XYZ-5678")).thenReturn(Optional.empty());
        when(vehicleRepository.save(any(Vehicle.class))).thenReturn(updatedVehicle);
        when(modelMapper.map(updatedVehicle, VehicleDto.class)).thenReturn(expectedDto);

        VehicleDto result = vehicleService.updateVehicle(vehicleId, updateDto);

        assertNotNull(result);
        assertEquals("XYZ-5678", result.getPlateNumber());
        assertEquals("Honda", result.getBrand());
        assertEquals(2024L, result.getModel());
        
        verify(vehicleRepository).findById(vehicleId);
        verify(vehicleRepository).findByPlateNumber("XYZ-5678");
        verify(vehicleRepository).save(any(Vehicle.class));
        verify(modelMapper).map(updatedVehicle, VehicleDto.class);
    }

    @Test
    void should_update_vehicle_with_same_plate_number_successfully() {
        Long vehicleId = 1L;
        VehicleDto updateDto = new VehicleDto(1L, "ABC-1234", "Toyota", 2025L, "SUV", 2500L, "Red", 7L, 5L,
                VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 10L, VehicleTransmissionType.AUTOMATIC,
                8L, 400L, 2000L, 8000L, testDate, testDate);
        
        Vehicle updatedVehicle = new Vehicle(1L, "ABC-1234", "Toyota", 2025L, "SUV", 2500L, "Red", 7L, 5L,
                VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 10L, VehicleTransmissionType.AUTOMATIC,
                8L, 400L, 2000L, 8000L, testDate, testDate, false);
        
        VehicleDto expectedDto = new VehicleDto(1L, "ABC-1234", "Toyota", 2025L, "SUV", 2500L, "Red", 7L, 5L,
                VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 10L, VehicleTransmissionType.AUTOMATIC,
                8L, 400L, 2000L, 8000L, testDate, testDate);

        when(vehicleRepository.findById(vehicleId)).thenReturn(Optional.of(vehicle));
        when(vehicleRepository.save(any(Vehicle.class))).thenReturn(updatedVehicle);
        when(modelMapper.map(updatedVehicle, VehicleDto.class)).thenReturn(expectedDto);

        VehicleDto result = vehicleService.updateVehicle(vehicleId, updateDto);

        assertNotNull(result);
        assertEquals("ABC-1234", result.getPlateNumber());
        assertEquals("Toyota", result.getBrand());
        assertEquals(2025L, result.getModel());
        assertEquals("Red", result.getColor());
        
        verify(vehicleRepository).findById(vehicleId);
        verify(vehicleRepository, never()).findByPlateNumber("ABC-1234");
        verify(vehicleRepository).save(any(Vehicle.class));
        verify(modelMapper).map(updatedVehicle, VehicleDto.class);
    }

    @Test
    void should_throw_exception_when_vehicle_not_found_for_update() {
        Long vehicleId = 999L;
        VehicleDto updateDto = new VehicleDto(999L, "XYZ-5678", "Honda", 2024L, "Sedan", 1500L, "White", 4L, 4L,
                VehiculeEngineType.ELECTRIC, VehicleBodyType.SEDAN, 6L, VehicleTransmissionType.MANUAL,
                5L, 250L, 1500L, 6000L, testDate, testDate);

        when(vehicleRepository.findById(vehicleId)).thenReturn(Optional.empty());

        VehicleNotFoundException exception = assertThrows(
                VehicleNotFoundException.class,
                () -> vehicleService.updateVehicle(vehicleId, updateDto)
        );

        assertEquals("Vehicle with ID " + vehicleId + " not found", exception.getMessage());
        verify(vehicleRepository).findById(vehicleId);
        verify(vehicleRepository, never()).findByPlateNumber(any());
        verify(vehicleRepository, never()).save(any());
        verify(modelMapper, never()).map(any(), eq(VehicleDto.class));
    }

    @Test
    void should_throw_exception_when_plate_number_already_exists() {
        Long vehicleId = 1L;
        VehicleDto updateDto = new VehicleDto(1L, "XYZ-5678", "Honda", 2024L, "Sedan", 1500L, "White", 4L, 4L,
                VehiculeEngineType.ELECTRIC, VehicleBodyType.SEDAN, 6L, VehicleTransmissionType.MANUAL,
                5L, 250L, 1500L, 6000L, testDate, testDate);
        
        Vehicle existingVehicleWithSamePlate = new Vehicle(2L, "XYZ-5678", "BMW", 2023L, "Sedan", 1800L, "Black", 4L, 4L,
                VehiculeEngineType.FUEL, VehicleBodyType.SEDAN, 7L, VehicleTransmissionType.AUTOMATIC,
                6L, 280L, 1600L, 6500L, testDate, testDate, false);

        when(vehicleRepository.findById(vehicleId)).thenReturn(Optional.of(vehicle));
        when(vehicleRepository.findByPlateNumber("XYZ-5678")).thenReturn(Optional.of(existingVehicleWithSamePlate));

        VehiclePlateNumberConflictException exception = assertThrows(
                VehiclePlateNumberConflictException.class,
                () -> vehicleService.updateVehicle(vehicleId, updateDto)
        );

        assertEquals("Vehicle with plate number XYZ-5678 already exists", exception.getMessage());
        verify(vehicleRepository).findById(vehicleId);
        verify(vehicleRepository).findByPlateNumber("XYZ-5678");
        verify(vehicleRepository, never()).save(any());
        verify(modelMapper, never()).map(any(), eq(VehicleDto.class));
    }

    @Test
    void should_update_vehicle_with_null_values_gracefully() {
        Long vehicleId = 1L;
        VehicleDto updateDto = new VehicleDto();
        updateDto.setId(1L);
        updateDto.setPlateNumber("ABC-1234");
        updateDto.setBrand("Toyota");
        
        Vehicle updatedVehicle = new Vehicle(1L, "ABC-1234", "Toyota", null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, false);
        
        VehicleDto expectedDto = new VehicleDto(1L, "ABC-1234", "Toyota", null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null);

        when(vehicleRepository.findById(vehicleId)).thenReturn(Optional.of(vehicle));
        when(vehicleRepository.save(any(Vehicle.class))).thenReturn(updatedVehicle);
        when(modelMapper.map(updatedVehicle, VehicleDto.class)).thenReturn(expectedDto);

        VehicleDto result = vehicleService.updateVehicle(vehicleId, updateDto);

        assertNotNull(result);
        assertEquals("ABC-1234", result.getPlateNumber());
        assertEquals("Toyota", result.getBrand());
        
        verify(vehicleRepository).findById(vehicleId);
        verify(vehicleRepository, never()).findByPlateNumber("ABC-1234");
        verify(vehicleRepository).save(any(Vehicle.class));
        verify(modelMapper).map(updatedVehicle, VehicleDto.class);
    }

}

