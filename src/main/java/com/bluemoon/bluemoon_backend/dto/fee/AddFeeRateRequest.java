package com.bluemoon.bluemoon_backend.dto.fee;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record AddFeeRateRequest(
        @NotBlank String appliesTo,
        @NotNull @PositiveOrZero Long amount,
        @NotNull LocalDate effectiveFrom
) {}
