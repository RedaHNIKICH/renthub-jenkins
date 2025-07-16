package fr.norsys.renthub.backend.vehicles.service;

import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.exceptions.VehicleNotFoundException;
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import fr.norsys.renthub.backend.vehicles.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.web.server.ResponseStatusException;


@RequiredArgsConstructor
@Service
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final ModelMapper modelMapper;


    @Value("${renthub.upload.directory:uploads/vehicles}")
    private String uploadDirectory;
public VehicleDto saveVehicle(VehicleDto vehicleDto){
        Vehicle vehicle = modelMapper.map(vehicleDto, Vehicle.class);
        return modelMapper.map(vehicleRepository.save(vehicle), VehicleDto.class);
    }

    public VehicleDto getVehicleByPlateNumber(String plateNumber) {
        Vehicle vehicle = vehicleRepository.findByPlateNumber(plateNumber)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found"));
        return modelMapper.map(vehicle, VehicleDto.class);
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

    public List<VehicleDto> getArchivedVehicles() {
            List<Vehicle> archivedVehicles = vehicleRepository.findByIsArchivedTrue();
            return archivedVehicles.stream()
                    .map(vehicle -> modelMapper.map(vehicle, VehicleDto.class))
                    .collect(Collectors.toList());
        }
    }



