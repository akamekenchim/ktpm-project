package com.bluemoon.bluemoon_backend.repository;

import com.bluemoon.bluemoon_backend.entity.Household;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

// lập danh sách các khoản phí cần đóng với mỗi hộ gia đình

public interface HouseholdRepository extends JpaRepository<Household, Integer>{
    Optional<Household> findByHouseholdCode(String householdCode);
    boolean existsByHouseholdCode(String householdCode);
    List<Household> findByHouseholdStatus(String householdStatus);
    long countByHouseholdStatus(String householdStatus);
    Optional<Household> findByApartment_ApartmentIdAndHouseholdStatus(int apartmentId, String householdStatus);
    boolean existsByApartment_ApartmentIdAndHouseholdStatus(int apartmentId, String householdStatus);
    List<Household> findByApartment_ApartmentIdOrderByMoveInDateDesc(int apartmentId);
    List<Household> findByApartment_ApartmentCode(String apartmentCode);
    @Query ("""
            select h from Household h
            where h.moveInDate <= :end_period and (h.moveOutDate is null or h.moveOutDate >= :start_period)
            """)
    List<Household> findResidingBetween(@Param("start_period") LocalDate start_period,
                                        @Param("end_period") LocalDate end_period);
}