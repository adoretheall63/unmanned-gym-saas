package com.hiking.gymsaas.gap.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.hiking.gymsaas.store.model.entity.Store;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;

/** §20.9 容量模板 / §20.10 在场桶 / §20.16 商家 ETag 纯规则。 */
public final class GapRules {
    public static final String TIMEZONE = "Asia/Shanghai";

    private GapRules() { }

    /** 校验小时模板：hour 唯一、0..23，按 hour 升序；空数组合法（清除模板）。 */
    public static Map<Integer, Integer> normalizeHours(ObjectMapper json, JsonNode hours) {
        Map<Integer, Integer> normalized = new LinkedHashMap<>();
        if (hours != null && hours.isArray()) {
            for (JsonNode node : hours) {
                int hour = node.path("hour").asInt(-1);
                int capacity = node.path("capacity").asInt(-1);
                if (hour < 0 || hour > 23 || capacity < 0 || normalized.putIfAbsent(hour, capacity) != null) {
                    throw new IllegalArgumentException("invalid capacity schedule");
                }
            }
        }
        return normalized;
    }

    /** 模板数组稳定序列化：按 hour 升序，便于 ETag 与存储一致。 */
    public static ArrayNode canonical(ObjectMapper json, Map<Integer, Integer> hours) {
        ArrayNode array = json.createArrayNode();
        hours.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
            ObjectNode node = json.createObjectNode();
            node.put("hour", entry.getKey());
            node.put("capacity", entry.getValue());
            array.add(node);
        });
        return array;
    }

    public static boolean validStoreEtag(String ifMatch, Store store) {
        return ifMatch != null && !ifMatch.isBlank()
                && ifMatch.equals(com.hiking.gymsaas.store.service.StoreRules.etag(store));
    }

    public static int beijingHour(LocalDateTime utc) {
        return utc.atOffset(ZoneOffset.UTC).atZoneSameInstant(java.time.ZoneId.of(TIMEZONE)).getHour();
    }

    public static LocalDateTime beijingHourStartUtc(java.time.LocalDate day, int hour) {
        return day.atTime(hour, 0).atZone(java.time.ZoneId.of(TIMEZONE)).toInstant()
                .atOffset(ZoneOffset.UTC).toLocalDateTime();
    }

    public static String coverage(int observedSamples, LocalDateTime bucketStart, LocalDateTime nowUtc) {
        if (bucketStart.isAfter(nowUtc)) return "FUTURE";
        if (observedSamples >= 12) return "COMPLETE";
        if (observedSamples > 0) return "PARTIAL";
        return "MISSING";
    }

    public static OffsetDateTime at(LocalDateTime utc) {
        return utc == null ? null : utc.atOffset(ZoneOffset.UTC);
    }
}
