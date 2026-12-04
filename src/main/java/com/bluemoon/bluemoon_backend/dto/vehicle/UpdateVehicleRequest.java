package com.bluemoon.bluemoon_backend.dto.vehicle;

import jakarta.validation.constraints.Size;

public record UpdateVehicleRequest(
    @Size (max = 30)
    String brand
){}
