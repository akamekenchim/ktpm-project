package com.bluemoon.bluemoon_backend.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity 
@Table (name = "apartment")
public class Apartment {
    @Id 
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column (name = "apartment_id")
    private Integer apartmentId;

    @Column (name = "apartment_code", length = 15, nullable = false)
    private String apartmentCode;

    @Column (name = "apartment_floor", nullable = false)
    private int apartmentFloor;

    @Column (name = "apartment_area", nullable = false)
    private BigDecimal apartmentArea;

    @Column (name = "apartment_type", length = 15, nullable = false)
    private String apartmentType;

    @Column (name = "apartment_status", length = 20, nullable = false)
    private String apartmentStatus;

    @Column (name = "note")
    private String note;

    public Integer getApartmentId() {
        return apartmentId;
    }

    public void setApartmentId(Integer apartmentId) {
        this.apartmentId = apartmentId;
    }

    public String getApartmentCode() {
        return apartmentCode;
    }

    public void setApartmentCode(String apartmentCode) {
        this.apartmentCode = apartmentCode;
    }

    public int getApartmentFloor() {
        return apartmentFloor;
    }

    public void setApartmentFloor(int apartmentFloor) {
        this.apartmentFloor = apartmentFloor;
    }

    public BigDecimal getApartmentArea() {
        return apartmentArea;
    }

    public void setApartmentArea(BigDecimal apartmentArea) {
        this.apartmentArea = apartmentArea;
    }

    public String getApartmentType() {
        return apartmentType;
    }

    public void setApartmentType(String apartmentType) {
        this.apartmentType = apartmentType;
    }

    public String getApartmentStatus() {
        return apartmentStatus;
    }

    public void setApartmentStatus(String apartmentStatus) {
        this.apartmentStatus = apartmentStatus;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
