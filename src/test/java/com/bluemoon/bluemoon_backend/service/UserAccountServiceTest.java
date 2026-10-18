package com.bluemoon.bluemoon_backend.service;

import com.bluemoon.bluemoon_backend.dto.useraccount.ChangePasswordRequest;
// DTO
import com.bluemoon.bluemoon_backend.dto.useraccount.RegisterRequest;
import com.bluemoon.bluemoon_backend.dto.useraccount.UpdateAccountRequest;
import com.bluemoon.bluemoon_backend.dto.useraccount.UserAccountResponse;

// Entity
import com.bluemoon.bluemoon_backend.entity.Apartment;
import com.bluemoon.bluemoon_backend.entity.Household;
import com.bluemoon.bluemoon_backend.entity.Resident;

// Exception
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;

// Repository
import com.bluemoon.bluemoon_backend.repository.ApartmentRepository;
import com.bluemoon.bluemoon_backend.repository.HouseholdRepository;
import com.bluemoon.bluemoon_backend.repository.ResidentRepository;
import com.bluemoon.bluemoon_backend.repository.UserAccountRepository;

// JUnit + Spring test
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Test UserAccountService trên MySQL thật.
 * @Transactional trên class → mỗi test tự rollback, không để lại dữ liệu TST-.
 */
@SpringBootTest
@Transactional
class UserAccountServiceTest {

    @Autowired UserAccountService service;
    @Autowired UserAccountRepository userRepo;
    @Autowired ResidentRepository residentRepo;
    @Autowired HouseholdRepository householdRepo;
    @Autowired ApartmentRepository apartmentRepo;
    @Autowired PasswordEncoder encoder;

    // =================================================================
    // Helper
    // =================================================================

    /** Request ADMIN hợp lệ, không gắn cư dân. */
    RegisterRequest adminReq(String username, String email) {
        return new RegisterRequest(username, "secret123", "Test Admin", email, null, "ADMIN", null);
    }

    /** Request RESIDENT gắn với residentId cho trước. */
    RegisterRequest residentReq(String username, Integer residentId) {
        return new RegisterRequest(username, "secret123", "Test Resident", null, null, "RESIDENT", residentId);
    }

    /** Seed apartment → household → resident, trả về resident đã lưu. */
    Resident seedResident(String suffix) {
        Apartment a = new Apartment();
        a.setApartmentCode("TST-SA-" + suffix);
        a.setApartmentFloor(5);
        a.setApartmentArea(new BigDecimal("70.00"));
        a.setApartmentType("RESIDENTIAL");
        a.setApartmentStatus("OCCUPIED");
        a = apartmentRepo.save(a);

        Household h = new Household();
        h.setHouseholdCode("TST-SH-" + suffix);
        h.setApartment(a);
        h.setHouseholdStatus("ACTIVE");
        h.setMoveInDate(LocalDate.of(2024, 1, 1));
        h = householdRepo.save(h);

        Resident r = new Resident();
        r.setFullName("Nguyen Van Test");
        r.setHousehold(h);
        r.setRelationToOwner("OWNER");
        r.setResidentStatus("PERMANENT");
        r.setGender("MALE");
        r.setIdNumber("TST-SR-" + suffix);
        return residentRepo.save(r);
    }

    // =================================================================
    // register — trường hợp thành công
    // =================================================================

    @Test
    void register_admin_success_hashesPassword() {
        UserAccountResponse res = service.register(adminReq("TST-svc1", "tst-svc1@test.local"));

        // Đã được DB cấp id → chứng tỏ đã save
        assertThat(res.userId()).isNotNull();
        assertThat(res.username()).isEqualTo("TST-svc1");
        assertThat(res.role()).isEqualTo("ADMIN");
        assertThat(res.residentId()).isNull();
        assertThat(res.enabled()).isTrue();

        // Mật khẩu trong DB là hash, không phải chuỗi thô
        String hash = userRepo.findById(res.userId()).orElseThrow().getPasswordHash();
        assertThat(hash).isNotEqualTo("secret123");
        assertThat(encoder.matches("secret123", hash)).isTrue();
    }

    @Test
    void register_resident_success_linksResident() {
        Resident r = seedResident("01");

        UserAccountResponse res = service.register(residentReq("TST-svc-r1", r.getResidentId()));

        assertThat(res.residentId()).isEqualTo(r.getResidentId());
        assertThat(userRepo.existsByResident_ResidentId(r.getResidentId())).isTrue();
    }

    @Test
    void register_withoutEmail_isAllowed() {
        UserAccountResponse res = service.register(adminReq("TST-svc-noemail", null));

        assertThat(res.email()).isNull();
    }

    // =================================================================
    // register — các trường hợp bị chặn
    // =================================================================

    @Test
    void register_duplicateUsername_throwsBusiness() {
        service.register(adminReq("TST-svc2", null));

        assertThatThrownBy(() -> service.register(adminReq("TST-svc2", null)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void register_duplicateEmail_throwsBusiness() {
        service.register(adminReq("TST-svc3a", "tst-dup@test.local"));

        assertThatThrownBy(() -> service.register(adminReq("TST-svc3b", "tst-dup@test.local")))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void register_twoAccountsWithoutEmail_isAllowed() {
        // email null không được coi là "trùng" (UNIQUE của MySQL cho phép nhiều NULL)
        service.register(adminReq("TST-svc4a", null));
        service.register(adminReq("TST-svc4b", null));

        assertThat(userRepo.existsByUsername("TST-svc4b")).isTrue();
    }

    @Test
    void register_unknownResident_throwsNotFound() {          // TODO 4
        assertThatThrownBy(() -> service.register(residentReq("TST-svc5", -1)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void register_residentAlreadyHasAccount_throwsBusiness() { // TODO 5
        Resident r = seedResident("02");
        service.register(residentReq("TST-svc6a", r.getResidentId()));

        assertThatThrownBy(() -> service.register(residentReq("TST-svc6b", r.getResidentId())))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void register_failure_doesNotSaveAnything() {
        // Lỗi xảy ra giữa chừng thì không được có tài khoản nửa vời trong DB
        assertThatThrownBy(() -> service.register(residentReq("TST-svc7", -1)))
                .isInstanceOf(NotFoundException.class);

        assertThat(userRepo.existsByUsername("TST-svc7")).isFalse();
    }

    // =================================================================
    // getById
    // =================================================================

    @Test
    void getById_found_returnsDto() {
        UserAccountResponse created = service.register(adminReq("TST-svc8", null));

        UserAccountResponse found = service.getById(created.userId());

        assertThat(found.userId()).isEqualTo(created.userId());
        assertThat(found.username()).isEqualTo("TST-svc8");
    }

    @Test
    void getById_missing_throwsNotFound() {
        assertThatThrownBy(() -> service.getById(-1))
                .isInstanceOf(NotFoundException.class);
    }
        // =================================================================
    // changePassword
    // =================================================================

    @Test
    void changePassword_success() {
        var res = service.register(adminReq("TST-cp1", null));   // mật khẩu "secret123"

        service.changePassword(res.userId(), new ChangePasswordRequest("secret123", "newpass456"));

        String hash = userRepo.findById(res.userId()).orElseThrow().getPasswordHash();
        assertThat(encoder.matches("newpass456", hash)).isTrue();
        assertThat(encoder.matches("secret123", hash)).isFalse();
    }

    @Test
    void changePassword_wrongOld_throws() {
        var res = service.register(adminReq("TST-cp2", null));

        assertThatThrownBy(() -> service.changePassword(res.userId(),
                new ChangePasswordRequest("SAI-ROI", "newpass456")))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void changePassword_sameAsOld_throws() {
        var res = service.register(adminReq("TST-cp3", null));

        assertThatThrownBy(() -> service.changePassword(res.userId(),
                new ChangePasswordRequest("secret123", "secret123")))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void changePassword_missingUser_throwsNotFound() {
        assertThatThrownBy(() -> service.changePassword(-1,
                new ChangePasswordRequest("a", "newpass456")))
                .isInstanceOf(NotFoundException.class);
    }
    @Test
    void updateAccount_nullEmail_keepsOldEmail() {
        var res = service.register(adminReq("TST-up3", "tst-up3@test.local"));

        service.updateAccount(res.userId(), new UpdateAccountRequest("Ten", null, null));

        assertThat(userRepo.findById(res.userId()).orElseThrow().getEmail())
                .isEqualTo("tst-up3@test.local");
    }

    @Test
    void updateAccount_onlyPhone_keepsOtherFields() {
        var res = service.register(adminReq("TST-up4", "tst-up4@test.local"));   // fullName = "Test Admin"

        var updated = service.updateAccount(res.userId(),
                new UpdateAccountRequest(null, null, "0911111111"));

        assertThat(updated.phoneNumber()).isEqualTo("0911111111");
        assertThat(updated.fullName()).isEqualTo("Test Admin");
        assertThat(updated.email()).isEqualTo("tst-up4@test.local");
    }
}