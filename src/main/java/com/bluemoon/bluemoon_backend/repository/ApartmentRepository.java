package com.bluemoon.bluemoon_backend.repository;

import com.bluemoon.bluemoon_backend.entity.Apartment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

/*
* Quản lý thông tin cơ bản về các căn hộ, tra cứu, tìm kiếm, thống kê
*/

public interface ApartmentRepository extends JpaRepository<Apartment, Integer>{
    
    Optional<Apartment> findByApartmentCode(String apartmentCode);
    boolean existsByApartmentCode(String apartmentCode);
    List<Apartment> findByApartmentStatus(String apartmentStatus);
    long countByApartmentStatus(String status);
    //List<Apartment> findByApartmentFloorOrderByApartmentCodeAsc(int apartmentFloor);
    //List<Apartment> findByApartmentAreaBetween(BigDecimal min, BigDecimal max);
    //long countByApartmentStatusAndApartmentType(String status, String type);
    //long countByApartmentType(String type);
}
