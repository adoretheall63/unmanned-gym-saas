package com.hiking.gymsaas.account.service;

import com.hiking.gymsaas.common.util.Hashes;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * §20.1/§20.2 手机号不可逆查找：HMAC-SHA256(phone) 存 BINARY(32)，
 * 既支持“同号登录原主体”，又不在库/日志保存号码明文。
 *
 * <p>生产必须配置 32 字节 base64 的 PHONE_LOOKUP_KEY；本地开发在 DEV_AUTH_ENABLED=true 时
 * 从 DEV_AUTH_KEY 派生仅用于演示的键，避免默认放行生产环境。
 */
@Component
@Profile("!bootstrap")
public class PhoneLookupHasher {
    private final SecretKeySpec key;

    public PhoneLookupHasher(@Value("${app.phone.lookup-key:}") String configured,
                             @Value("${app.security.dev.key:}") String devKey,
                             @Value("${app.security.dev.enabled:false}") boolean devEnabled) {
        byte[] raw = decode(configured);
        if (raw == null && devEnabled && !devKey.isBlank()) {
            raw = Hashes.sha256("phone-lookup-dev:" + devKey).getBytes(StandardCharsets.UTF_8);
            raw = java.util.Arrays.copyOf(raw, 32);
        }
        key = raw == null ? null : new SecretKeySpec(raw, "HmacSHA256");
    }

    public boolean configured() { return key != null; }

    public byte[] hash(String e164Phone) {
        if (key == null) throw new IllegalStateException("PHONE_LOOKUP_KEY is not configured");
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(key);
            return mac.doFinal(e164Phone.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Cannot hash phone lookup", ex);
        }
    }

    public String hex(String e164Phone) { return java.util.HexFormat.of().formatHex(hash(e164Phone)); }

    private static byte[] decode(String configured) {
        if (configured == null || configured.isBlank()) return null;
        byte[] raw = Base64.getDecoder().decode(configured);
        if (raw.length != 32) throw new IllegalStateException("PHONE_LOOKUP_KEY must encode exactly 32 bytes");
        return raw;
    }
}
