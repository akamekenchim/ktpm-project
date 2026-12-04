package com.bluemoon.bluemoon_backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.bluemoon.bluemoon_backend.entity.UserAccount;
import com.bluemoon.bluemoon_backend.repository.ResidentRepository;
import com.bluemoon.bluemoon_backend.repository.UserAccountRepository;

/** Tạo ADMIN đầu tiên. Các luồng đổi mật khẩu, khóa/mở nằm trong AuthSecurityTest. */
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
}
