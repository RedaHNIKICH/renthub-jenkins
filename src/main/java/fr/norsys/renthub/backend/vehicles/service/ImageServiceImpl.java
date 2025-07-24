package fr.norsys.renthub.backend.vehicles.service;

import fr.norsys.renthub.backend.vehicles.model.Image;
import fr.norsys.renthub.backend.vehicles.repository.ImageRepository;
import fr.norsys.renthub.backend.vehicles.repository.VehicleRepository;
import fr.norsys.renthub.backend.vehicles.exceptions.VehicleNotFoundException;
import fr.norsys.renthub.backend.vehicles.exceptions.VehicleHasNoImagesException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ImageServiceImpl implements ImageService {
    private final ImageRepository imageRepository;
    private final VehicleRepository vehicleRepository;

    @Override
    public List<Image> getImagesByVehicleId(Long vehicleId) {
        if (!vehicleRepository.existsById(vehicleId)) {
            throw new VehicleNotFoundException("Vehicle not found with ID: " + vehicleId);
        }
        List<Image> images = imageRepository.findByVehicleId(vehicleId);
        if (images.isEmpty()) {
            throw new VehicleHasNoImagesException("Vehicle with ID " + vehicleId + " has no images");
        }
        return images;
    }

    @Override
    public Image getImageById(Long imageId) {
        return imageRepository.findById(imageId)
                .orElseThrow(() -> new VehicleHasNoImagesException("Image not found with ID: " + imageId));
    }
}
