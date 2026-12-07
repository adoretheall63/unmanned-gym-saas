package com.hiking.gymsaas.device.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hiking.gymsaas.device.model.entity.DeviceEvent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/** 设备事件收件箱（16.3 Mock 注入与真实事件共用）。 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface DeviceEventMapper extends BaseMapper<DeviceEvent> {

    @Select("SELECT * FROM device_event WHERE device_id = #{deviceId} AND dedup_key = #{dedupKey}")
    DeviceEvent byDedupKey(@org.apache.ibatis.annotations.Param("deviceId") long deviceId,
                           @org.apache.ibatis.annotations.Param("dedupKey") String dedupKey);

    /** 并发去重：唯一键冲突后用当前读确认最新已提交事件，避免事务旧快照读不到。 */
    @Select("SELECT * FROM device_event WHERE device_id = #{deviceId} AND dedup_key = #{dedupKey} FOR UPDATE")
    DeviceEvent byDedupKeyForUpdate(@org.apache.ibatis.annotations.Param("deviceId") long deviceId,
                                    @org.apache.ibatis.annotations.Param("dedupKey") String dedupKey);

    @Select("""
        SELECT id FROM device_event WHERE payload_summary->>'$.mock'='true' AND
        ((processing_status IN ('PENDING','FAILED') AND next_attempt_at<=UTC_TIMESTAMP(3))
         OR (processing_status='PROCESSING' AND lease_until<=UTC_TIMESTAMP(3)))
        ORDER BY next_attempt_at,id LIMIT 50
        """)
    java.util.List<Long> ready();

    @org.apache.ibatis.annotations.Update("""
        UPDATE device_event SET processing_status='PROCESSING', attempts=attempts+1,
          lease_until=TIMESTAMPADD(SECOND,30,UTC_TIMESTAMP(3))
        WHERE id=#{id} AND payload_summary->>'$.mock'='true' AND
         ((processing_status IN ('PENDING','FAILED') AND next_attempt_at<=UTC_TIMESTAMP(3))
          OR (processing_status='PROCESSING' AND lease_until<=UTC_TIMESTAMP(3)))
        """)
    int claim(long id);

    @Select("SELECT attempts FROM device_event WHERE id=#{id} AND processing_status='PROCESSING' "
            + "AND lease_until>UTC_TIMESTAMP(3) FOR UPDATE")
    Long version(long id);

    @Select("SELECT * FROM device_event WHERE id=#{id} AND processing_status='PROCESSING' AND attempts=#{version} "
            + "AND lease_until>UTC_TIMESTAMP(3) FOR UPDATE")
    @org.apache.ibatis.annotations.Results(@org.apache.ibatis.annotations.Result(column="payload_summary",property="payloadSummary",
            typeHandler=com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class))
    DeviceEvent claimed(long id,long version);

    @org.apache.ibatis.annotations.Update("""
        UPDATE device_event SET processing_status=#{processingStatus}, matched_user_id=#{matchedUserId},
          matched_order_id=#{matchedOrderId},operation_id=#{operationId},error_message=#{errorMessage},
          processed_at=UTC_TIMESTAMP(3),lease_until=NULL
        WHERE id=#{id} AND processing_status='PROCESSING' AND attempts=#{attempts} AND lease_until>UTC_TIMESTAMP(3)
        """)
    int complete(DeviceEvent event);

    @org.apache.ibatis.annotations.Update("""
        UPDATE device_event SET processing_status=#{status},error_message=#{reason},lease_until=NULL,
          next_attempt_at=TIMESTAMPADD(SECOND,LEAST(attempts*5,300),UTC_TIMESTAMP(3))
        WHERE id=#{id} AND processing_status='PROCESSING' AND attempts=#{version} AND lease_until>UTC_TIMESTAMP(3)
        """)
    int failed(long id,long version,String status,String reason);

    @org.apache.ibatis.annotations.Insert("""
        INSERT INTO review_task(merchant_id,store_id,category,business_key,evidence)
        SELECT merchant_id,store_id,'OTHER',CONCAT('DEVICE_EVENT:',id),
          JSON_OBJECT('eventId',CAST(id AS CHAR),'reason',error_message) FROM device_event WHERE id=#{id}
        ON DUPLICATE KEY UPDATE id=review_task.id
        """)
    int review(long id);

    @org.apache.ibatis.annotations.Update("""
        UPDATE device_operation op JOIN store s ON s.id=op.store_id
        JOIN device d ON d.id=op.device_id AND d.provider='MOCK'
        SET op.status=CASE WHEN s.light_mode<>'AUTO' OR d.status<>'ACTIVE' OR s.light_generation<>op.generation
             OR (op.action='LIGHT_OFF' AND (s.message_health<>'HEALTHY' OR s.last_human_alarm_at IS NULL
               OR s.last_human_alarm_at>op.created_at-INTERVAL 15 MINUTE
               OR s.last_message_observed_at IS NULL OR s.last_message_observed_at<op.created_at
               OR EXISTS(SELECT 1 FROM visit_session v WHERE v.store_id=s.id AND (v.status='IN_STORE' OR v.review_required=1))
               OR NOT EXISTS(SELECT 1 FROM device c WHERE c.store_id=s.id AND c.device_type='CAMERA'
                 AND c.status='ACTIVE' AND c.online_status='ONLINE'))) THEN 'SUPERSEDED'
             WHEN d.mock_scenario IN ('SUCCESS','DUPLICATE_EVENT') THEN 'SUCCEEDED'
             WHEN d.mock_scenario='FAILURE' THEN 'FAILED' ELSE 'UNKNOWN' END,
            op.executed_at=IF(op.status='SUCCEEDED',UTC_TIMESTAMP(3),NULL),op.received_at=UTC_TIMESTAMP(3)
        WHERE op.id=#{id} AND op.status='PENDING' AND op.next_attempt_at<=UTC_TIMESTAMP(3)
          AND op.action IN ('LIGHT_ON','LIGHT_OFF') AND op.request_summary->>'$.source'='VISIT'
        """)
    int applyMockLight(long id);

    @Select("""
        SELECT id FROM device_operation WHERE status='PENDING' AND next_attempt_at<=UTC_TIMESTAMP(3)
        AND action IN ('LIGHT_ON','LIGHT_OFF') AND request_summary->>'$.source'='VISIT'
        AND request_summary->>'$.provider'='MOCK' ORDER BY next_attempt_at,id LIMIT 100
        """)
    java.util.List<Long> readyLights();

    @org.apache.ibatis.annotations.Insert("""
        INSERT INTO review_task(merchant_id,store_id,category,business_key,evidence)
        SELECT merchant_id,store_id,'OTHER',CONCAT('VISIT_LIGHT:',id),JSON_OBJECT('operationId',CAST(id AS CHAR),'status',status)
        FROM device_operation WHERE id=#{id} AND status IN ('FAILED','UNKNOWN')
        ON DUPLICATE KEY UPDATE id=review_task.id
        """)
    int reviewLight(long id);
}
