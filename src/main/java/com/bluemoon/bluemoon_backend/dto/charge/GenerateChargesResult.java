package com.bluemoon.bluemoon_backend.dto.charge;

import java.time.LocalDate;
import java.util.List;

public record GenerateChargesResult(
    LocalDate period,
    int created,
    int skippedExisting,
    List<String> skippedFees
){}
