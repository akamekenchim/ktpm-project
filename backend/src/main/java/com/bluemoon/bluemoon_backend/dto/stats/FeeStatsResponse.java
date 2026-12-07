package com.bluemoon.bluemoon_backend.dto.stats;

import java.time.LocalDate;

/** Tổng đã thu của một khoản; period = null nghĩa là mọi kỳ. */
public record FeeStatsResponse(
    int feeId,
    String feeName,
    LocalDate period,
    long totalPaid
){}
