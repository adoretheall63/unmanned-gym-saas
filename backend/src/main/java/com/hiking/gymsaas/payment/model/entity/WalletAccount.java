package com.hiking.gymsaas.payment.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value="wallet_account",autoResultMap=true)
public class WalletAccount {
    @TableId(value="user_id",type=IdType.INPUT)
    private Long userId;

    @TableField("balance_cent")
    private Long balanceCent;

    @TableField(value="created_at",insertStrategy=FieldStrategy.NEVER,updateStrategy=FieldStrategy.NEVER)
    private LocalDateTime createdAt;

    @TableField(value="updated_at",insertStrategy=FieldStrategy.NEVER,updateStrategy=FieldStrategy.NEVER)
    private LocalDateTime updatedAt;
}
