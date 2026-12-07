package com.hiking.gymsaas.account.service;

import com.hiking.gymsaas.common.exception.BusinessException;
import com.hiking.gymsaas.common.exception.ErrorCode;
import com.hiking.gymsaas.common.security.AuthRateLimiter;
import com.hiking.gymsaas.common.security.DevAccess;
import com.hiking.gymsaas.common.util.Hashes;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/**
 * §20.1/§20.2 一次性短信挑战服务（不新增本地表）。
 *
 * <p>只保存号码 HMAC、验证码 SHA-256 摘要、过期与尝试计数；不保存号码/验证码明文。
 * 单实例内存实现，符合“每号 60 秒 1 次、24 小时 10 次、来源网络 60 秒 20 次、仅最新挑战有效、
 * 单挑战最多验证 5 次”的原型闭环；多实例部署需替换为共享的一次性挑战存储。
 */
@Service
@Profile("!bootstrap")
public class PhoneChallengeService {
    public record Issued(String challengeId, int expiresIn, int resendAfterSeconds) { }

    private record Challenge(String id, byte[] phoneHmac, String phoneHex, String codeHash,
                             long expiresAtMillis, AtomicInteger attempts, AtomicBoolean consumed) { }

    private final ConcurrentHashMap<String, Challenge> byId = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Challenge> latestByPhone = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> sendIdempotency = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> loginIdempotency = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();
    private final PhoneLookupHasher hasher;
    private final AuthRateLimiter limiter;
    private final DevAccess dev;

    public PhoneChallengeService(PhoneLookupHasher hasher, AuthRateLimiter limiter, DevAccess dev) {
        this.hasher = hasher;
        this.limiter = limiter;
        this.dev = dev;
    }

    public Issued send(String phone, String idempotencyKey, String clientAddress) {
        if (!PhoneLoginRules.validPhone(phone)) throw new BusinessException(ErrorCode.VALIDATION_ERROR);
        if (!PhoneLoginRules.validIdempotencyKey(idempotencyKey)) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR);
        }
        if (!hasher.configured()) throw new BusinessException(ErrorCode.DEPENDENCY_UNAVAILABLE);
        String normalized = PhoneLoginRules.normalize(phone);
        byte[] hmac = hasher.hash(normalized);
        String phoneHex = HexFormat.of().formatHex(hmac);

        String previous = sendIdempotency.putIfAbsent(idempotencyKey, phoneHex);
        if (previous != null) {
            if (!previous.equals(phoneHex)) throw new BusinessException(ErrorCode.IDEMPOTENCY_CONFLICT);
            Challenge existing = latestByPhone.get(phoneHex);
            if (existing != null && !expired(existing) && !existing.consumed().get()) {
                return new Issued(existing.id(), PhoneLoginRules.CHALLENGE_TTL_SECONDS,
                        PhoneLoginRules.RESEND_AFTER_SECONDS);
            }
            // 原挑战已过期/已消费：同键仍返回新挑战，避免重试永久失败
        }

        // 每号 60 秒 1 次；每号滚动 24 小时 10 次；来源网络 60 秒 20 次
        limiter.check("phone-send", phoneHex, 1, PhoneLoginRules.RESEND_AFTER_SECONDS);
        limiter.check("phone-send-daily", phoneHex, PhoneLoginRules.MAX_SENDS_PER_DAY, 24 * 3600);
        if (clientAddress != null && !clientAddress.isBlank()) {
            limiter.check("phone-send-ip", clientAddress, PhoneLoginRules.MAX_SENDS_PER_IP_MINUTE, 60);
        }

        String challengeId = UUID.randomUUID().toString();
        String code = dev.enabled() ? PhoneLoginRules.devCode() : String.format("%06d", random.nextInt(1_000_000));
        var challenge = new Challenge(challengeId, hmac, phoneHex, codeHash(challengeId, code),
                Instant.now().plusSeconds(PhoneLoginRules.CHALLENGE_TTL_SECONDS).toEpochMilli(),
                new AtomicInteger(0), new AtomicBoolean(false));
        byId.put(challengeId, challenge);
        latestByPhone.put(phoneHex, challenge);
        return new Issued(challengeId, PhoneLoginRules.CHALLENGE_TTL_SECONDS,
                PhoneLoginRules.RESEND_AFTER_SECONDS);
    }

    /** 原子校验并消费挑战，返回号码 HMAC；失败统一 401，不泄露挑战是否存在。 */
    public byte[] verify(String challengeId, String code) {
        if (!isUuid(challengeId) || !PhoneLoginRules.validCode(code)) {
            throw new BusinessException(ErrorCode.UNAUTHENTICATED);
        }
        Challenge challenge = byId.get(challengeId);
        if (challenge == null) throw new BusinessException(ErrorCode.UNAUTHENTICATED);
        synchronized (challenge) {
            if (challenge.consumed().get() || expired(challenge)) {
                challenge.consumed().set(true);
                byId.remove(challengeId, challenge);
                throw new BusinessException(ErrorCode.UNAUTHENTICATED);
            }
            if (challenge.attempts().get() >= PhoneLoginRules.MAX_VERIFY_ATTEMPTS) {
                challenge.consumed().set(true);
                byId.remove(challengeId, challenge);
                throw new BusinessException(ErrorCode.UNAUTHENTICATED);
            }
            int attempt = challenge.attempts().incrementAndGet();
            if (!java.security.MessageDigest.isEqual(
                    challenge.codeHash().getBytes(StandardCharsets.UTF_8),
                    codeHash(challengeId, code).getBytes(StandardCharsets.UTF_8))) {
                if (attempt >= PhoneLoginRules.MAX_VERIFY_ATTEMPTS) {
                    challenge.consumed().set(true);
                    byId.remove(challengeId, challenge);
                }
                throw new BusinessException(ErrorCode.UNAUTHENTICATED);
            }
            Challenge latest = latestByPhone.get(challenge.phoneHex());
            if (latest != challenge) {
                challenge.consumed().set(true);
                byId.remove(challengeId, challenge);
                throw new BusinessException(ErrorCode.UNAUTHENTICATED);
            }
            challenge.consumed().set(true);
            latestByPhone.remove(challenge.phoneHex(), challenge);
            byId.remove(challengeId, challenge);
            return challenge.phoneHmac();
        }
    }

    /**
     * 登录幂等键：成功签发后同键不再签发（响应丢失需新挑战）；同键不同请求 409。
     * 返回 true 表示第一次登记。
     */
    public void registerLoginKey(String idempotencyKey, String challengeId, String code) {
        if (!PhoneLoginRules.validIdempotencyKey(idempotencyKey)) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR);
        }
        String fingerprint = challengeId + "|" + codeHash(challengeId, code);
        String existing = loginIdempotency.putIfAbsent(idempotencyKey, fingerprint);
        if (existing != null) {
            if (!existing.equals(fingerprint)) throw new BusinessException(ErrorCode.IDEMPOTENCY_CONFLICT);
            throw new BusinessException(ErrorCode.UNAUTHENTICATED);
        }
    }

    public void forgetLoginKey(String idempotencyKey) { loginIdempotency.remove(idempotencyKey); }

    private static boolean expired(Challenge challenge) {
        return Instant.now().toEpochMilli() > challenge.expiresAtMillis();
    }

    private static String codeHash(String challengeId, String code) {
        return Hashes.sha256(challengeId + ":" + code);
    }

    private static boolean isUuid(String value) {
        try { UUID.fromString(value); return true; } catch (RuntimeException ex) { return false; }
    }
}
