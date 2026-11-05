package com.bluemoon.bluemoon_backend.dto.apartment;

import java.math.BigDecimal;

import com.bluemoon.bluemoon_backend.entity.Apartment;

public record ApartmentResponse(
    Integer apartmentId,
    String apartmentCode,
    Integer apartmentFloor,
    BigDecimal apartmentArea,
    String apartmentType,
    String apartmentStatus,
    String note
){
    public static ApartmentResponse from(Apartment a){
        String note = (a.getNote() == null) ? null : a.getNote();

        return new ApartmentResponse(a.getApartmentId(), a.getApartmentCode(), a.getApartmentFloor(), a.getApartmentArea()
                    ,a.getApartmentType(), a.getApartmentStatus(), note);
    }    
}

/**
 * @Column (name = "apartment_code", length = 15, nullable = false)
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
 */
