package com.bluemoon.bluemoon_backend.dto.fee;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

/** Test annotation validation của DTO Fee và FeeRate. */
class FeeDtoValidationTest {

    static Validator validator;
    static final LocalDate START = LocalDate.of(2024, 1, 1);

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
    class AddFeeRequestTests {
        AddFeeRequest request(String name, String category, String method, String desc, LocalDate start) {
            return new AddFeeRequest(name, category, method, desc, start, null);
        }

        @Test
        void valid_hasNoErrors() {
            assertThat(errorFields(request("Phi dich vu", "MANDATORY", "PER_M2", "mo ta", START))).isEmpty();
            assertThat(errorFields(request("Phi dich vu", "MANDATORY", "PER_M2", null, START))).isEmpty();
        }

        @Test
        void blankName_isRejected() {
            assertThat(errorFields(request("  ", "MANDATORY", "PER_M2", null, START))).contains("feeName");
            assertThat(errorFields(request(null, "MANDATORY", "PER_M2", null, START))).contains("feeName");
        }

        @Test
        void nameLongerThan50_isRejected() {
            assertThat(errorFields(request("n".repeat(51), "MANDATORY", "PER_M2", null, START)))
                    .containsExactly("feeName");
        }

        @Test
        void blankCategoryOrMethod_isRejected() {
            assertThat(errorFields(request("A", "", "", null, START)))
                    .containsExactlyInAnyOrder("feeCategory", "calcMethod");
        }

        @Test
        void descriptionLongerThan128_isRejected() {
            assertThat(errorFields(request("A", "MANDATORY", "PER_M2", "d".repeat(129), START)))
                    .containsExactly("description");
        }

        @Test
        void nullStartDate_isRejected() {
            assertThat(errorFields(request("A", "MANDATORY", "PER_M2", null, null))).containsExactly("startDate");
        }

        // Thiết kế mục 4 ghi feeCategory/calcMethod có @Pattern -> giá trị lạ phải là 400.
        // Code hiện chỉ có @NotBlank nên giá trị lạ đi tới service và trả 409.
        @Test
        void unknownCategoryOrMethod_isRejectedByPattern() {
            assertThat(errorFields(request("A", "WHATEVER", "PER_M2", null, START))).contains("feeCategory");
            assertThat(errorFields(request("A", "MANDATORY", "PER_KG", null, START))).contains("calcMethod");
        }
    }

    @Nested
    class AddFeeRateRequestTests {
        @Test
        void valid_hasNoErrors() {
            assertThat(errorFields(new AddFeeRateRequest("MOTORBIKE", 70_000L, START))).isEmpty();
            assertThat(errorFields(new AddFeeRateRequest("ALL", 0L, START))).isEmpty();
        }

        @Test
        void negativeAmount_isRejected() {
            assertThat(errorFields(new AddFeeRateRequest("ALL", -1L, START))).containsExactly("amount");
        }

        @Test
        void missingFields_areRejected() {
            assertThat(errorFields(new AddFeeRateRequest(null, null, null)))
                    .containsExactlyInAnyOrder("appliesTo", "amount", "effectiveFrom");
        }

        @Test
        void unknownAppliesTo_isRejectedByPattern() {
            assertThat(errorFields(new AddFeeRateRequest("TRUCK", 1L, START))).containsExactly("appliesTo");
        }
    }

    @Nested
    class UpdateFeeRequestTests {
        @Test
        void empty_isValid() {
            assertThat(errorFields(new UpdateFeeRequest())).isEmpty();
        }

        @Test
        void tooLongNameOrDescription_isRejected() {
            UpdateFeeRequest r = new UpdateFeeRequest();
            r.setFeeName("n".repeat(51));
            r.setDescription("d".repeat(129));
            assertThat(errorFields(r)).containsExactlyInAnyOrder("feeName", "description");
        }

        @Test
        void providedFlagsTrackExplicitNull() {
            UpdateFeeRequest r = new UpdateFeeRequest();
            assertThat(r.descriptionProvided()).isFalse();
            assertThat(r.endDateProvided()).isFalse();
            r.setDescription(null);
            r.setEndDate(null);
            assertThat(r.descriptionProvided()).isTrue();
            assertThat(r.endDateProvided()).isTrue();
        }
    }

    @Nested
    class UpdateFeeRateRequestTests {
        @Test
        void missingFieldsAndZeroAmount_areValid() {
            assertThat(errorFields(new UpdateFeeRateRequest(null, null))).isEmpty();
            assertThat(errorFields(new UpdateFeeRateRequest(0L, START))).isEmpty();
        }

        @Test
        void negativeAmount_isRejected() {
            assertThat(errorFields(new UpdateFeeRateRequest(-1L, null))).containsExactly("amount");
        }
    }
}
