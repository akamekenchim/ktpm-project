package com.bluemoon.bluemoon_backend.repository;

import com.bluemoon.bluemoon_backend.entity.Apartment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ApartmentRepository extends JpaRepository<Apartment, Integer>{
    Optional<Apartment> findByApartmentCode(String apartmentCode);
    boolean existsByApartmentCode(String apartmentCode);
    List<Apartment> findByApartmentStatus(String apartmentStatus);
    List<Apartment> findByApartmentFloorOrderByApartmentCodeAsc(int apartmentFloor);
    List<Apartment> findByApartmentAreaBetween(BigDecimal min, BigDecimal max);
    long countByApartmentStatusAndApartmentType(String status, String type);
    long countByApartmentStatus(String status);
    long countByApartmentType(String type);
}
