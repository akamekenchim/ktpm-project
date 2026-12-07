package com.bluemoon.bluemoon_backend.repository;

import com.bluemoon.bluemoon_backend.entity.Charge;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

//quản lý thu phí”, “nắm được hiện trạng các khoản thu

public interface ChargeRepository extends JpaRepository<Charge, Integer> {
    List<Charge> findByHousehold_HouseholdIdOrderByPeriodDesc(int householdId);
    List<Charge> findByPeriod(LocalDate period);
    boolean existsByHousehold_HouseholdIdAndFee_FeeIdAndPeriod(int householdId, int feeId, LocalDate period);
    Optional<Charge> findByHousehold_HouseholdIdAndFee_FeeIdAndPeriod(int householdId, int feeId, LocalDate period);
    List<Charge> findByFee_FeeId(int feeId);
    boolean existsByFee_FeeIdAndPeriodBetween(int feeId, LocalDate from, LocalDate to);
    @Query ("""
            select coalesce(sum(c.amountDue), 0L) from Charge c
            where c.period = :per
            """)
    long sumAmountDueByPeriod(@Param("per") LocalDate per);
    
    @Query ("""
            select c from Charge c
            where c.period = :per and
                c.amountDue > (select coalesce(sum(p.amount), 0L) from Payment p where p.charge = c)
            """)
    List <Charge> findUnpaidByPeriod(@Param ("per") LocalDate per);
    @Query ("""
            select c from Charge c
            where c.amountDue > (select coalesce(sum(p.amount), 0L) from Payment p where p.charge = c) and c.dueDate < :date
            """)
    List <Charge> findOverdueUnpaid(@Param ("date") LocalDate date);
}

