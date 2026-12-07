package com.bluemoon.bluemoon_backend.entity;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity 
@Table (name = "fee_rate")
public class FeeRate {
    @Id 
    @GeneratedValue (strategy = GenerationType.IDENTITY)
    @Column (name = "fee_rate_id")
    private Integer feeRateId;

    @ManyToOne(fetch = FetchType.LAZY) 
    @JoinColumn (name = "fee_id", nullable = false)
    private Fee fee;

    @Column (name = "applies_to", length = 30, nullable = false)
    private String appliesTo = "ALL";

    @Column (name = "amount", nullable = false)
    private Long amount;

    @Column (name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column (name = "effective_to")
    private LocalDate effectiveTo;

    public Integer getFeeRateId() {
        return feeRateId;
    }

    public void setFeeRateId(Integer feeRateId) {
        this.feeRateId = feeRateId;
    }

    public Fee getFee() {
        return fee;
    }

    public void setFee(Fee fee) {
        this.fee = fee;
    }

    public String getAppliesTo() {
        return appliesTo;
    }

    public void setAppliesTo(String appliesTo) {
        this.appliesTo = appliesTo;
    }

    public Long getAmount() {
        return amount;
    }

    public void setAmount(Long amount) {
        this.amount = amount;
    }

    public LocalDate getEffectiveFrom() {
        return effectiveFrom;
    }

    public void setEffectiveFrom(LocalDate effectiveFrom) {
        this.effectiveFrom = effectiveFrom;
    }

    public LocalDate getEffectiveTo() {
        return effectiveTo;
    }

    public void setEffectiveTo(LocalDate effectiveTo) {
        this.effectiveTo = effectiveTo;
    }
}
