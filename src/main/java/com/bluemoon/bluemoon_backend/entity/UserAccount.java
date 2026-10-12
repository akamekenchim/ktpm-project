package com.bluemoon.bluemoon_backend.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity 
@Table (name = "user_account")
public class UserAccount {
    @Id 
    @GeneratedValue (strategy = GenerationType.IDENTITY)
    @Column (name = "user_id")
    private Integer userId;

    @Column (name = "username", length = 30, nullable = false, unique = true)
    private String username;

    @Column (name = "password_hash", length = 128, nullable = false)
    private String passwordHash;

    @Column (name = "full_name", length = 50)
    private String fullName;

    @Column (name = "email", length = 50, unique = true)
    private String email;

    @Column (name = "phone_number", length = 17)
    private String phoneNumber;

    @Column (name = "role", length = 20, nullable = false)
    private String role;

    @OneToOne(fetch = FetchType.LAZY) 
    @JoinColumn (name = "resident_id", unique = true)
    private Resident resident;

    @Column (name = "enabled", nullable = false, columnDefinition = "TINYINT")
    private Boolean enabled = true;

    @Column (name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column (name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Resident getResident() {
        return resident;
    }

    public void setResident(Resident resident) {
        this.resident = resident;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
