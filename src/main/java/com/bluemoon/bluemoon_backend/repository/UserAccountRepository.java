package com.bluemoon.bluemoon_backend.repository;

import com.bluemoon.bluemoon_backend.entity.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

//đăng nhập”, “1. Đăng kí tài khoản”, “thay đổi mật khẩu

public interface UserAccountRepository extends JpaRepository <UserAccount, Integer>{
    Optional<UserAccount> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    Optional<UserAccount> findByResident_ResidentId(int residentId);
    boolean existsByResident_ResidentId(int residentId);
    List<UserAccount> findByRole(String role);
    Optional<UserAccount> findByUsernameAndEnabledTrue(String username);
}

