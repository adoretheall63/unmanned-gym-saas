package com.hiking.gymsaas.account;

import static org.junit.jupiter.api.Assertions.*;

import com.hiking.gymsaas.account.service.PhoneLoginRules;
import org.junit.jupiter.api.Test;

/** §20.1/§20.2 手机号、验证码与幂等键规则。 */
class PhoneLoginRulesTest {
    @Test
    void acceptsOnlyMainlandE164MobileNumbers() {
        assertTrue(PhoneLoginRules.validPhone("+8613812345678"));
        assertTrue(PhoneLoginRules.validPhone("+8619912345678"));
        assertFalse(PhoneLoginRules.validPhone("13812345678"));
        assertFalse(PhoneLoginRules.validPhone("+861381234567"));
        assertFalse(PhoneLoginRules.validPhone("+8612812345678"));
        assertFalse(PhoneLoginRules.validPhone("+85291234567"));
        assertFalse(PhoneLoginRules.validPhone(null));
    }

    @Test
    void acceptsOnlySixAsciiDigitsAsCode() {
        assertTrue(PhoneLoginRules.validCode("000000"));
        assertTrue(PhoneLoginRules.validCode("123456"));
        assertFalse(PhoneLoginRules.validCode("12345"));
        assertFalse(PhoneLoginRules.validCode("1234567"));
        assertFalse(PhoneLoginRules.validCode("12345a"));
        assertFalse(PhoneLoginRules.validCode("１２３４５６"));
    }

    @Test
    void idempotencyKeyMustBe32To128SafeChars() {
        String key32 = "a".repeat(32);
        String key128 = "a".repeat(128);
        assertTrue(PhoneLoginRules.validIdempotencyKey(key32));
        assertTrue(PhoneLoginRules.validIdempotencyKey(key128));
        assertFalse(PhoneLoginRules.validIdempotencyKey("a".repeat(31)));
        assertFalse(PhoneLoginRules.validIdempotencyKey("a".repeat(129)));
        assertFalse(PhoneLoginRules.validIdempotencyKey("bad key with spaces".repeat(4)));
        assertFalse(PhoneLoginRules.validIdempotencyKey(null));
    }

    @Test
    void challengePolicyConstantsMatchContract() {
        assertEquals(300, PhoneLoginRules.CHALLENGE_TTL_SECONDS);
        assertEquals(60, PhoneLoginRules.RESEND_AFTER_SECONDS);
        assertEquals(5, PhoneLoginRules.MAX_VERIFY_ATTEMPTS);
        assertEquals(10, PhoneLoginRules.MAX_SENDS_PER_DAY);
        assertEquals(20, PhoneLoginRules.MAX_SENDS_PER_IP_MINUTE);
        assertEquals("123456", PhoneLoginRules.devCode());
    }

    @Test
    void normalizeKeepsE164Input() {
        assertEquals("+8613812345678", PhoneLoginRules.normalize("+8613812345678"));
        assertThrows(IllegalArgumentException.class, () -> PhoneLoginRules.normalize("13812345678"));
    }
}
