package com.bluemoon.bluemoon_backend.dto.fee;

import java.time.LocalDate;

import jakarta.validation.constraints.PositiveOrZero;

/** Sửa đơn giá nhập sai; trường null = giữ nguyên. */
public record UpdateFeeRateRequest(
        @PositiveOrZero Long amount,
        LocalDate effectiveFrom
) {}
