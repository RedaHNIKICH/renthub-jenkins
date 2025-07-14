package fr.norsys.renthub.backend.vehicles.model;

import fr.norsys.renthub.backend.vehicles.enums.VehicleBodyType;
import fr.norsys.renthub.backend.vehicles.enums.VehicleTransmissionType;
import fr.norsys.renthub.backend.vehicles.enums.VehiculeEngineType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.awt.*;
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
    private long id;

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

    @OneToMany(mappedBy = "vehicle", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Image> images = new ArrayList<>();

    public Vehicle(long l, String s, String toyota, long l1, String suv, long l2, String black, long l3, long l4, VehiculeEngineType vehiculeEngineType, VehicleBodyType vehicleBodyType, long l5, VehicleTransmissionType vehicleTransmissionType, long l6, long l7, long l8, long l9, Date date, Date date1) {
    }
}