package com.hiking.gymsaas.gap.service;

import com.hiking.gymsaas.common.idempotency.IdempotencyService;
import com.hiking.gymsaas.common.page.PageQuery;
import com.hiking.gymsaas.gap.model.dto.GapRequests;
import com.hiking.gymsaas.gap.model.vo.GapViews;

/** §20.9 小时容量模板 / §20.10 历史在场 / §20.16 商家关停。 */
public interface GapService {
    IdempotencyService.Outcome<GapViews.CapacitySchedule> capacitySchedule(String storeId,
            GapRequests.CapacitySchedule input, String ifMatch, String key);

    GapViews.Occupancy occupancy(String date, String storeId, Integer startHour, Integer endHourExclusive,
                                 PageQuery query);

    IdempotencyService.Outcome<GapViews.MerchantStatus> disableMerchant(GapRequests.MerchantDisable input,
            String ifMatch, String key);
}
