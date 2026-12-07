package com.bluemoon.bluemoon_backend.dto.resident;

import java.time.LocalDate;

import com.bluemoon.bluemoon_backend.entity.Household;
import com.bluemoon.bluemoon_backend.entity.Resident;

public record ResidentResponse(
    Integer residentId,
    Integer householdId,
    String householdCode,
    String fullName,
    LocalDate dateOfBirth,
    String gender,
    String idNumber,
    String phoneNumber,
    String relationToOwner,
    String residentStatus
){
    public static ResidentResponse from(Resident r){
        Household h = r.getHousehold();
        return new ResidentResponse(
            r.getResidentId(),
            h.getHouseholdId(),
            h.getHouseholdCode(),
            r.getFullName(),
            r.getDateOfBirth(),
            r.getGender(),
            r.getIdNumber(),
            r.getPhoneNumber(),
            r.getRelationToOwner(),
            r.getResidentStatus());
    }
}
