package com.bluemoon.bluemoon_backend.dto.resident;

import com.bluemoon.bluemoon_backend.entity.Household;
import com.bluemoon.bluemoon_backend.entity.Resident;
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
 * Test các annotation validation trong DTO của Resident.
 * Không cần Spring hay DB: tự tạo Validator rồi validate trực tiếp object.
 */
class ResidentDtoValidationTest {

    static Validator validator;

    static final LocalDate TODAY = LocalDate.now();
    static final LocalDate TOMORROW = TODAY.plusDays(1);
    static final LocalDate DOB = LocalDate.of(1990, 5, 20);

    @BeforeAll
    static void init() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    /** Tên các field bị lỗi, ví dụ {"residentStatus"}. */
    static Set<String> errorFields(Object dto) {
        return validator.validate(dto).stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }

    // =================================================================
    // AddResidentRequest
    // =================================================================
    @Nested
    class AddResidentRequestTests {

        AddResidentRequest request(Integer householdId, String fullName, LocalDate dateOfBirth,
                                   String gender, String idNumber, String phoneNumber,
                                   String relationToOwner, String residentStatus) {
            return new AddResidentRequest(householdId, fullName, dateOfBirth, gender,
                    idNumber, phoneNumber, relationToOwner, residentStatus);
        }

        @Test
        void validRequest_hasNoErrors() {
            assertThat(errorFields(request(1, "Nguyễn Văn A", DOB, "MALE",
                    "012345678901", "0901234567", "Chủ hộ", null))).isEmpty();
        }

        @Test
        void optionalFields_mayBeNull() {
            assertThat(errorFields(request(1, "Bé An", null, null, null, null, "Con", null))).isEmpty();
        }

        @Test
        void todayOrFutureBirthDate_isRejected_becausePastMeansBeforeToday() {
            // Phân việc chốt dateOfBirth dùng @Past (phải trước hôm nay), không phải @PastOrPresent
            assertThat(errorFields(request(1, "Bé An", TODAY, "FEMALE", null, null, "Con", null)))
                    .containsExactly("dateOfBirth");
            assertThat(errorFields(request(1, "Bé An", TODAY.minusDays(1), "FEMALE", null, null, "Con", null)))
                    .isEmpty();
        }

        @Test
        void nullHouseholdId_isRejected() {
            assertThat(errorFields(request(null, "Nguyễn Văn A", DOB, "MALE",
                    null, null, "Chủ hộ", null))).containsExactly("householdId");
        }

        @Test
        void blankFullName_isRejected() {
            assertThat(errorFields(request(1, "   ", DOB, "MALE", null, null, "Chủ hộ", null)))
                    .containsExactly("fullName");
            assertThat(errorFields(request(1, null, DOB, "MALE", null, null, "Chủ hộ", null)))
                    .containsExactly("fullName");
        }

        @Test
        void fullNameLongerThan50_isRejected() {
            assertThat(errorFields(request(1, "A".repeat(51), DOB, "MALE", null, null, "Chủ hộ", null)))
                    .containsExactly("fullName");
            assertThat(errorFields(request(1, "A".repeat(50), DOB, "MALE", null, null, "Chủ hộ", null)))
                    .isEmpty();
        }

        @Test
        void futureDateOfBirth_isRejected() {
            assertThat(errorFields(request(1, "Nguyễn Văn A", TOMORROW, "MALE", null, null, "Chủ hộ", null)))
                    .containsExactly("dateOfBirth");
        }

        @Test
        void invalidGender_isRejected() {
            assertThat(errorFields(request(1, "Nguyễn Văn A", DOB, "UNKNOWN", null, null, "Chủ hộ", null)))
                    .containsExactly("gender");
            assertThat(errorFields(request(1, "Nguyễn Văn A", DOB, "OTHER", null, null, "Chủ hộ", null)))
                    .isEmpty();
        }

        @Test
        void idNumberLongerThan17_isRejected() {
            assertThat(errorFields(request(1, "Nguyễn Văn A", DOB, "MALE",
                    "1".repeat(18), null, "Chủ hộ", null))).containsExactly("idNumber");
            assertThat(errorFields(request(1, "Nguyễn Văn A", DOB, "MALE",
                    "1".repeat(17), null, "Chủ hộ", null))).isEmpty();
        }

        @Test
        void phoneNumberLongerThan17_isRejected() {
            assertThat(errorFields(request(1, "Nguyễn Văn A", DOB, "MALE",
                    null, "0".repeat(18), "Chủ hộ", null))).containsExactly("phoneNumber");
        }

        @Test
        void blankRelationToOwner_isRejected() {
            assertThat(errorFields(request(1, "Nguyễn Văn A", DOB, "MALE", null, null, "", null)))
                    .containsExactly("relationToOwner");
        }

        @Test
        void relationToOwnerLongerThan30_isRejected() {
            assertThat(errorFields(request(1, "Nguyễn Văn A", DOB, "MALE", null, null, "R".repeat(31), null)))
                    .containsExactly("relationToOwner");
        }

        @Test
        void absentOrMovedOutStatus_isRejected() {
            assertThat(errorFields(request(1, "Nguyễn Văn A", DOB, "MALE", null, null, "Chủ hộ", "ABSENT")))
                    .containsExactly("residentStatus");
            assertThat(errorFields(request(1, "Nguyễn Văn A", DOB, "MALE", null, null, "Chủ hộ", "MOVED_OUT")))
                    .containsExactly("residentStatus");
        }

        @Test
        void permanentAndTemporaryStatus_areAllowed() {
            assertThat(errorFields(request(1, "Nguyễn Văn A", DOB, "MALE", null, null, "Chủ hộ", "PERMANENT")))
                    .isEmpty();
            assertThat(errorFields(request(1, "Nguyễn Văn A", DOB, "MALE", null, null, "Chủ hộ", "TEMPORARY")))
                    .isEmpty();
        }
    }

    // =================================================================
    // UpdateResidentRequest
    // =================================================================
    @Nested
    class UpdateResidentRequestTests {

        @Test
        void allFieldsNull_isAllowed_forPatch() {
            assertThat(errorFields(new UpdateResidentRequest(null, null, null, null, null, null))).isEmpty();
        }

        @Test
        void validPartialRequest_isAllowed() {
            assertThat(errorFields(new UpdateResidentRequest("Trần Thị B", DOB, "FEMALE",
                    "012345678901", "0901234567", "Vợ"))).isEmpty();
        }

        @Test
        void blankStrings_areRejected() {
            assertThat(errorFields(new UpdateResidentRequest("   ", null, null, null, null, null)))
                    .containsExactly("fullName");
            assertThat(errorFields(new UpdateResidentRequest(null, null, null, "", null, null)))
                    .containsExactly("idNumber");
            assertThat(errorFields(new UpdateResidentRequest(null, null, null, null, "  ", null)))
                    .containsExactly("phoneNumber");
            assertThat(errorFields(new UpdateResidentRequest(null, null, null, null, null, "")))
                    .containsExactly("relationToOwner");
        }

        @Test
        void futureDateOfBirth_isRejected() {
            assertThat(errorFields(new UpdateResidentRequest(null, TOMORROW, null, null, null, null)))
                    .containsExactly("dateOfBirth");
        }

        @Test
        void invalidGender_isRejected() {
            assertThat(errorFields(new UpdateResidentRequest(null, null, "UNKNOWN", null, null, null)))
                    .containsExactly("gender");
        }

        @Test
        void tooLongStrings_areRejected() {
            assertThat(errorFields(new UpdateResidentRequest("A".repeat(51), null, null, null, null, null)))
                    .containsExactly("fullName");
            assertThat(errorFields(new UpdateResidentRequest(null, null, null, "1".repeat(18), null, null)))
                    .containsExactly("idNumber");
            assertThat(errorFields(new UpdateResidentRequest(null, null, null, null, "0".repeat(18), null)))
                    .containsExactly("phoneNumber");
            assertThat(errorFields(new UpdateResidentRequest(null, null, null, null, null, "R".repeat(31))))
                    .containsExactly("relationToOwner");
        }
    }

    // =================================================================
    // ResidentResponse
    // =================================================================
    @Nested
    class ResidentResponseTests {

        @Test
        void from_mapsAllFieldsIncludingHousehold() {
            Household h = new Household();
            h.setHouseholdId(3);
            h.setHouseholdCode("H01");

            Resident r = new Resident();
            r.setResidentId(7);
            r.setHousehold(h);
            r.setFullName("Nguyễn Văn A");
            r.setDateOfBirth(DOB);
            r.setGender("MALE");
            r.setIdNumber("012345678901");
            r.setPhoneNumber("0901234567");
            r.setRelationToOwner("Chủ hộ");
            r.setResidentStatus("PERMANENT");

            ResidentResponse res = ResidentResponse.from(r);

            assertThat(res.residentId()).isEqualTo(7);
            assertThat(res.householdId()).isEqualTo(3);
            assertThat(res.householdCode()).isEqualTo("H01");
            assertThat(res.fullName()).isEqualTo("Nguyễn Văn A");
            assertThat(res.dateOfBirth()).isEqualTo(DOB);
            assertThat(res.gender()).isEqualTo("MALE");
            assertThat(res.idNumber()).isEqualTo("012345678901");
            assertThat(res.phoneNumber()).isEqualTo("0901234567");
            assertThat(res.relationToOwner()).isEqualTo("Chủ hộ");
            assertThat(res.residentStatus()).isEqualTo("PERMANENT");
        }
    }
}
