package com.bluemoon.bluemoon_backend.dto.charge;

import java.time.LocalDate;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

public record GenerateChargesRequest(
    @NotNull
    LocalDate period,

    // người tạo (created_by) lấy từ token, không nhận trong request
    LocalDate dueDate
){
    /** Quy tắc 1: period phải là ngày 1 của tháng (sai -> MethodArgumentNotValidException -> 400). */
    @AssertTrue (message = "Kỳ thu phải là ngày đầu tiên của tháng")
    public boolean isPeriodFirstDayOfMonth(){
        return period == null || period.getDayOfMonth() == 1;
    }
}
