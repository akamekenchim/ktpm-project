package com.bluemoon.bluemoon_backend.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity 
@Table (name = "audit_log")
public class AuditLog {
    @Id 
    @GeneratedValue (strategy = GenerationType.IDENTITY)
    @Column (name = "audit_log_id")
    private Integer auditLogId;

    @ManyToOne 
    @JoinColumn (name = "user_id")
    private UserAccount user;

    @Column (name = "action", length = 30, nullable = false)
    private String action;

    @Column (name = "entity_type", length = 30, nullable = false)
    private String entityType;

    @Column (name = "entity_id")
    private Integer entityId;

    @Column (name = "old_value", columnDefinition = "TEXT")
    private String oldValue;

    @Column (name = "new_value", columnDefinition = "TEXT")
    private String newValue;

    @Column (name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Integer getAuditLogId() {
        return auditLogId;
    }

    public void setAuditLogId(Integer auditLogId) {
        this.auditLogId = auditLogId;
    }

    public UserAccount getUser() {
        return user;
    }

    public void setUser(UserAccount user) {
        this.user = user;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getEntityType() {
        return entityType;
    }

    public void setEntityType(String entityType) {
        this.entityType = entityType;
    }

    public Integer getEntityId() {
        return entityId;
    }

    public void setEntityId(Integer entityId) {
        this.entityId = entityId;
    }

    public String getOldValue() {
        return oldValue;
    }

    public void setOldValue(String oldValue) {
        this.oldValue = oldValue;
    }

    public String getNewValue() {
        return newValue;
    }

    public void setNewValue(String newValue) {
        this.newValue = newValue;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
