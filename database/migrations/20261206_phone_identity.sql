-- §20.1/§20.2 手机号挑战与手机号登录（本轮 DDL）
-- 手机号登录主体：微信标识改为成对可空；新增不可逆查找索引与可信实名状态。
ALTER TABLE `customer_user`
    MODIFY `wx_app_id` VARCHAR(64) NULL COMMENT '微信AppID；纯手机号主体为空',
    MODIFY `openid` VARCHAR(128) NULL COMMENT '后端换取的openid；纯手机号主体为空',
    ADD COLUMN `phone_lookup_hmac` BINARY(32) NULL COMMENT '手机号HMAC查找索引，不可逆' AFTER `phone_verified_at`,
    ADD COLUMN `real_name_verified_at` DATETIME(3) NULL COMMENT '可信实名验证时间' AFTER `phone_lookup_hmac`,
    ADD COLUMN `real_name_verification_ref` VARCHAR(128) NULL COMMENT '实名验证引用，不存证件明文' AFTER `real_name_verified_at`,
    ADD UNIQUE KEY `uk_customer_phone_lookup` (`phone_lookup_hmac`);

ALTER TABLE `customer_user`
    ADD CONSTRAINT `ck_customer_user_2` CHECK (
        (`wx_app_id` IS NULL AND `openid` IS NULL)
        OR (`wx_app_id` IS NOT NULL AND `openid` IS NOT NULL));
