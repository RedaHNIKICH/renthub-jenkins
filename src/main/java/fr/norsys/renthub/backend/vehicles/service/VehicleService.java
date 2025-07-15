package fr.norsys.renthub.backend.vehicles.service;

import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.model.Image;
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import fr.norsys.renthub.backend.vehicles.repository.ImageRepository;
import fr.norsys.renthub.backend.vehicles.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@Service
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final ImageRepository imageRepository;
    private final ModelMapper modelMapper;

    public VehicleDto saveVehicle(VehicleDto vehicleDto) {
        Vehicle vehicle = modelMapper.map(vehicleDto, Vehicle.class);
        return modelMapper.map(vehicleRepository.save(vehicle), VehicleDto.class);
    }


    public void addImagesToVehicle(Long vehicleId, List<MultipartFile> files, String type) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new RuntimeException("Vehicle not found"));

        Path uploadDir = Paths.get("uploads/vehicles");

        try {
            if (!Files.exists(uploadDir)) {
                Files.createDirectories(uploadDir);
            }

            for (MultipartFile file : files) {
                if (file.isEmpty()) continue;


                String filename = UUID.randomUUID() + "_" + file.getOriginalFilename();
                Path filePath = uploadDir.resolve(filename);


                Files.write(filePath, file.getBytes());


                Image image = new Image();
                image.setFilePath("uploads/vehicles/" + filename); // chemin relatif conseillé
                image.setType(type != null ? type : "default");
                image.setVehicle(vehicle);

                imageRepository.save(image);


                vehicle.getImages().add(image);
            }

            vehicleRepository.save(vehicle);

        } catch (IOException e) {
            throw new RuntimeException("Erreur lors de l'enregistrement des images", e);
        }
    }
}


