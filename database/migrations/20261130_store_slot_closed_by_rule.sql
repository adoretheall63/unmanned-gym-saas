ALTER TABLE store_slot
  ADD COLUMN closed_by_rule TINYINT NOT NULL DEFAULT 0 COMMENT '营业规则关闭，区别于人工关闭' AFTER status;
