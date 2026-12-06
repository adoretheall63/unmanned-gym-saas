package com.hiking.gymsaas.gap.controller;

import com.hiking.gymsaas.common.page.PageQuery;
import com.hiking.gymsaas.common.web.ApiResponse;
import com.hiking.gymsaas.gap.model.dto.GapRequests;
import com.hiking.gymsaas.gap.model.vo.GapViews;
import com.hiking.gymsaas.gap.service.GapService;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** §20.9 容量模板、§20.10 历史在场、§20.16 商家关停。 */
@RestController
@Profile("!bootstrap")
@RequestMapping("/admin")
public class GapController {
    private final GapService gaps;

    public GapController(GapService gaps) { this.gaps = gaps; }

    @PutMapping("/stores/{storeId}/capacity-schedule")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<GapViews.CapacitySchedule>> capacitySchedule(
            @PathVariable String storeId,
            @Valid @RequestBody GapRequests.CapacitySchedule input,
            @RequestHeader(value = "If-Match", required = false) String ifMatch,
            @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        var result = gaps.capacitySchedule(storeId, input, ifMatch, key);
        return ResponseEntity.ok().eTag(result.data().etag()).body(ApiResponse.ok(result.data()));
    }

    @GetMapping("/reports/occupancy")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('REPORT_READ')")
    public ApiResponse<GapViews.Occupancy> occupancy(@Valid PageQuery page,
            @RequestParam String date,
            @RequestParam(required = false) String storeId,
            @RequestParam(required = false) Integer startHour,
            @RequestParam(required = false) Integer endHourExclusive) {
        return ApiResponse.ok(gaps.occupancy(date, storeId, startHour, endHourExclusive, page));
    }

    @PutMapping("/merchant/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<GapViews.MerchantStatus>> disableMerchant(
            @Valid @RequestBody GapRequests.MerchantDisable input,
            @RequestHeader(value = "If-Match", required = false) String ifMatch,
            @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        var result = gaps.disableMerchant(input, ifMatch, key);
        return ResponseEntity.status(202).eTag(result.data().etag()).body(ApiResponse.ok(result.data()));
    }
}
