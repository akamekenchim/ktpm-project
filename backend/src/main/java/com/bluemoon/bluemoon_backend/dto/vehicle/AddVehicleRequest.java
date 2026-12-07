package com.bluemoon.bluemoon_backend.dto.vehicle;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

public record AddVehicleRequest(
    @NotNull
    Integer householdId,

    @NotBlank @Size (max = 20)
    String plateNumber,

    @NotBlank @Pattern (regexp = "MOTORBIKE|CAR")
    String vehicleType,

    @Size (max = 30)
    String brand,

    @PastOrPresent
    LocalDate registeredDate
){}
