package fr.norsys.renthub.backend.maintenances.service;

import fr.norsys.renthub.backend.maintenances.dto.MaintenanceDto;
import fr.norsys.renthub.backend.maintenances.exceptions.MaintenanceNotFoundException;
import fr.norsys.renthub.backend.maintenances.exceptions.NoProvidersAssociatedException;
import fr.norsys.renthub.backend.maintenances.model.Maintenance;
import fr.norsys.renthub.backend.maintenances.repository.MaintenanceRepository;
import fr.norsys.renthub.backend.providers.dto.ProviderDto;
import fr.norsys.renthub.backend.providers.exceptions.ProviderNotFoundException;
import fr.norsys.renthub.backend.providers.model.Provider;
import fr.norsys.renthub.backend.providers.repository.ProviderRepository;
import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import fr.norsys.renthub.backend.vehicles.repository.VehicleRepository;
import fr.norsys.renthub.backend.vehicles.exceptions.VehicleNotFoundException;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class MaintenanceService {

    private final MaintenanceRepository maintenanceRepository;
    private final VehicleRepository vehicleRepository;
    private final ProviderRepository providerRepository;
    private final ModelMapper modelMapper;

    public MaintenanceDto saveMaintenance(MaintenanceDto maintenanceDto) {
        Maintenance maintenance = modelMapper.map(maintenanceDto, Maintenance.class);

        if (maintenanceDto.getVehicles() != null && !maintenanceDto.getVehicles().isEmpty()) {
            List<Long> vehicleIds = maintenanceDto.getVehicles().stream()
                    .map(VehicleDto::getId)
                    .filter(id -> id != null)
                    .collect(Collectors.toList());

            if (!vehicleIds.isEmpty()) {
                List<Vehicle> vehicles = vehicleRepository.findAllById(vehicleIds);
                if (vehicles.size() != vehicleIds.size()) {
                    throw new VehicleNotFoundException("One or more specified vehicles do not exist");
                }
                maintenance.setVehicles(vehicles);
            } else {
                maintenance.setVehicles(Collections.emptyList());
            }
        } else {
            maintenance.setVehicles(Collections.emptyList());
        }

        if (maintenanceDto.getProviders() != null && !maintenanceDto.getProviders().isEmpty()) {
            List<Long> providerIds = maintenanceDto.getProviders().stream()
                    .map(ProviderDto::getId)
                    .filter(id -> id != null)
                    .collect(Collectors.toList());

            if (!providerIds.isEmpty()) {
                List<Provider> providers = providerRepository.findAllById(providerIds);
                if (providers.size() != providerIds.size()) {
                    throw new ProviderNotFoundException("One or more specified providers do not exist");
                }
                maintenance.setProviders(providers);
            } else {
                maintenance.setProviders(Collections.emptyList());
            }
        } else {
            maintenance.setProviders(Collections.emptyList());
        }

        Maintenance savedMaintenance = maintenanceRepository.save(maintenance);
        return convertToDto(savedMaintenance);
    }

    public List<Vehicle> getVehiclesByMaintenanceId(Long maintenanceId) {
        Maintenance maintenance = maintenanceRepository.findById(maintenanceId)
                .orElseThrow(() -> new MaintenanceNotFoundException("Maintenance with ID " + maintenanceId + " not found"));
        return maintenance.getVehicles();
    }

    @Transactional(readOnly = true)
    public List<ProviderDto> getMaintenanceProviders(Long maintenanceId) {
        Optional<Maintenance> maintenanceOptional = maintenanceRepository.findByIdWithProviders(maintenanceId);

        if (maintenanceOptional.isEmpty()) {
            throw new MaintenanceNotFoundException("Maintenance with ID " + maintenanceId + " not found");
        }

        Maintenance maintenance = maintenanceOptional.get();

        if (maintenance.getProviders() == null || maintenance.getProviders().isEmpty()) {
            throw new NoProvidersAssociatedException("No providers associated with maintenance ID " + maintenanceId);
        }

        return maintenance.getProviders().stream()
                .map(provider -> modelMapper.map(provider, ProviderDto.class))
                .collect(Collectors.toList());
    }

    private MaintenanceDto convertToDto(Maintenance maintenance) {
        MaintenanceDto maintenanceDto = modelMapper.map(maintenance, MaintenanceDto.class);

        if (maintenance.getVehicles() != null && !maintenance.getVehicles().isEmpty()) {
            List<VehicleDto> vehicleDtos = maintenance.getVehicles().stream()
                    .map(vehicle -> modelMapper.map(vehicle, VehicleDto.class))
                    .collect(Collectors.toList());
            maintenanceDto.setVehicles(vehicleDtos);
        }

        if (maintenance.getProviders() != null && !maintenance.getProviders().isEmpty()) {
            List<ProviderDto> providerDtos = maintenance.getProviders().stream()
                    .map(provider -> modelMapper.map(provider, ProviderDto.class))
                    .collect(Collectors.toList());
            maintenanceDto.setProviders(providerDtos);
        }

        return maintenanceDto;
    }

    public List<MaintenanceDto> getMaintenancesByVehicleId(Long vehicleId) {
        if (!vehicleRepository.existsById(vehicleId)) {
            throw new VehicleNotFoundException("Vehicle with id " + vehicleId + " not found");
        }

        List<Maintenance> maintenances = maintenanceRepository.findByVehicleId(vehicleId);
        return maintenances.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<MaintenanceDto> getAllMaintenances() {
        List<Maintenance> maintenances = maintenanceRepository.findAll();
        return maintenances.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public MaintenanceDto getMaintenanceById(Long id) {
        Maintenance maintenance = maintenanceRepository.findById(id)
                .orElseThrow(() -> new MaintenanceNotFoundException("Maintenance with ID " + id + " not found"));
        return convertToDto(maintenance);
    }
}