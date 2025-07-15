package fr.norsys.renthub.backend.vehicles.model;

import com.fasterxml.jackson.core.JsonToken;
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

    public Vehicle(long l, String s, String toyota, long l1, String suv, long l2, String black, long l3, long l4, VehiculeEngineType vehiculeEngineType, VehicleBodyType vehicleBodyType, long l5, VehicleTransmissionType vehicleTransmissionType, long l6, long l7, long l8, long l9, Date date, Date date1) {
    }

    public Vehicle() {

    }

    public static VehicleBuilder builder() {
        return new VehicleBuilder();
    }

    public static class VehicleBuilder {
        private Long id;
        private String plateNumber;
        public String brand;
        public long model;
        public String type;
        public long annualTax;
        public String color;
        public Long seatsNumber;
        public Long doorsNumber;
        @Enumerated(EnumType.STRING)
        public VehiculeEngineType engineType;
        @Enumerated(EnumType.STRING)
        public VehicleBodyType bodyType;
        public Long fiscalHorsePower;
        @Enumerated(EnumType.STRING)
        public VehicleTransmissionType transmissionType;
        public Long consumption;
        public Long dailyRentalPrice;
        public Long weeklyRentalPrice;
        public Long monthlyRentalPrice;
        public Date acquisitionDate;
        public Date agencyRegistrationDate;


        public VehicleBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public VehicleBuilder plateNumber(String plateNumber) {
            this.plateNumber = plateNumber;
            return this;
        }

        public VehicleBuilder brand(String brand) {
            this.brand = brand;
            return this;
        }

        public VehicleBuilder model(Long model) {
            this.model = model;
            return this;
        }

        public VehicleBuilder type(String type) {
            this.type = type;
            return this;
        }

        public VehicleBuilder annualTax(Long annualTax) {
            this.annualTax = annualTax;
            return this;
        }

        public VehicleBuilder color(String color) {
            this.color = color;
            return this;
        }

        public VehicleBuilder seatsNumber(Long seatsNumber) {
            this.seatsNumber = seatsNumber;
            return this;
        }

        public VehicleBuilder doorsNumber(Long doorsNumber) {
            this.doorsNumber = doorsNumber;
            return this;
        }

        public VehicleBuilder engineType(VehiculeEngineType engineType) {
            this.engineType = engineType;
            return this;
        }

        public VehicleBuilder bodyType(VehicleBodyType bodyType) {
            this.bodyType = bodyType;
            return this;
        }

        public VehicleBuilder fiscalHorsePower(Long fiscalHorsePower) {
            this.fiscalHorsePower = fiscalHorsePower;
            return this;
        }

        public VehicleBuilder transmissionType(VehicleTransmissionType transmissionType) {
            this.transmissionType = transmissionType;
            return this;
        }

        public VehicleBuilder consumption(Long consumption) {
            this.consumption = consumption;
            return this;
        }

        public VehicleBuilder dailyRentalPrice(Long dailyRentalPrice) {
            this.dailyRentalPrice = dailyRentalPrice;
            return this;
        }

        public VehicleBuilder weeklyRentalPrice(Long weeklyRentalPrice) {
            this.weeklyRentalPrice = weeklyRentalPrice;
            return this;
        }

        public VehicleBuilder monthlyRentalPrice(Long monthlyRentalPrice) {
            this.monthlyRentalPrice = monthlyRentalPrice;
            return this;
        }

        public VehicleBuilder acquisitionDate(Date acquisitionDate) {
            this.acquisitionDate = acquisitionDate;
            return this;
        }

        public VehicleBuilder agencyRegistrationDate(Date agencyRegistrationDate) {
            this.agencyRegistrationDate = agencyRegistrationDate;
            return this;
        }

        // ... méthodes pour tous les champs ...

        public Vehicle build() {
            Vehicle vehicle = new Vehicle();
            vehicle.setId(this.id);
            vehicle.setPlateNumber(this.plateNumber);
            vehicle.setBrand(this.brand);
            vehicle.setModel(this.model);
            vehicle.setType(this.type);
            vehicle.setAnnualTax(this.annualTax);
            vehicle.setColor(this.color);
            vehicle.setSeatsNumber(this.seatsNumber);
            vehicle.setDoorsNumber(this.doorsNumber);
            vehicle.setEngineType(this.engineType);
            vehicle.setBodyType(this.bodyType);
            vehicle.setFiscalHorsePower(this.fiscalHorsePower);
            vehicle.setTransmissionType(this.transmissionType);
            vehicle.setConsumption(this.consumption);
            vehicle.setDailyRentalPrice(this.dailyRentalPrice);
            vehicle.setWeeklyRentalPrice(this.weeklyRentalPrice);
            vehicle.setMonthlyRentalPrice(this.monthlyRentalPrice);
            vehicle.setAcquisitionDate(this.acquisitionDate);
            vehicle.setAgencyRegistrationDate(this.agencyRegistrationDate);
            return vehicle;
        }


    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setPlateNumber(String plateNumber) {
        this.plateNumber = plateNumber;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public void setModel(Long model) {
        this.model = model;
    }

    public void setType(String type) {
        this.type = type;
    }

    public void setAnnualTax(Long annualTax) {
        this.annualTax = annualTax;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public void setSeatsNumber(Long seatsNumber) {
        this.seatsNumber = seatsNumber;
    }

    public void setDoorsNumber(Long doorsNumber) {
        this.doorsNumber = doorsNumber;
    }

    public void setEngineType(VehiculeEngineType engineType) {
        this.engineType = engineType;
    }

    public void setBodyType(VehicleBodyType bodyType) {
        this.bodyType = bodyType;
    }

    public void setFiscalHorsePower(Long fiscalHorsePower) {
        this.fiscalHorsePower = fiscalHorsePower;
    }

    public void setTransmissionType(VehicleTransmissionType transmissionType) {
        this.transmissionType = transmissionType;
    }

    public void setConsumption(Long consumption) {
        this.consumption = consumption;
    }

    public void setDailyRentalPrice(Long dailyRentalPrice) {
        this.dailyRentalPrice = dailyRentalPrice;
    }

    public void setWeeklyRentalPrice(Long weeklyRentalPrice) {
        this.weeklyRentalPrice = weeklyRentalPrice;
    }

    public void setMonthlyRentalPrice(Long monthlyRentalPrice) {
        this.monthlyRentalPrice = monthlyRentalPrice;
    }

    public void setAcquisitionDate(Date acquisitionDate) {
        this.acquisitionDate = acquisitionDate;
    }

    public void setAgencyRegistrationDate(Date agencyRegistrationDate) {
        this.agencyRegistrationDate = agencyRegistrationDate;
    }




}
