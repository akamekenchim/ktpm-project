package com.bluemoon.bluemoon_backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.bluemoon.bluemoon_backend.dto.useraccount.RegisterRequest;
import com.bluemoon.bluemoon_backend.dto.useraccount.UpdateAccountRequest;
import com.bluemoon.bluemoon_backend.dto.useraccount.UserAccountResponse;
import com.bluemoon.bluemoon_backend.entity.Apartment;
import com.bluemoon.bluemoon_backend.entity.Household;
import com.bluemoon.bluemoon_backend.entity.Resident;
import com.bluemoon.bluemoon_backend.entity.UserAccount;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.repository.ResidentRepository;
import com.bluemoon.bluemoon_backend.repository.UserAccountRepository;

/** Các luồng đăng nhập, đổi mật khẩu qua filter chain nằm trong AuthSecurityTest. */
@ExtendWith(MockitoExtension.class)
class UserAccountServiceTest {

    @Mock UserAccountRepository userRepo;
    @Mock ResidentRepository residentRepo;
    @Spy PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    @InjectMocks UserAccountService service;

    @Test
    void bootstrapAdmin_noAdminYet_createsEnabledAdminWithHashedPassword() {
        when(userRepo.findByRole("ADMIN")).thenReturn(List.of());
        when(userRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        assertThat(service.createBootstrapAdminIfNone("admin", "secret123")).isTrue();

        ArgumentCaptor<UserAccount> saved = ArgumentCaptor.forClass(UserAccount.class);
        verify(userRepo).save(saved.capture());
        assertThat(saved.getValue().getRole()).isEqualTo("ADMIN");
        assertThat(saved.getValue().getEnabled()).isTrue();
        assertThat(encoder.matches("secret123", saved.getValue().getPasswordHash())).isTrue();
    }

    @Test
    void bootstrapAdmin_adminExists_doesNothing() {
        when(userRepo.findByRole("ADMIN")).thenReturn(List.of(new UserAccount()));

        assertThat(service.createBootstrapAdminIfNone("admin", "secret123")).isFalse();
        verify(userRepo, never()).save(any());
    }

    // ---------- Khóa ADMIN cuối cùng ----------

    UserAccount account(int id, String role) {
        UserAccount u = new UserAccount();
        u.setUserId(id);
        u.setUsername("u" + id);
        u.setRole(role);
        return u;
    }

    @Test
    void disable_lastEnabledAdmin_throws_andStaysEnabled() {
        UserAccount a = account(1, "ADMIN");
        when(userRepo.findById(1)).thenReturn(Optional.of(a));
        when(userRepo.findByRoleAndEnabledTrueOrderByUserIdAsc("ADMIN")).thenReturn(List.of(a));

        assertThatThrownBy(() -> service.setEnabled(1, false)).isInstanceOf(BusinessException.class);
        assertThat(a.getEnabled()).isTrue();
    }

    @Test
    void disable_adminWhenAnotherIsEnabled_works() {
        UserAccount a = account(1, "ADMIN");
        when(userRepo.findById(1)).thenReturn(Optional.of(a));
        when(userRepo.findByRoleAndEnabledTrueOrderByUserIdAsc("ADMIN")).thenReturn(List.of(a, account(2, "ADMIN")));

        assertThat(service.setEnabled(1, false).enabled()).isFalse();
    }

    @Test
    void disable_resident_orAlreadyDisabledAdmin_works() {
        UserAccount locked = account(1, "ADMIN");
        locked.setEnabled(false);
        when(userRepo.findById(1)).thenReturn(Optional.of(locked));
        when(userRepo.findById(2)).thenReturn(Optional.of(account(2, "RESIDENT")));

        assertThat(service.setEnabled(1, false).enabled()).isFalse();
        assertThat(service.setEnabled(2, false).enabled()).isFalse();
    }

    // ---------- Email trắng ----------

    @Test
    void register_blankEmail_isSavedAsNull() {
        when(userRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        assertThat(service.register(new RegisterRequest("a", "secret123", null, "  ", null, "ADMIN", null)).email())
                .isNull();
        verify(userRepo, never()).existsByEmail(any());
    }

    @Test
    void updateAccount_blankEmailClears_nullEmailKeeps() {
        UserAccount u = account(1, "ADMIN");
        u.setEmail("a@b.com");
        when(userRepo.findByUsername("u1")).thenReturn(Optional.of(u));

        service.updateAccount("u1", new UpdateAccountRequest("Tên", null, null));
        assertThat(u.getEmail()).isEqualTo("a@b.com");
        service.updateAccount("u1", new UpdateAccountRequest(null, " ", null));
        assertThat(u.getEmail()).isNull();
    }

    // ---------- Thông tin hộ ----------

    @Test
    void getAll_includesHousehold_nullWhenNoResident() {
        Apartment apt = new Apartment();
        apt.setApartmentCode("A101");
        Household h = new Household();
        h.setHouseholdId(7);
        h.setHouseholdCode("H07");
        h.setApartment(apt);
        Resident r = new Resident();
        r.setHousehold(h);
        UserAccount resident = account(2, "RESIDENT");
        resident.setResident(r);
        when(userRepo.findAllByOrderByUserIdAsc()).thenReturn(List.of(account(1, "ADMIN"), resident));

        List<UserAccountResponse> all = service.getAll();

        assertThat(all.get(0).householdId()).isNull();
        assertThat(all.get(0).apartmentCode()).isNull();
        assertThat(all.get(1).householdId()).isEqualTo(7);
        assertThat(all.get(1).householdCode()).isEqualTo("H07");
        assertThat(all.get(1).apartmentCode()).isEqualTo("A101");
    }
}
