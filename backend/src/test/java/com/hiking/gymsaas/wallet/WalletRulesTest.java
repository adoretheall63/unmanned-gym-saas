package com.hiking.gymsaas.wallet;

import static org.junit.jupiter.api.Assertions.*;

import com.hiking.gymsaas.wallet.service.WalletRules;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

/** §20.3/§20.4 钱包规则：90 天窗口、扣款不超支、渠道与流水类型。 */
class WalletRulesTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 7, 12, 0);

    @Test
    void ledgerRangeAtMost90Days() {
        assertTrue(WalletRules.validRange(NOW.minusDays(90), NOW));
        assertTrue(WalletRules.validRange(NOW.minusHours(1), NOW));
        assertFalse(WalletRules.validRange(NOW.minusDays(90).minusSeconds(1), NOW));
        assertFalse(WalletRules.validRange(NOW, NOW));
        assertFalse(WalletRules.validRange(NOW, NOW.minusDays(1)));
        assertFalse(WalletRules.validRange(null, NOW));
    }

    @Test
    void debitCannotOverdraw() {
        assertTrue(WalletRules.canDebit(5000, 1000));
        assertTrue(WalletRules.canDebit(1000, 1000));
        assertFalse(WalletRules.canDebit(999, 1000));
        assertFalse(WalletRules.canDebit(0, 1));
        assertFalse(WalletRules.canDebit(5000, 0));
        assertFalse(WalletRules.canDebit(5000, -1));
    }

    @Test
    void paymentChannelSupportsWalletOnlyForBookings() {
        assertTrue(WalletRules.validPaymentChannel("MOCK"));
        assertTrue(WalletRules.validPaymentChannel("WALLET"));
        assertFalse(WalletRules.validPaymentChannel("CASH"));
        assertFalse(WalletRules.validPaymentChannel(null));
    }

    @Test
    void ledgerKindsMatchContract() {
        assertTrue(WalletRules.validKind("FIXTURE_CREDIT"));
        assertTrue(WalletRules.validKind("BOOKING_DEBIT"));
        assertTrue(WalletRules.validKind("BOOKING_REFUND"));
        assertFalse(WalletRules.validKind("TOPUP"));
        assertFalse(WalletRules.validKind(null));
    }
}
