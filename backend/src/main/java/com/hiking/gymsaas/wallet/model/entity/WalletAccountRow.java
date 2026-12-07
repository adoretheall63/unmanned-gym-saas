package com.hiking.gymsaas.wallet.model.entity;

import java.time.LocalDateTime;

/** 钱包余额行（MyBatis 映射用 POJO）。 */
public class WalletAccountRow {
    private Long userId;
    private Long balanceCent;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getBalanceCent() { return balanceCent; }
    public void setBalanceCent(Long balanceCent) { this.balanceCent = balanceCent; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public long balance() { return balanceCent == null ? 0 : balanceCent; }
}
