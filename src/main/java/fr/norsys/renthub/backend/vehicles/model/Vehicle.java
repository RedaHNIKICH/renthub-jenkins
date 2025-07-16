package fr.norsys.renthub.backend.vehicles.model;

import fr.norsys.renthub.backend.vehicles.enums.VehicleBodyType;
import fr.norsys.renthub.backend.vehicles.enums.VehicleTransmissionType;
import fr.norsys.renthub.backend.vehicles.enums.VehiculeEngineType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

@Entity
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class Vehicle {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(unique = true, nullable = false)
    private String plateNumber;
    private String brand;
    private Long model;
    private String type;
    private Long annualTax;
    private String color;
    private Long seatsNumber;
    private Long doorsNumber;
    @Enumerated(EnumType.STRING)
    private VehiculeEngineType engineType;
    @Enumerated(EnumType.STRING)
    private VehicleBodyType bodyType;
    private Long fiscalHorsePower;
    @Enumerated(EnumType.STRING)
    private VehicleTransmissionType transmissionType;
    private Long consumption;
    private Long dailyRentalPrice;
    private Long weeklyRentalPrice;
    private Long monthlyRentalPrice;
    private Date acquisitionDate;
    private Date agencyRegistrationDate;
    @Column(name = "is_archived", nullable = false)
    @Builder.Default
    private Boolean isArchived = false;
}