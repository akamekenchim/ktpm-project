package com.bluemoon.bluemoon_backend.dto.fee;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonSetter;

import jakarta.validation.constraints.Size;

public class UpdateFeeRequest {
    @Size(max = 50)
    private String feeName;

    @Size(max = 128)
    private String description;

    private LocalDate endDate;
    private boolean descriptionProvided;
    private boolean endDateProvided;

    @JsonSetter("feeName")
    public void setFeeName(String feeName) {
        this.feeName = feeName;
    }

    @JsonSetter("description")
    public void setDescription(String description) {
        this.description = description;
        this.descriptionProvided = true;
    }

    @JsonSetter("endDate")
    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
        this.endDateProvided = true;
    }

    public String feeName() {
        return feeName;
    }

    public String description() {
        return description;
    }

    public LocalDate endDate() {
        return endDate;
    }

    public boolean descriptionProvided() {
        return descriptionProvided;
    }

    public boolean endDateProvided() {
        return endDateProvided;
    }
}
