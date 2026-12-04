package com.bluemoon.bluemoon_backend.dto.vehicle;

import java.time.LocalDate;

import com.bluemoon.bluemoon_backend.entity.Household;
import com.bluemoon.bluemoon_backend.entity.Vehicle;

public record VehicleResponse(
    Integer vehicleId,
    Integer householdId,
    String householdCode,
    String plateNumber,
    String vehicleType,
    String brand,
    LocalDate registeredDate,
    String vehicleStatus
){
    public static VehicleResponse from(Vehicle v){
        Household h = v.getHousehold();
        return new VehicleResponse(v.getVehicleId(), h.getHouseholdId(), h.getHouseholdCode(), v.getPlateNumber(),
                v.getVehicleType(), v.getBrand(), v.getRegisteredDate(), v.getVehicleStatus());
    }
}
