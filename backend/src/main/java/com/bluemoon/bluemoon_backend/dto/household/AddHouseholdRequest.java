package com.bluemoon.bluemoon_backend.dto.household;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

public record AddHouseholdRequest(
    @NotNull 
    Integer apartmentId,

    @NotBlank @Size (max = 15)
    String householdCode,

    @NotNull @PastOrPresent 
    LocalDate moveInDate
){}

/**
 * @Column (name = "household_code", length = 15, nullable = false)
    private String householdCode;
    
    @Column (name = "move_in_date", nullable = false)
    private LocalDate moveInDate;

    @Column (name = "move_out_date")
    private LocalDate moveOutDate;

    @Column (name = "household_status", length = 20, nullable = false)
    private String householdStatus;
 */