package com.bluemoon.bluemoon_backend.dto.charge;

import java.time.LocalDate;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record AddManualChargeRequest(
    @NotNull
    Integer householdId,

    @NotNull
    Integer feeId,

    @NotNull
    LocalDate period,

    @NotNull @PositiveOrZero
    Long amountDue,

    // người tạo (created_by) lấy từ token, không nhận trong request
    LocalDate dueDate
){
    /** Quy tắc 1: period phải là ngày 1 của tháng (sai -> 400). */
    @AssertTrue (message = "period must be the first day of a month")
    public boolean isPeriodFirstDayOfMonth(){
        return period == null || period.getDayOfMonth() == 1;
    }
}
