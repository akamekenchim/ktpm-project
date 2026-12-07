package com.bluemoon.bluemoon_backend.dto.fee;

import java.time.LocalDate;

import com.bluemoon.bluemoon_backend.entity.Fee;

public record FeeResponse(
        Integer feeId,
        String feeName,
        String feeCategory,
        String calcMethod,
        String description,
        LocalDate startDate,
        LocalDate endDate,
        String status,
        Integer createdBy,
        String createdByUsername
) {
    public static FeeResponse from(Fee fee) {
        return new FeeResponse(
                fee.getFeeId(), fee.getFeeName(), fee.getFeeCategory(), fee.getCalcMethod(),
                fee.getDescription(), fee.getStartDate(), fee.getEndDate(), fee.getStatus(),
                fee.getCreatedBy().getUserId(), fee.getCreatedBy().getUsername());
    }
}
