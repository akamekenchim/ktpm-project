package com.bluemoon.bluemoon_backend.repository;

import com.bluemoon.bluemoon_backend.entity.FeeRate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
//import java.util.Optional;

public interface FeeRateRepository extends JpaRepository <FeeRate, Integer>{
    List<FeeRate> findByFee_FeeId(int feeId);
    List<FeeRate> findByAppliesToAndFee_FeeIdOrderByEffectiveFromDesc(String appliesTo, int feeId);
    @Query("""
            select fr from FeeRate fr
            where fr.fee.feeId = :feeid and fr.fee.status = 'ACTIVE' and fr.appliesTo = :appto and fr.effectiveFrom <= :date and (fr.effectiveTo
                is null or fr.effectiveTo >= :date)
                ORDER BY fr.effectiveFrom DESC
            """)
    List<FeeRate> findEffectiveRates(@Param ("feeid") int feeId,
                                        @Param ("appto") String appliesTo,
                                        @Param ("date") LocalDate date
                                        );
    boolean existsByFee_FeeIdAndAppliesToAndEffectiveFrom(int feeId, String appliesTo, LocalDate effectiveFrom);
    @Query("""
            select fr from FeeRate fr
            where fr.fee.feeId = :feeid and fr.fee.status = 'ACTIVE' and fr.effectiveFrom <= :date and (fr.effectiveTo
                is null or fr.effectiveTo >= :date)                
            """)
    List<FeeRate> findEffectiveRatesOfFee(@Param ("feeid") int feeId,
                                            @Param ("date") LocalDate date);
}
/*
5	Lấy các mức giá đang hiệu lực tại một ngày cho một khoản thu (mọi đối tượng)	@Query
*/