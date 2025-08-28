package fr.norsys.renthub.backend.vehicles.service;

import fr.norsys.renthub.backend.maintenances.enums.MaintenanceStatus;
import fr.norsys.renthub.backend.maintenances.model.Maintenance;
import fr.norsys.renthub.backend.maintenances.repository.MaintenanceRepository;
import fr.norsys.renthub.backend.vehicles.dto.FleetStatisticsDto;
import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.enums.VehicleStatus;
import fr.norsys.renthub.backend.vehicles.exceptions.VehicleNotFoundException;
import fr.norsys.renthub.backend.vehicles.exceptions.VehiclePlateNumberConflictException;
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import fr.norsys.renthub.backend.vehicles.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.Objects;
import java.util.ArrayList;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;

import java.util.stream.Collectors;
import fr.norsys.renthub.backend.vehicles.model.Image;
import fr.norsys.renthub.backend.vehicles.repository.ImageRepository;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.springframework.web.server.ResponseStatusException;

@RequiredArgsConstructor
@Service
public class VehicleService {
    private final VehicleRepository vehicleRepository;
    private final ModelMapper modelMapper;
    private final ImageRepository imageRepository;
    private final MaintenanceRepository maintenanceRepository;
    @Value("${renthub.upload.directory:uploads/vehicles}")
    private String uploadDirectory;

    public VehicleDto saveVehicle(VehicleDto vehicleDto) {
        Vehicle vehicle = modelMapper.map(vehicleDto, Vehicle.class);
        if (vehicle.getStatus() == null) {
            vehicle.setStatus(VehicleStatus.AVAILABLE);
        }

        return modelMapper.map(vehicleRepository.save(vehicle), VehicleDto.class);
    }

    public VehicleDto getVehicleByPlateNumber(String plateNumber) {
        Vehicle vehicle = vehicleRepository.findByPlateNumber(plateNumber)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found"));
        return modelMapper.map(vehicle, VehicleDto.class);
    }

    public List<VehicleDto> getAllVehicles() {
        List<Vehicle> vehicles = vehicleRepository.findAll();
        return vehicles.stream()
                .map(vehicle -> modelMapper.map(vehicle, VehicleDto.class))
                .collect(Collectors.toList());
    }

    public VehicleDto getVehicleById(Long id) {
        Vehicle vehicle = vehicleRepository.findById(id)
                .orElseThrow(() -> new VehicleNotFoundException("Vehicle with ID " + id + " not found"));
        return modelMapper.map(vehicle, VehicleDto.class);
    }

    public void deleteVehicleById(Long id) {
        Vehicle vehicle = vehicleRepository.findById(id)
                .orElseThrow(() -> new VehicleNotFoundException("Vehicle with ID " + id + " not found"));
        deleteVehicleImages(vehicle);
        vehicleRepository.delete(vehicle);
    }
    public void deleteVehicleImages(Vehicle vehicle) {
        if (vehicle.getImages() != null && !vehicle.getImages().isEmpty()) {
            for (Image image : vehicle.getImages()) {
                try {
                    if (uploadDirectory != null && image.getFilePath() != null) {
                        Path imagePath = Paths.get(uploadDirectory, image.getFilePath());
                        Files.deleteIfExists(imagePath);
                    }
                } catch (IOException e) {
                    System.err.println("Error deleting image file: " + e.getMessage());
                }
            }
            imageRepository.deleteAll(vehicle.getImages());
            vehicle.getImages().clear();
        }
    }

    public VehicleDto restoreVehicle(Long vehicleId) {
        Optional<Vehicle> vehicleOpt = vehicleRepository.findByIdAndIsArchivedTrue(vehicleId);

        if (vehicleOpt.isEmpty()) {
            throw new VehicleNotFoundException("Archived vehicle not found with the given ID: " + vehicleId);
        }

        Vehicle vehicle = vehicleOpt.get();
        vehicle.setIsArchived(false);
        if (vehicle.getStatus() == VehicleStatus.ARCHIVED) {
            vehicle.setStatus(VehicleStatus.AVAILABLE);
        }
        Vehicle restoredVehicle = vehicleRepository.save(vehicle);

        return modelMapper.map(restoredVehicle, VehicleDto.class);
    }

    public VehicleDto updateVehicle(Long id, VehicleDto vehicleDto) {
        Vehicle existingVehicle = vehicleRepository.findById(id)
                .orElseThrow(() -> new VehicleNotFoundException("Vehicle with ID " + id + " not found"));

        if (!existingVehicle.getPlateNumber().equals(vehicleDto.getPlateNumber())) {
            Optional<Vehicle> vehicleWithSamePlate = vehicleRepository.findByPlateNumber(vehicleDto.getPlateNumber());
            if (vehicleWithSamePlate.isPresent() && !Objects.equals(vehicleWithSamePlate.get().getId(), id)) {
                throw new VehiclePlateNumberConflictException("Vehicle with plate number " + vehicleDto.getPlateNumber() + " already exists");
            }
        }

        existingVehicle.setPlateNumber(vehicleDto.getPlateNumber());
        existingVehicle.setBrand(vehicleDto.getBrand());
        existingVehicle.setModel(vehicleDto.getModel());
        existingVehicle.setType(vehicleDto.getType());
        existingVehicle.setAnnualTax(vehicleDto.getAnnualTax());
        existingVehicle.setColor(vehicleDto.getColor());
        existingVehicle.setSeatsNumber(vehicleDto.getSeatsNumber());
        existingVehicle.setDoorsNumber(vehicleDto.getDoorsNumber());
        existingVehicle.setEngineType(vehicleDto.getEngineType());
        existingVehicle.setBodyType(vehicleDto.getBodyType());
        existingVehicle.setFiscalHorsePower(vehicleDto.getFiscalHorsePower());
        existingVehicle.setTransmissionType(vehicleDto.getTransmissionType());
        existingVehicle.setConsumption(vehicleDto.getConsumption());
        existingVehicle.setDailyRentalPrice(vehicleDto.getDailyRentalPrice());
        existingVehicle.setWeeklyRentalPrice(vehicleDto.getWeeklyRentalPrice());
        existingVehicle.setMonthlyRentalPrice(vehicleDto.getMonthlyRentalPrice());
        existingVehicle.setAcquisitionDate(vehicleDto.getAcquisitionDate());
        existingVehicle.setAgencyRegistrationDate(vehicleDto.getAgencyRegistrationDate());
        if (vehicleDto.getStatus() != null) {
            if (vehicleDto.getStatus() == VehicleStatus.RENTED && existingVehicle.getStatus() != VehicleStatus.RENTED) {
                System.out.println("Warning: Manual update to RENTED status for vehicle " + existingVehicle.getPlateNumber());
            }
            existingVehicle.setStatus(vehicleDto.getStatus());
        }

        Vehicle updatedVehicle = vehicleRepository.save(existingVehicle);

        return modelMapper.map(updatedVehicle, VehicleDto.class);
    }

    public void addImagesToVehicle(Long vehicleId, List<MultipartFile> files, String type) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new VehicleNotFoundException("Vehicle not found"));
        Path uploadDir = Paths.get("uploads/vehicles");
        final long MAX_SIZE = 5 * 1024 * 1024;
        final List<String> ALLOWED_TYPES = List.of("image/jpeg", "image/jpg", "image/png", "image/gif", "image/webp");
        final int MAX_IMAGES = 4;
        int existingImages = vehicle.getImages() != null ? vehicle.getImages().size() : 0;
        int newImages = files != null ? files.size() : 0;
        if (existingImages + newImages > MAX_IMAGES) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "A vehicle cannot have more than 4 images (existing: " + existingImages + ", uploaded: " + newImages + ")");

        }
        try {
            if (!Files.exists(uploadDir)) {
                Files.createDirectories(uploadDir);
            }
            for (MultipartFile file : files) {
                if (file.isEmpty()) continue;
                if (!ALLOWED_TYPES.contains(file.getContentType())) {
                    throw new org.springframework.web.server.ResponseStatusException(
                            org.springframework.http.HttpStatus.BAD_REQUEST,
                            "Only image files (jpeg, png, gif, webp) are allowed. File: " + file.getOriginalFilename());
                }
                if (file.getSize() > MAX_SIZE) {
                    throw new org.springframework.web.server.ResponseStatusException(
                            org.springframework.http.HttpStatus.BAD_REQUEST,
                            "The maximum allowed image size is 5 MB. File: " + file.getOriginalFilename());
                }
                String filename = UUID.randomUUID() + "_" + file.getOriginalFilename();
                Path filePath = uploadDir.resolve(filename);
                Files.write(filePath, file.getBytes());
                Image image = new Image();
                image.setFilePath(filename);
                image.setType("VEHICLE_IMAGE");
                image.setVehicle(vehicle);
                imageRepository.save(image);
                vehicle.getImages().add(image);
            }
            vehicleRepository.save(vehicle);
        } catch (IOException e) {
            throw new RuntimeException("Error saving images", e);
        }
    }

    public void archiveVehicle(Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new VehicleNotFoundException("Vehicle not found with ID " + vehicleId));
        vehicle.setIsArchived(true);
        vehicle.setStatus(VehicleStatus.ARCHIVED);
        vehicleRepository.save(vehicle);
    }

    public boolean isPlateNumberExists(String plateNumber) {
        if (!StringUtils.hasText(plateNumber)) {
            return false;
        }
        return vehicleRepository.existsByPlateNumberAndIsArchivedFalse(plateNumber.trim());
    }

    public List<VehicleDto> getArchivedVehicles() {
        List<Vehicle> archivedVehicles = vehicleRepository.findByIsArchivedTrue();
        return archivedVehicles.stream()
                .map(vehicle -> modelMapper.map(vehicle, VehicleDto.class))
                .collect(Collectors.toList());
    }

    public boolean isPlateNumberExistsForOtherVehicle(String plateNumber, Long vehicleId) {
        if (!StringUtils.hasText(plateNumber) || vehicleId == null) {
            return false;
        }
        return vehicleRepository.existsByPlateNumberAndIdNotAndIsArchivedFalse(plateNumber.trim(), vehicleId);
    }

    public List<VehicleDto> getCurrentVehicles() {
        List<Vehicle> currentVehicles = vehicleRepository.findByIsArchivedFalse();
        return currentVehicles.stream()
                .map(vehicle -> modelMapper.map(vehicle, VehicleDto.class))
                .collect(Collectors.toList());
    }
    public List<VehicleDto> getAvailableVehiclesForRental() {
        List<Vehicle> availableVehicles = vehicleRepository.findByStatusAndIsArchivedFalse(VehicleStatus.AVAILABLE);
        return availableVehicles.stream()
                .map(vehicle -> modelMapper.map(vehicle, VehicleDto.class))
                .collect(Collectors.toList());
    }

    public Long getFleetVehicleCount() {
        return vehicleRepository.countByIsArchivedFalse();
    }

    public Long getTotalVehiclesCount() {
        return vehicleRepository.count();
    }

    public Long getVehicleCountByStatus(VehicleStatus status) {
        return vehicleRepository.countByStatusAndIsArchivedFalse(status);
    }
    public FleetStatisticsDto getFleetStatistics() {
        Long totalVehicles = vehicleRepository.countByIsArchivedFalse();
        Long availableVehicles = vehicleRepository.countByStatusAndIsArchivedFalse(VehicleStatus.AVAILABLE);
        Long rentedVehicles = vehicleRepository.countByStatusAndIsArchivedFalse(VehicleStatus.RENTED);
        Long maintenanceVehicles = vehicleRepository.countByStatusAndIsArchivedFalse(VehicleStatus.MAINTENANCE);
        Long archivedVehicles = vehicleRepository.countByIsArchivedTrue();

        return FleetStatisticsDto.builder()
                .totalVehicles(totalVehicles)
                .availableVehicles(availableVehicles)
                .rentedVehicles(rentedVehicles)
                .maintenanceVehicles(maintenanceVehicles)
                .archivedVehicles(archivedVehicles)
                .build();
    }

    public void recalculateVehicleStatus(Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new VehicleNotFoundException("Vehicle with ID " + vehicleId + " not found"));

        VehicleStatus newStatus = calculateOptimalVehicleStatus(vehicleId);

        if (vehicle.getStatus() != newStatus) {
            vehicle.setStatus(newStatus);
            vehicleRepository.save(vehicle);
        }
    }

    private VehicleStatus calculateOptimalVehicleStatus(Long vehicleId) {
        List<Maintenance> activeMaintenances = getActiveMaintenancesForVehicle(vehicleId);
        if (!activeMaintenances.isEmpty()) {
            return VehicleStatus.MAINTENANCE;
        }

        Vehicle vehicle = vehicleRepository.findById(vehicleId).orElse(null);
        if (vehicle != null && vehicle.getIsArchived()) {
            return VehicleStatus.ARCHIVED;
        }

        return VehicleStatus.AVAILABLE;
    }

    private List<Maintenance> getActiveMaintenancesForVehicle(Long vehicleId) {
        List<Maintenance> allMaintenances = maintenanceRepository.findByVehicleId(vehicleId);

        return allMaintenances.stream()
                .filter(maintenance ->
                        maintenance.getStatus() == MaintenanceStatus.SCHEDULED ||
                                maintenance.getStatus() == MaintenanceStatus.IN_PROGRESS)
                .collect(Collectors.toList());
    }

    public Map<String, Object> syncAllVehicleStatuses() {
        List<Vehicle> allVehicles = vehicleRepository.findByIsArchivedFalse();
        int updatedCount = 0;
        List<Map<String, Object>> updates = new ArrayList<>();

        for (Vehicle vehicle : allVehicles) {
            VehicleStatus oldStatus = vehicle.getStatus();
            VehicleStatus newStatus = calculateOptimalVehicleStatus(vehicle.getId());

            if (oldStatus != newStatus) {
                vehicle.setStatus(newStatus);
                vehicleRepository.save(vehicle);
                updatedCount++;

                Map<String, Object> update = new HashMap<>();
                update.put("vehicleId", vehicle.getId());
                update.put("plateNumber", vehicle.getPlateNumber());
                update.put("oldStatus", oldStatus);
                update.put("newStatus", newStatus);
                updates.add(update);
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("totalVehicles", allVehicles.size());
        result.put("updatedCount", updatedCount);
        result.put("updates", updates);
        result.put("timestamp", System.currentTimeMillis());

        return result;
    }
}