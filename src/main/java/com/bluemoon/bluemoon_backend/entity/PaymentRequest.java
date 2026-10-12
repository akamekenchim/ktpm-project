package com.bluemoon.bluemoon_backend.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity 
@Table (name = "payment_request")
public class PaymentRequest {
    @Id 
    @GeneratedValue (strategy = GenerationType.IDENTITY)
    @Column (name = "payment_request_id")
    private Integer paymentRequestId;

    @ManyToOne(fetch = FetchType.LAZY) 
    @JoinColumn (name = "charge_id", nullable = false)
    private Charge charge;

    @Column (name = "payment_code", length = 30, nullable = false, unique = true)
    private String paymentCode;

    @Column (name = "amount", nullable = false)
    private Long amount;

    @Column (name = "qr_content", length = 255)
    private String qrContent;

    @Column (name = "request_status", length = 20, nullable = false)
    private String requestStatus = "PENDING";

    @Column (name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column (name = "expires_at")
    private LocalDateTime expiresAt;

    public Integer getPaymentRequestId() {
        return paymentRequestId;
    }

    public void setPaymentRequestId(Integer paymentRequestId) {
        this.paymentRequestId = paymentRequestId;
    }

    public Charge getCharge() {
        return charge;
    }

    public void setCharge(Charge charge) {
        this.charge = charge;
    }

    public String getPaymentCode() {
        return paymentCode;
    }

    public void setPaymentCode(String paymentCode) {
        this.paymentCode = paymentCode;
    }

    public Long getAmount() {
        return amount;
    }

    public void setAmount(Long amount) {
        this.amount = amount;
    }

    public String getQrContent() {
        return qrContent;
    }

    public void setQrContent(String qrContent) {
        this.qrContent = qrContent;
    }

    public String getRequestStatus() {
        return requestStatus;
    }

    public void setRequestStatus(String requestStatus) {
        this.requestStatus = requestStatus;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }
}
