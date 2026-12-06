package com.hiking.gymsaas.gap;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hiking.gymsaas.gap.service.GapRules;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** §20.9 容量模板 / §20.10 在场覆盖规则。 */
class GapRulesTest {
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void normalizesHourTemplateAndRejectsDuplicates() throws Exception {
        var node = json.readTree("[{\"hour\":9,\"capacity\":3},{\"hour\":18,\"capacity\":0}]");
        Map<Integer, Integer> hours = GapRules.normalizeHours(json, node);
        assertEquals(3, hours.get(9));
        assertEquals(0, hours.get(18));
        assertThrows(IllegalArgumentException.class,
                () -> GapRules.normalizeHours(json, json.readTree("[{\"hour\":9,\"capacity\":1},{\"hour\":9,\"capacity\":2}]")));
        assertThrows(IllegalArgumentException.class,
                () -> GapRules.normalizeHours(json, json.readTree("[{\"hour\":24,\"capacity\":1}]")));
        assertThrows(IllegalArgumentException.class,
                () -> GapRules.normalizeHours(json, json.readTree("[{\"hour\":3,\"capacity\":-1}]")));
    }

    @Test
    void canonicalTemplateSortedByHour() throws Exception {
        Map<Integer, Integer> hours = Map.of(18, 0, 9, 3);
        assertEquals("[{\"hour\":9,\"capacity\":3},{\"hour\":18,\"capacity\":0}]",
                GapRules.canonical(json, hours).toString());
    }

    @Test
    void coverageNeverUsesZeroForMissing() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 8, 12, 0);
        assertEquals("COMPLETE", GapRules.coverage(12, now.minusHours(1), now));
        assertEquals("PARTIAL", GapRules.coverage(3, now.minusHours(1), now));
        assertEquals("MISSING", GapRules.coverage(0, now.minusHours(1), now));
        assertEquals("FUTURE", GapRules.coverage(0, now.plusHours(1), now));
    }

    @Test
    void beijingHourConversionHandlesUtcBoundary() {
        // 2026-12-08 01:00 UTC = 北京时间 09:00
        assertEquals(9, GapRules.beijingHour(LocalDateTime.of(2026, 12, 8, 1, 0)));
        // 2026-12-07 16:00 UTC = 北京时间次日 00:00
        assertEquals(0, GapRules.beijingHour(LocalDateTime.of(2026, 12, 7, 16, 0)));
    }
}
