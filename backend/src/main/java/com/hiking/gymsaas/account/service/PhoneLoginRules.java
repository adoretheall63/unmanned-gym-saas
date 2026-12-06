package com.hiking.gymsaas.account.service;

import java.util.regex.Pattern;

/** §20.1/§20.2 手机号与验证码纯规则。 */
public final class PhoneLoginRules {
    public static final int CHALLENGE_TTL_SECONDS = 300;
    public static final int RESEND_AFTER_SECONDS = 60;
    public static final int MAX_VERIFY_ATTEMPTS = 5;
    public static final int MAX_SENDS_PER_DAY = 10;
    public static final int MAX_SENDS_PER_IP_MINUTE = 20;
    private static final Pattern PHONE = Pattern.compile("^\\+861[3-9][0-9]{9}$");
    private static final Pattern CODE = Pattern.compile("^[0-9]{6}$");
    private static final Pattern IDEMPOTENCY_KEY = Pattern.compile("^[A-Za-z0-9_-]{32,128}$");

    private PhoneLoginRules() { }

    public static boolean validPhone(String phone) { return phone != null && PHONE.matcher(phone).matches(); }

    public static boolean validCode(String code) { return code != null && CODE.matcher(code).matches(); }

    public static boolean validIdempotencyKey(String key) {
        return key != null && IDEMPOTENCY_KEY.matcher(key).matches();
    }

    public static String devCode() { return "123456"; }

    /** 统一以 +86 开头 11 位号码作为 HMAC 输入；当前只接受 E.164 中国大陆手机号。 */
    public static String normalize(String phone) {
        if (!validPhone(phone)) throw new IllegalArgumentException("invalid phone");
        return phone;
    }
}
