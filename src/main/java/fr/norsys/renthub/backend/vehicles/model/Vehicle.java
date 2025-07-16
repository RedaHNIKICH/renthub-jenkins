package fr.norsys.renthub.backend.vehicles.model;

import fr.norsys.renthub.backend.vehicles.enums.VehicleBodyType;
import fr.norsys.renthub.backend.vehicles.enums.VehicleTransmissionType;
import fr.norsys.renthub.backend.vehicles.enums.VehiculeEngineType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;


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
    @OneToMany(mappedBy = "vehicle", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Image> images = new ArrayList<>();
    public Vehicle(Long id, String plateNumber, String brand, Long model, String type, Long annualTax,
                   String color, Long seatsNumber, Long doorsNumber, VehiculeEngineType engineType,
                   VehicleBodyType bodyType, Long fiscalHorsePower, VehicleTransmissionType transmissionType,
                   Long consumption, Long dailyRentalPrice, Long weeklyRentalPrice, Long monthlyRentalPrice,
                   Date acquisitionDate, Date agencyRegistrationDate, Boolean isArchived) {
        this.id = id;
        this.plateNumber = plateNumber;
        this.brand = brand;
        this.model = model;
        this.type = type;
        this.annualTax = annualTax;
        this.color = color;
        this.seatsNumber = seatsNumber;
        this.doorsNumber = doorsNumber;
        this.engineType = engineType;
        this.bodyType = bodyType;
        this.fiscalHorsePower = fiscalHorsePower;
        this.transmissionType = transmissionType;
        this.consumption = consumption;
        this.dailyRentalPrice = dailyRentalPrice;
        this.weeklyRentalPrice = weeklyRentalPrice;
        this.monthlyRentalPrice = monthlyRentalPrice;
        this.acquisitionDate = acquisitionDate;
        this.agencyRegistrationDate = agencyRegistrationDate;
        this.isArchived = isArchived;
        this.images = new ArrayList<>();
    }

}