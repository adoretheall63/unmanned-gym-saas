package com.hiking.gymsaas.wallet.model.entity;

import java.time.LocalDateTime;

/** 钱包流水行（MyBatis 映射用 POJO）。 */
public class WalletLedgerRow {
    private Long id;
    private String kind;
    private Long deltaCent;
    private Long balanceAfterCent;
    private Long paymentRecordId;
    private Long orderId;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getKind() { return kind; }
    public void setKind(String kind) { this.kind = kind; }
    public Long getDeltaCent() { return deltaCent; }
    public void setDeltaCent(Long deltaCent) { this.deltaCent = deltaCent; }
    public Long getBalanceAfterCent() { return balanceAfterCent; }
    public void setBalanceAfterCent(Long balanceAfterCent) { this.balanceAfterCent = balanceAfterCent; }
    public Long getPaymentRecordId() { return paymentRecordId; }
    public void setPaymentRecordId(Long paymentRecordId) { this.paymentRecordId = paymentRecordId; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
