package com.bluemoon.bluemoon_backend.dto.stats;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Thống kê một kỳ. collectionRate = totalPaid / totalDue, BigDecimal scale 4 HALF_UP
 * (ví dụ 520000/720000 = 0.7222); totalDue = 0 thì 0.0000.
 */
public record PeriodStatsResponse(
    LocalDate period,
    long totalDue,
    long totalPaid,
    BigDecimal collectionRate,
    long unpaidCount
){}
