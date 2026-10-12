package com.bluemoon.bluemoon_backend.entity;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity 
@Table (name = "fee")
public class Fee {
    @Id 
    @GeneratedValue (strategy = GenerationType.IDENTITY)
    @Column (name = "fee_id")
    private Integer feeId;

    @Column (name = "fee_name", length = 50, nullable = false)
    private String feeName;

    @Column (name = "fee_category", length = 30, nullable = false)
    private String feeCategory;

    @Column (name = "calc_method", length = 30, nullable = false)
    private String calcMethod;

    @Column (name = "description", length = 128)
    private String description;

    @Column (name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column (name = "end_date")
    private LocalDate endDate;

    @Column (name = "status", length = 30, nullable = false)
    private String status = "ACTIVE";

    @ManyToOne(fetch = FetchType.LAZY) 
    @JoinColumn (name = "created_by", nullable = false)
    private UserAccount createdBy;

    public Integer getFeeId() {
        return feeId;
    }

    public void setFeeId(Integer feeId) {
        this.feeId = feeId;
    }

    public String getFeeName() {
        return feeName;
    }

    public void setFeeName(String feeName) {
        this.feeName = feeName;
    }

    public String getFeeCategory() {
        return feeCategory;
    }

    public void setFeeCategory(String feeCategory) {
        this.feeCategory = feeCategory;
    }

    public String getCalcMethod() {
        return calcMethod;
    }

    public void setCalcMethod(String calcMethod) {
        this.calcMethod = calcMethod;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public UserAccount getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(UserAccount createdBy) {
        this.createdBy = createdBy;
    }
}
