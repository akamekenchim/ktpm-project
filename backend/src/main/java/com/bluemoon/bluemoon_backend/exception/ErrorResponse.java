package com.bluemoon.bluemoon_backend.exception;

import java.time.LocalDateTime;
import java.util.Map;

public record ErrorResponse(
        int status,
        String message,
        Map<String, String> fieldErrors,   // null nếu không phải lỗi validation
        LocalDateTime timestamp
) {}