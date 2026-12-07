package com.bluemoon.bluemoon_backend.dto.household;

import java.time.LocalDate;

import com.bluemoon.bluemoon_backend.entity.Apartment;
import com.bluemoon.bluemoon_backend.entity.Household;

public record HouseholdResponse(
    Integer householdId,
    Integer apartmentId,
    String householdCode,
    LocalDate moveInDate,
    LocalDate moveOutDate,
    String householdStatus
){
    public static HouseholdResponse from(Household h){
        Apartment a = h.getApartment();
        Integer apartmentId = a.getApartmentId();   
        return new HouseholdResponse(h.getHouseholdId(), apartmentId, h.getHouseholdCode(), h.getMoveInDate(), 
                            h.getMoveOutDate(), h.getHouseholdStatus());
    }
}
/**
 * public class Household {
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

 */