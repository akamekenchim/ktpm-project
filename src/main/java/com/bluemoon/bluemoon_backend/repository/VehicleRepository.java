package com.bluemoon.bluemoon_backend.repository;

import com.bluemoon.bluemoon_backend.entity.Vehicle;
import org.springframework.data.jpa.repository.JpaRepository;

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

    // Thống kê toàn chung cư: bao nhiêu xe máy / ô tô đang gửi
    //long countByVehicleTypeAndVehicleStatus(String vehicleType, String vehicleStatus);
}
