package com.bluemoon.bluemoon_backend.repository;

import com.bluemoon.bluemoon_backend.entity.FeeRate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

//đơn giá 2.500–16.500đ/m², 70.000đ/xe máy... (để tính tiền

public interface FeeRateRepository extends JpaRepository <FeeRate, Integer>{
    List<FeeRate> findByFee_FeeIdOrderByEffectiveFromDesc(int feeId);
    List<FeeRate> findByFee_FeeIdAndAppliesToAndEffectiveToIsNullOrderByEffectiveFromDesc(
            int feeId, String appliesTo);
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
}
