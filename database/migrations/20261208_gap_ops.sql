-- §20.9 小时容量模板 / §20.16 商家关停（本轮 DDL）
ALTER TABLE `store`
    ADD COLUMN `capacity_schedule` JSON NOT NULL DEFAULT (JSON_ARRAY())
    COMMENT '北京时间逐小时容量模板；空数组表示使用门店默认容量' AFTER `overtime_cap_cent`;
