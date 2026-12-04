package com.bluemoon.bluemoon_backend.repository;

import com.bluemoon.bluemoon_backend.entity.UserAccount;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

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

    // Danh sách tài khoản kèm nhân khẩu -> hộ -> căn hộ trong một câu SQL
    @EntityGraph(attributePaths = "resident.household.apartment")
    List<UserAccount> findAllByOrderByUserIdAsc();

    // Khóa dòng (FOR UPDATE): hai ADMIN khóa lẫn nhau cùng lúc thì người sau phải chờ và thấy kết quả của người trước
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<UserAccount> findByRoleAndEnabledTrueOrderByUserIdAsc(String role);
}

