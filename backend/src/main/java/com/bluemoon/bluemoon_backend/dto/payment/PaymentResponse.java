package com.bluemoon.bluemoon_backend.dto.payment;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.bluemoon.bluemoon_backend.entity.Charge;
import com.bluemoon.bluemoon_backend.entity.Payment;
import com.bluemoon.bluemoon_backend.entity.UserAccount;

public record PaymentResponse(
    Integer paymentId,
    String receiptNo,
    Integer chargeId,
    Integer householdId,
    String householdCode,
    String feeName,
    LocalDate period,
    Long amount,
    String method,
    LocalDateTime paidAt,
    String note,
    long remainingAfter,
    String collectedByUsername
){
    /** Gọi trong transaction (open-in-view=false) vì charge/household/fee/collectedBy là LAZY. */
    public static PaymentResponse from(Payment p, long remainingAfter){
        Charge c = p.getCharge();
        UserAccount u = p.getCollectedBy();
        return new PaymentResponse(p.getPaymentId(), p.getReceiptNo(), c.getChargeId(),
                c.getHousehold().getHouseholdId(), c.getHousehold().getHouseholdCode(),
                c.getFee().getFeeName(), c.getPeriod(), p.getAmount(), p.getMethod(), p.getPaidAt(),
                p.getNote(), remainingAfter, u == null ? null : u.getUsername());
    }
}
