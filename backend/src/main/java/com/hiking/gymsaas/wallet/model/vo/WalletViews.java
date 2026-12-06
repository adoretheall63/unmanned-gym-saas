package com.hiking.gymsaas.wallet.model.vo;

import java.time.OffsetDateTime;

/** §20.3/§20.4 钱包余额与流水视图。 */
public final class WalletViews {
    private WalletViews() { }

    public record Balance(String currency, String environment, long balanceCent,
                          OffsetDateTime lastMovementAt, long movementCountLast90Days,
                          OffsetDateTime asOf) { }

    public record LedgerItem(String id, String kind, long deltaCent, long balanceAfterCent,
                             String paymentRecordId, String orderId, OffsetDateTime createdAt) { }
}
