package com.bluemoon.bluemoon_backend.dto.stats;

import java.time.LocalDateTime;

/** Tổng tiền thực thu trong khoảng nửa mở [from, to). */
public record CollectedResponse(
    LocalDateTime from,
    LocalDateTime to,
    long total
){}
