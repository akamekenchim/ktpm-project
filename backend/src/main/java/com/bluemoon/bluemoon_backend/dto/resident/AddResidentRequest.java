package com.bluemoon.bluemoon_backend.dto.resident;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Dữ liệu thêm một nhân khẩu vào hộ.
 * residentStatus không bắt buộc: thiếu thì service gán PERMANENT.
 * Chỉ nhận PERMANENT/TEMPORARY vì ABSENT/MOVED_OUT do ResidentChangeLog hoặc Household gán.
 */
public record AddResidentRequest(
    @NotNull
    Integer householdId,

    @NotBlank @Size(max = 50)
    String fullName,

    @Past
    LocalDate dateOfBirth,

    @Pattern(regexp = "MALE|FEMALE|OTHER")
    String gender,

    @Size(max = 17)
    String idNumber,

    @Size(max = 17)
    String phoneNumber,

    @NotBlank @Size(max = 30)
    String relationToOwner,

    @Pattern(regexp = "PERMANENT|TEMPORARY")
    String residentStatus
){}
