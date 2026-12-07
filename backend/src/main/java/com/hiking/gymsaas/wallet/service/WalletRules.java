package com.hiking.gymsaas.wallet.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Set;

/** §20.3/§20.4 钱包纯规则：跨店模拟 CNY、只读 90 天窗口、只允许隔离初始化与订单扣退。 */
public final class WalletRules {
    public static final Duration MAX_LEDGER_RANGE = Duration.ofDays(90);
    public static final Duration DEFAULT_LEDGER_RANGE = Duration.ofDays(90);
    public static final Set<String> KINDS = Set.of("FIXTURE_CREDIT", "BOOKING_DEBIT", "BOOKING_REFUND");
    public static final Set<String> PAYMENT_CHANNELS = Set.of("MOCK", "WALLET");

    private WalletRules() { }

    public static boolean validRange(LocalDateTime from, LocalDateTime to) {
        return from != null && to != null && to.isAfter(from)
                && !Duration.between(from, to).minus(MAX_LEDGER_RANGE).isPositive();
    }

    public static boolean validKind(String kind) { return kind != null && KINDS.contains(kind); }

    public static boolean validPaymentChannel(String channel) {
        return channel != null && PAYMENT_CHANNELS.contains(channel);
    }

    /** 扣款后余额必须保持非负；余额不足时业务码 WALLET_INSUFFICIENT_BALANCE。 */
    public static boolean canDebit(long balanceCent, long amountCent) {
        return amountCent > 0 && balanceCent >= amountCent;
    }
}
