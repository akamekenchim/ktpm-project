package com.bluemoon.bluemoon_backend.dto.household;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;

public record MoveOutRequest(
    @PastOrPresent @NotNull 
    LocalDate moveOutDate
){}