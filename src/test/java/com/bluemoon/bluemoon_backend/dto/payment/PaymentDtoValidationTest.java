package com.bluemoon.bluemoon_backend.dto.payment;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

/** Test annotation validation của AddPaymentRequest. */
class PaymentDtoValidationTest {

    static Validator validator;

    @BeforeAll
    static void init() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    static Set<String> errorFields(Object dto) {
        return validator.validate(dto).stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }

    AddPaymentRequest request(Integer chargeId, Long amount, String method, LocalDateTime paidAt, String note) {
        return new AddPaymentRequest(chargeId, amount, method, paidAt, note);
    }

    @Test
    void valid_hasNoErrors() {
        assertThat(errorFields(request(1, 200_000L, "CASH", LocalDateTime.now().minusMinutes(1), "ghi chu")))
                .isEmpty();
        assertThat(errorFields(request(1, 1L, "BANK_TRANSFER", null, null))).isEmpty();
    }

    @Test
    void nullChargeId_isRejected() {
        assertThat(errorFields(request(null, 1L, "CASH", null, null))).containsExactly("chargeId");
    }

    @Test
    void amountMustBePositive() {
        assertThat(errorFields(request(1, 0L, "CASH", null, null))).containsExactly("amount");
        assertThat(errorFields(request(1, -5L, "CASH", null, null))).containsExactly("amount");
        assertThat(errorFields(request(1, null, "CASH", null, null))).containsExactly("amount");
    }

    @Test
    void methodCashOrBankTransferOnly() {
        assertThat(errorFields(request(1, 1L, "QR", null, null))).containsExactly("method");
        assertThat(errorFields(request(1, 1L, "cash", null, null))).containsExactly("method");
        assertThat(errorFields(request(1, 1L, "", null, null))).contains("method");
        assertThat(errorFields(request(1, 1L, null, null, null))).contains("method");
    }

    @Test
    void futurePaidAt_isRejected() {
        assertThat(errorFields(request(1, 1L, "CASH", LocalDateTime.now().plusHours(1), null)))
                .containsExactly("paidAt");
    }

    @Test
    void noteLongerThan50_isRejected() {
        assertThat(errorFields(request(1, 1L, "CASH", null, "n".repeat(51)))).containsExactly("note");
        assertThat(errorFields(request(1, 1L, "CASH", null, "n".repeat(50)))).isEmpty();
    }
}
