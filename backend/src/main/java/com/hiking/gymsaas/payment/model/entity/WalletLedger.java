package com.hiking.gymsaas.payment.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value="wallet_ledger",autoResultMap=true)
public class WalletLedger {
    @TableId(value="id",type=IdType.AUTO)
    private Long id;

    @TableField("user_id")
    private Long userId;

    @TableField("kind")
    private String kind;

    @TableField("delta_cent")
    private Long deltaCent;

    @TableField("balance_after_cent")
    private Long balanceAfterCent;

    @TableField("payment_record_id")
    private Long paymentRecordId;

    @TableField("order_id")
    private Long orderId;

    @TableField("business_key")
    private String businessKey;

    @TableField(value="created_at",insertStrategy=FieldStrategy.NEVER,updateStrategy=FieldStrategy.NEVER)
    private LocalDateTime createdAt;
}
