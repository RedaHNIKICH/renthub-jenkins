package fr.norsys.renthub.backend.vehicles.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FleetStatisticsDto {
    private Long totalVehicles;
    private Long availableVehicles;
    private Long rentedVehicles;
    private Long maintenanceVehicles;
    private Long archivedVehicles;
}