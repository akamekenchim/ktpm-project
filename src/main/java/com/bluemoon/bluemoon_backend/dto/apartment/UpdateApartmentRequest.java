package com.bluemoon.bluemoon_backend.dto.apartment;

import java.math.BigDecimal;
import jakarta.validation.constraints.*;

public record UpdateApartmentRequest(
    @Positive @Digits(integer = 6, fraction = 2) 
    BigDecimal apartmentArea,

    @Pattern(regexp = "^(KIOT|PODIUM|RESIDENTIAL|PENTHOUSE)$") 
    String apartmentType,

    @Size (max = 50)
    String note
){}
