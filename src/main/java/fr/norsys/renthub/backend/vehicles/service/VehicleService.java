package fr.norsys.renthub.backend.vehicles.service;

import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.exceptions.VehicleNotFoundException;
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import fr.norsys.renthub.backend.vehicles.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Optional;

@RequiredArgsConstructor
@Service
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final ModelMapper modelMapper;

    public VehicleDto saveVehicle(VehicleDto vehicleDto){
        Vehicle vehicle = modelMapper.map(vehicleDto, Vehicle.class);
        return modelMapper.map(vehicleRepository.save(vehicle), VehicleDto.class);
    }

    public VehicleDto getVehicleById(Long id) {
        Vehicle vehicle = vehicleRepository.findById(id)
                .orElseThrow(() -> new VehicleNotFoundException("Vehicle with ID " + id + " not found"));
        return modelMapper.map(vehicle, VehicleDto.class);
    }

    public void deleteVehicleById(Long id) {
        Vehicle vehicle = vehicleRepository.findById(id)
                .orElseThrow(() -> new VehicleNotFoundException("Vehicle with ID " + id + " not found"));
        vehicleRepository.delete(vehicle);
    }

    public VehicleDto restoreVehicle(Long vehicleId) {
        Optional<Vehicle> vehicleOpt = vehicleRepository.findByIdAndIsArchivedTrue(vehicleId);

        if (vehicleOpt.isEmpty()) {
            throw new VehicleNotFoundException("Archived vehicle not found with the given ID: " + vehicleId);
        }

        Vehicle vehicle = vehicleOpt.get();
        vehicle.setIsArchived(false);
        Vehicle restoredVehicle = vehicleRepository.save(vehicle);

        return modelMapper.map(restoredVehicle, VehicleDto.class);
    }

    public boolean isPlateNumberExists(String plateNumber) {
        if (!StringUtils.hasText(plateNumber)) {
            return false;
        }
        return vehicleRepository.existsByPlateNumberAndIsArchivedFalse(plateNumber.trim());
    }

    public boolean isPlateNumberExistsForOtherVehicle(String plateNumber, Long vehicleId) {
        if (!StringUtils.hasText(plateNumber) || vehicleId == null) {
            return false;
        }
        return vehicleRepository.existsByPlateNumberAndIdNotAndIsArchivedFalse(plateNumber.trim(), vehicleId);
    }
}