-- §20.3/§20.4 模拟钱包与 §6.4 钱包支付（本轮 DDL）
CREATE TABLE `wallet_account` (
  `user_id` BIGINT NOT NULL COMMENT '顾客；跨商家钱包主体',
  `balance_cent` BIGINT NOT NULL DEFAULT 0 COMMENT '模拟 CNY 余额，非负',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建UTC时间',
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新UTC时间',
  PRIMARY KEY (`user_id`),
  CONSTRAINT `fk_wallet_account_1` FOREIGN KEY (`user_id`) REFERENCES `customer_user` (`id`)
    ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_wallet_account_1` CHECK (`balance_cent` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='跨店模拟钱包余额投影';

CREATE TABLE `wallet_ledger` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键；API返回字符串',
  `user_id` BIGINT NOT NULL COMMENT '钱包主体',
  `kind` VARCHAR(32) NOT NULL COMMENT 'FIXTURE_CREDIT BOOKING_DEBIT BOOKING_REFUND',
  `delta_cent` BIGINT NOT NULL COMMENT '非零余额变动，整数分',
  `balance_after_cent` BIGINT NOT NULL COMMENT '本笔变动后余额，非负',
  `payment_record_id` BIGINT NULL COMMENT '关联付款记录；纯初始化为空',
  `order_id` BIGINT NULL COMMENT '关联预约订单；纯初始化为空',
  `business_key` VARCHAR(128) NOT NULL COMMENT '同一余额动作唯一键',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '入账UTC时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_wallet_ledger_business` (`user_id`, `business_key`),
  UNIQUE KEY `uk_wallet_ledger_payment` (`payment_record_id`),
  KEY `ix_wallet_ledger_time` (`user_id`, `created_at`, `id`),
  CONSTRAINT `fk_wallet_ledger_1` FOREIGN KEY (`user_id`) REFERENCES `wallet_account` (`user_id`)
    ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_wallet_ledger_2` FOREIGN KEY (`payment_record_id`) REFERENCES `payment_record` (`id`)
    ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_wallet_ledger_3` FOREIGN KEY (`order_id`) REFERENCES `booking_order` (`id`)
    ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_wallet_ledger_1` CHECK (`delta_cent` <> 0),
  CONSTRAINT `ck_wallet_ledger_2` CHECK (`balance_after_cent` >= 0),
  CONSTRAINT `ck_wallet_ledger_3` CHECK (`kind` IN ('FIXTURE_CREDIT','BOOKING_DEBIT','BOOKING_REFUND')),
  CONSTRAINT `ck_wallet_ledger_4` CHECK ((`payment_record_id` IS NULL) = (`order_id` IS NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='只追加的钱包余额变动';

ALTER TABLE `payment_record` DROP CHECK `ck_payment_record_5`;
ALTER TABLE `payment_record`
  ADD CONSTRAINT `ck_payment_record_5` CHECK (`channel` IN ('MOCK','WALLET'));
