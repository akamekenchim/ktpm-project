package com.bluemoon.bluemoon_backend.dto.apartment;
import java.math.BigDecimal;

import jakarta.validation.constraints.*;


public record AddApartmentRequest(
    @NotBlank @Size (max = 15)
    String apartmentCode,

    @NotNull @Min(1) @Max(30)
    Integer apartmentFloor,

    @NotNull @Positive @Digits(integer = 6, fraction = 2) 
    BigDecimal apartmentArea,

    @Pattern(regexp = "^(KIOT|PODIUM|RESIDENTIAL|PENTHOUSE)$") @NotBlank
    String apartmentType, // 'KIOT', 'PODIUM', 'RESIDENTIAL', 'PENTHOUSE'

    @Pattern(regexp = "^(VACANT|OCCUPIED)$") 
    String apartmentStatus, //'VACANT', 'OCCUPIED'

    @Size (max = 50)
    String note 
){}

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

