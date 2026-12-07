package com.bluemoon.bluemoon_backend.dto.vehicle;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

/** Test annotation validation của DTO Vehicle. Không cần Spring hay DB. */
class VehicleDtoValidationTest {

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
    class AddVehicleRequestTests {

        AddVehicleRequest request(Integer householdId, String plate, String type, String brand,
                                  LocalDate registeredDate) {
            return new AddVehicleRequest(householdId, plate, type, brand, registeredDate);
        }

        @Test
        void valid_hasNoErrors() {
            assertThat(errorFields(request(1, "59A-12345", "MOTORBIKE", "Honda", LocalDate.now()))).isEmpty();
        }

        @Test
        void optionalFieldsMayBeNull() {
            assertThat(errorFields(request(1, "59A-12345", "CAR", null, null))).isEmpty();
        }

        @Test
        void nullHouseholdId_isRejected() {
            assertThat(errorFields(request(null, "59A-12345", "CAR", null, null))).containsExactly("householdId");
        }

        @Test
        void blankPlate_isRejected() {
            assertThat(errorFields(request(1, "   ", "CAR", null, null))).contains("plateNumber");
            assertThat(errorFields(request(1, null, "CAR", null, null))).contains("plateNumber");
        }

        @Test
        void plateLongerThan20_isRejected() {
            assertThat(errorFields(request(1, "A".repeat(21), "CAR", null, null))).containsExactly("plateNumber");
            assertThat(errorFields(request(1, "A".repeat(20), "CAR", null, null))).isEmpty();
        }

        @Test
        void vehicleTypeMotorbikeOrCarOnly() {
            assertThat(errorFields(request(1, "X1", "MOTORBIKE", null, null))).isEmpty();
            assertThat(errorFields(request(1, "X1", "CAR", null, null))).isEmpty();
            assertThat(errorFields(request(1, "X1", "BICYCLE", null, null))).containsExactly("vehicleType");
            assertThat(errorFields(request(1, "X1", "car", null, null))).containsExactly("vehicleType");
        }

        @Test
        void blankOrNullVehicleType_isRejected() {
            assertThat(errorFields(request(1, "X1", null, null, null))).contains("vehicleType");
            assertThat(errorFields(request(1, "X1", " ", null, null))).contains("vehicleType");
        }

        @Test
        void brandLongerThan30_isRejected() {
            assertThat(errorFields(request(1, "X1", "CAR", "B".repeat(31), null))).containsExactly("brand");
            assertThat(errorFields(request(1, "X1", "CAR", "B".repeat(30), null))).isEmpty();
        }

        @Test
        void futureRegisteredDate_isRejected() {
            assertThat(errorFields(request(1, "X1", "CAR", null, LocalDate.now().plusDays(1))))
                    .containsExactly("registeredDate");
        }
    }

    @Nested
    class UpdateVehicleRequestTests {
        @Test
        void brandNullOrShort_isValid() {
            assertThat(errorFields(new UpdateVehicleRequest(null))).isEmpty();
            assertThat(errorFields(new UpdateVehicleRequest("Yamaha"))).isEmpty();
        }

        @Test
        void brandLongerThan30_isRejected() {
            assertThat(errorFields(new UpdateVehicleRequest("B".repeat(31)))).containsExactly("brand");
        }
    }
}
