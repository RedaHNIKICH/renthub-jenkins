package fr.norsys.renthub.backend.vehicles.service;

import fr.norsys.renthub.backend.vehicles.model.Image;
import java.util.List;

public interface ImageService {
    List<Image> getImagesByVehicleId(Long vehicleId);
    Image getImageById(Long imageId);
}