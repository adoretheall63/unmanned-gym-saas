package com.hiking.gymsaas.visit.controller;

import com.hiking.gymsaas.common.page.PageQuery;
import com.hiking.gymsaas.common.idempotency.IdempotencyService;
import com.hiking.gymsaas.common.page.PageResult;
import com.hiking.gymsaas.common.web.ApiResponse;
import com.hiking.gymsaas.visit.model.dto.SettlementRequests;
import com.hiking.gymsaas.visit.model.vo.SettlementViews;
import jakarta.validation.Valid;
import com.hiking.gymsaas.visit.model.vo.VisitViews;
import com.hiking.gymsaas.visit.service.SettlementService;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** §9.3 本商家账单详情：ORDER_READ 或 ADMIN，商家隔离来自 JWT。 */
@RestController
@Profile("!bootstrap")
@RequestMapping("/admin/visits")
public class AdminSettlementController {
    private final SettlementService settlements;

    private final IdempotencyService idempotency;

    public AdminSettlementController(SettlementService settlements, IdempotencyService idempotency) {
        this.settlements = settlements;
        this.idempotency = idempotency;
    }

    @GetMapping("/{visitId}/settlement")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('ORDER_READ')")
    public ApiResponse<VisitViews.Settlement> settlement(@PathVariable String visitId) {
        return ApiResponse.ok(settlements.adminMine(visitId));
    }

    @GetMapping("/{visitId}/settlement/revisions")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('FINANCE_READ')")
    public ApiResponse<PageResult<VisitViews.Revision>> revisions(@PathVariable String visitId,
            @Valid PageQuery page) {
        return ApiResponse.ok(settlements.revisionsAdmin(visitId, page));
    }

    @PostMapping("/{visitId}/settlement/adjustments")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<VisitViews.Settlement> adjust(@PathVariable String visitId,
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            @Valid @RequestBody SettlementRequests.Adjustment input) {
        return ApiResponse.ok(idempotency.execute("adjustSettlement", "POST",
                "/api/v1/admin/visits/" + visitId + "/settlement/adjustments", key, input,
                VisitViews.Settlement.class, () -> new IdempotencyService.Outcome<>(200,
                        settlements.adjust(visitId, input))).data());
    }

    @PostMapping("/{visitId}/settlement/refunds")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<SettlementViews.RefundResult> refund(@PathVariable String visitId,
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            @Valid @RequestBody SettlementRequests.Refund input) {
        return ApiResponse.ok(idempotency.execute("refundSettlement", "POST",
                "/api/v1/admin/visits/" + visitId + "/settlement/refunds", key, input,
                SettlementViews.RefundResult.class, () -> new IdempotencyService.Outcome<>(200,
                        settlements.refund(visitId, input))).data());
    }
}
