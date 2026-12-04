package com.bluemoon.bluemoon_backend.dto.charge;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.bluemoon.bluemoon_backend.entity.Charge;
import com.bluemoon.bluemoon_backend.entity.Fee;
import com.bluemoon.bluemoon_backend.entity.Household;
import com.bluemoon.bluemoon_backend.entity.UserAccount;

public record ChargeResponse(
    Integer chargeId,
    Integer householdId,
    String householdCode,
    Integer feeId,
    String feeName,
    LocalDate period,
    Long amountDue,
    LocalDate dueDate,
    LocalDateTime createdAt,
    Integer createdBy,
    long paidAmount,
    long remaining
){
    /** Gọi trong transaction (open-in-view=false) vì household/fee/createdBy là LAZY. */
    public static ChargeResponse from(Charge c, long paidAmount){
        Household h = c.getHousehold();
        Fee f = c.getFee();
        UserAccount u = c.getCreatedBy();
        long due = c.getAmountDue() == null ? 0L : c.getAmountDue();
        return new ChargeResponse(c.getChargeId(), h.getHouseholdId(), h.getHouseholdCode(),
                f.getFeeId(), f.getFeeName(), c.getPeriod(), c.getAmountDue(), c.getDueDate(),
                c.getCreatedAt(), u == null ? null : u.getUserId(), paidAmount, due - paidAmount);
    }
}
