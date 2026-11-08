package com.bluemoon.bluemoon_backend.dto.household;

import java.time.LocalDate;

import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateHouseholdRequest(
    @Size (max = 15)
    @Pattern(regexp = ".*\\S.*")
    String householdCode,

    @PastOrPresent 
    LocalDate moveInDate
){}