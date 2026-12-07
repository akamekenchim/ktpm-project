package com.bluemoon.bluemoon_backend.entity;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity 
@Table (name = "vehicle")
public class Vehicle {
    @Id 
    @GeneratedValue (strategy = GenerationType.IDENTITY)
    @Column (name = "vehicle_id")
    private Integer vehicleId;

    @ManyToOne(fetch = FetchType.LAZY) 
    @JoinColumn (name = "household_id", nullable = false)
    private Household household;

    @Column (name = "plate_number", length = 20, nullable = false, unique = true)
    private String plateNumber;

    @Column (name = "vehicle_type", length = 20, nullable = false)
    private String vehicleType;

    @Column (name = "brand", length = 30)
    private String brand;

    @Column (name = "registered_date")
    private LocalDate registeredDate;

    @Column (name = "vehicle_status", length = 20, nullable = false)
    private String vehicleStatus = "ACTIVE";

    public Integer getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(Integer vehicleId) {
        this.vehicleId = vehicleId;
    }

    public Household getHousehold() {
        return household;
    }

    public void setHousehold(Household household) {
        this.household = household;
    }

    public String getPlateNumber() {
        return plateNumber;
    }

    public void setPlateNumber(String plateNumber) {
        this.plateNumber = plateNumber;
    }

    public String getVehicleType() {
        return vehicleType;
    }

    public void setVehicleType(String vehicleType) {
        this.vehicleType = vehicleType;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public LocalDate getRegisteredDate() {
        return registeredDate;
    }

    public void setRegisteredDate(LocalDate registeredDate) {
        this.registeredDate = registeredDate;
    }

    public String getVehicleStatus() {
        return vehicleStatus;
    }

    public void setVehicleStatus(String vehicleStatus) {
        this.vehicleStatus = vehicleStatus;
    }
}
