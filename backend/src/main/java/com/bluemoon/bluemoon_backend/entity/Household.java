package com.bluemoon.bluemoon_backend.entity;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity 
@Table (name = "household")
public class Household {
    @Id 
    @GeneratedValue (strategy = GenerationType.IDENTITY)
    @Column (name = "household_id")
    private Integer householdId;

    @ManyToOne(fetch = FetchType.LAZY) 
    @JoinColumn (name = "apartment_id", nullable = false)
    private Apartment apartment;

    @Column (name = "household_code", length = 15, nullable = false)
    private String householdCode;
    
    @Column (name = "move_in_date", nullable = false)
    private LocalDate moveInDate;

    @Column (name = "move_out_date")
    private LocalDate moveOutDate;

    @Column (name = "household_status", length = 20, nullable = false)
    private String householdStatus;

    public Integer getHouseholdId() {
        return householdId;
    }

    public void setHouseholdId(Integer householdId) {
        this.householdId = householdId;
    }

    public Apartment getApartment() {
        return apartment;
    }

    public void setApartment(Apartment apartment) {
        this.apartment = apartment;
    }

    public String getHouseholdCode() {
        return householdCode;
    }

    public void setHouseholdCode(String householdCode) {
        this.householdCode = householdCode;
    }

    public LocalDate getMoveInDate() {
        return moveInDate;
    }

    public void setMoveInDate(LocalDate moveInDate) {
        this.moveInDate = moveInDate;
    }

    public LocalDate getMoveOutDate() {
        return moveOutDate;
    }

    public void setMoveOutDate(LocalDate moveOutDate) {
        this.moveOutDate = moveOutDate;
    }

    public String getHouseholdStatus() {
        return householdStatus;
    }

    public void setHouseholdStatus(String householdStatus) {
        this.householdStatus = householdStatus;
    }
}
