package com.hiking.gymsaas.store.model.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 可预约时段；对应 store_slot，不直接充当接口DTO。 */
@Getter
@Setter
@TableName(value = "store_slot", autoResultMap = true)
public class StoreSlot {

    @JsonSerialize(using = ToStringSerializer.class)
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @JsonSerialize(using = ToStringSerializer.class)
    @TableField(value = "merchant_id")
    private Long merchantId;

    @JsonSerialize(using = ToStringSerializer.class)
    @TableField(value = "store_id")
    private Long storeId;

    @TableField(value = "start_at")
    private LocalDateTime startAt;

    @TableField(value = "end_at")
    private LocalDateTime endAt;

    @TableField(value = "capacity")
    private Integer capacity;

    @TableField(value = "reserved_count")
    private Integer reservedCount;

    @TableField(value = "price_cent")
    private Long priceCent;

    @TableField(value = "status")
    private String status;

    @TableField(value = "closed_by_rule")
    private Boolean closedByRule;

    // 由数据库UTC会话生成，避免应用时间覆盖事实创建/更新时间。
    @TableField(value = "created_at", insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.NEVER)
    private LocalDateTime createdAt;

    // 由数据库UTC会话生成，避免应用时间覆盖事实创建/更新时间。
    @TableField(value = "updated_at", insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.NEVER)
    private LocalDateTime updatedAt;
}
