package com.bluemoon.bluemoon_backend.dto.residentchangelog;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;

/**
 * Dữ liệu kết thúc một đợt tạm vắng/tạm trú: chỉ cần ngày kết thúc.
 */
public record EndChangeLogRequest(
    @NotNull
    LocalDate toDate
){}
