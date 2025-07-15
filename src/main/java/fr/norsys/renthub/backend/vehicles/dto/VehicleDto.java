package fr.norsys.renthub.backend.vehicles.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import fr.norsys.renthub.backend.vehicles.enums.VehicleBodyType;
import fr.norsys.renthub.backend.vehicles.enums.VehicleTransmissionType;
import fr.norsys.renthub.backend.vehicles.enums.VehiculeEngineType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@AllArgsConstructor
@NoArgsConstructor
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
    @JsonProperty("isArchived")
    @JsonAlias("archived")
    private boolean isArchived;
}