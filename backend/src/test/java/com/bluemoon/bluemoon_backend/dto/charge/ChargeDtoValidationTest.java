package com.bluemoon.bluemoon_backend.dto.charge;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

/** Test annotation validation của DTO Charge. */
class ChargeDtoValidationTest {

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

    @Nested
    class GenerateChargesRequestTests {
        @Test
        void firstDayOfMonth_isValid() {
            assertThat(errorFields(new GenerateChargesRequest(LocalDate.of(2024, 6, 1), null))).isEmpty();
            assertThat(errorFields(new GenerateChargesRequest(LocalDate.of(2024, 6, 1), LocalDate.of(2024, 6, 15))))
                    .isEmpty();
        }

        @Test
        void nullPeriod_isRejectedOnlyByNotNull() {
            assertThat(errorFields(new GenerateChargesRequest(null, null))).containsExactly("period");
        }

        @Test
        void periodNotFirstDay_isRejected() {
            assertThat(errorFields(new GenerateChargesRequest(LocalDate.of(2024, 6, 15), null)))
                    .containsExactly("periodFirstDayOfMonth");
            assertThat(errorFields(new GenerateChargesRequest(LocalDate.of(2024, 6, 30), null))).isNotEmpty();
        }
    }

    @Nested
    class AddManualChargeRequestTests {
        AddManualChargeRequest request(Integer h, Integer f, LocalDate period, Long amount) {
            return new AddManualChargeRequest(h, f, period, amount, null);
        }

        @Test
        void valid_hasNoErrors() {
            assertThat(errorFields(request(1, 2, LocalDate.of(2024, 6, 1), 500_000L))).isEmpty();
            assertThat(errorFields(request(1, 2, LocalDate.of(2024, 6, 1), 0L))).isEmpty();
        }

        @Test
        void missingRequiredFields_areRejected() {
            assertThat(errorFields(request(null, null, null, null)))
                    .containsExactlyInAnyOrder("householdId", "feeId", "period", "amountDue");
        }

        @Test
        void negativeAmount_isRejected() {
            assertThat(errorFields(request(1, 2, LocalDate.of(2024, 6, 1), -1L))).containsExactly("amountDue");
        }

        @Test
        void periodNotFirstDay_isRejected() {
            assertThat(errorFields(request(1, 2, LocalDate.of(2024, 6, 15), 1L)))
                    .containsExactly("periodFirstDayOfMonth");
        }
    }

    @Nested
    class UpdateChargeRequestTests {
        @Test
        void allNull_isValid() {
            assertThat(errorFields(new UpdateChargeRequest(null, null))).isEmpty();
        }

        @Test
        void zeroAmount_isValid_negativeIsRejected() {
            assertThat(errorFields(new UpdateChargeRequest(0L, null))).isEmpty();
            assertThat(errorFields(new UpdateChargeRequest(-1L, null))).containsExactly("amountDue");
        }
    }
}
