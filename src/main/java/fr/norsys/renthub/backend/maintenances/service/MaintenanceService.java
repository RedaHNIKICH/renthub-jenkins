package fr.norsys.renthub.backend.maintenances.service;

import fr.norsys.renthub.backend.maintenances.dto.MaintenanceDto;
import fr.norsys.renthub.backend.maintenances.model.Maintenance;
import fr.norsys.renthub.backend.maintenances.repository.MaintenanceRepository;
import fr.norsys.renthub.backend.providers.exceptions.ProviderNotFoundException;
import fr.norsys.renthub.backend.providers.model.Provider;
import fr.norsys.renthub.backend.providers.repository.ProviderRepository;
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import fr.norsys.renthub.backend.vehicles.repository.VehicleRepository;
import fr.norsys.renthub.backend.vehicles.exceptions.VehicleNotFoundException;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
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
        if (maintenanceDto.getVehicleIds() != null && !maintenanceDto.getVehicleIds().isEmpty()) {
            List<Vehicle> vehicles = vehicleRepository.findAllById(maintenanceDto.getVehicleIds());
            if (vehicles.size() != maintenanceDto.getVehicleIds().size()) {
                throw new VehicleNotFoundException("One or more specified vehicles do not exist");
            }
            maintenance.setVehicles(vehicles);
        }
        if (maintenanceDto.getProviderIds() != null && !maintenanceDto.getProviderIds().isEmpty()) {
            List<Provider> providers = providerRepository.findAllById(maintenanceDto.getProviderIds());
            if (providers.size() != maintenanceDto.getProviderIds().size()) {
                throw new ProviderNotFoundException("One or more specified providers do not exist");
            }
            maintenance.setProviders(providers);
        }

        Maintenance savedMaintenance = maintenanceRepository.save(maintenance);
        return convertToDto(savedMaintenance);
    }

    MaintenanceDto convertToDto(Maintenance maintenance) {
        MaintenanceDto maintenanceDto = modelMapper.map(maintenance, MaintenanceDto.class);

        if (maintenance.getVehicles() != null && !maintenance.getVehicles().isEmpty()) {
            maintenanceDto.setVehicleIds(maintenance.getVehicles().stream()
                    .map(Vehicle::getId)
                    .collect(Collectors.toList()));
        }

        if (maintenance.getProviders() != null && !maintenance.getProviders().isEmpty()) {
            maintenanceDto.setProviderIds(maintenance.getProviders().stream()
                    .map(Provider::getId)
                    .collect(Collectors.toList()));
        }
        return maintenanceDto;
    }
}