package com.bluemoon.bluemoon_backend.repository;

import com.bluemoon.bluemoon_backend.entity.PaymentRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PaymentRequestRepository extends JpaRepository<PaymentRequest, Integer> {

    // Khi ngân hàng báo có tiền về, nội dung chuyển khoản chứa payment_code -> tra ngược ra yêu cầu
    Optional<PaymentRequest> findByPaymentCode(String paymentCode);

    // Sinh mã mới phải không trùng mã cũ
    boolean existsByPaymentCode(String paymentCode);

    // Lịch sử các lần tạo QR của một charge, mới nhất trước
    List<PaymentRequest> findByCharge_ChargeIdOrderByCreatedAtDesc(int chargeId);

    // Yêu cầu mới nhất của một charge ở trạng thái cho trước
    // (ví dụ PENDING: còn QR đang chờ thì dùng lại, không tạo thêm)
    Optional<PaymentRequest> findFirstByCharge_ChargeIdAndRequestStatusOrderByCreatedAtDesc(int chargeId,
                                                                                           String requestStatus);

    // Các yêu cầu PENDING đã quá hạn -> Service chuyển sang EXPIRED
    List<PaymentRequest> findByRequestStatusAndExpiresAtBefore(String requestStatus, LocalDateTime now);
}
