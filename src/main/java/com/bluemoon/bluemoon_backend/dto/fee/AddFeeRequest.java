package com.bluemoon.bluemoon_backend.dto.fee;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AddFeeRequest(
        @NotBlank @Size(max = 50) String feeName,
        @NotBlank @Pattern(regexp = "MANDATORY|VOLUNTARY|COLLECTION_ON_BEHALF") String feeCategory,
        @NotBlank @Pattern(regexp = "PER_M2|PER_VEHICLE|FIXED|MANUAL") String calcMethod,
        @Size(max = 128) String description,
        @NotNull LocalDate startDate,
        LocalDate endDate
) {}
