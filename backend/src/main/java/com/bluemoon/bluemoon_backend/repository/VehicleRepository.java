package com.bluemoon.bluemoon_backend.repository;

import com.bluemoon.bluemoon_backend.entity.Vehicle;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

//thu từng tháng theo thông tin phương tiện đăng ký

public interface VehicleRepository extends JpaRepository<Vehicle, Integer> {

    // Tra cứu theo biển số (UNIQUE)
    Optional<Vehicle> findByPlateNumber(String plateNumber);

    // Chặn đăng ký trùng biển số
    boolean existsByPlateNumber(String plateNumber);

    // Danh sách xe của một hộ theo trạng thái (ACTIVE / CANCELLED)
    List<Vehicle> findByHousehold_HouseholdIdAndVehicleStatus(int householdId, String vehicleStatus);

    // Số xe đang gửi của một hộ theo loại -> dùng để tính phí gửi xe hàng tháng
    long countByHousehold_HouseholdIdAndVehicleTypeAndVehicleStatus(int householdId,
                                                                     String vehicleType,
                                                                     String vehicleStatus);

    // Tra cứu toàn chung cư; tham số null = không lọc. Dùng locate thay cho like để % và _ không thành ký tự đại diện
    @EntityGraph(attributePaths = "household")
    @Query("""
            select v from Vehicle v
            where (:status is null or v.vehicleStatus = :status)
              and (:type is null or v.vehicleType = :type)
              and (:plate is null or locate(lower(:plate), lower(v.plateNumber)) > 0)
            order by v.plateNumber
            """)
    List<Vehicle> search(@Param("status") String status,
                         @Param("type") String type,
                         @Param("plate") String plate);

    // Thống kê toàn chung cư: bao nhiêu xe máy / ô tô đang gửi
    //long countByVehicleTypeAndVehicleStatus(String vehicleType, String vehicleStatus);
}
