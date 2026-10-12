package com.bluemoon.bluemoon_backend.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity 
@Table (name = "payment")
public class Payment {
    @Id 
    @GeneratedValue (strategy = GenerationType.IDENTITY)
    @Column (name = "payment_id")
    private Integer paymentId;

    @ManyToOne(fetch = FetchType.LAZY) 
    @JoinColumn (name = "charge_id", nullable = false)
    private Charge charge;

    @Column (name = "amount", nullable = false)
    private Long amount;

    @Column (name = "paid_at", nullable = false)
    private LocalDateTime paidAt = LocalDateTime.now();

    @Column (name = "method", length = 20, nullable = false)
    private String method;

    @Column (name = "receipt_no", length = 20, unique = true)
    private String receiptNo;

    @ManyToOne(fetch = FetchType.LAZY) 
    @JoinColumn (name = "collected_by")
    private UserAccount collectedBy;

    @OneToOne(fetch = FetchType.LAZY) 
    @JoinColumn (name = "bank_transaction_id", unique = true)
    private BankTransaction bankTransaction;

    @Column (name = "note", length = 50)
    private String note;

    public Integer getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(Integer paymentId) {
        this.paymentId = paymentId;
    }

    public Charge getCharge() {
        return charge;
    }

    public void setCharge(Charge charge) {
        this.charge = charge;
    }

    public Long getAmount() {
        return amount;
    }

    public void setAmount(Long amount) {
        this.amount = amount;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public String getReceiptNo() {
        return receiptNo;
    }

    public void setReceiptNo(String receiptNo) {
        this.receiptNo = receiptNo;
    }

    public UserAccount getCollectedBy() {
        return collectedBy;
    }

    public void setCollectedBy(UserAccount collectedBy) {
        this.collectedBy = collectedBy;
    }

    public BankTransaction getBankTransaction() {
        return bankTransaction;
    }

    public void setBankTransaction(BankTransaction bankTransaction) {
        this.bankTransaction = bankTransaction;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
