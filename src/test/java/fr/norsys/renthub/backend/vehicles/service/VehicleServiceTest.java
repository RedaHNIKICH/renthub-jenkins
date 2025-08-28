package fr.norsys.renthub.backend.vehicles.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.norsys.renthub.backend.maintenances.repository.MaintenanceRepository;
import fr.norsys.renthub.backend.rentals.service.VehicleRentalSyncService;
import fr.norsys.renthub.backend.vehicles.controller.VehicleController;
import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.enums.VehicleBodyType;
import fr.norsys.renthub.backend.vehicles.enums.VehicleTransmissionType;
import fr.norsys.renthub.backend.vehicles.enums.VehiculeEngineType;
import fr.norsys.renthub.backend.vehicles.enums.VehicleStatus;
import fr.norsys.renthub.backend.vehicles.exceptions.VehicleNotFoundException;
import fr.norsys.renthub.backend.vehicles.exceptions.VehiclePlateNumberConflictException;
import fr.norsys.renthub.backend.vehicles.model.Image;
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import fr.norsys.renthub.backend.vehicles.repository.ImageRepository;
import fr.norsys.renthub.backend.vehicles.repository.VehicleRepository;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import fr.norsys.renthub.backend.vehicles.dto.FleetStatisticsDto;

@ExtendWith(MockitoExtension.class)
class VehicleServiceTest {
    @Mock
    private VehicleRepository vehicleRepository;
    @Mock
    private ModelMapper modelMapper;
    @Mock
    private ImageRepository imageRepository;
    @Mock
    private VehicleRentalSyncService vehicleRentalSyncService;
    @InjectMocks
    private VehicleService vehicleService;
    @Mock
    private MaintenanceRepository maintenanceRepository;
    private MockMvc mockMvc;

    private VehicleDto vehicleDto;
    private VehicleDto vehicleDto2;
    private Vehicle vehicle;
    private Vehicle vehicle2;
    private ObjectMapper objectMapper;
    private Date testDate;
    private Vehicle archivedVehicle;
    private VehicleDto archivedVehicleDto;

    @BeforeEach
    void setUp() {
        testDate = new Date();
        objectMapper = new ObjectMapper();

        vehicle = new Vehicle(1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black", 5L, 4L,
                VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L, VehicleTransmissionType.AUTOMATIC,
                7L, 300L, 1800L, 7000L, testDate, testDate, false, VehicleStatus.AVAILABLE, new ArrayList<Image>());

        vehicleDto = new VehicleDto(1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black", 5L, 4L,
                VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L, VehicleTransmissionType.AUTOMATIC,
                7L, 300L, 1800L, 7000L, testDate, testDate, VehicleStatus.AVAILABLE);

        vehicle2 = new Vehicle(2L, "XYZ-5678", "Honda", 2022L, "Sedan", 1500L, "White", 4L, 4L,
                VehiculeEngineType.ELECTRIC, VehicleBodyType.SEDAN, 6L, VehicleTransmissionType.MANUAL,
                5L, 250L, 1500L, 6000L, testDate, testDate, false, VehicleStatus.AVAILABLE, new ArrayList<Image>());

        vehicleDto2 = new VehicleDto(2L, "XYZ-5678", "Honda", 2022L, "Sedan", 1500L, "White", 4L, 4L,
                VehiculeEngineType.ELECTRIC, VehicleBodyType.SEDAN, 6L, VehicleTransmissionType.MANUAL,
                5L, 250L, 1500L, 6000L, testDate, testDate, VehicleStatus.AVAILABLE);

        archivedVehicle = new Vehicle(3L, "ARCH-0001", "Peugeot", 2020L, "Hatchback", 1200L, "Blue", 5L, 4L,
                VehiculeEngineType.HYBRID, VehicleBodyType.SEDAN, 6L, VehicleTransmissionType.AUTOMATIC,
                5L, 200L, 1200L, 5000L, testDate, testDate, true, VehicleStatus.ARCHIVED, new ArrayList<Image>());

        archivedVehicleDto = new VehicleDto(3L, "ARCH-0001", "Peugeot", 2020L, "Hatchback", 1200L, "Blue", 5L, 4L,
                VehiculeEngineType.HYBRID, VehicleBodyType.SEDAN, 6L, VehicleTransmissionType.AUTOMATIC,
                5L, 200L, 1200L, 5000L, testDate, testDate, VehicleStatus.ARCHIVED);
    }

    @Test
    void should_save_vehicle() {
        VehicleDto vehicleDto = VehicleDto.builder()
                .plateNumber("A-123-BC")
                .brand("Toyota")
                .model(2023L)
                .build();

        Vehicle vehicleToSave = Vehicle.builder()
                .plateNumber("A-123-BC")
                .brand("Toyota")
                .model(2023L)
                .status(null)
                .build();

        Vehicle savedVehicle = Vehicle.builder()
                .id(1L)
                .plateNumber("A-123-BC")
                .brand("Toyota")
                .model(2023L)
                .status(VehicleStatus.AVAILABLE)
                .build();

        VehicleDto expectedResponse = VehicleDto.builder()
                .id(1L)
                .plateNumber("A-123-BC")
                .brand("Toyota")
                .model(2023L)
                .status(VehicleStatus.AVAILABLE)
                .build();

        when(modelMapper.map(vehicleDto, Vehicle.class)).thenReturn(vehicleToSave);
        when(vehicleRepository.save(any(Vehicle.class))).thenReturn(savedVehicle);
        when(modelMapper.map(savedVehicle, VehicleDto.class)).thenReturn(expectedResponse);

        VehicleDto result = vehicleService.saveVehicle(vehicleDto);

        assertThat(result).isNotNull();
        assertThat(result.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
        assertThat(result.getPlateNumber()).isEqualTo("A-123-BC");

        verify(vehicleRepository).save(argThat(vehicle ->
                vehicle.getStatus() == VehicleStatus.AVAILABLE
        ));
    }
    @Test
    void getAllVehicles_shouldReturnEmptyListWhenNoVehicles() {
        when(vehicleRepository.findAll()).thenReturn(Collections.emptyList());
        List<VehicleDto> actualVehicles = vehicleService.getAllVehicles();
        assertNotNull(actualVehicles, "La liste ne devrait pas être null");
        assertTrue(actualVehicles.isEmpty(), "La liste devrait être vide");

        verify(vehicleRepository, times(1)).findAll();
        verifyNoMoreInteractions(vehicleRepository);
        verifyNoInteractions(modelMapper);
    }

    @Test
    void getAllVehicles_shouldReturnListOfVehicleDtos() {
        List<Vehicle> vehicles = Arrays.asList(vehicle, vehicle2);
        when(vehicleRepository.findAll()).thenReturn(vehicles);
        when(modelMapper.map(vehicle, VehicleDto.class)).thenReturn(vehicleDto);
        when(modelMapper.map(vehicle2, VehicleDto.class)).thenReturn(vehicleDto2);

        List<VehicleDto> actualVehicles = vehicleService.getAllVehicles();

        assertNotNull(actualVehicles, "La liste ne devrait pas être null");
        assertEquals(2, actualVehicles.size(), "La liste devrait contenir 2 véhicules");
        VehicleDto firstVehicle = actualVehicles.get(0);
        assertEquals(vehicleDto.getId(), firstVehicle.getId());
        assertEquals(vehicleDto.getBrand(), firstVehicle.getBrand());
        assertEquals(vehicleDto.getPlateNumber(), firstVehicle.getPlateNumber());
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
    void getAllVehicles_shouldReturnListWithSingleVehicle() {
        List<Vehicle> vehicles = Collections.singletonList(vehicle);
        when(vehicleRepository.findAll()).thenReturn(vehicles);
        when(modelMapper.map(vehicle, VehicleDto.class)).thenReturn(vehicleDto);
        List<VehicleDto> actualVehicles = vehicleService.getAllVehicles();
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
        Vehicle archivedVehicle = new Vehicle(1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black", 5L, 4L,
                VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L, VehicleTransmissionType.AUTOMATIC,
                7L, 300L, 1800L, 7000L, testDate, testDate, true, VehicleStatus.ARCHIVED, new ArrayList<Image>());
        Vehicle restoredVehicle = new Vehicle(1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black", 5L, 4L,
                VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L, VehicleTransmissionType.AUTOMATIC,
                7L, 300L, 1800L, 7000L, testDate, testDate, false, VehicleStatus.AVAILABLE, new ArrayList<Image>());
        VehicleDto restoredVehicleDto = new VehicleDto(1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black", 5L, 4L,
                VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L, VehicleTransmissionType.AUTOMATIC,
                7L, 300L, 1800L, 7000L, testDate, testDate, VehicleStatus.AVAILABLE);

        when(vehicleRepository.findByIdAndIsArchivedTrue(vehicleId)).thenReturn(Optional.of(archivedVehicle));
        when(vehicleRepository.save(any(Vehicle.class))).thenReturn(restoredVehicle);
        when(modelMapper.map(restoredVehicle, VehicleDto.class)).thenReturn(restoredVehicleDto);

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
                7L, 300L, 1800L, 7000L, testDate, testDate, true, VehicleStatus.ARCHIVED, new ArrayList<Image>());

        Vehicle restoredVehicle = new Vehicle(1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black", 5L, 4L,
                VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L, VehicleTransmissionType.AUTOMATIC,
                7L, 300L, 1800L, 7000L, testDate, testDate, false, VehicleStatus.AVAILABLE, new ArrayList<Image>());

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
        if (vehicle.getImages() == null) {
            vehicle.setImages(new ArrayList<>());
        }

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

        if (vehicle.getImages() == null) {
            vehicle.setImages(new ArrayList<>());
        }

        vehicleService.addImagesToVehicle(1L, files, null);

        verify(vehicleRepository).findById(1L);
        verify(imageRepository, never()).save(any(Image.class));
        verify(vehicleRepository).save(any(Vehicle.class));
        assertTrue(vehicle.getImages().isEmpty());
    }

    @Test
    void should_archive_vehicle_successfully() {
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        vehicleService.archiveVehicle(1L);
        verify(vehicleRepository).findById(1L);
        verify(vehicleRepository).save(vehicle);
        assertTrue(vehicle.getIsArchived());
    }

    @Test
    void should_throw_exception_when_vehicle_not_found_for_archive() {
        when(vehicleRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(VehicleNotFoundException.class, () -> vehicleService.archiveVehicle(999L));
        verify(vehicleRepository).findById(999L);
        verify(vehicleRepository, never()).save(any(Vehicle.class));
    }

    @Test
    void should_update_vehicle_successfully() {
        Long vehicleId = 1L;
        VehicleDto updateDto = new VehicleDto(1L, "XYZ-5678", "Honda", 2024L, "Sedan", 1500L, "White", 4L, 4L,
                VehiculeEngineType.ELECTRIC, VehicleBodyType.SEDAN, 6L, VehicleTransmissionType.MANUAL,
                5L, 250L, 1500L, 6000L, testDate, testDate, VehicleStatus.AVAILABLE);

        Vehicle updatedVehicle = new Vehicle(1L, "XYZ-5678", "Honda", 2024L, "Sedan", 1500L, "White", 4L, 4L,
                VehiculeEngineType.ELECTRIC, VehicleBodyType.SEDAN, 6L, VehicleTransmissionType.MANUAL,
                5L, 250L, 1500L, 6000L, testDate, testDate, false, VehicleStatus.AVAILABLE, new ArrayList<Image>());

        VehicleDto expectedDto = new VehicleDto(1L, "XYZ-5678", "Honda", 2024L, "Sedan", 1500L, "White", 4L, 4L,
                VehiculeEngineType.ELECTRIC, VehicleBodyType.SEDAN, 6L, VehicleTransmissionType.MANUAL,
                5L, 250L, 1500L, 6000L, testDate, testDate, VehicleStatus.AVAILABLE);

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
                8L, 400L, 2000L, 8000L, testDate, testDate, VehicleStatus.AVAILABLE);

        Vehicle updatedVehicle = new Vehicle(1L, "ABC-1234", "Toyota", 2025L, "SUV", 2500L, "Red", 7L, 5L,
                VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 10L, VehicleTransmissionType.AUTOMATIC,
                8L, 400L, 2000L, 8000L, testDate, testDate, false, VehicleStatus.AVAILABLE, new ArrayList<Image>());

        VehicleDto expectedDto = new VehicleDto(1L, "ABC-1234", "Toyota", 2025L, "SUV", 2500L, "Red", 7L, 5L,
                VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 10L, VehicleTransmissionType.AUTOMATIC,
                8L, 400L, 2000L, 8000L, testDate, testDate, VehicleStatus.AVAILABLE);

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
                5L, 250L, 1500L, 6000L, testDate, testDate, VehicleStatus.AVAILABLE);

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
                5L, 250L, 1500L, 6000L, testDate, testDate, VehicleStatus.AVAILABLE);

        Vehicle existingVehicleWithSamePlate = new Vehicle(2L, "XYZ-5678", "BMW", 2023L, "Sedan", 1800L, "Black", 4L, 4L,
                VehiculeEngineType.FUEL, VehicleBodyType.SEDAN, 7L, VehicleTransmissionType.AUTOMATIC,
                6L, 280L, 1600L, 6500L, testDate, testDate, false, VehicleStatus.AVAILABLE, new ArrayList<Image>());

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
                null, null, null, null, null, null, null, null, null, null, false, VehicleStatus.AVAILABLE, new ArrayList<Image>());

        VehicleDto expectedDto = new VehicleDto(1L, "ABC-1234", "Toyota", null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, VehicleStatus.AVAILABLE);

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

    @Test
    void should_return_true_when_plate_number_exists() {
        String plateNumber = "ABC-1234";
        when(vehicleRepository.existsByPlateNumberAndIsArchivedFalse(plateNumber)).thenReturn(true);

        boolean result = vehicleService.isPlateNumberExists(plateNumber);

        assertTrue(result);
        verify(vehicleRepository).existsByPlateNumberAndIsArchivedFalse(plateNumber);
    }

    @Test
    void should_return_false_when_plate_number_does_not_exist() {
        String plateNumber = "XYZ-5678";
        when(vehicleRepository.existsByPlateNumberAndIsArchivedFalse(plateNumber)).thenReturn(false);

        boolean result = vehicleService.isPlateNumberExists(plateNumber);

        assertFalse(result);
        verify(vehicleRepository).existsByPlateNumberAndIsArchivedFalse(plateNumber);
    }

    @Test
    void should_return_false_when_plate_number_is_null() {
        boolean result = vehicleService.isPlateNumberExists(null);

        assertFalse(result);
        verify(vehicleRepository, never()).existsByPlateNumberAndIsArchivedFalse(any());
    }

    @Test
    void should_return_false_when_plate_number_is_empty() {
        boolean result = vehicleService.isPlateNumberExists("");

        assertFalse(result);
        verify(vehicleRepository, never()).existsByPlateNumberAndIsArchivedFalse(any());
    }

    @Test
    void should_return_false_when_plate_number_is_blank() {
        boolean result = vehicleService.isPlateNumberExists("   ");

        assertFalse(result);
        verify(vehicleRepository, never()).existsByPlateNumberAndIsArchivedFalse(any());
    }

    @Test
    void should_trim_plate_number_before_checking_existence() {
        String plateNumber = "  ABC-1234  ";
        when(vehicleRepository.existsByPlateNumberAndIsArchivedFalse("ABC-1234")).thenReturn(true);

        boolean result = vehicleService.isPlateNumberExists(plateNumber);

        assertTrue(result);
        verify(vehicleRepository).existsByPlateNumberAndIsArchivedFalse("ABC-1234");
    }

    @Test
    void should_return_true_when_plate_number_exists_for_other_vehicle() {
        String plateNumber = "ABC-1234";
        Long vehicleId = 1L;
        when(vehicleRepository.existsByPlateNumberAndIdNotAndIsArchivedFalse(plateNumber, vehicleId)).thenReturn(true);

        boolean result = vehicleService.isPlateNumberExistsForOtherVehicle(plateNumber, vehicleId);

        assertTrue(result);
        verify(vehicleRepository).existsByPlateNumberAndIdNotAndIsArchivedFalse(plateNumber, vehicleId);
    }

    @Test
    void should_return_false_when_plate_number_does_not_exist_for_other_vehicle() {
        String plateNumber = "ABC-1234";
        Long vehicleId = 1L;
        when(vehicleRepository.existsByPlateNumberAndIdNotAndIsArchivedFalse(plateNumber, vehicleId)).thenReturn(false);

        boolean result = vehicleService.isPlateNumberExistsForOtherVehicle(plateNumber, vehicleId);

        assertFalse(result);
        verify(vehicleRepository).existsByPlateNumberAndIdNotAndIsArchivedFalse(plateNumber, vehicleId);
    }

    @Test
    void should_return_false_when_plate_number_is_null_for_other_vehicle() {
        Long vehicleId = 1L;

        boolean result = vehicleService.isPlateNumberExistsForOtherVehicle(null, vehicleId);

        assertFalse(result);
        verify(vehicleRepository, never()).existsByPlateNumberAndIdNotAndIsArchivedFalse(any(), any());
    }

    @Test
    void should_return_false_when_vehicle_id_is_null_for_other_vehicle() {
        String plateNumber = "ABC-1234";

        boolean result = vehicleService.isPlateNumberExistsForOtherVehicle(plateNumber, null);

        assertFalse(result);
        verify(vehicleRepository, never()).existsByPlateNumberAndIdNotAndIsArchivedFalse(any(), any());
    }

    @Test
    void should_trim_plate_number_before_checking_existence_for_other_vehicle() {
        String plateNumber = "  ABC-1234  ";
        Long vehicleId = 1L;
        when(vehicleRepository.existsByPlateNumberAndIdNotAndIsArchivedFalse("ABC-1234", vehicleId)).thenReturn(true);

        boolean result = vehicleService.isPlateNumberExistsForOtherVehicle(plateNumber, vehicleId);

        assertTrue(result);
        verify(vehicleRepository).existsByPlateNumberAndIdNotAndIsArchivedFalse("ABC-1234", vehicleId);
    }

    @Test
    void shouldReturnListOfArchivedVehicles() {
        Vehicle v1 = new Vehicle();
        v1.setId(1L);
        v1.setPlateNumber("ABC-123");
        v1.setIsArchived(true);

        Vehicle v2 = new Vehicle();
        v2.setId(2L);
        v2.setPlateNumber("XYZ-789");
        v2.setIsArchived(true);

        List<Vehicle> archivedVehicles = Arrays.asList(v1, v2);

        VehicleDto dto1 = new VehicleDto();
        dto1.setId(1L);
        dto1.setPlateNumber("ABC-123");

        VehicleDto dto2 = new VehicleDto();
        dto2.setId(2L);
        dto2.setPlateNumber("XYZ-789");

        when(vehicleRepository.findByIsArchivedTrue()).thenReturn(archivedVehicles);
        when(modelMapper.map(v1, VehicleDto.class)).thenReturn(dto1);
        when(modelMapper.map(v2, VehicleDto.class)).thenReturn(dto2);

        List<VehicleDto> result = vehicleService.getArchivedVehicles();

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals("ABC-123", result.get(0).getPlateNumber());
        assertEquals("XYZ-789", result.get(1).getPlateNumber());

        verify(vehicleRepository, times(1)).findByIsArchivedTrue();
        verify(modelMapper, times(1)).map(v1, VehicleDto.class);
        verify(modelMapper, times(1)).map(v2, VehicleDto.class);
    }

    @Test
    void should_return_current_vehicles_only() {

        Vehicle currentVehicle1 = new Vehicle(1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black", 5L, 4L,
                VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L, VehicleTransmissionType.AUTOMATIC,
                7L, 300L, 1800L, 7000L, testDate, testDate, false, VehicleStatus.AVAILABLE, new ArrayList<Image>());

        Vehicle currentVehicle2 = new Vehicle(2L, "XYZ-5678", "Honda", 2022L, "Sedan", 1500L, "White", 4L, 4L,
                VehiculeEngineType.ELECTRIC, VehicleBodyType.SEDAN, 6L, VehicleTransmissionType.MANUAL,
                5L, 250L, 1500L, 6000L, testDate, testDate, false, VehicleStatus.AVAILABLE, new ArrayList<Image>());

        VehicleDto currentVehicleDto1 = new VehicleDto(1L, "ABC-1234", "Toyota", 2023L, "SUV", 2000L, "Black", 5L, 4L,
                VehiculeEngineType.HYBRID, VehicleBodyType.SUV, 8L, VehicleTransmissionType.AUTOMATIC,
                7L, 300L, 1800L, 7000L, testDate, testDate, VehicleStatus.AVAILABLE);

        VehicleDto currentVehicleDto2 = new VehicleDto(2L, "XYZ-5678", "Honda", 2022L, "Sedan", 1500L, "White", 4L, 4L,
                VehiculeEngineType.ELECTRIC, VehicleBodyType.SEDAN, 6L, VehicleTransmissionType.MANUAL,
                5L, 250L, 1500L, 6000L, testDate, testDate, VehicleStatus.AVAILABLE);

        List<Vehicle> currentVehicles = Arrays.asList(currentVehicle1, currentVehicle2);

        when(vehicleRepository.findByIsArchivedFalse()).thenReturn(currentVehicles);
        when(modelMapper.map(currentVehicle1, VehicleDto.class)).thenReturn(currentVehicleDto1);
        when(modelMapper.map(currentVehicle2, VehicleDto.class)).thenReturn(currentVehicleDto2);

        List<VehicleDto> result = vehicleService.getCurrentVehicles();

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals("ABC-1234", result.get(0).getPlateNumber());
        assertEquals("XYZ-5678", result.get(1).getPlateNumber());

        verify(vehicleRepository).findByIsArchivedFalse();
        verify(modelMapper).map(currentVehicle1, VehicleDto.class);
        verify(modelMapper).map(currentVehicle2, VehicleDto.class);
    }

    @Test
    void should_return_empty_list_when_no_current_vehicles() {
        when(vehicleRepository.findByIsArchivedFalse()).thenReturn(Collections.emptyList());

        List<VehicleDto> result = vehicleService.getCurrentVehicles();

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(vehicleRepository).findByIsArchivedFalse();
        verifyNoInteractions(modelMapper);
    }

    @Test
    void should_delete_vehicle_images_successfully() {
        Image image1 = new Image();
        image1.setId(1L);
        image1.setFilePath("image1.jpg");
        image1.setVehicle(vehicle);

        Image image2 = new Image();
        image2.setId(2L);
        image2.setFilePath("image2.jpg");
        image2.setVehicle(vehicle);

        List<Image> images = new ArrayList<>(Arrays.asList(image1, image2));
        vehicle.setImages(images);
        vehicleService.deleteVehicleImages(vehicle);
        verify(imageRepository).deleteAll(images);
        assertTrue(vehicle.getImages().isEmpty());
    }

    @Test
    void should_handle_vehicle_with_no_images() {
        vehicle.setImages(null);

        vehicleService.deleteVehicleImages(vehicle);

        verify(imageRepository, never()).deleteAll(any());
    }

    @Test
    void should_handle_vehicle_with_empty_images_list() {
        vehicle.setImages(new ArrayList<>());
        vehicleService.deleteVehicleImages(vehicle);
        verify(imageRepository, never()).deleteAll(any());
        assertTrue(vehicle.getImages().isEmpty());
    }

    @Test
    void should_delete_images_even_when_file_deletion_fails() {
        Image image = new Image();
        image.setId(1L);
        image.setFilePath("corrupted-path/image.jpg");
        image.setVehicle(vehicle);
        List<Image> images = new ArrayList<>(Collections.singletonList(image));
        vehicle.setImages(images);
        vehicleService.deleteVehicleImages(vehicle);
        verify(imageRepository).deleteAll(images);
        assertTrue(vehicle.getImages().isEmpty());
    }

    @Test
    void should_delete_vehicle_and_images_when_vehicle_exists() {
        Image image = new Image();
        image.setId(1L);
        image.setFilePath("test-image.jpg");

        List<Image> images = new ArrayList<>(Collections.singletonList(image));
        vehicle.setImages(images);

        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));

        vehicleService.deleteVehicleById(1L);

        verify(vehicleRepository).findById(1L);
        verify(imageRepository).deleteAll(images);
        verify(vehicleRepository).delete(vehicle);
        assertTrue(vehicle.getImages().isEmpty());
    }

    @Test
    void should_handle_repository_exception_during_image_deletion() {
        Image image = new Image();
        image.setId(1L);
        image.setFilePath("test.jpg");

        List<Image> images = new ArrayList<>(Collections.singletonList(image));
        vehicle.setImages(images);

        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        doThrow(new RuntimeException("Database error")).when(imageRepository).deleteAll(any());

        assertThrows(RuntimeException.class, () -> vehicleService.deleteVehicleById(1L));

        verify(vehicleRepository).findById(1L);
        verify(imageRepository).deleteAll(images);
        verify(vehicleRepository, never()).delete(any());
    }

    @Test
    void should_handle_repository_exception_during_vehicle_deletion() {
        vehicle.setImages(new ArrayList<>());
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        doThrow(new RuntimeException("Database error")).when(vehicleRepository).delete(any());

        assertThrows(RuntimeException.class, () -> vehicleService.deleteVehicleById(1L));

        verify(vehicleRepository).findById(1L);
        verify(vehicleRepository).delete(vehicle);
    }

    @Test
    void should_return_fleet_vehicle_count() {
        Long expectedCount = 5L;
        when(vehicleRepository.countByIsArchivedFalse()).thenReturn(expectedCount);

        Long actualCount = vehicleService.getFleetVehicleCount();

        assertEquals(expectedCount, actualCount);
        verify(vehicleRepository).countByIsArchivedFalse();
    }

    @Test
    void should_return_total_vehicles_count() {
        Long expectedCount = 8L;
        when(vehicleRepository.count()).thenReturn(expectedCount);

        Long actualCount = vehicleService.getTotalVehiclesCount();

        assertEquals(expectedCount, actualCount);
        verify(vehicleRepository).count();
    }

    @Test
    void should_return_vehicle_count_by_status() {
        VehicleStatus status = VehicleStatus.AVAILABLE;
        Long expectedCount = 3L;
        when(vehicleRepository.countByStatusAndIsArchivedFalse(status)).thenReturn(expectedCount);

        Long actualCount = vehicleService.getVehicleCountByStatus(status);

        assertEquals(expectedCount, actualCount);
        verify(vehicleRepository).countByStatusAndIsArchivedFalse(status);
    }

    @Test
    void should_return_fleet_statistics() {
        when(vehicleRepository.countByIsArchivedFalse()).thenReturn(10L);
        when(vehicleRepository.countByStatusAndIsArchivedFalse(VehicleStatus.AVAILABLE)).thenReturn(6L);
        when(vehicleRepository.countByStatusAndIsArchivedFalse(VehicleStatus.RENTED)).thenReturn(3L);
        when(vehicleRepository.countByStatusAndIsArchivedFalse(VehicleStatus.MAINTENANCE)).thenReturn(1L);
        when(vehicleRepository.countByIsArchivedTrue()).thenReturn(2L);

        FleetStatisticsDto statistics = vehicleService.getFleetStatistics();

        assertNotNull(statistics);
        assertEquals(10L, statistics.getTotalVehicles());
        assertEquals(6L, statistics.getAvailableVehicles());
        assertEquals(3L, statistics.getRentedVehicles());
        assertEquals(1L, statistics.getMaintenanceVehicles());
        assertEquals(2L, statistics.getArchivedVehicles());

        verify(vehicleRepository).countByIsArchivedFalse();
        verify(vehicleRepository).countByStatusAndIsArchivedFalse(VehicleStatus.AVAILABLE);
        verify(vehicleRepository).countByStatusAndIsArchivedFalse(VehicleStatus.RENTED);
        verify(vehicleRepository).countByStatusAndIsArchivedFalse(VehicleStatus.MAINTENANCE);
        verify(vehicleRepository).countByIsArchivedTrue();
    }

    @Test
    void should_return_zero_when_no_vehicles_in_fleet() {
        when(vehicleRepository.countByIsArchivedFalse()).thenReturn(0L);

        Long actualCount = vehicleService.getFleetVehicleCount();

        assertEquals(0L, actualCount);
        verify(vehicleRepository).countByIsArchivedFalse();
    }
}