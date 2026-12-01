package com.bluemoon.bluemoon_backend.dto.fee;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AddFeeRequest(
        @NotBlank @Size(max = 50) String feeName,
        @NotBlank String feeCategory,
        @NotBlank String calcMethod,
        @Size(max = 128) String description,
        @NotNull LocalDate startDate,
        LocalDate endDate,
        @NotNull @Positive Integer createdBy
) {}
