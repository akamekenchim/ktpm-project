package com.bluemoon.bluemoon_backend.repository;

import com.bluemoon.bluemoon_backend.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

//3. Thu phí”, “4. Thống kê các khoản đóng góp

public interface PaymentRepository extends JpaRepository<Payment, Integer> {

    // Các lần nộp của một charge, mới nhất trước (một charge có thể nộp nhiều lần)
    List<Payment> findByCharge_ChargeIdOrderByPaidAtDesc(int chargeId);

    // Lịch sử nộp tiền của một hộ (đi xuyên Payment -> Charge -> Household)
    List<Payment> findByCharge_Household_HouseholdIdOrderByPaidAtDesc(int householdId);

    // Tra cứu theo số biên lai (UNIQUE)
    Optional<Payment> findByReceiptNo(String receiptNo);

    boolean existsByReceiptNo(String receiptNo);

    // Các khoản thu trong khoảng thời gian [from, to) — nửa mở, xem giải thích trong tin nhắn
    List<Payment> findByPaidAtGreaterThanEqualAndPaidAtLessThanOrderByPaidAtAsc(LocalDateTime from,
                                                                                  LocalDateTime to);

    // Tổng đã nộp cho một charge
    @Query("""
            SELECT COALESCE(SUM(p.amount), 0L)
            FROM Payment p
            WHERE p.charge.chargeId = :chargeId
            """)
    long sumPaidByCharge(@Param("chargeId") int chargeId);

    // Tổng tiền thực thu trong khoảng thời gian [from, to)
    @Query("""
            SELECT COALESCE(SUM(p.amount), 0L)
            FROM Payment p
            WHERE p.paidAt >= :from AND p.paidAt < :to
            """)
    long sumPaidBetween(@Param("from") LocalDateTime from,
                        @Param("to") LocalDateTime to);

    // Thống kê: tổng đã nộp cho các charge của một kỳ (theo kỳ của charge, không theo ngày nộp)
    @Query("""
            SELECT COALESCE(SUM(p.amount), 0L)
            FROM Payment p
            WHERE p.charge.period = :period
            """)
    long sumPaidByPeriod(@Param("period") LocalDate period);

    // Thống kê: tổng đã thu của một khoản thu (mọi kỳ)
    @Query("""
            SELECT COALESCE(SUM(p.amount), 0L)
            FROM Payment p
            WHERE p.charge.fee.feeId = :feeId
            """)
    long sumPaidByFee(@Param("feeId") int feeId);

    // Thống kê: tổng đã thu của một khoản thu trong một kỳ
    @Query("""
            SELECT COALESCE(SUM(p.amount), 0L)
            FROM Payment p
            WHERE p.charge.fee.feeId = :feeId
              AND p.charge.period = :period
            """)
    long sumPaidByFeeAndPeriod(@Param("feeId") int feeId,
                               @Param("period") LocalDate period);
}
