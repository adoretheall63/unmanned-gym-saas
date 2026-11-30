package com.hiking.gymsaas.visit.controller;

import com.hiking.gymsaas.common.web.ApiResponse;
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

    public AdminSettlementController(SettlementService settlements) { this.settlements = settlements; }

    @GetMapping("/{visitId}/settlement")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('ORDER_READ')")
    public ApiResponse<VisitViews.Settlement> settlement(@PathVariable String visitId) {
        return ApiResponse.ok(settlements.adminMine(visitId));
    }
}
