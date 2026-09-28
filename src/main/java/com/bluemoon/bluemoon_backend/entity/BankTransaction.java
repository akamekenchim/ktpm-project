package com.bluemoon.bluemoon_backend.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity 
@Table (name = "bank_transaction")
public class BankTransaction {
    @Id 
    @GeneratedValue (strategy = GenerationType.IDENTITY)
    @Column (name = "bank_transaction_id")
    private Integer bankTransactionId;

    @Column (name = "provider_tx_id", length = 50, nullable = false, unique = true)
    private String providerTxId;

    @Column (name = "reference_code", length = 50)
    private String referenceCode;

    @Column (name = "gateway", length = 30)
    private String gateway;

    @Column (name = "amount", nullable = false)
    private Long amount;

    @Column (name = "content", length = 255)
    private String content;

    @Column (name = "transaction_date", nullable = false)
    private LocalDateTime transactionDate;

    @Column (name = "transfer_type", length = 10)
    private String transferType;

    @Column (name = "raw_payload", columnDefinition = "TEXT")
    private String rawPayload;

    @Column (name = "match_status", length = 20, nullable = false)
    private String matchStatus = "UNPROCESSED";

    @Column (name = "received_at", nullable = false, updatable = false)
    private LocalDateTime receivedAt = LocalDateTime.now();

    public Integer getBankTransactionId() {
        return bankTransactionId;
    }

    public void setBankTransactionId(Integer bankTransactionId) {
        this.bankTransactionId = bankTransactionId;
    }

    public String getProviderTxId() {
        return providerTxId;
    }

    public void setProviderTxId(String providerTxId) {
        this.providerTxId = providerTxId;
    }

    public String getReferenceCode() {
        return referenceCode;
    }

    public void setReferenceCode(String referenceCode) {
        this.referenceCode = referenceCode;
    }

    public String getGateway() {
        return gateway;
    }

    public void setGateway(String gateway) {
        this.gateway = gateway;
    }

    public Long getAmount() {
        return amount;
    }

    public void setAmount(Long amount) {
        this.amount = amount;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public LocalDateTime getTransactionDate() {
        return transactionDate;
    }

    public void setTransactionDate(LocalDateTime transactionDate) {
        this.transactionDate = transactionDate;
    }

    public String getTransferType() {
        return transferType;
    }

    public void setTransferType(String transferType) {
        this.transferType = transferType;
    }

    public String getRawPayload() {
        return rawPayload;
    }

    public void setRawPayload(String rawPayload) {
        this.rawPayload = rawPayload;
    }

    public String getMatchStatus() {
        return matchStatus;
    }

    public void setMatchStatus(String matchStatus) {
        this.matchStatus = matchStatus;
    }

    public LocalDateTime getReceivedAt() {
        return receivedAt;
    }

    public void setReceivedAt(LocalDateTime receivedAt) {
        this.receivedAt = receivedAt;
    }
}
