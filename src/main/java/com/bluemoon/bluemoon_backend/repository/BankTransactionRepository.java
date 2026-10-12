package com.bluemoon.bluemoon_backend.repository;

import com.bluemoon.bluemoon_backend.entity.BankTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BankTransactionRepository extends JpaRepository<BankTransaction, Integer> {

    // Tra theo mã giao dịch của nhà cung cấp (UNIQUE)
    Optional<BankTransaction> findByProviderTxId(String providerTxId);

    // Webhook có thể gửi lại cùng một giao dịch nhiều lần -> kiểm tra trước khi lưu
    boolean existsByProviderTxId(String providerTxId);

    // Hàng đợi đối soát: giao dịch theo trạng thái, đến trước xử lý trước
    List<BankTransaction> findByMatchStatusOrderByReceivedAtAsc(String matchStatus);

    // Thống kê số giao dịch theo trạng thái (ví dụ bao nhiêu giao dịch chưa khớp được)
    long countByMatchStatus(String matchStatus);

    // Sao kê giao dịch trong khoảng thời gian [from, to)
    List<BankTransaction> findByTransactionDateGreaterThanEqualAndTransactionDateLessThanOrderByTransactionDateAsc(
            LocalDateTime from, LocalDateTime to);
}
