package fr.norsys.renthub.backend.vehicles.service;

import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.enums.VehicleBodyType;
import fr.norsys.renthub.backend.vehicles.enums.VehicleTransmissionType;
import fr.norsys.renthub.backend.vehicles.enums.VehiculeEngineType;
import fr.norsys.renthub.backend.vehicles.model.Image;
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import fr.norsys.renthub.backend.vehicles.repository.ImageRepository;
import fr.norsys.renthub.backend.vehicles.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VehicleServiceTest {

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private ImageRepository imageRepository;

    @Mock
    private ModelMapper modelMapper;

    @InjectMocks
    private VehicleService vehicleService;

    private Vehicle vehicle;
    private VehicleDto vehicleDto;

    @BeforeEach
    void setUp() {
        vehicle = new Vehicle(
                1L,
                "ABC-1234",
                "Toyota",
                2023L,
                "SUV",
                2000L,
                "Black",
                5L,
                4L,
                VehiculeEngineType.HYBRID,
                VehicleBodyType.SUV,
                8L,
                VehicleTransmissionType.AUTOMATIC,
                7L,
                300L,
                1800L,
                7000L,
                new Date(),
                new Date(),
                new ArrayList<>()
        );

        vehicleDto = new VehicleDto(
                1L,
                "ABC-1234",
                "Toyota",
                2023L,
                "SUV",
                2000L,
                "Black",
                5L,
                4L,
                VehiculeEngineType.HYBRID,
                VehicleBodyType.SUV,
                8L,
                VehicleTransmissionType.AUTOMATIC,
                7L,
                300L,
                1800L,
                7000L,
                new Date(),
                new Date()
        );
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
    @DisplayName("Should add images to vehicle successfully")
    void should_addImagesToVehicle_Success() throws Exception {
        vehicle.setImages(new ArrayList<>());

        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));

        MockMultipartFile file = new MockMultipartFile(
                "test-image.png",
                "test-image.png",
                "image/png",
                "test content".getBytes()
        );
        List<MultipartFile> files = List.of(file);

        Image savedImage = new Image();
        savedImage.setFilePath("uploads/vehicles/some-uuid_test-image.png");
        savedImage.setVehicle(vehicle);

        when(imageRepository.save(any(Image.class))).thenReturn(savedImage);

        vehicleService.addImagesToVehicle(1L, files, null);

        verify(vehicleRepository).findById(1L);
        verify(imageRepository).save(any(Image.class));
        verify(vehicleRepository).save(vehicle);

        assertEquals(1, vehicle.getImages().size());
    }


    @Test
    @DisplayName("Should throw exception when vehicle not found")
    void should_throwException_WhenVehicleNotFound() {
        when(vehicleRepository.findById(1L)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            vehicleService.addImagesToVehicle(1L, new ArrayList<>(), null);
        });

        assertEquals("Vehicle not found", exception.getMessage());
        verify(vehicleRepository).findById(1L);
        verifyNoInteractions(imageRepository);
        verify(vehicleRepository, never()).save(any());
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
}





