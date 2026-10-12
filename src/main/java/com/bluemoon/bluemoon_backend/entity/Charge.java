package com.bluemoon.bluemoon_backend.entity;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity 
@Table (name = "charge")
public class Charge {
    @Id 
    @GeneratedValue (strategy = GenerationType.IDENTITY)
    @Column (name = "charge_id")
    private Integer chargeId;

    @ManyToOne(fetch = FetchType.LAZY) 
    @JoinColumn (name = "household_id", nullable = false)
    private Household household;

    @ManyToOne(fetch = FetchType.LAZY) 
    @JoinColumn (name = "fee_id", nullable = false)
    private Fee fee;

    @Column (name = "period", nullable = false)
    private LocalDate period;

    @Column (name = "amount_due", nullable = false)
    private Long amountDue;

    @Column (name = "due_date")
    private LocalDate dueDate;

    @Column (name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @ManyToOne(fetch = FetchType.LAZY) 
    @JoinColumn (name = "created_by")
    private UserAccount createdBy;

    public Integer getChargeId() {
        return chargeId;
    }

    public void setChargeId(Integer chargeId) {
        this.chargeId = chargeId;
    }

    public Household getHousehold() {
        return household;
    }

    public void setHousehold(Household household) {
        this.household = household;
    }

    public Fee getFee() {
        return fee;
    }

    public void setFee(Fee fee) {
        this.fee = fee;
    }

    public LocalDate getPeriod() {
        return period;
    }

    public void setPeriod(LocalDate period) {
        this.period = period;
    }

    public Long getAmountDue() {
        return amountDue;
    }

    public void setAmountDue(Long amountDue) {
        this.amountDue = amountDue;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public UserAccount getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(UserAccount createdBy) {
        this.createdBy = createdBy;
    }
}
