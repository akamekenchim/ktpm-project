package com.bluemoon.bluemoon_backend.repository;

import com.bluemoon.bluemoon_backend.entity.Resident;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

// thông tin người dân, nhân khẩu trong hộ

/*
1	Lấy tất cả cư dân của một hộ	đi xuyên quan hệ
2	Lọc theo trạng thái (PERMANENT/TEMPORARY/ABSENT/MOVED_OUT)	findBy
4	Tìm theo tên, chứa chuỗi, không phân biệt hoa thường	Containing + IgnoreCase
5	Tìm theo CCCD (id_number, UNIQUE)	findBy → Optional
6	Kiểm tra CCCD đã tồn tại chưa (khi thêm cư dân mới)	existsBy
 */

public interface ResidentRepository extends JpaRepository<Resident, Integer>{
    List<Resident> findByHousehold_HouseholdId(int householdId);
    List<Resident> findByResidentStatus(String residentStatus);
    List<Resident> findByFullNameContainingIgnoreCase(String fullName);
    Optional<Resident> findByIdNumber(String idNumber);
    boolean existsByIdNumber(String idNumber);
    long countByResidentStatus(String residentStatus);

    //long countByHousehold_HouseholdIdAndResidentStatus(int householdId, String residentStatus);

}
