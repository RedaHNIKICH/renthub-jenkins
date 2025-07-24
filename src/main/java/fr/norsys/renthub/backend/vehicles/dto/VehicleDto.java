package fr.norsys.renthub.backend.vehicles.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import fr.norsys.renthub.backend.vehicles.enums.VehicleBodyType;
import fr.norsys.renthub.backend.vehicles.enums.VehicleTransmissionType;
import fr.norsys.renthub.backend.vehicles.enums.VehiculeEngineType;
import fr.norsys.renthub.backend.vehicles.enums.VehicleStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class VehicleDto {
    private Long id;
    private String plateNumber;
    private String brand;
    private Long model;
    private String type;
    private Long annualTax;
    private String color;
    private Long seatsNumber;
    private Long doorsNumber;
    private VehiculeEngineType engineType;
    private VehicleBodyType bodyType;
    private Long fiscalHorsePower;
    private VehicleTransmissionType transmissionType;
    private Long consumption;
    private Long dailyRentalPrice;
    private Long weeklyRentalPrice;
    private Long monthlyRentalPrice;
    private Date acquisitionDate;
    private Date agencyRegistrationDate;
    private VehicleStatus status;
}

