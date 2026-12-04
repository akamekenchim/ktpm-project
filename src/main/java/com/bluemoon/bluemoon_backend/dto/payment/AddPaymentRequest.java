package com.bluemoon.bluemoon_backend.dto.payment;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AddPaymentRequest(
    @NotNull
    Integer chargeId,

    @NotNull @Positive
    Long amount,

    @NotBlank @Pattern(regexp = "CASH|BANK_TRANSFER", message = "Phương thức chỉ có thể là CASH hoặc BANK_TRANSFER")
    String method,

    // null -> thời điểm ghi nhận
    @PastOrPresent
    LocalDateTime paidAt,

    // người thu (collected_by) lấy từ token, không nhận trong request
    @Size(max = 50)
    String note
){}
