package fr.norsys.renthub.backend.vehicles.service;

import fr.norsys.renthub.backend.vehicles.exceptions.VehicleNotFoundException;
import fr.norsys.renthub.backend.vehicles.model.Image;
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import fr.norsys.renthub.backend.vehicles.repository.ImageRepository;
import fr.norsys.renthub.backend.vehicles.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImageServiceImplTest {

    @Mock
    private VehicleRepository vehicleRepository;
    @Mock
    private ImageRepository imageRepository;
    @InjectMocks
    private ImageServiceImpl imageService;

    @Test
    void shouldReturnImagesForGivenVehicleId() {
        Long vehicleId = 1L;
        Image image1 = Image.builder()
                .id(10L)
                .filePath("path/to/image1.jpg")
                .build();
        Image image2 = Image.builder()
                .id(11L)
                .filePath("path/to/image2.jpg")
                .build();
        when(vehicleRepository.existsById(vehicleId)).thenReturn(true);
        when(imageRepository.findByVehicleId(vehicleId)).thenReturn(List.of(image1, image2));
        List<Image> result = imageService.getImagesByVehicleId(vehicleId);
        assertEquals(2, result.size());
        assertEquals("path/to/image1.jpg", result.get(0).getFilePath());
        assertEquals("path/to/image2.jpg", result.get(1).getFilePath());
    }

    @Test
    void shouldThrowExceptionWhenVehicleNotFound() {
        Long vehicleId = 999L;
        when(vehicleRepository.existsById(vehicleId)).thenReturn(false);
        assertThrows(VehicleNotFoundException.class, () -> {
            imageService.getImagesByVehicleId(vehicleId);
        });
    }

    @Test
    void shouldThrowExceptionWhenVehicleHasNoImages() {
        Long vehicleId = 2L;
        when(vehicleRepository.existsById(vehicleId)).thenReturn(true);
        when(imageRepository.findByVehicleId(vehicleId)).thenReturn(List.of());
        assertThrows(fr.norsys.renthub.backend.vehicles.exceptions.VehicleHasNoImagesException.class, () -> {
            imageService.getImagesByVehicleId(vehicleId);
        });
    }
}
