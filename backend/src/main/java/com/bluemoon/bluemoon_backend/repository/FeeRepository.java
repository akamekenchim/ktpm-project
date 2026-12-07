package com.bluemoon.bluemoon_backend.repository;

import com.bluemoon.bluemoon_backend.entity.Fee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

//quản lý thông tin các khoản thu”, “2. Tạo khoản thu

public interface FeeRepository extends JpaRepository<Fee, Integer>{
    List<Fee> findByFeeNameContainingIgnoreCase(String feeName);
    boolean existsByFeeNameIgnoreCase(String feeName);
    boolean existsByFeeNameIgnoreCaseAndFeeIdNot(String feeName, int feeId);
    List<Fee> findByStatus(String status);
    List<Fee> findByFeeCategory(String feeCategory);
    List<Fee> findByFeeCategoryAndStatus(String feeCategory, String status);
    long countByFeeCategory(String feeCategory);
    @EntityGraph(attributePaths = "createdBy")
    @Query ("""
            select f from Fee f
            where (:name is null or lower(f.feeName) like lower(concat(concat('%', :name), '%')))
              and (:category is null or f.feeCategory = :category)
              and (:status is null or f.status = :status)
            order by f.feeName
            """)
    List<Fee> search(@Param("name") String name,
                     @Param("category") String category,
                     @Param("status") String status);

    @EntityGraph(attributePaths = "createdBy")
    @Query ("""
            select f from Fee f
            where f.status = 'ACTIVE' and (f.startDate <= :end and (f.endDate is null or f.endDate >= :start)) 
            """)
    List<Fee> findActiveBetween(@Param ("start") LocalDate start,
                                @Param ("end") LocalDate end);
    List<Fee> findByCreatedBy_UserId(int userId);
}   

