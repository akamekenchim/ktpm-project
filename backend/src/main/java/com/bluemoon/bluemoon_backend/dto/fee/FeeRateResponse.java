package com.bluemoon.bluemoon_backend.dto.fee;

import java.time.LocalDate;

import com.bluemoon.bluemoon_backend.entity.FeeRate;

public record FeeRateResponse(
        Integer feeRateId,
        Integer feeId,
        String appliesTo,
        Long amount,
        LocalDate effectiveFrom,
        LocalDate effectiveTo
) {
    public static FeeRateResponse from(FeeRate rate) {
        return new FeeRateResponse(
                rate.getFeeRateId(), rate.getFee().getFeeId(), rate.getAppliesTo(), rate.getAmount(),
                rate.getEffectiveFrom(), rate.getEffectiveTo());
    }
}
