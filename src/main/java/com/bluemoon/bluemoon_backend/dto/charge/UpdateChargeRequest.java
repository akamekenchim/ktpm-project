package com.bluemoon.bluemoon_backend.dto.charge;

import java.time.LocalDate;

import jakarta.validation.constraints.PositiveOrZero;

public record UpdateChargeRequest(
    @PositiveOrZero
    Long amountDue,

    LocalDate dueDate
){}
