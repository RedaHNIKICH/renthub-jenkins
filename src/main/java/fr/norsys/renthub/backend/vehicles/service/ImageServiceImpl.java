package fr.norsys.renthub.backend.vehicles.service;

import fr.norsys.renthub.backend.vehicles.model.Image;
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import fr.norsys.renthub.backend.vehicles.repository.ImageRepository;
import fr.norsys.renthub.backend.vehicles.repository.VehicleRepository;
import fr.norsys.renthub.backend.vehicles.service.ImageService;
import fr.norsys.renthub.backend.vehicles.exceptions.VehicleNotFoundException;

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
        return imageRepository.findByVehicleId(vehicleId);
    }
}
