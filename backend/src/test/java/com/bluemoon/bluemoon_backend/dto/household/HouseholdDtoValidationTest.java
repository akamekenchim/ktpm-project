package com.bluemoon.bluemoon_backend.dto.household;

import com.bluemoon.bluemoon_backend.entity.Apartment;
import com.bluemoon.bluemoon_backend.entity.Household;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test các annotation validation trong DTO của Household.
 * Không cần Spring hay DB: tự tạo Validator rồi validate trực tiếp object.
 */
class HouseholdDtoValidationTest {

    static Validator validator;

    static final LocalDate TODAY = LocalDate.now();
    static final LocalDate TOMORROW = TODAY.plusDays(1);

    @BeforeAll
    static void init() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    /** Trả về tên các field bị lỗi, ví dụ {"moveInDate"}. */
    static Set<String> errorFields(Object dto) {
        return validator.validate(dto).stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }

    @Nested
    class AddHouseholdRequestTests {

        @Test
        void validRequest_hasNoErrors() {
            assertThat(errorFields(new AddHouseholdRequest(1, "H01", LocalDate.of(2024, 1, 1)))).isEmpty();
        }

        @Test
        void today_isAllowed() {
            assertThat(errorFields(new AddHouseholdRequest(1, "H01", TODAY))).isEmpty();
        }

        @Test
        void nullApartmentId_isRejected() {
            assertThat(errorFields(new AddHouseholdRequest(null, "H01", TODAY)))
                    .containsExactly("apartmentId");
        }

        @Test
        void blankOrNullCode_isRejected() {
            assertThat(errorFields(new AddHouseholdRequest(1, "   ", TODAY))).containsExactly("householdCode");
            assertThat(errorFields(new AddHouseholdRequest(1, null, TODAY))).containsExactly("householdCode");
        }

        @Test
        void codeLongerThan15_isRejected() {
            assertThat(errorFields(new AddHouseholdRequest(1, "H".repeat(16), TODAY)))
                    .containsExactly("householdCode");
            assertThat(errorFields(new AddHouseholdRequest(1, "H".repeat(15), TODAY))).isEmpty();
        }

        @Test
        void nullOrFutureMoveInDate_isRejected() {
            assertThat(errorFields(new AddHouseholdRequest(1, "H01", null))).containsExactly("moveInDate");
            assertThat(errorFields(new AddHouseholdRequest(1, "H01", TOMORROW))).containsExactly("moveInDate");
        }
    }

    @Nested
    class UpdateHouseholdRequestTests {

        @Test
        void allFieldsNull_isAllowed_forPatch() {
            assertThat(errorFields(new UpdateHouseholdRequest(null, null))).isEmpty();
        }

        @Test
        void onlyMoveInDate_isAllowed() {
            assertThat(errorFields(new UpdateHouseholdRequest(null, LocalDate.of(2024, 1, 1)))).isEmpty();
        }

        @Test
        void blankCode_isRejected() {
            assertThat(errorFields(new UpdateHouseholdRequest("   ", null))).containsExactly("householdCode");
            assertThat(errorFields(new UpdateHouseholdRequest("", null))).containsExactly("householdCode");
        }

        @Test
        void codeLongerThan15_isRejected() {
            assertThat(errorFields(new UpdateHouseholdRequest("H".repeat(16), null)))
                    .containsExactly("householdCode");
        }

        @Test
        void futureMoveInDate_isRejected() {
            assertThat(errorFields(new UpdateHouseholdRequest(null, TOMORROW))).containsExactly("moveInDate");
        }
    }

    @Nested
    class MoveOutRequestTests {

        @Test
        void pastOrToday_isAllowed() {
            assertThat(errorFields(new MoveOutRequest(LocalDate.of(2024, 6, 30)))).isEmpty();
            assertThat(errorFields(new MoveOutRequest(TODAY))).isEmpty();
        }

        @Test
        void nullDate_isRejected() {
            assertThat(errorFields(new MoveOutRequest(null))).containsExactly("moveOutDate");
        }

        @Test
        void futureDate_isRejected() {
            assertThat(errorFields(new MoveOutRequest(TOMORROW))).containsExactly("moveOutDate");
        }
    }

    @Nested
    class HouseholdResponseTests {

        @Test
        void from_mapsAllFields() {
            Apartment a = new Apartment();
            a.setApartmentId(7);
            a.setApartmentCode("A101");

            Household h = new Household();
            h.setHouseholdId(3);
            h.setApartment(a);
            h.setHouseholdCode("H01");
            h.setMoveInDate(LocalDate.of(2024, 1, 1));
            h.setMoveOutDate(LocalDate.of(2024, 6, 30));
            h.setHouseholdStatus("MOVED_OUT");

            HouseholdResponse r = HouseholdResponse.from(h);

            assertThat(r.householdId()).isEqualTo(3);
            assertThat(r.apartmentId()).isEqualTo(7);
            assertThat(r.householdCode()).isEqualTo("H01");
            assertThat(r.moveInDate()).isEqualTo(LocalDate.of(2024, 1, 1));
            assertThat(r.moveOutDate()).isEqualTo(LocalDate.of(2024, 6, 30));
            assertThat(r.householdStatus()).isEqualTo("MOVED_OUT");
        }
    }

    @Nested
    class UndoMoveOutRequestTests {

        @Test
        void emptyOrFilledLists_areAccepted() {
            assertThat(errorFields(new UndoMoveOutRequest(List.of(), List.of()))).isEmpty();
            assertThat(errorFields(new UndoMoveOutRequest(List.of(1, 1), List.of(2)))).isEmpty();
        }

        @Test
        void nullLists_areRejected() {
            assertThat(errorFields(new UndoMoveOutRequest(null, null)))
                    .containsExactlyInAnyOrder("residentIds", "vehicleIds");
        }

        @Test
        void nullElements_areRejected() {
            assertThat(errorFields(new UndoMoveOutRequest(Arrays.asList(1, null), Arrays.asList((Integer) null))))
                    .hasSize(2);
        }
    }
}
