package fr.norsys.renthub.backend.vehicles.service;

import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.model.Image;
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import fr.norsys.renthub.backend.vehicles.repository.ImageRepository;
import fr.norsys.renthub.backend.vehicles.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;


import org.springframework.web.server.ResponseStatusException;


@RequiredArgsConstructor
@Service
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final ImageRepository imageRepository;
    private final ModelMapper modelMapper;


    @Value("${renthub.upload.directory:uploads/vehicles}")
    private String uploadDirectory;

    public VehicleDto saveVehicle(VehicleDto vehicleDto){
    Vehicle vehicle = modelMapper.map(vehicleDto, Vehicle.class);
    return modelMapper.map(vehicleRepository.save(vehicle), VehicleDto.class);
    }
    public void addImagesToVehicle(Long vehicleId, List<MultipartFile> files, String type) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new RuntimeException("Vehicle not found"));
        Path uploadDir = Paths.get(uploadDirectory);
        try {
            if (!Files.exists(uploadDir)) {
                Files.createDirectories(uploadDir);
            }
            for (MultipartFile file : files) {
                if (file.isEmpty()) continue;
                String originalFileName = Paths.get(file.getOriginalFilename()).getFileName().toString();
                String contentType = file.getContentType();
                if (contentType == null ||
                        (!contentType.equals("image/png") &&
                                !contentType.equals("image/jpeg") &&
                                !contentType.equals("image/jpg") &&
                                !contentType.equals("image/gif"))) {
                    continue;
                }
                String filename = UUID.randomUUID() + "_" + originalFileName;
                Path filePath = uploadDir.resolve(filename);
                Files.write(filePath, file.getBytes());
                Image image = new Image();
                image.setFilePath("uploads/vehicles/" + filename);
                image.setVehicle(vehicle);
                image = imageRepository.save(image);
                vehicle.getImages().add(image);
            }
            vehicleRepository.save(vehicle);
        } catch (IOException e) {
            throw new RuntimeException("Error saving images", e);
        }
    }
    public VehicleDto getVehicleByPlateNumber(String plateNumber) {
        Vehicle vehicle = vehicleRepository.findByPlateNumber(plateNumber)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found"));
        return modelMapper.map(vehicle, VehicleDto.class);
    }
}








