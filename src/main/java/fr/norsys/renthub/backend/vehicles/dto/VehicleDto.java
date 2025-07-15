package fr.norsys.renthub.backend.vehicles.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import fr.norsys.renthub.backend.vehicles.enums.VehicleBodyType;
import fr.norsys.renthub.backend.vehicles.enums.VehicleTransmissionType;
import fr.norsys.renthub.backend.vehicles.enums.VehiculeEngineType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class VehicleDto {
    private long id;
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

    public VehicleDto(long l, String s, String toyota, long l1, String suv, long l2, String black, long l3, long l4, VehiculeEngineType vehiculeEngineType, VehicleBodyType vehicleBodyType, long l5, VehicleTransmissionType vehicleTransmissionType, long l6, long l7, long l8, long l9, Date date, Date date1) {
    }


    public long getId() {
        return id;
    }

    public String getBrand() {
        return brand;
    }

    public String getPlateNumber() {
        return plateNumber;
    }
}
