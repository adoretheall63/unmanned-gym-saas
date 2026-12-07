package com.hiking.gymsaas.gap.model.vo;

import java.time.OffsetDateTime;
import java.util.List;

/** §20.9 容量模板 / §20.10 历史在场 / §20.16 商家关停视图。 */
public final class GapViews {
    private GapViews() { }

    public record CapacityHour(int hour, int capacity) { }

    public record CapacitySchedule(String storeId, String timezone, List<CapacityHour> hours,
                                   int updatedUnsoldSlotCount, int preservedSlotCount, String etag) { }

    public record OccupancyBucket(OffsetDateTime startAt, OffsetDateTime endAt, int observedSamples,
                                  int expectedSamples, String coverage, Integer peakOccupancy,
                                  String provider) { }

    public record OccupancyStore(String storeId, String storeName, List<OccupancyBucket> buckets) { }

    public record Occupancy(String date, String timezone, int sampleIntervalMinutes, OffsetDateTime asOf,
                            long page, long pageSize, long total, List<OccupancyStore> items) { }

    public record MerchantStatus(String merchantId, String status, OffsetDateTime disabledAt,
                                 boolean newBookingsBlocked, String cleanupStatus, String etag) { }
}
