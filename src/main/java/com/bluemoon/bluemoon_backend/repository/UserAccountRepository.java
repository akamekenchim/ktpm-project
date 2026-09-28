package com.bluemoon.bluemoon_backend.repository;

import com.bluemoon.bluemoon_backend.entity.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserAccountRepository extends JpaRepository <UserAccount, Integer>{
    Optional<UserAccount> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    Optional<UserAccount> findByResident_ResidentId(int residentId);
    boolean existsByResident_ResidentId(int residentId);
    List<UserAccount> findByRole(String role);
    Optional<UserAccount> findByUsernameAndEnabledTrue(String username);
}



/*

5	Kiểm tra cư dân đã có tài khoản chưa	existsBy đi xuyên quan hệ
6	Lọc tài khoản theo role	findBy → List
7	Tìm theo username chỉ khi tài khoản đang bật	từ khóa mới True */