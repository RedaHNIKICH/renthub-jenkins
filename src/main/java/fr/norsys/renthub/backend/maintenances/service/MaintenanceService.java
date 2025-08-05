package fr.norsys.renthub.backend.maintenances.service;

import fr.norsys.renthub.backend.maintenances.dto.MaintenanceDto;
import fr.norsys.renthub.backend.maintenances.exceptions.MaintenanceNotFoundException;
import fr.norsys.renthub.backend.maintenances.exceptions.NoProvidersAssociatedException;
import fr.norsys.renthub.backend.maintenances.exceptions.InvalidMaintenanceStatusException;
import fr.norsys.renthub.backend.maintenances.exceptions.InvalidMaintenanceDateException;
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
import java.time.LocalDateTime;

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
        if (maintenance == null) {
            throw new IllegalArgumentException("Maintenance cannot be null");
        }
        
        MaintenanceDto maintenanceDto = modelMapper.map(maintenance, MaintenanceDto.class);

        if (maintenance.getVehicles() != null && !maintenance.getVehicles().isEmpty()) {
            List<VehicleDto> vehicleDtos = maintenance.getVehicles().stream()
                    .map(vehicle -> modelMapper.map(vehicle, VehicleDto.class))
                    .collect(Collectors.toList());
            maintenanceDto.setVehicles(vehicleDtos);
        } else {
            maintenanceDto.setVehicles(Collections.emptyList());
        }

        if (maintenance.getProviders() != null && !maintenance.getProviders().isEmpty()) {
            List<ProviderDto> providerDtos = maintenance.getProviders().stream()
                    .map(provider -> modelMapper.map(provider, ProviderDto.class))
                    .collect(Collectors.toList());
            maintenanceDto.setProviders(providerDtos);
        } else {
            maintenanceDto.setProviders(Collections.emptyList());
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

    public MaintenanceDto updateMaintenance(Long id, MaintenanceDto maintenanceDto) {
        Maintenance existingMaintenance = maintenanceRepository.findById(id)
                .orElseThrow(() -> new MaintenanceNotFoundException("Maintenance with ID " + id + " not found"));
        
        existingMaintenance.setName(maintenanceDto.getName());
        existingMaintenance.setDescription(maintenanceDto.getDescription());
        existingMaintenance.setTotalAmount(maintenanceDto.getTotalAmount());
        
        // Handle status change first to set default dates if needed
        handleStatusChange(existingMaintenance, maintenanceDto);
        
        // Validate after status change has been handled
        validateMaintenanceUpdate(existingMaintenance, maintenanceDto);
        if (maintenanceDto.getVehicles() != null && !maintenanceDto.getVehicles().isEmpty()) {
            List<Long> vehicleIds = maintenanceDto.getVehicles().stream()
                    .map(VehicleDto::getId)
                    .filter(vehicleId -> vehicleId != null)
                    .collect(Collectors.toList());

            if (!vehicleIds.isEmpty()) {
                List<Vehicle> vehicles = vehicleRepository.findAllById(vehicleIds);
                if (vehicles.size() != vehicleIds.size()) {
                    throw new VehicleNotFoundException("One or more specified vehicles do not exist");
                }
                existingMaintenance.setVehicles(vehicles);
            } else {
                existingMaintenance.setVehicles(Collections.emptyList());
            }
        } else {
            existingMaintenance.setVehicles(Collections.emptyList());
        }

        if (maintenanceDto.getProviders() != null && !maintenanceDto.getProviders().isEmpty()) {
            List<Long> providerIds = maintenanceDto.getProviders().stream()
                    .map(ProviderDto::getId)
                    .filter(providerId -> providerId != null)
                    .collect(Collectors.toList());

            if (!providerIds.isEmpty()) {
                List<Provider> providers = providerRepository.findAllById(providerIds);
                if (providers.size() != providerIds.size()) {
                    throw new ProviderNotFoundException("One or more specified providers do not exist");
                }
                existingMaintenance.setProviders(providers);
            } else {
                existingMaintenance.setProviders(Collections.emptyList());
            }
        } else {
            existingMaintenance.setProviders(Collections.emptyList());
        }

        Maintenance updatedMaintenance = maintenanceRepository.save(existingMaintenance);
        return convertToDto(updatedMaintenance);
    }

    private void validateMaintenanceUpdate(Maintenance existingMaintenance, MaintenanceDto maintenanceDto) {
        if (existingMaintenance.getStatus() == fr.norsys.renthub.backend.maintenances.enums.MaintenanceStatus.SCHEDULED) {
            if (existingMaintenance.getScheduledDate() == null) {
                throw new InvalidMaintenanceDateException("Scheduled date is required for SCHEDULED status");
            }
            if (existingMaintenance.getEstimatedEndDate() != null && 
                existingMaintenance.getScheduledDate().isAfter(existingMaintenance.getEstimatedEndDate())) {
                throw new InvalidMaintenanceDateException("Scheduled date cannot be after estimated end date");
            }
        }
        if (existingMaintenance.getStatus() == fr.norsys.renthub.backend.maintenances.enums.MaintenanceStatus.IN_PROGRESS) {
            if (existingMaintenance.getScheduledDate() == null) {
                throw new InvalidMaintenanceDateException("Scheduled date is required for IN_PROGRESS status");
            }
            if (existingMaintenance.getScheduledDate().isAfter(LocalDateTime.now())) {
                throw new InvalidMaintenanceDateException("Scheduled date cannot be in the future for IN_PROGRESS status");
            }
        }
        if (existingMaintenance.getStatus() == fr.norsys.renthub.backend.maintenances.enums.MaintenanceStatus.COMPLETED) {
            if (existingMaintenance.getActualEndDate() == null) {
                throw new InvalidMaintenanceDateException("Actual end date is required for COMPLETED status");
            }
        }
    }

    private void handleStatusChange(Maintenance existingMaintenance, MaintenanceDto maintenanceDto) {
        fr.norsys.renthub.backend.maintenances.enums.MaintenanceStatus newStatus = maintenanceDto.getStatus();
        fr.norsys.renthub.backend.maintenances.enums.MaintenanceStatus oldStatus = existingMaintenance.getStatus();

        if (newStatus == fr.norsys.renthub.backend.maintenances.enums.MaintenanceStatus.CANCELLED) {
            existingMaintenance.setScheduledDate(null);
            existingMaintenance.setEstimatedEndDate(null);
            existingMaintenance.setActualEndDate(null);
        }
        else if (newStatus == fr.norsys.renthub.backend.maintenances.enums.MaintenanceStatus.COMPLETED) {
            if (maintenanceDto.getActualEndDate() == null) {
                existingMaintenance.setActualEndDate(LocalDateTime.now());
            } else {
                existingMaintenance.setActualEndDate(maintenanceDto.getActualEndDate());
            }
        }
        else {
            existingMaintenance.setScheduledDate(maintenanceDto.getScheduledDate());
            existingMaintenance.setEstimatedEndDate(maintenanceDto.getEstimatedEndDate());
            existingMaintenance.setActualEndDate(maintenanceDto.getActualEndDate());
        }

        existingMaintenance.setStatus(newStatus);
    }

    public MaintenanceDto getMaintenanceById(Long id) {
        Maintenance maintenance = maintenanceRepository.findById(id)
                .orElseThrow(() -> new MaintenanceNotFoundException("Maintenance with ID " + id + " not found"));
        return convertToDto(maintenance);
    }
}