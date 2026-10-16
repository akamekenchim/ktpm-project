package com.bluemoon.bluemoon_backend.dto.useraccount;
import jakarta.validation.*;
import org.junit.jupiter.api.Test;

import com.bluemoon.bluemoon_backend.entity.Resident;
import com.bluemoon.bluemoon_backend.entity.UserAccount;

import static org.assertj.core.api.Assertions.assertThat;

class RegisterRequestValidationTest {
    Validator v = Validation.buildDefaultValidatorFactory().getValidator();

    @Test void valid() {
        var r = new RegisterRequest("admin01", "secret123", null, "a@b.com", null, "ADMIN", null);
        assertThat(v.validate(r)).isEmpty();
    }

    @Test void invalid() {
        var r = new RegisterRequest("", "1", null, "not-an-email", null, "BOSS", null);
        assertThat(v.validate(r))
                .extracting(cv -> cv.getPropertyPath().toString())
                .contains("username", "password", "email", "role");
    }
    @Test void roleNull_isInvalid() {
        var r = new RegisterRequest("admin01", "secret123", null, null, null, null, null);
        assertThat(v.validate(r))
                .extracting(cv -> cv.getPropertyPath().toString())
                .containsExactly("role");
    }

    @Test void emailNull_isValid() {
        var r = new RegisterRequest("admin01", "secret123", null, null, null, "ADMIN", null);
        assertThat(v.validate(r)).isEmpty();
    }
    @Test void from_withoutResident_givesNullResidentId() {
        UserAccount u = new UserAccount();
        u.setUsername("x");
        u.setRole("ADMIN");               // resident để null
        assertThat(UserAccountResponse.from(u).residentId()).isNull();
    }
    
    @Test void from_withResident_givesItsId() {
        Resident r = new Resident();
        r.setResidentId(42);
        UserAccount u = new UserAccount();
        u.setResident(r);
        assertThat(UserAccountResponse.from(u).residentId()).isEqualTo(42);
    }
}