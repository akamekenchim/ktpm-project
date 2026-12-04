package com.bluemoon.bluemoon_backend.dto.fee;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;

public record AddFeeRateRequest(
        @NotBlank @Pattern(regexp = "ALL|MOTORBIKE|CAR") String appliesTo,
        @NotNull @PositiveOrZero Long amount,
        @NotNull LocalDate effectiveFrom
) {}
