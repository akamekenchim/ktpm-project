package com.bluemoon.bluemoon_backend.dto.residentchangelog;

import com.bluemoon.bluemoon_backend.entity.Resident;
import com.bluemoon.bluemoon_backend.entity.ResidentChangeLog;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test các annotation validation trong DTO của ResidentChangeLog.
 * Không cần Spring hay DB: tự tạo Validator rồi validate trực tiếp object.
 */
class ResidentChangeLogDtoValidationTest {

    static Validator validator;

    static final LocalDate FROM = LocalDate.of(2024, 6, 1);
    static final LocalDate TO = LocalDate.of(2024, 6, 30);

    @BeforeAll
    static void init() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    static Set<String> errorFields(Object dto) {
        return validator.validate(dto).stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }

    // =================================================================
    // AddChangeLogRequest
    // =================================================================
    @Nested
    class AddChangeLogRequestTests {

        @Test
        void validRequest_hasNoErrors() {
            assertThat(errorFields(new AddChangeLogRequest(1, "TAM_VANG", FROM, TO, "Đi công tác")))
                    .isEmpty();
        }

        @Test
        void toDateAndNote_mayBeNull() {
            assertThat(errorFields(new AddChangeLogRequest(1, "CHUYEN_DEN", FROM, null, null))).isEmpty();
        }

        @Test
        void allFourChangeTypes_areAccepted() {
            for (String type : new String[]{"TAM_VANG", "TAM_TRU", "CHUYEN_DEN", "CHUYEN_DI"}) {
                assertThat(errorFields(new AddChangeLogRequest(1, type, FROM, null, null)))
                        .as(type).isEmpty();
            }
        }

        @Test
        void nullResidentId_isRejected() {
            assertThat(errorFields(new AddChangeLogRequest(null, "TAM_VANG", FROM, null, null)))
                    .containsExactly("residentId");
        }

        @Test
        void blankOrUnknownChangeType_isRejected() {
            assertThat(errorFields(new AddChangeLogRequest(1, "  ", FROM, null, null)))
                    .containsExactly("changeType");
            assertThat(errorFields(new AddChangeLogRequest(1, null, FROM, null, null)))
                    .containsExactly("changeType");
            assertThat(errorFields(new AddChangeLogRequest(1, "TAM_BAY", FROM, null, null)))
                    .containsExactly("changeType");
        }

        @Test
        void nullFromDate_isRejected() {
            assertThat(errorFields(new AddChangeLogRequest(1, "TAM_TRU", null, TO, null)))
                    .containsExactly("fromDate");
        }

        @Test
        void noteLongerThan30_isRejected() {
            assertThat(errorFields(new AddChangeLogRequest(1, "TAM_TRU", FROM, null, "N".repeat(31))))
                    .containsExactly("note");
            assertThat(errorFields(new AddChangeLogRequest(1, "TAM_TRU", FROM, null, "N".repeat(30))))
                    .isEmpty();
        }
    }

    // =================================================================
    // EndChangeLogRequest
    // =================================================================
    @Nested
    class EndChangeLogRequestTests {

        @Test
        void validDate_hasNoErrors() {
            assertThat(errorFields(new EndChangeLogRequest(TO))).isEmpty();
        }

        @Test
        void nullDate_isRejected() {
            assertThat(errorFields(new EndChangeLogRequest(null))).containsExactly("toDate");
        }
    }

    // =================================================================
    // ChangeLogResponse
    // =================================================================
    @Nested
    class ChangeLogResponseTests {

        @Test
        void from_mapsAllFieldsIncludingResident() {
            Resident r = new Resident();
            r.setResidentId(5);
            r.setFullName("Nguyễn Văn A");

            ResidentChangeLog log = new ResidentChangeLog();
            log.setResidentLogId(11);
            log.setResident(r);
            log.setChangeType("TAM_VANG");
            log.setFromDate(FROM);
            log.setToDate(TO);
            log.setNote("Đi công tác");

            ChangeLogResponse res = ChangeLogResponse.from(log);

            assertThat(res.residentLogId()).isEqualTo(11);
            assertThat(res.residentId()).isEqualTo(5);
            assertThat(res.residentName()).isEqualTo("Nguyễn Văn A");
            assertThat(res.changeType()).isEqualTo("TAM_VANG");
            assertThat(res.fromDate()).isEqualTo(FROM);
            assertThat(res.toDate()).isEqualTo(TO);
            assertThat(res.note()).isEqualTo("Đi công tác");
        }
    }
}
