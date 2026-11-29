package com.bluemoon.bluemoon_backend.dto.resident;

import java.time.LocalDate;

import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Dữ liệu sửa thông tin cá nhân của nhân khẩu (PATCH nên mọi field đều không bắt buộc).
 * Không có householdId (không chuyển nhân khẩu sang hộ khác) và không có residentStatus
 * (trạng thái chỉ đổi qua ResidentChangeLog hoặc Household).
 * Chuỗi có @Pattern(".*\\S.*") để chặn chuỗi trắng.
 */
public record UpdateResidentRequest(
    @Size(max = 50) @Pattern(regexp = ".*\\S.*")
    String fullName,

    @Past
    LocalDate dateOfBirth,

    @Pattern(regexp = "MALE|FEMALE|OTHER")
    String gender,

    @Size(max = 17) @Pattern(regexp = ".*\\S.*")
    String idNumber,

    @Size(max = 17) @Pattern(regexp = ".*\\S.*")
    String phoneNumber,

    @Size(max = 30) @Pattern(regexp = ".*\\S.*")
    String relationToOwner
){}
