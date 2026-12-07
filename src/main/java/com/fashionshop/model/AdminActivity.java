package com.fashionshop.model;

import java.time.LocalDateTime;

public class AdminActivity {
    private Long id;
    private String actorUsername;
    private String targetUsername;
    private String action;
    private String beforeValue;
    private String afterValue;
    private String reason;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getActorUsername() { return actorUsername; }
    public void setActorUsername(String actorUsername) { this.actorUsername = actorUsername; }
    public String getTargetUsername() { return targetUsername; }
    public void setTargetUsername(String targetUsername) { this.targetUsername = targetUsername; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getBeforeValue() { return beforeValue; }
    public void setBeforeValue(String beforeValue) { this.beforeValue = beforeValue; }
    public String getAfterValue() { return afterValue; }
    public void setAfterValue(String afterValue) { this.afterValue = afterValue; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String getActionText() {
        return switch (action) {
            case "CHANGE_ROLE" -> "Thay đổi quyền";
            case "LOCK_ACCOUNT" -> "Khóa tài khoản";
            case "UNLOCK_ACCOUNT" -> "Mở khóa tài khoản";
            default -> action;
        };
    }
}
