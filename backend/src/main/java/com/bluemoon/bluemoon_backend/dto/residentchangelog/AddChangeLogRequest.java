package com.bluemoon.bluemoon_backend.dto.residentchangelog;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Dữ liệu ghi nhận một lần biến đổi nhân khẩu.
 * changeType chỉ nhận 4 giá trị đã có CHECK trong 04_constraints.sql.
 */
public record AddChangeLogRequest(
    @NotNull
    Integer residentId,

    @NotBlank @Pattern(regexp = "TAM_VANG|TAM_TRU|CHUYEN_DEN|CHUYEN_DI")
    String changeType,

    @NotNull
    LocalDate fromDate,

    LocalDate toDate,

    @Size(max = 30)
    String note
){}
