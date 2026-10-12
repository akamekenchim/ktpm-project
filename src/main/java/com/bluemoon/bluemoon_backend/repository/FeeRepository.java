package com.bluemoon.bluemoon_backend.repository;

import com.bluemoon.bluemoon_backend.entity.Fee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

//quản lý thông tin các khoản thu”, “2. Tạo khoản thu

public interface FeeRepository extends JpaRepository<Fee, Integer>{
    List<Fee> findByFeeNameContainingIgnoreCase(String feeName);
    boolean existsByFeeNameIgnoreCase(String feeName);
    List<Fee> findByStatus(String status);
    List<Fee> findByFeeCategory(String feeCategory);
    List<Fee> findByFeeCategoryAndStatus(String feeCategory, String status);
    long countByFeeCategory(String feeCategory);
    @Query ("""
            select f from Fee f
            where f.status = 'ACTIVE' and (f.startDate <= :end and (f.endDate is null or f.endDate >= :start)) 
            """)
    List<Fee> findActiveBetween(@Param ("start") LocalDate start,
                                @Param ("end") LocalDate end);
    List<Fee> findByCreatedBy_UserId(int userId);
}   

